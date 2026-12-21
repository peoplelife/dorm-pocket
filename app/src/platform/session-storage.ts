import { config } from '../config/environment.ts'
import type { Customer } from '../types/api/auth'

export interface SecureSessionStorage {
  get(key: string): string | null
  set(key: string, value: string): void
  remove(key: string): void
}
export interface SavedSession {
  /** 新Bearer契约快照版本，旧Cookie资料不能恢复身份。 */
  version: 2
  /** 客户本人资料白名单。 */
  customer: Customer
  /** 服务端会话到期时间。 */
  expiresAt: string
  /** 三端均需持有的opaque Bearer。 */
  sessionToken: string
}
const key = `dorm-pocket:session:${config.mode}:${config.apiBaseUrl}`
let secureStorage: SecureSessionStorage | undefined

// App启动时注册UTS实现，凭证不降级存入普通本地缓存。
export function configureSessionStorage(storage: SecureSessionStorage) { secureStorage = storage }

function storage(): SecureSessionStorage {
  if (config.isWeb) return {
    get: key => uni.getStorageSync(key) || null,
    set: (key, value) => uni.setStorageSync(key, value),
    remove: key => uni.removeStorageSync(key),
  }
  if (!secureStorage) throw new Error('系统安全存储不可用，请使用包含安全存储模块的 App 安装包')
  return secureStorage
}

export function removeSession() { storage().remove(key) }

function customerProfile(customer: Customer): Customer {
  return { id: customer.id, username: customer.username, nickname: customer.nickname, phone: customer.phone,
    hasPassword: customer.hasPassword, createdAt: customer.createdAt }
}

export function readSession(): SavedSession | null {
  try {
    const raw = storage().get(key)
    if (!raw) return null
    const saved = (typeof raw === 'string' ? JSON.parse(raw) : raw) as SavedSession
    const customer = saved?.customer
    if (saved?.version !== 2 || typeof saved.expiresAt !== 'string' || !(Date.parse(saved.expiresAt) > Date.now()) ||
      typeof saved.sessionToken !== 'string' || !saved.sessionToken.trim() ||
      !customer || typeof customer.id !== 'string' || !/^[1-9]\d*$/.test(customer.id) ||
      (customer.username !== null && typeof customer.username !== 'string') || typeof customer.nickname !== 'string' ||
      (customer.phone !== null && (typeof customer.phone !== 'string' || !/^1[3-9]\d{9}$/.test(customer.phone))) ||
      typeof customer.hasPassword !== 'boolean' || typeof customer.createdAt !== 'string' || !Number.isFinite(Date.parse(customer.createdAt))) {
      removeSession(); return null
    }
    return { version: 2, customer: customerProfile(customer), expiresAt: saved.expiresAt, sessionToken: saved.sessionToken }
  } catch {
    try { removeSession() } catch { /* 无法读取系统存储时按未登录处理。 */ }
    return null
  }
}

export function writeSession(customer: Customer, expiresAt: string, sessionToken?: string) {
  if (typeof sessionToken !== 'string' || !sessionToken.trim()) throw new Error('登录响应缺少会话凭证，请重新登录')
  if (!(Date.parse(expiresAt) > Date.now())) throw new Error('登录会话已过期，请重新登录')
  const saved: SavedSession = { version: 2, customer: customerProfile(customer), expiresAt, sessionToken }
  storage().set(key, JSON.stringify(saved))
}
