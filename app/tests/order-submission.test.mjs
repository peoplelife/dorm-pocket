import test from 'node:test'
import assert from 'node:assert/strict'
import { execFileSync } from 'node:child_process'

const envelope = (data, code = 0) => ({ code, data, message: '处理结果', success: code === 0, traceId: 'order', timestamp: new Date().toISOString(), details: null })
const body = { mode: 'individual', addressId: '3', items: [{ variantId: '7', quantity: 1 }], customerNote: '楼下', confirmation: { groupVersion: null, items: [{ selectedByCustomerId: '1', variantId: '7', quantity: 1, unitPriceCents: 100, payableUnitPriceCents: 100 }], money: { itemsAmountCents: 100, discountCents: 0, deliveryFeeCents: 0, totalCents: 100 } } }
const created = { orderId: '88', orderNo: 'order-88', lifecycleStatus: 'pending_payment', totalCents: 100, paymentExpiresAt: '2027-01-01T00:00:00Z' }
const notFound = { state: 'not_found', orderId: null, orderNo: null, lifecycleStatus: null, totalCents: null, paymentExpiresAt: null }

test('uncertain submissions query OR02 and user retries preserve their original key and complete confirmation', async () => {
  const { OrderSubmission } = await import('../src/api/order-submission.ts')
  const sent = []; let queries = 0
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, request(options) {
    if (options.url.includes('/orders/submissions/')) { queries++; return options.success({ statusCode: 200, data: envelope(notFound), header: {} }) }
    sent.push({ key: options.header['Idempotency-Key'], body: structuredClone(options.data) })
    if (sent.length === 1) return options.fail({ errMsg: 'timeout' })
    options.success({ statusCode: 201, data: envelope(created), header: {} })
  } }
  const submission = new OrderSubmission()
  await assert.rejects(submission.submit(body), error => error.code === 'REQUEST_TIMEOUT')
  await assert.rejects(submission.submit({ ...body, addressId: '4' }), /上次提交/)
  assert.equal(sent.length, 1)
  assert.deepEqual(await submission.submit(body), created)
  assert.equal(queries, 3); assert.equal(sent[0].key, sent[1].key); assert.deepEqual(sent[1].body, body)
})

test('unknown results survive restart per customer and found OR02 resolves without a duplicate create', async () => {
  const { OrderSubmission } = await import('../src/api/order-submission.ts')
  const records = new Map(); let creates = 0
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, structuredClone(value)), removeStorageSync: key => records.delete(key), request(options) { creates++; options.fail({ errMsg: 'offline' }) } }
  await assert.rejects(new OrderSubmission('11').submit(body))
  assert.equal(records.size, 1); assert.equal(new OrderSubmission('12').hasPending(), false)
  const restarted = new OrderSubmission('11'); assert.deepEqual(restarted.pendingBody(), body)
  globalThis.uni.request = options => { assert.ok(options.url.includes('/orders/submissions/')); options.success({ statusCode: 200, data: envelope({ state: 'found', ...created }), header: {} }) }
  assert.deepEqual(await restarted.resume(), created); assert.equal(creates, 2); assert.equal(records.size, 0)
})

test('overlapping submits issue one create and a completed submission cannot issue another', async () => {
  const { OrderSubmission } = await import('../src/api/order-submission.ts')
  let resolveCreate
  let creates = 0
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, request(options) { creates++; resolveCreate = options } }
  const submission = new OrderSubmission()
  const first = submission.submit(body)
  await assert.rejects(submission.submit(body), /正在提交/)
  assert.equal(creates, 1)
  resolveCreate.success({ statusCode: 201, data: envelope(created), header: {} })
  assert.deepEqual(await first, created)
  assert.equal(submission.hasPending(), false)
  assert.equal(submission.pendingBody(), undefined)
  assert.deepEqual(await submission.submit(body), created)
  assert.equal(creates, 1)
})

test('a definitive price rejection clears the original submission so a newly confirmed purchase gets a new key', async () => {
  const { OrderSubmission } = await import('../src/api/order-submission.ts')
  const records = new Map(), keys = []
  globalThis.uni = { showLoading() {}, hideLoading() {}, showToast() {}, getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, value), removeStorageSync: key => records.delete(key), request(options) {
    keys.push(options.header['Idempotency-Key'])
    options.success({ statusCode: keys.length === 1 ? 409 : 201, data: keys.length === 1 ? envelope(null, 40901) : envelope(created), header: {} })
  } }
  const submission = new OrderSubmission('11')
  await assert.rejects(submission.submit(body), error => error.code === 40901)
  assert.equal(submission.hasPending(), false); assert.equal(records.size, 0)
  assert.deepEqual(await submission.submit(body), created)
  assert.notEqual(keys[0], keys[1])
})

test('pending orders survive same-environment restarts but cannot cross mode, API server or customer boundaries', () => {
  const run = (config, records = [], customerId = '11', initialize = false) => JSON.parse(execFileSync(process.execPath, ['--experimental-strip-types', '--input-type=module', '-e', `
    globalThis.__DORM_CONFIG__ = ${JSON.stringify(config)}
    const records = new Map(${JSON.stringify(records)})
    globalThis.uni = { getSystemInfoSync: () => ({ platform: 'android' }), showLoading() {}, hideLoading() {}, showToast() {}, getStorageSync: key => records.get(key), setStorageSync: (key, value) => records.set(key, value), removeStorageSync: key => records.delete(key), request(options) { options.fail({ errMsg: 'offline' }) } }
    const { OrderSubmission } = await import('./src/api/order-submission.ts')
    const submission = new OrderSubmission(${JSON.stringify(customerId)})
    if (${initialize}) await submission.submit(${JSON.stringify(body)}).catch(() => {})
    process.stdout.write(JSON.stringify({ records: [...records], pending: submission.hasPending(), body: submission.pendingBody() }))
  `], { cwd: new URL('../', import.meta.url), encoding: 'utf8' }))
  const config = { mode: 'development', platform: 'app', isWeb: false, apiBaseUrl: 'https://api-a.example.com/v1/app' }
  const saved = run(config, [], '11', true)
  assert.equal(saved.pending, true)
  assert.equal(run(config, saved.records).pending, true)
  assert.deepEqual(run(config, saved.records).body, body)
  assert.equal(run({ ...config, mode: 'test' }, saved.records).pending, false)
  assert.equal(run({ ...config, apiBaseUrl: 'https://api-b.example.com/v1/app' }, saved.records).pending, false)
  assert.equal(run(config, saved.records, '12').pending, false)
})
