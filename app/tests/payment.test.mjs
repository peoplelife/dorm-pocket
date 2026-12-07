import assert from 'node:assert/strict'
import test from 'node:test'
import { launchPayment } from '../src/platform/payment.ts'

test('password authorization is handled by the shared payment flow on every client', async () => {
  globalThis.uni = { requestPayment() { assert.fail('站内密码确认不能调用SDK') } }
  globalThis.window = { location: { assign() { assert.fail('站内密码确认不能跳转渠道') } } }
  for (const client of ['h5', 'ios', 'android']) {
    await assert.rejects(launchPayment({ type: 'password' }, client), /支付密码窗口/)
  }
  delete globalThis.window
})

test('native WeChat uses exact signed launch parameters and SDK completion is not a payment status', async () => {
  let actual
  globalThis.uni = { requestPayment(options) { actual = options; options.success({}) } }
  const launch = { type: 'wechat_app', appId: 'app', partnerId: 'merchant', prepayId: 'prepay', packageValue: 'Sign=WXPay', nonceStr: 'nonce', timeStamp: '123', sign: 'signature' }
  const result = await launchPayment(launch, 'android')
  assert.equal(actual.provider, 'wxpay')
  assert.deepEqual(actual.orderInfo, { appid: 'app', partnerid: 'merchant', prepayid: 'prepay', package: 'Sign=WXPay', noncestr: 'nonce', timestamp: '123', sign: 'signature' })
  assert.equal(result, undefined)
})

test('Alipay uses the signed order string and propagates cancellation for server verification', async () => {
  globalThis.uni = { requestPayment(options) { assert.equal(options.provider, 'alipay'); assert.equal(options.orderInfo, 'signed-order'); options.fail({ errMsg: 'requestPayment:fail cancel' }) } }
  await assert.rejects(launchPayment({ type: 'alipay_app', orderString: 'signed-order' }, 'ios'), /已取消支付/)
})

test('H5 only follows a server-provided http payment URL and rejects native launch data', async () => {
  let destination
  globalThis.window = { location: { assign(value) { destination = value } } }
  await launchPayment({ type: 'redirect', redirectUrl: 'https://pay.example/checkout' }, 'h5')
  assert.equal(destination, 'https://pay.example/checkout')
  await assert.rejects(launchPayment({ type: 'redirect', redirectUrl: 'javascript:alert(1)' }, 'h5'), /支付地址/)
  await assert.rejects(launchPayment({ type: 'alipay_app', orderString: 'signed' }, 'h5'), /当前端/)
  delete globalThis.window
})
