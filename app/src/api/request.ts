import type { ApiResponse, ClientType, ErrorDetails } from '../types/api/common'
import { config } from '../config/environment.ts'
import { createSseParser } from '../utils/sse.ts'
import type { SseEvent } from '../utils/sse.ts'

export const isWeb = config.isWeb
const baseUrl = config.apiBaseUrl
// 三端均由 uni 本地缓存恢复 opaque Bearer。
let token = ''
let sessionRevision = 0
const expiredListeners = new Set<() => void>()
const backoff = new Map<string, { until: number; error: ApiError }>()
let pendingRequests = 0
let serverOffset = 0

/** 用最近一次有效响应的UTC时间校准本地倒计时。 */
export function serverNow() { return Date.now() + serverOffset }

export class ApiError extends Error {
  status: number
  code: number | string
  traceId: string
  details: ErrorDetails | null
  retryAfter?: string

  constructor(status: number, code: number | string, message: string, traceId = '', details: ErrorDetails | null = null, retryAfter?: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.traceId = traceId
    this.details = details
    this.retryAfter = retryAfter
  }
}

export function resetSession(sessionToken = '') {
  ++sessionRevision
  token = sessionToken
}

export function onSessionExpired(listener: () => void) {
  expiredListeners.add(listener)
  return () => expiredListeners.delete(listener)
}

export interface RequestFeedbackOptions {
  loading?: boolean
  errorFeedback?: 'toast' | 'silent'
}

interface RequestOptions extends RequestFeedbackOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  data?: unknown
  query?: object
  /** 仅创建订单使用，其他接口不产生请求键。 */
  submissionKey?: string
  expectedErrorCodes?: readonly number[]
  timeout?: number
  timeoutMessage?: string
  headers?: Record<string, string>
}

/** 原生共用资源包按设备系统判端，禁止把App笼统标记为app。 */
export function getClientType(): ClientType {
  if (isWeb) return 'h5'
  const platform = uni.getSystemInfoSync().platform
  if (platform === 'ios' || platform === 'android') return platform
  throw new ApiError(0, 'CONFIG_ERROR', '无法识别当前设备系统，请使用 iOS 或 Android App')
}

function requestHeaders(options: RequestOptions) {
  return { Accept: 'application/json', 'Content-Type': 'application/json', 'X-Client-Type': getClientType(),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.submissionKey ? { 'Idempotency-Key': options.submissionKey } : {}), ...options.headers }
}

function unwrapResponse<T>(path: string, revision: number, response: { statusCode: number; data: unknown; header?: object }): T {
  const header = (name: string) => Object.entries(response.header ?? {}).find(([key]) => key.toLowerCase() === name)?.[1]
  const body = response.data as ApiResponse<T>
  const httpSuccess = response.statusCode >= 200 && response.statusCode < 300
  if (!body || typeof body !== 'object' || !Number.isInteger(body.code) || body.code < 0 ||
    typeof body.success !== 'boolean' || body.success !== (body.code === 0) || httpSuccess !== body.success ||
    typeof body.message !== 'string' || typeof body.traceId !== 'string' || !body.traceId ||
    typeof body.timestamp !== 'string' || !Number.isFinite(Date.parse(body.timestamp)) || !('data' in body) ||
    !('details' in body) || (body.details !== null && (typeof body.details !== 'object' || !Array.isArray(body.details.fields)))) {
    throw new ApiError(response.statusCode, 'INVALID_RESPONSE', '服务响应格式异常，请稍后重试', String(header('x-trace-id') ?? ''))
  }
  if (response.statusCode === 401 && body.code === 40101 && revision === sessionRevision) {
    resetSession()
    expiredListeners.forEach(listener => listener())
  }
  serverOffset = Date.parse(body.timestamp) - Date.now()
  if (httpSuccess) return body.data
  const retryAfter = header('retry-after')
  const error = new ApiError(response.statusCode, body.code, body.message || '请求失败', body.traceId, body.details, retryAfter == null ? undefined : String(retryAfter))
  if (response.statusCode === 429) {
    const seconds = error.retryAfter && /^\d+$/.test(error.retryAfter) ? Number(error.retryAfter) : undefined
    const until = seconds === undefined ? Date.parse(error.retryAfter ?? '') : Date.now() + seconds * 1000
    backoff.set(path, { error, until: Number.isFinite(until) ? until : Date.now() + 1000 })
  }
  throw error
}

export interface StreamRequestTask { promise: Promise<void>; abort: () => void }

/** 与普通请求共用身份、错误反馈和会话失效规则；页面关闭不自动取消。 */
export function streamRequest(path: string, options: Omit<RequestOptions, 'method'> & { method?: 'GET' | 'POST'; onEvent: (event: SseEvent) => void }): StreamRequestTask {
  let abortTransport = () => {}
  const streamOptions = { ...options, loading: false }
  const promise = performRequest(path, streamOptions, () => new Promise<void>((resolve, reject) => {
    const revision = sessionRevision
    const parser = createSseParser(options.onEvent)
    let stopped = false
    let cancel = () => {}
    function fail(error: unknown) {
      if (stopped) return
      stopped = true
      reject(error)
      cancel()
    }
    abortTransport = () => fail(new ApiError(0, 'REQUEST_CANCELLED', '请求已取消'))
    function push(text: string) {
      if (stopped) return
      try { parser.push(text) } catch (error) { fail(error) }
    }
    function complete(statusCode: number, data: unknown, header: object) {
      if (stopped) return
      // 响应已完整到达；401 通知触发换号清理时，保留此次真实的认证错误。
      abortTransport = () => {}
      try {
        if (statusCode < 200 || statusCode >= 300) {
          const body = typeof data === 'string' ? JSON.parse(data) : data
          unwrapResponse(path, revision, { statusCode, data: body, header })
        }
        const contentType = Object.entries(header).find(([key]) => key.toLowerCase() === 'content-type')?.[1]
        if (!String(contentType).includes('text/event-stream')) throw new ApiError(statusCode, 'INVALID_RESPONSE', '服务响应格式异常，请稍后重试')
        parser.flush()
        stopped = true
        resolve()
      } catch (error) { fail(error instanceof SyntaxError ? new ApiError(statusCode, 'INVALID_RESPONSE', '服务响应格式异常，请稍后重试') : error) }
    }
    const networkError = (timeout = false) => fail(new ApiError(0, timeout ? 'REQUEST_TIMEOUT' : 'NETWORK_ERROR', timeout ? (options.timeoutMessage ?? '请求超时，请稍后重试') : '网络连接失败，请检查网络后重试'))
    const header = { ...requestHeaders(options), Accept: 'text/event-stream' }
    if (isWeb) {
      const decoder = new TextDecoder()
      let successful = false
      const requestOptions: UniApp.RequestOptions & { enableChunked: boolean } = {
        url: baseUrl + path, method: (options.method ?? 'POST') as UniApp.RequestOptions['method'], data: options.data as UniApp.RequestOptions['data'],
        header, timeout: options.timeout ?? 32000, withCredentials: false, enableChunked: true, responseType: 'text',
        success(response) { if (successful) push(decoder.decode()); complete(response.statusCode, response.data, response.header ?? {}) },
        fail(error) { networkError(/timeout/i.test(error.errMsg)) },
      }
      const task = uni.request(requestOptions) as unknown as {
        abort: () => void
        onHeadersReceived: (callback: (value: { statusCode: number }) => void) => void
        onChunkReceived: (callback: (value: { data: ArrayBuffer | Uint8Array }) => void) => void
      }
      cancel = () => task.abort()
      task.onHeadersReceived(response => { successful = response.statusCode >= 200 && response.statusCode < 300 })
      task.onChunkReceived(value => { if (successful) push(decoder.decode(value.data, { stream: true })) })
      return
    }
    // App 的 uni.request 不提供分块事件，使用运行时内置 XHR，无需原生插件。
    const NativeRequest = plus.net.XMLHttpRequest!
    const xhr = new NativeRequest()
    let consumed = 0
    const read = () => {
      if ((xhr.status ?? 0) < 200 || (xhr.status ?? 0) >= 300) return
      const text = xhr.responseText ?? ''
      push(text.slice(consumed))
      consumed = text.length
    }
    cancel = () => xhr.abort()
    xhr.open(options.method ?? 'POST', baseUrl + path)
    xhr.responseType = 'text'; xhr.timeout = options.timeout ?? 32000
    for (const [name, value] of Object.entries(header)) xhr.setRequestHeader(name, value)
    xhr.onreadystatechange = () => { if (xhr.readyState === 3) read() }
    xhr.onprogress = read
    xhr.onload = () => {
      read()
      const responseHeaders = Object.fromEntries(xhr.getAllResponseHeaders().split('\r\n').filter(Boolean).map(line => {
        const separator = line.indexOf(':')
        return [line.slice(0, separator), line.slice(separator + 1).trim()]
      }))
      complete(xhr.status ?? 0, xhr.responseText ?? '', responseHeaders)
    }
    xhr.onerror = () => networkError()
    xhr.ontimeout = () => networkError(true)
    xhr.send(JSON.stringify(options.data))
  }))
  return { promise, abort: () => abortTransport() }
}

function send<T>(path: string, options: RequestOptions): Promise<T> {
  const revision = sessionRevision
  const query = Object.entries(options.query ?? {}).filter(([, value]) => value !== undefined && value !== null && value !== '')
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`).join('&')
  return new Promise((resolve, reject) => {
    uni.request({
      url: baseUrl + path + (query ? '?' + query : ''),
      // 当前 uni-h5 / App 运行时均支持 PATCH，@dcloudio/types 的枚举尚未包含。
      method: (options.method ?? 'GET') as UniApp.RequestOptions['method'],
      data: options.data as UniApp.RequestOptions['data'],
      timeout: options.timeout ?? 15000,
      withCredentials: false,
      header: requestHeaders(options),
      success(response) {
        try { resolve(unwrapResponse<T>(path, revision, response)) } catch (error) { reject(error) }
      },
      fail(error) {
        const timeout = /timeout/i.test(error.errMsg)
        reject(new ApiError(0, timeout ? 'REQUEST_TIMEOUT' : 'NETWORK_ERROR', timeout ? (options.timeoutMessage ?? '请求超时，提交结果待确认，请勿重复下单') : '网络连接失败，请检查网络后重试'))
      },
    })
  })
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  return performRequest(path, options, () => send<T>(path, options))
}

async function performRequest<T>(path: string, options: RequestOptions, transport: () => Promise<T>): Promise<T> {
  const origin = typeof getCurrentPages === 'function' ? getCurrentPages().slice(-1)[0] : undefined
  try { return await executeRequest<T>(path, options, transport) }
  catch (error) {
    if (error instanceof ApiError && error.code === 'REQUEST_CANCELLED') throw error
    if (config.mode !== 'production') {
      // 只记录定位字段；不输出凭证、请求/响应正文，路径中的邀请码和提交键也不记录。
      const safePath = path.split(/[?#]/, 1)[0]
        .replace(/^(\/group-invitations\/)[^/]+/, '$1:invitationCode')
        .replace(/^(\/orders\/submissions\/)[^/]+/, '$1:submissionKey')
      const apiError = error instanceof ApiError ? error : undefined
      console.error('[App API] 请求失败', {
        method: options.method ?? 'GET', path: safePath,
        status: apiError?.status ?? 0, code: apiError?.code ?? 'CLIENT_ERROR',
        message: apiError?.message || '操作未完成，请稍后再试', traceId: apiError?.traceId ?? '',
      })
    }
    const expected = error instanceof ApiError && typeof error.code === 'number' && options.expectedErrorCodes?.includes(error.code)
    const hidden = origin && getCurrentPages().slice(-1)[0] !== origin
    if (expected || hidden || options.errorFeedback === 'silent') {
      if (error instanceof Error) handledErrors.add(error)
    } else showError(error)
    throw error
  }
}

async function executeRequest<T>(path: string, options: RequestOptions, transport: () => Promise<T>): Promise<T> {
  if (!isWeb && !/^https?:\/\//.test(baseUrl)) throw new ApiError(0, 'CONFIG_ERROR', 'App 需配置完整的 VITE_APP_API_BASE_URL 接口地址')
  if (isWeb && typeof window !== 'undefined' && new URL(baseUrl, window.location.origin).origin !== window.location.origin) throw new ApiError(0, 'CONFIG_ERROR', 'H5 使用同源 API 地址，请配置开发代理或生产反向代理')
  const limited = backoff.get(path)
  if (limited && limited.until > Date.now()) {
    // 新一次操作仍需提示；退避复用上下文，不复用已经提示过的错误实例。
    const error = limited.error
    throw new ApiError(error.status, error.code, error.message, error.traceId, error.details, error.retryAfter)
  }
  backoff.delete(path)
  const loading = options.loading !== false
  if (loading) ++pendingRequests
  try {
    if (loading && pendingRequests === 1) uni.showLoading({ title: '加载中', mask: true })
    return await transport()
  } finally {
    // 需要全局加载提示的并发请求全部结束后才关闭。
    if (loading && --pendingRequests === 0) uni.hideLoading()
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.message || '操作未完成，请稍后再试'
  }
  if (error instanceof TypeError || error instanceof SyntaxError || error instanceof RangeError) return '操作未完成，请稍后再试'
  return error instanceof Error ? error.message : '操作未完成，请稍后再试'
}

const handledErrors = new WeakSet<Error>()
export function showError(error: unknown) {
  const message = errorMessage(error)
  if (error instanceof Error) {
    if (handledErrors.has(error)) return message
    handledErrors.add(error)
  }
  uni.showToast({ title: message, icon: 'none', duration: 3000, mask: false })
  return message
}
