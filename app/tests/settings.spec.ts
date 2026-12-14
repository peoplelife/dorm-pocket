import { expect, test, type Page, type Route } from '@playwright/test'
import { installApi, result, sessionKey, user } from './fixtures/api'

const field = (page: Page, label: string) => page.locator(`[aria-label="${label}"] input`)
const boundCustomer = { ...user, phone: '13800003026' }

test('settings keeps static actions harmless and opens real address and policy entries on a narrow screen', async ({ page }) => {
  const state = await installApi(page, true, { customer: boundCustomer })
  const errors: string[] = []
  page.on('pageerror', error => errors.push(error.message))
  await page.setViewportSize({ width: 320, height: 740 })
  await page.goto('/#/pages/settings/index')
  await expect(page.getByRole('button', { name: '绑定手机', exact: true })).toContainText('138****3026')
  await expect(page.getByRole('button', { name: '我的宿舍', exact: true })).toContainText('南苑 6 栋')
  const saved = await page.evaluate(key => localStorage.getItem(key), sessionKey)
  for (const label of ['支付密码设置', '第三方账号绑定', '清除缓存']) {
    await page.getByRole('button', { name: label, exact: true }).click()
  }
  await expect(page.getByRole('switch', { name: '消息通知设置', exact: true })).toBeDisabled()
  expect(state.writes).toEqual([])
  expect(await page.evaluate(key => localStorage.getItem(key), sessionKey)).toBe(saved)
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)
  await page.screenshot({ path: test.info().outputPath('settings-narrow.png'), fullPage: true })
  await page.getByRole('button', { name: '我的宿舍', exact: true }).click()
  await expect(page).toHaveURL(/pages\/address\/index$/)
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '关于寝口袋', exact: true }).click()
  await expect(page).toHaveURL(/pages\/settings\/about$/)
  await expect(page.getByText('版本 v0.1.0', { exact: true })).toBeVisible()
  for (const label of ['用户协议', '隐私政策', '账户注销指引', '联系客服']) {
    await expect(page.getByRole('button', { name: label, exact: true })).toBeVisible()
  }
  expect(errors).toEqual([])
})

test('nickname edits use the shared sheet and survive reload without a profile probe', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '昵称', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '修改昵称', exact: true })
  await expect(sheet).toBeVisible()
  await field(page, '昵称').fill('  室友新昵称  ')
  await sheet.getByRole('button', { name: '保存', exact: true }).click()
  await expect(sheet).not.toBeVisible()
  await expect(page.getByRole('button', { name: '昵称', exact: true })).toContainText('室友新昵称')
  await page.reload()
  await expect(page.getByRole('button', { name: '昵称', exact: true })).toContainText('室友新昵称')
  expect(state.writes.filter(call => call.path === '/account').map(call => call.data)).toEqual([{ nickname: '室友新昵称' }])
  expect(state.requests.some(call => call.path === '/me' || call.path === '/account' && call.method === 'GET')).toBe(false)
})

test('first phone binding validates the phone and preserves the leading zeroes in its code', async ({ page }) => {
  const state = await installApi(page, true, { smsAvailable: true })
  await page.goto('/#/pages/settings/phone')
  await field(page, '新手机号').fill('123')
  await page.getByRole('button', { name: '获取新手机号验证码', exact: true }).click()
  expect(state.writes.filter(call => call.path === '/auth/sms-codes')).toHaveLength(0)
  await field(page, '新手机号').fill('13800000002')
  await field(page, '当前密码').fill(' current test password ')
  await page.getByRole('button', { name: '获取新手机号验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  await page.getByRole('button', { name: '确认绑定', exact: true }).click()
  await expect(page).toHaveURL(/pages\/settings\/index$/)
  expect(state.writes.filter(call => call.path === '/auth/sms-codes').map(call => call.data)).toEqual([{ phone: '13800000002', purpose: 'bind_phone' }])
  expect(state.writes.find(call => call.path === '/account/phone')).toMatchObject({ method: 'PUT', data: { phone: '13800000002', currentPassword: ' current test password ', challengeId: '00000000-0000-4000-8000-000000000001', code: '001234' } })
  expect(await page.evaluate(key => localStorage.getItem(key), sessionKey)).toContain('13800000002')
})

test('changing a bound phone verifies the password and clears the revoked local session', async ({ page }) => {
  const state = await installApi(page, true, { customer: boundCustomer, smsAvailable: true })
  await page.goto('/#/pages/settings/phone')
  await field(page, '新手机号').fill('13800000002')
  await field(page, '当前密码').fill(' current test password ')
  await page.getByRole('button', { name: '获取新手机号验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  await page.getByRole('button', { name: '确认绑定', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path === '/auth/sms-codes').map(call => call.data)).toEqual([{ phone: '13800000002', purpose: 'change_phone' }])
  expect(state.writes.find(call => call.path === '/account/phone')).toMatchObject({ method: 'PATCH', data: { phone: '13800000002', currentPassword: ' current test password ', challengeId: '00000000-0000-4000-8000-000000000001', code: '001234' } })
  expect(await page.evaluate(key => localStorage.getItem(key), sessionKey)).toBeNull()
})

test('an account without a password proves both old and new phone ownership when rebinding', async ({ page }) => {
  const state = await installApi(page, true, { customer: { ...boundCustomer, username: null, hasPassword: false }, smsAvailable: true })
  await page.goto('/#/pages/settings/phone')
  await expect(field(page, '当前密码')).toHaveCount(0)
  await page.getByRole('button', { name: '获取原手机号验证码', exact: true }).click()
  await field(page, '原手机号验证码').fill('000123')
  await field(page, '新手机号').fill('13800000002')
  await page.getByRole('button', { name: '获取新手机号验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  await page.getByRole('button', { name: '确认绑定', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path === '/auth/sms-codes').map(call => call.data)).toEqual([
    { phone: '13800003026', purpose: 'change_phone' }, { phone: '13800000002', purpose: 'change_phone' },
  ])
  expect(state.writes.find(call => call.path === '/account/phone')!.data).toEqual({ phone: '13800000002', oldChallengeId: '00000000-0000-4000-8000-000000000001', oldCode: '000123', challengeId: '00000000-0000-4000-8000-000000000002', code: '001234' })
})

test('password editing validates length, toggles visibility and submits the original password text', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/settings/password')
  await field(page, '当前密码').fill(' current test password ')
  await field(page, '新密码').fill('short123')
  await field(page, '确认新密码').fill('short123')
  await page.getByRole('button', { name: '确认修改', exact: true }).click()
  expect(state.writes.filter(call => call.path === '/account/password')).toHaveLength(0)
  const password = '  new test password 123  '
  await field(page, '新密码').fill(password)
  await field(page, '确认新密码').fill(password)
  await expect(field(page, '新密码')).toHaveAttribute('type', 'password')
  await page.getByRole('button', { name: '显示新密码', exact: true }).click()
  await expect(field(page, '新密码')).toHaveAttribute('type', 'text')
  await page.getByRole('button', { name: '确认修改', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.writes.find(call => call.path === '/account/password')!.data).toEqual({ currentPassword: ' current test password ', newPassword: password })
  expect(await page.evaluate(key => localStorage.getItem(key), sessionKey)).toBeNull()
})

test('first password setup uses the bound phone code and never fabricates a current password', async ({ page }) => {
  const state = await installApi(page, true, { customer: { ...boundCustomer, username: null, hasPassword: false }, smsAvailable: true })
  await page.goto('/#/pages/settings/password')
  await expect(field(page, '当前密码')).toHaveCount(0)
  await field(page, '登录账号').fill('Student_2')
  await page.getByRole('button', { name: '获取验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  await field(page, '新密码').fill('first test password 123')
  await field(page, '确认新密码').fill('first test password 123')
  await page.getByRole('button', { name: '确认设置', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path === '/auth/sms-codes').map(call => call.data)).toEqual([{ phone: '13800003026', purpose: 'set_password' }])
  expect(state.writes.find(call => call.path === '/account/password')!.data).toEqual({ username: 'student_2', newPassword: 'first test password 123', challengeId: '00000000-0000-4000-8000-000000000001', code: '001234' })
})

test('anonymous reset retries a temporary SMS outage and only submits after matching passwords', async ({ page }) => {
  const state = await installApi(page, false)
  await page.goto('/#/pages/auth/login')
  await page.getByRole('button', { name: '忘记密码？', exact: true }).click()
  await expect(page).toHaveURL(/pages\/settings\/reset-password$/)
  await field(page, '手机号').fill('13800003026')
  const send = page.getByRole('button', { name: '获取验证码', exact: true })
  await send.click()
  await expect(page.locator('uni-toast')).toContainText('短信服务尚未开放')
  state.smsAvailable = true
  await send.click()
  await field(page, '短信验证码').fill('001234')
  await field(page, '新密码').fill('  reset test password 123  ')
  await field(page, '确认新密码').fill('different test password')
  await page.getByRole('button', { name: '确认重置', exact: true }).click()
  expect(state.writes.filter(call => call.path === '/auth/password-reset')).toHaveLength(0)
  await field(page, '确认新密码').fill('  reset test password 123  ')
  await page.getByRole('button', { name: '确认重置', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  const reset = state.writes.find(call => call.path === '/auth/password-reset')!
  expect(reset.data).toEqual({ phone: '13800003026', challengeId: '00000000-0000-4000-8000-000000000001', code: '001234', newPassword: '  reset test password 123  ' })
  expect(reset.headers.authorization).toBeUndefined()
  expect(state.writes.some(call => call.path === '/auth/register' || call.path === '/auth/sms-login')).toBe(false)
  expect(await page.evaluate(key => localStorage.getItem(key), sessionKey)).toBeNull()
})

test('a password correction immediately followed by submit uses the latest blurred input', async ({ page }) => {
  const state = await installApi(page, false, { smsAvailable: true })
  await page.goto('/#/pages/settings/reset-password')
  await field(page, '手机号').fill('13800003026')
  await page.getByRole('button', { name: '获取验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  const password = '  reset test password 123  '
  await field(page, '新密码').fill(password)
  // 在同一帧修正输入并提交，覆盖 uni-h5 输入事件的100ms节流窗口。
  await page.evaluate(async password => {
    const input = document.querySelector<HTMLInputElement>('[aria-label="确认新密码"] input')!
    input.focus()
    input.value = 'different test password'
    input.dispatchEvent(new Event('input', { bubbles: true }))
    await Promise.resolve()
    input.value = password
    input.dispatchEvent(new Event('input', { bubbles: true }))
    input.blur()
    document.querySelector<HTMLElement>('.submit-button')!.click()
  }, password)
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.writes.find(call => call.path === '/auth/password-reset')!.data).toMatchObject({ newPassword: password })
})

test('a late password reset response cannot redirect a newer login after leaving the reset page', async ({ page }) => {
  await installApi(page, false, { smsAvailable: true })
  let pendingReset: Route | undefined
  await page.route('**/api/v1/app/auth/password-reset', route => { pendingReset = route })
  await page.goto('/#/pages/auth/login')
  await page.getByRole('button', { name: '忘记密码？', exact: true }).click()
  await field(page, '手机号').fill('13800003026')
  await page.getByRole('button', { name: '获取验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  await field(page, '新密码').fill('a reset password 123')
  await field(page, '确认新密码').fill('a reset password 123')
  await page.getByRole('button', { name: '确认重置', exact: true }).click()
  await expect.poll(() => !!pendingReset).toBe(true)

  // 原生系统返回可在请求遮罩存在时离开页面；不重新加载浏览器或销毁整个应用。
  await page.evaluate(() => (window as unknown as { uni: { navigateBack: () => void } }).uni.navigateBack())
  await expect(page).toHaveURL(/pages\/auth\/login$/)
  await field(page, '账号').fill('student_1')
  await field(page, '密码').fill('current login password 123')
  // 使用输入框确认键，保留未结束请求的全局加载遮罩。
  await field(page, '密码').press('Enter')
  await expect(page).toHaveURL(/#\/(?:pages\/home\/index)?$/)
  const currentSession = await page.evaluate(key => localStorage.getItem(key), sessionKey)
  expect(currentSession).toContain('student_1')

  const response = page.waitForResponse('**/api/v1/app/auth/password-reset')
  await pendingReset!.fulfill({ contentType: 'application/json', body: JSON.stringify(result(null)) })
  await (await response).finished()
  await expect(page.locator('uni-loading')).not.toBeVisible()
  await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))))
  await expect(page).toHaveURL(/#\/(?:pages\/home\/index)?$/)
  expect(await page.evaluate(key => localStorage.getItem(key), sessionKey)).toBe(currentSession)
})

test('unloading a reset page invalidates its pending navigation even without a newer session', async ({ page }) => {
  await installApi(page, false, { smsAvailable: true })
  let pendingReset: Route | undefined
  await page.route('**/api/v1/app/auth/password-reset', route => { pendingReset = route })
  await page.goto('/#/pages/auth/login')
  await page.getByRole('button', { name: '忘记密码？', exact: true }).click()
  await field(page, '手机号').fill('13800003026')
  await page.getByRole('button', { name: '获取验证码', exact: true }).click()
  await field(page, '短信验证码').fill('001234')
  await field(page, '新密码').fill('a reset password 123')
  await field(page, '确认新密码').fill('a reset password 123')
  await page.getByRole('button', { name: '确认重置', exact: true }).click()
  await expect.poll(() => !!pendingReset).toBe(true)

  await page.evaluate(() => (window as unknown as { uni: { navigateBack: () => void } }).uni.navigateBack())
  await field(page, '账号').fill('unfinished_account')
  const response = page.waitForResponse('**/api/v1/app/auth/password-reset')
  await pendingReset!.fulfill({ contentType: 'application/json', body: JSON.stringify(result(null)) })
  await (await response).finished()
  await expect(page.locator('uni-loading')).not.toBeVisible()
  await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))))
  await expect(field(page, '账号')).toHaveValue('unfinished_account')
  await expect(page.locator('uni-toast')).not.toContainText('密码已重置')
})
