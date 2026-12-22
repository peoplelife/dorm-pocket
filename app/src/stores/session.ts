import { ref } from 'vue'
import { defineStore } from 'pinia'
import * as auth from '../api/auth.ts'
import { onSessionExpired, resetSession, showError } from '../api/request.ts'
import { readSession, writeSession, removeSession } from '../platform/session-storage.ts'
import type { BindPhoneRequest, ChangePhoneRequest, ChangePasswordRequest, Customer, LoginResponse, RegisterRequest, ResetPasswordRequest, SmsLoginRequest } from '@/types/api/auth'

function currentPageUrl() {
  const page = getCurrentPages().slice(-1)[0]
  const options = (page as { options?: Record<string, string> } | undefined)?.options ?? {}
  const query = Object.entries(options).map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(value)}`).join('&')
  return page?.route ? '/' + page.route + (query ? '?' + query : '') : '/pages/home/index'
}

export const useSessionStore = defineStore('session', () => {
  const saved = readSession()
  const user = ref<Customer | null>(saved?.customer ?? null)
  const checked = ref(true)
  let expiresAt = saved?.expiresAt ?? ''
  let sessionToken = saved?.sessionToken
  let revision = 0
  if (saved) resetSession(sessionToken)

  function clear() {
    ++revision
    user.value = null; checked.value = true
    expiresAt = ''; sessionToken = undefined
    resetSession()
    try { removeSession() } catch (error) { showError(error) }
  }
  let redirecting = false
  function redirectToLogin(next: string) {
    if (redirecting || getCurrentPages().slice(-1)[0]?.route?.startsWith('pages/auth/')) return
    redirecting = true
    uni.navigateTo({ url: '/pages/auth/login?next=' + encodeURIComponent(next), complete: () => { redirecting = false } })
  }
  onSessionExpired(() => {
    const hadUser = !!user.value
    clear()
    const route = getCurrentPages().slice(-1)[0]?.route
    if (hadUser && route && /^pages\/(address|settings|group|checkout|order)\//.test(route)) redirectToLogin(currentPageUrl())
  })

  // 只检查本地截止时间，不新增/me等自动身份探测。
  async function restore() {
    if (user.value && !(Date.parse(expiresAt) > Date.now())) clear()
  }

  function acceptLogin(result: LoginResponse, current: number) {
    if (current !== revision) throw new Error('登录状态已变化，请重新登录')
    try { writeSession(result.customer, result.expiresAt, result.sessionToken) }
    catch (error) { clear(); showError(error); throw error }
    ++revision
    expiresAt = result.expiresAt; sessionToken = result.sessionToken
    user.value = result.customer; checked.value = true
    resetSession(sessionToken)
  }
  async function login(username: string, password: string) {
    const current = revision
    acceptLogin(await auth.login({ username, password }), current)
  }
  async function smsLogin(body: SmsLoginRequest) {
    const current = revision
    const result = await auth.smsLogin(body)
    acceptLogin(result, current)
    return result
  }
  async function register(body: RegisterRequest) { return auth.register(body) }
  async function logout() {
    const current = revision
    try { await auth.logout() } finally { if (current === revision) clear() }
  }
  async function rename(nickname: string) {
    const current = revision
    const customer = await auth.updateProfile({ nickname })
    if (current !== revision) return
    writeSession(customer, expiresAt, sessionToken)
    user.value = customer
  }
  async function bindPhone(body: BindPhoneRequest) {
    const current = revision
    const customer = await auth.bindPhone(body)
    if (current !== revision) return false
    writeSession(customer, expiresAt, sessionToken)
    user.value = customer
    return true
  }
  async function changePassword(body: ChangePasswordRequest) {
    const current = revision
    await auth.changePassword(body)
    if (current !== revision) return false
    clear()
    return true
  }
  async function changePhone(body: ChangePhoneRequest) {
    const current = revision
    await auth.changePhone(body)
    if (current !== revision) return false
    clear()
    return true
  }
  async function resetPassword(body: ResetPasswordRequest) {
    const current = revision
    await auth.resetPassword(body)
    if (current !== revision) return false
    clear()
    return true
  }
  async function ensure(next?: string): Promise<boolean> {
    await restore()
    if (user.value) return true
    redirectToLogin(next ?? currentPageUrl())
    return false
  }
  return { user, checked, restore, ensure, login, smsLogin, register, logout, rename, bindPhone, changePassword, changePhone, resetPassword }
})
