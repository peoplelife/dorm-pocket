import assert from 'node:assert/strict'
import test from 'node:test'

const envelope = (data, code = 0, message = '成功') => ({ code, data, message, success: code === 0, traceId: 'trace-1', timestamp: new Date().toISOString(), details: null })

test('H5 sends Bearer and client type without cookie credentials and unwraps the new Result', async () => {
  const { request, resetSession } = await import('../src/api/request.ts')
  resetSession('opaque-web-token')
  const calls = []
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, request(options) {
    calls.push(options)
    options.success({ statusCode: 200, data: envelope({ id: '9007199254740993' }), header: {} })
  } }
  assert.deepEqual(await request('/account', { method: 'PATCH', data: { nickname: '同学' } }), { id: '9007199254740993' })
  assert.equal(calls[0].url, '/api/v1/app/account')
  assert.equal(calls[0].header.Authorization, 'Bearer opaque-web-token')
  assert.equal(calls[0].header['X-Client-Type'], 'h5')
  assert.equal(calls[0].withCredentials, false)
  assert.equal(calls[0].header['X-CSRF-Token'], undefined)
  resetSession()
  await request('/shop')
  assert.equal(calls[1].header.Authorization, undefined)
})

test('only current-session 40101 expires authentication; wrong passwords and old requests do not', async () => {
  const { request, resetSession, onSessionExpired } = await import('../src/api/request.ts')
  const pending = []; let expired = 0
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, request: options => pending.push(options) }
  const off = onSessionExpired(() => expired++)
  resetSession('old')
  const old = assert.rejects(request('/old'), error => error.code === 40101)
  resetSession('new')
  pending.shift().success({ statusCode: 401, data: envelope(null, 40101), header: {} }); await old
  assert.equal(expired, 0)
  const wrong = assert.rejects(request('/wrong-password'), error => error.code === 40102)
  pending.shift().success({ statusCode: 401, data: envelope(null, 40102), header: {} }); await wrong
  assert.equal(expired, 0)
  const current = assert.rejects(request('/private'), error => error.code === 40101)
  pending.shift().success({ statusCode: 401, data: envelope(null, 40101), header: {} }); await current
  assert.equal(expired, 1); off()
})

test('concurrent loading includes normal requests only and closes before one deduplicated error toast', async () => {
  const { request, showError } = await import('../src/api/request.ts')
  const pending = [], events = []
  globalThis.uni = { showLoading: () => events.push('show'), hideLoading: () => events.push('hide'), showToast: options => { assert.equal(options.icon, 'none'); assert.equal(options.duration, 3000); events.push(options.title) }, request: options => pending.push(options) }
  const silent = request('/silent', { loading: false })
  const first = request('/first'), second = request('/second')
  assert.deepEqual(events, ['show'])
  pending[0].success({ statusCode: 200, data: envelope(0), header: {} }); await silent
  pending[1].success({ statusCode: 200, data: envelope(1), header: {} }); await first
  assert.deepEqual(events, ['show'])
  const failure = assert.rejects(second, error => { showError(error); assert.equal(error.traceId, 'trace-1'); assert.deepEqual(error.details, { fields: [{ field: 'nickname', message: '昵称必填' }] }); return error.code === 40001 })
  pending[2].success({ statusCode: 400, data: { ...envelope(null, 40001, '昵称必填'), details: { fields: [{ field: 'nickname', message: '昵称必填' }] } }, header: {} }); await failure
  assert.deepEqual(events, ['show', 'hide', '昵称必填'])
})

test('inconsistent, old or incomplete envelopes and HTML never become successful data', async () => {
  const { request } = await import('../src/api/request.ts')
  for (const data of [{ ...envelope(1), success: false }, { ...envelope(1), code: 'OK' }, { code: 0, success: true, data: 1 }, '<html>stack</html>']) {
    globalThis.uni.request = options => options.success({ statusCode: 200, data, header: { 'X-Trace-Id': 'proxy-trace' } })
    await assert.rejects(request('/bad-response'), error => error.code === 'INVALID_RESPONSE' && error.traceId === 'proxy-trace' && !error.message.includes('stack'))
  }
})

test('timeouts, expected not-found controls, backoff and synchronous transport errors preserve feedback', async () => {
  const { request } = await import('../src/api/request.ts')
  const events = []; let calls = 0
  globalThis.uni = { showLoading() {}, hideLoading: () => events.push('hide'), showToast: options => events.push(options.title), request: options => options.fail({ errMsg: 'request:fail timeout' }) }
  await assert.rejects(request('/timeout'), error => error.code === 'REQUEST_TIMEOUT')
  globalThis.uni.request = options => { calls++; options.success({ statusCode: 429, data: envelope(null, 42901, '稍后重试'), header: { 'Retry-After': '60' } }) }
  for (let i = 0; i < 2; i++) await assert.rejects(request('/limited'), error => error.code === 42901 && error.retryAfter === '60')
  assert.equal(calls, 1)
  globalThis.uni.request = () => { throw Error('transport failed') }
  await assert.rejects(request('/sync'), /transport failed/)
  assert.equal(events.filter(value => value === 'hide').length, 3)
})


test('all 35 API functions use the new controller routes and preserve new DTO bodies without field mapping', async () => {
  const auth = await import('../src/api/auth.ts'), address = await import('../src/api/address.ts'), catalog = await import('../src/api/catalog.ts'), group = await import('../src/api/group.ts'), order = await import('../src/api/order.ts'), shop = await import('../src/api/store.ts'), payment = await import('../src/api/payment.ts'), refund = await import('../src/api/refund.ts')
  const register = { username: 'student_1', password: 'a long real password', nickname: '同学', acceptedTerms: true }
  const quote = { mode: 'individual', addressId: '3', items: [{ variantId: '4', quantity: 2 }] }
  const cases = [
    [() => auth.register(register), 'POST', '/auth/register', register],
    [() => auth.login({ username: 'student_1', password: 'original' }), 'POST', '/auth/login', { username: 'student_1', password: 'original' }],
    [() => auth.logout(), 'POST', '/auth/logout'],
    [() => auth.updateProfile({ nickname: '新昵称' }), 'PATCH', '/account', { nickname: '新昵称' }],
    [() => auth.changePassword({ currentPassword: 'old', newPassword: 'new' }), 'PUT', '/account/password', { currentPassword: 'old', newPassword: 'new' }],
    [() => auth.sendSmsCode({ phone: '13800000000', purpose: 'login' }), 'POST', '/auth/sms-codes', { phone: '13800000000', purpose: 'login' }],
    [() => auth.smsLogin({ phone: '13800000000', challengeId: 'c', code: '000123', acceptedTerms: true }), 'POST', '/auth/sms-login', { phone: '13800000000', challengeId: 'c', code: '000123', acceptedTerms: true }],
    [() => auth.bindPhone({ phone: '13800000000', challengeId: 'b', code: '001234', currentPassword: 'p' }), 'PUT', '/account/phone', { phone: '13800000000', challengeId: 'b', code: '001234', currentPassword: 'p' }],
    [() => shop.getStore({ loading: false }), 'GET', '/shop'],
    [() => address.getAddresses(), 'GET', '/account/addresses'],
    [() => address.createAddress({ buildingName: '新楼', recipientName: '同学', recipientPhone: '13800000000' }), 'POST', '/account/addresses', { buildingName: '新楼', recipientName: '同学', recipientPhone: '13800000000' }],
    [() => address.updateAddress({ addressId: '3', body: { room: null } }), 'PATCH', '/account/addresses/3', { room: null }],
    [() => address.deleteAddress({ addressId: '3' }), 'DELETE', '/account/addresses/3'],
    [() => catalog.getCategories(), 'GET', '/categories'],
    [() => catalog.getProducts({ keyword: '零食', page: 2 }), 'GET', '/products?keyword=%E9%9B%B6%E9%A3%9F&page=2'],
    [() => catalog.getProduct({ productId: '4' }), 'GET', '/products/4'],
    [() => catalog.batchQueryVariants({ variantIds: ['4', '5'] }), 'POST', '/variants/batch-query', { variantIds: ['4', '5'] }],
    [() => group.createGroup({ addressId: '3' }), 'POST', '/groups', { addressId: '3' }],
    [() => group.getGroup({ groupId: '5' }), 'GET', '/groups/5'],
    [() => group.previewInvite({ invitationCode: 'a/b' }), 'GET', '/group-invitations/a%2Fb'],
    [() => group.joinGroup({ invitationCode: 'a/b' }), 'POST', '/group-invitations/a%2Fb/join'],
    [() => group.setGroupItem({ groupId: '5', variantId: '4', quantity: 0 }), 'PUT', '/groups/5/items/4', { quantity: 0 }],
    [() => group.leaveGroup({ groupId: '5' }), 'DELETE', '/groups/5/membership'],
    [() => group.cancelGroup({ groupId: '5' }), 'POST', '/groups/5/cancel'],
    [() => order.previewCheckout(quote), 'POST', '/checkout/quote', quote],
    [() => order.createOrder({ body: quote, submissionKey: 'submission-uuid' }), 'POST', '/orders', quote, 'submission-uuid'],
    [() => order.recoverOrder({ submissionKey: 'submission-uuid' }), 'GET', '/orders/submissions/submission-uuid'],
    [() => order.getOrders({ tab: 'after_sale' }), 'GET', '/orders?tab=after_sale'],
    [() => order.getOrder({ orderId: '6' }), 'GET', '/orders/6'],
    [() => order.cancelOrder({ orderId: '6', reason: '不需要' }), 'POST', '/orders/6/cancel', { reason: '不需要' }],
    [() => payment.createPayment({ orderId: '6', scene: 'wechat_h5' }), 'POST', '/orders/6/payments', { scene: 'wechat_h5' }],
    [() => payment.getPayment({ paymentId: '7' }, { loading: false }), 'GET', '/payments/7'],
    [() => payment.confirmPayment({ paymentId: '7', password: '012345' }), 'POST', '/payments/7/confirm', { password: '012345' }],
    [() => refund.createRefund({ orderId: '6', reason: '退款原因' }), 'POST', '/orders/6/refund-requests', { reason: '退款原因' }],
    [() => refund.getRefund({ refundRequestId: '8' }), 'GET', '/refund-requests/8'],
  ]
  assert.equal(cases.length, 35)
  let call
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, request(options) { call = options; options.success({ statusCode: 200, data: envelope(null), header: {} }) } }
  for (const [invoke, method, path, body, submissionKey] of cases) {
    await invoke(); assert.equal(call.method, method); assert.equal(call.url, '/api/v1/app' + path); assert.deepEqual(call.data, body)
    assert.equal(call.header['Idempotency-Key'], submissionKey)
  }
})


test('validated public responses calibrate countdown time from the Result timestamp', async () => {
  const api = await import('../src/api/request.ts')
  assert.equal(typeof api.serverNow, 'function')
  const serverTime = Date.now() + 90000
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, request(options) { options.success({ statusCode: 200, data: { ...envelope(null), timestamp: new Date(serverTime).toISOString() }, header: {} }) } }
  await api.request('/shop')
  assert.ok(Math.abs(api.serverNow() - serverTime) < 1000)
  globalThis.uni.request = options => options.success({ statusCode: 200, data: { ...envelope(null), success: false, timestamp: '2000-01-01T00:00:00Z' }, header: {} })
  await assert.rejects(api.request('/invalid-clock'))
  assert.ok(Math.abs(api.serverNow() - serverTime) < 1000)
})
