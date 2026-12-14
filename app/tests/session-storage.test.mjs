import assert from 'node:assert/strict'
import test from 'node:test'
import { execFileSync } from 'node:child_process'

const key = 'dorm-pocket:session:development:/api/v1/app'
const customer = { id: '9007199254740993', username: null, nickname: '同学', phone: '13800000000', hasPassword: false, createdAt: '2026-11-25T00:00:00Z' }

test('H5 persists a required Bearer token and the exact customer whitelist and drops old, corrupt or expired snapshots', async () => {
  const { readSession, writeSession, removeSession } = await import('../src/platform/session-storage.ts')
  const records = new Map()
  globalThis.uni = { getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, value), removeStorageSync: key => records.delete(key) }
  const expiresAt = new Date(Date.now() + 60000).toISOString()
  writeSession({ ...customer, password: 'never-store' }, expiresAt, 'h5-token')
  assert.deepEqual(readSession(), { version: 2, customer, expiresAt, sessionToken: 'h5-token' })
  assert.ok(!records.get(key).includes('never-store'))
  assert.throws(() => writeSession(customer, expiresAt), /缺少会话凭证/)
  for (const value of ['invalid-json', { version: 1, user: customer, expiresAt }, { version: 2, customer, expiresAt }, { version: 2, customer, expiresAt: '2000-01-01', sessionToken: 'x' }]) {
    records.set(key, value); assert.equal(readSession(), null); assert.equal(records.has(key), false)
  }
  writeSession(customer, expiresAt, 'h5-token'); removeSession(); assert.equal(records.size, 0)
})

test('native restores and clears Bearer solely through the secure driver', () => {
  execFileSync(process.execPath, ['--experimental-strip-types', '--input-type=module', '-e', `
    import assert from 'node:assert/strict'
    globalThis.__DORM_CONFIG__ = { mode: 'test', platform: 'app', isWeb: false, apiBaseUrl: 'https://native.example.com/v1/app' }
    const records = new Map()
    globalThis.uni = { getSystemInfoSync: () => ({ platform: 'ios' }), getStorageSync() { throw Error('plaintext read') }, setStorageSync() { throw Error('plaintext write') }, showLoading() {}, hideLoading() {}, showToast() {}, request(options) {
      assert.equal(options.header.Authorization, 'Bearer secure-token'); assert.equal(options.header['X-Client-Type'], 'ios'); assert.equal(options.withCredentials, false)
      options.success({ statusCode: 401, data: { code: 40101, success: false, message: '登录过期', data: null, traceId: 'native', timestamp: new Date().toISOString(), details: null }, header: {} })
    } }
    const { configureSessionStorage, readSession, writeSession, removeSession } = await import('./src/platform/session-storage.ts')
    assert.throws(() => writeSession(${JSON.stringify(customer)}, new Date(Date.now() + 60000).toISOString(), 'secure-token'), /系统安全存储/)
    configureSessionStorage({ get: key => records.get(key), set: (key, value) => records.set(key, value), remove: key => records.delete(key) })
    writeSession(${JSON.stringify(customer)}, new Date(Date.now() + 60000).toISOString(), 'secure-token')
    const restored = readSession(); assert.equal(restored.sessionToken, 'secure-token'); assert.equal(restored.customer.username, null)
    const { request, resetSession, onSessionExpired } = await import('./src/api/request.ts')
    resetSession(restored.sessionToken); onSessionExpired(removeSession)
    await assert.rejects(request('/orders'), error => error.code === 40101)
    assert.equal(readSession(), null); assert.equal(records.size, 0)
  `], { cwd: new URL('../', import.meta.url), encoding: 'utf8' })
})


test('the Pinia session restores locally, persists login and nickname, isolates stale responses and clears after first password setup', async () => {
  const { createPinia, setActivePinia } = await import('pinia')
  const { useSessionStore } = await import('../src/stores/session.ts')
  const records = new Map(), sent = []
  let pendingRename
  const expiresAt = new Date(Date.now() + 60000).toISOString()
  globalThis.getCurrentPages = () => []
  const result = (options, data, statusCode = 200, code = 0) => options.success({ statusCode, data: { code, data, message: '操作结果', success: code === 0, traceId: 'session', timestamp: new Date().toISOString(), details: null }, header: {} })
  globalThis.uni = { getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, value), removeStorageSync: key => records.delete(key), showLoading() {}, hideLoading() {}, showToast() {}, request(options) {
    sent.push(options)
    if (options.url.endsWith('/auth/login')) return result(options, { customer: { ...customer, id: '22', username: 'second_1', hasPassword: true }, sessionToken: 'password-token', expiresAt })
    if (options.url.endsWith('/auth/sms-login')) return result(options, { customer, isNewCustomer: true, sessionToken: 'sms-token', expiresAt })
    if (options.url.endsWith('/account/password')) return result(options, null)
    if (options.url.endsWith('/account')) { pendingRename = options; return }
    assert.fail('unexpected identity probe: ' + options.url)
  } }
  setActivePinia(createPinia())
  const session = useSessionStore()
  await session.restore(); assert.equal(sent.length, 0); assert.equal(session.user, null)
  await session.smsLogin({ phone: customer.phone, challengeId: 'challenge', code: '001234', acceptedTerms: true })
  assert.equal(session.user.username, null)
  assert.equal(JSON.parse(records.get(key)).sessionToken, 'sms-token')
  const rename = session.rename('旧账户新昵称')
  await session.login('second_1', 'original password')
  result(pendingRename, { ...customer, nickname: '旧账户新昵称' }); await rename
  assert.equal(session.user.id, '22'); assert.equal(JSON.parse(records.get(key)).customer.id, '22')
  const renameCurrent = session.rename('当前新昵称')
  result(pendingRename, { ...session.user, nickname: '当前新昵称' }); await renameCurrent
  assert.equal(JSON.parse(records.get(key)).customer.nickname, '当前新昵称')
  await session.smsLogin({ phone: customer.phone, challengeId: 'challenge-2', code: '001234', acceptedTerms: true })
  await session.changePassword({ username: 'first_account', newPassword: 'a long new password', challengeId: 'setup-challenge', code: '002345' })
  assert.equal(session.user, null); assert.equal(records.has(key), false)
  assert.deepEqual(sent.at(-1).data, { username: 'first_account', newPassword: 'a long new password', challengeId: 'setup-challenge', code: '002345' })
  assert.equal(sent.at(-1).header.Authorization, 'Bearer sms-token')
  assert.ok(sent.every(options => !options.url.endsWith('/me')))
  globalThis.uni.request = options => result(options, { customer, expiresAt })
  await assert.rejects(session.login('any_1', 'password'), /缺少会话凭证/)
  assert.equal(session.user, null); assert.equal(records.size, 0)
})

test('40101 and anonymous guards preserve order/group/invitation route options in the login return URL', () => {
  execFileSync(process.execPath, ['--experimental-strip-types', '--input-type=module', '-e', `
    import assert from 'node:assert/strict'
    import { createPinia, setActivePinia } from 'pinia'
    const records = new Map(), redirects = []
    let page
    globalThis.getCurrentPages = () => [page]
    globalThis.uni = { getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, value), removeStorageSync: key => records.delete(key), showLoading() {}, hideLoading() {}, showToast() {}, navigateTo(options) { redirects.push(options.url); options.complete?.() }, request(options) {
      options.success({ statusCode: 401, data: { code: 40101, success: false, data: null, message: '会话已失效', traceId: 'expired-route', timestamp: new Date().toISOString(), details: null }, header: {} })
    } }
    const { writeSession } = await import('./src/platform/session-storage.ts')
    const { request } = await import('./src/api/request.ts')
    const { useSessionStore } = await import('./src/stores/session.ts')
    const cases = [
      { route: 'pages/order/detail', options: { id: '301' }, expected: '/pages/order/detail?id=301' },
      { route: 'pages/group/index', options: { id: '401' }, expected: '/pages/group/index?id=401' },
      { route: 'pages/group/join', options: { invitationCode: 'a/b+c&d' }, expected: '/pages/group/join?invitationCode=a%2Fb%2Bc%26d' },
    ]
    for (const scenario of cases) {
      page = { route: scenario.route, options: scenario.options }
      writeSession(${JSON.stringify(customer)}, new Date(Date.now() + 60000).toISOString(), 'route-test-token')
      setActivePinia(createPinia())
      const session = useSessionStore()
      await assert.rejects(request('/orders/301'), error => error.code === 40101)
      assert.equal(new URLSearchParams(redirects.at(-1).split('?')[1]).get('next'), scenario.expected)
      assert.equal(session.user, null)
      const count = redirects.length
      assert.equal(await session.ensure(), false)
      assert.equal(redirects.length, count + 1)
      assert.equal(new URLSearchParams(redirects.at(-1).split('?')[1]).get('next'), scenario.expected)
    }
  `], { cwd: new URL('../', import.meta.url), encoding: 'utf8' })
})

for (const scenario of [
  { name: 'phone rebinding', method: 'changePhone', path: '/account/phone', body: { phone: '13800000002', challengeId: 'new-phone-challenge', code: '001234', currentPassword: 'current password text' } },
  { name: 'SMS password reset', method: 'resetPassword', path: '/auth/password-reset', body: { phone: '13800000000', challengeId: 'reset-challenge', code: '001234', newPassword: 'new password text' } },
]) {
  test(`${scenario.name} clears a revoked session only after success and cannot clear a newer login`, async () => {
    const { createPinia, setActivePinia } = await import('pinia')
    const { useSessionStore } = await import('../src/stores/session.ts')
    const records = new Map()
    const expiresAt = new Date(Date.now() + 60000).toISOString()
    const secondCustomer = { ...customer, id: '22', username: 'second_1', hasPassword: true }
    let pending
    globalThis.getCurrentPages = () => []
    const result = (options, data, statusCode = 200, code = 0) => options.success({ statusCode, data: { code, data, message: '校验结果', success: code === 0, traceId: 'account-security', timestamp: new Date().toISOString(), details: null }, header: {} })
    globalThis.uni = {
      getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, value), removeStorageSync: key => records.delete(key),
      showLoading() {}, hideLoading() {}, showToast() {},
      request(options) {
        if (options.url.endsWith('/auth/sms-login')) return result(options, { customer, isNewCustomer: false, sessionToken: 'old-session-token', expiresAt })
        if (options.url.endsWith('/auth/login')) return result(options, { customer: secondCustomer, sessionToken: 'new-session-token', expiresAt })
        if (options.url.endsWith(scenario.path)) { pending = options; return }
        assert.fail('unexpected request: ' + options.url)
      },
    }
    setActivePinia(createPinia())
    const session = useSessionStore()
    const loginOriginal = () => session.smsLogin({ phone: customer.phone, challengeId: 'login-challenge', code: '001234', acceptedTerms: true })
    await loginOriginal()

    const failed = session[scenario.method](scenario.body)
    result(pending, null, 400, 40001)
    await assert.rejects(failed, error => error.code === 40001)
    assert.equal(session.user.id, customer.id)
    assert.equal(JSON.parse(records.get(key)).sessionToken, 'old-session-token')

    const succeeded = session[scenario.method](scenario.body)
    result(pending, null)
    await succeeded
    assert.equal(session.user, null)
    assert.equal(records.has(key), false)

    await loginOriginal()
    const lateSuccess = session[scenario.method](scenario.body)
    await session.login('second_1', 'current password text')
    result(pending, null)
    await lateSuccess
    assert.equal(session.user.id, '22')
    assert.equal(JSON.parse(records.get(key)).customer.id, '22')
    assert.equal(JSON.parse(records.get(key)).sessionToken, 'new-session-token')
  })
}
