import assert from 'node:assert/strict'
import test from 'node:test'
import { execFileSync } from 'node:child_process'

test('stream requests deliver chunks before completion and share Bearer, client type and current-session 401', async () => {
  const api = await import('../src/api/request.ts')
  assert.equal(typeof api.streamRequest, 'function')
  api.resetSession('stream-session')
  let options, headers, chunk, aborted = false, expired = 0
  const toasts = [], events = []
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast: value => toasts.push(value.title), request(value) {
    options = value
    return { onHeadersReceived(callback) { headers = callback }, onChunkReceived(callback) { chunk = callback }, abort() { aborted = true; value.fail({ errMsg: 'request:fail abort' }) } }
  } }
  const off = api.onSessionExpired(() => expired++)
  const task = api.streamRequest('/assistant/messages/stream', { method: 'POST', data: { text: '夜宵' }, onEvent: event => events.push(event) })
  assert.equal(options.header.Authorization, 'Bearer stream-session')
  assert.equal(options.header['X-Client-Type'], 'h5')
  headers({ statusCode: 200, header: { 'content-type': 'text/event-stream' } })
  const bytes = new TextEncoder().encode('event: delta\ndata: 零食\n\n')
  for (let i = 0; i < bytes.length; i++) chunk({ data: bytes.slice(i, i + 1) })
  assert.deepEqual(events, [{ event: 'delta', data: '零食' }])
  options.success({ statusCode: 200, data: '', header: { 'content-type': 'text/event-stream' } })
  await task.promise
  const denied = api.streamRequest('/assistant/messages/stream', { onEvent() {} })
  const cancelExpired = api.onSessionExpired(() => denied.abort())
  const rejection = assert.rejects(denied.promise, error => error.code === 40101)
  options.success({ statusCode: 401, data: { code: 40101, success: false, message: '请先登录', data: null, details: null, traceId: 'trace', timestamp: new Date().toISOString() }, header: {} })
  await rejection
  cancelExpired()
  assert.equal(expired, 1)
  const canceled = api.streamRequest('/assistant/messages/stream', { onEvent() {} })
  const cancellation = assert.rejects(canceled.promise, error => error.code === 'REQUEST_CANCELLED')
  canceled.abort(); await cancellation
  assert.equal(aborted, true)
  assert.deepEqual(toasts, ['请先登录'])
  off(); api.resetSession()
})

test('native built-in XHR publishes only new cumulative response text before completion', () => {
  execFileSync(process.execPath, ['--experimental-strip-types', '--input-type=module', '-e', `
    import assert from 'node:assert/strict'
    globalThis.__DORM_CONFIG__ = { mode: 'development', platform: 'app', isWeb: false, apiBaseUrl: 'http://localhost:8080/v1/app' }
    let xhr
    class NativeRequest {
      constructor() { xhr = this; this.responseText = ''; this.status = 200 }
      open() {} setRequestHeader() {} send() {} abort() {}
      getAllResponseHeaders() { return 'Content-Type: text/event-stream\\r\\n' }
    }
    globalThis.plus = { net: { XMLHttpRequest: NativeRequest } }
    globalThis.uni = { getSystemInfoSync: () => ({ platform: 'android' }), showToast() {} }
    const { streamRequest } = await import('./src/api/request.ts')
    const events = []
    const task = streamRequest('/assistant/messages/stream', { onEvent: event => events.push(event) })
    xhr.readyState = 3; xhr.responseText = 'event: delta\\ndata: 零食\\n\\n'; xhr.onreadystatechange()
    assert.deepEqual(events, [{ event: 'delta', data: '零食' }])
    xhr.onprogress()
    assert.equal(events.length, 1)
    xhr.responseText += 'event: delta\\ndata: 推荐\\n\\n'; xhr.onload()
    await task.promise
    assert.deepEqual(events.map(event => event.data), ['零食', '推荐'])
  `], { cwd: new URL('../', import.meta.url), encoding: 'utf8' })
})
