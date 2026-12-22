import assert from 'node:assert/strict'
import test from 'node:test'
import { execFileSync } from 'node:child_process'
import { resolveEnvironment } from '../src/config/resolve.ts'

test('H5 uses /api/v1/app and selected native mode uses only its direct new backend URL', () => {
  assert.equal(resolveEnvironment('development', 'h5', {}).apiBaseUrl, '/api/v1/app')
  const config = resolveEnvironment('test', 'app', { VITE_APP_API_BASE_URL: ' http://test.example.com:3000/v1/app/ ' })
  assert.equal(config.mode, 'test'); assert.equal(config.apiBaseUrl, 'http://test.example.com:3000/v1/app'); assert.equal(config.isWeb, false)
  assert.throws(() => resolveEnvironment('production', 'h5', { VITE_API_BASE_URL: 'https://elsewhere.example.com/v1/app' }), /同源/)
  assert.throws(() => resolveEnvironment('test', 'app', {}), /VITE_APP_API_BASE_URL/)
  for (const value of ['file:///v1/app', 'https://a:b@example.com/v1/app', 'https://example.com/v1/app?token=x']) assert.throws(() => resolveEnvironment('test', 'app', { VITE_APP_API_BASE_URL: value }))
  assert.throws(() => resolveEnvironment('uat', 'h5', {}), /环境/)
})

test('native client type follows actual iOS/Android system information without browser globals', () => {
  execFileSync(process.execPath, ['--experimental-strip-types', '--input-type=module', '-e', `
    import assert from 'node:assert/strict'
    globalThis.__DORM_CONFIG__ = { mode: 'test', platform: 'app', isWeb: false, apiBaseUrl: 'https://native.example.com/v1/app' }
    globalThis.URL = undefined
    let platform = 'ios'
    globalThis.uni = { getSystemInfoSync: () => ({ platform }), showLoading() {}, hideLoading() {}, showToast() {}, request(options) {
      assert.equal(options.url, 'https://native.example.com/v1/app/shop')
      assert.equal(options.header['X-Client-Type'], platform)
      assert.equal(options.header.Authorization, 'Bearer native-session')
      assert.equal(options.withCredentials, false)
      options.success({ statusCode: 200, data: { code: 0, success: true, message: '成功', data: null, traceId: 'native', timestamp: new Date().toISOString(), details: null }, header: {} })
    } }
    const { request, resetSession } = await import('./src/api/request.ts')
    resetSession('native-session')
    await request('/shop'); platform = 'android'; await request('/shop')
  `], { cwd: new URL('../', import.meta.url), encoding: 'utf8' })
})

test('native requests load data and report errors with the array methods available in the Android APK engine', () => {
  execFileSync(process.execPath, ['--experimental-strip-types', '--input-type=module', '-e', `
    import assert from 'node:assert/strict'
    globalThis.__DORM_CONFIG__ = { mode: 'production', platform: 'app', isWeb: false, apiBaseUrl: 'http://native.example.com/v1/app' }
    // 云打包 APK 使用 V8 8.4，尚不支持 Array.prototype.at。
    delete Array.prototype.at
    const page = { route: 'pages/home/index' }
    globalThis.getCurrentPages = () => [page]
    const data = { items: [], page: 1, pageSize: 6, total: 0 }
    let toast = ''
    let calls = 0
    globalThis.uni = { getSystemInfoSync: () => ({ platform: 'android' }), showLoading() {}, hideLoading() {}, showToast(options) { toast = options.title }, request(options) {
      ++calls
      options.success({ statusCode: 200, data: { code: 0, success: true, message: '成功', data, traceId: 'native', timestamp: new Date().toISOString(), details: null }, header: {} })
    } }
    const { getProducts } = await import('./src/api/catalog.ts')
    assert.deepEqual(await getProducts({ page: 1, pageSize: 6 }), data)
    assert.equal(calls, 1)
    globalThis.uni.request = options => options.success({ statusCode: 400, data: { code: 40001, success: false, message: '请求参数不正确', data: null, traceId: 'native-error', timestamp: new Date().toISOString(), details: null }, header: {} })
    await assert.rejects(getProducts(), error => error.code === 40001)
    assert.equal(toast, '请求参数不正确')
  `], { cwd: new URL('../', import.meta.url), encoding: 'utf8' })
})
