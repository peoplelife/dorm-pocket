import { expect, test, type Page } from '@playwright/test'
import type { CreateOrderBody } from '../src/types/api/order'
import { installApi, products, result, savedSession, sessionKey, sessionToken, now, paymentExpiresAt, makeGroup, makeOrder, summaries } from './fixtures/api'

async function enterPaymentPassword(page: Page, password: string) {
  for (const digit of password) await page.getByRole('button', { name: '数字' + digit, exact: true }).click()
}

async function chooseOrderPayment(page: Page, method = '微信支付') {
  await page.getByRole('button', { name: '去支付', exact: true }).click()
  await page.getByRole('dialog', { name: '选择支付方式', exact: true }).getByRole('radio', { name: method, exact: true }).click()
}

for (const scenario of [
  { name: 'home', url: '/', publicReads: ['/shop', '/categories'] },
  { name: 'category', url: '/#/pages/category/index', publicReads: ['/categories'] },
  { name: 'product', url: '/#/pages/product/index?id=101', publicReads: ['/shop'] },
  { name: 'cart', url: '/#/pages/cart/index', publicReads: ['/shop'] },
  { name: 'group', url: '/#/pages/group/index', publicReads: ['/shop'] },
  { name: 'profile', url: '/#/pages/profile/index', publicReads: ['/shop'] },
  { name: 'settings', url: '/#/pages/settings/index', publicReads: ['/shop'] },
  { name: 'login', url: '/#/pages/auth/login', publicReads: ['/shop'] },
  { name: 'register', url: '/#/pages/auth/register', publicReads: ['/shop'] },
  { name: 'order detail', url: '/#/pages/order/detail?id=301', publicReads: ['/shop'] },
]) {
  test(`${scenario.name} loads only the public data used on that page`, async ({ page }) => {
    const state = await installApi(page)
    state.orders.push(makeOrder())
    if (scenario.name === 'order detail') state.orders[0].createdAt = await page.evaluate(() => new Date(2026, 0, 2, 3, 4, 5).toISOString())
    const responses = scenario.publicReads.map(path => page.waitForResponse(response => new URL(response.url()).pathname === '/api/v1/app' + path))
    await page.goto(scenario.url)
    await Promise.all(responses)
    await expect(page.locator('uni-loading')).not.toBeVisible()
    const publicReads = state.requests.filter(call => call.path === '/shop' || call.path === '/categories').map(call => call.path).sort()
    expect(publicReads).toEqual([...scenario.publicReads].sort())
    if (scenario.name === 'order detail') await expect(page.locator('.info-row').filter({ hasText: '创建时间' })).toContainText('2026-01-02 03:04:05')
  })
}

for (const scenario of [
  { page: '/', pattern: '**/api/v1/app/products?*', data: { items: [], page: 1, pageSize: 6, total: 0 }, title: '商品正在准备中' },
  { page: '/#/pages/category/index', pattern: '**/api/v1/app/products?*', data: { items: [], page: 1, pageSize: 20, total: 0 }, title: '没有找到符合条件的零食' },
  { page: '/#/pages/order/index', pattern: '**/api/v1/app/orders?*', data: { items: [], page: 1, pageSize: 20, total: 0 }, title: '这里还没有订单' },
  { page: '/#/pages/address/index', pattern: '**/api/v1/app/account/addresses', data: [], title: '暂无收货地址，请先添加' },
]) {
  for (const failed of [false, true]) {
    test(`${scenario.page} uses the shared empty state after ${failed ? 'an API failure' : 'a successful empty list'}`, async ({ page }) => {
      await installApi(page)
      let release!: () => void
      const blocked = new Promise<void>(resolve => { release = resolve })
      await page.route(scenario.pattern, async route => {
        await blocked
        await route.fulfill({ status: failed ? 503 : 200, contentType: 'application/json', body: JSON.stringify({ code: failed ? 50301 : 0, success: !failed, timestamp: now, details: null, message: failed ? '数据服务暂时不可用' : '成功', data: failed ? null : scenario.data, traceId: 'empty-state' }) })
      })
      await page.setViewportSize({ width: 320, height: 740 })
      const read = page.waitForRequest(scenario.pattern)
      await page.goto(scenario.page)
      await read
      await expect(page.locator('.empty-state')).toHaveCount(0)
      release()
      const empty = page.locator('.empty-state')
      await expect(empty).toBeVisible()
      await expect(empty.locator('.empty-state__illustration')).toBeVisible()
      await expect(empty.getByText(scenario.title, { exact: true })).toBeVisible()
      await expect(empty.getByRole('button', { name: /重试/ })).toHaveCount(0)
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
      if (failed) await expect(page.locator('uni-toast')).toContainText('数据服务暂时不可用')
    })
  }
}

test('home shows a responsive skeleton on each entry and replaces previous content with the new result', async ({ page }) => {
  await installApi(page)
  let release!: () => void
  let blocked = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/products?*', async route => { await blocked; await route.fallback() })
  await page.setViewportSize({ width: 320, height: 740 })
  await page.goto('/')
  await expect(page.locator('.home-skeleton')).toBeVisible()
  await expect(page.locator('uni-toast')).not.toBeVisible()
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
  release()
  await expect(page.getByRole('button', { name: '咔滋原切薯片', exact: true })).toBeVisible()
  await expect(page.locator('.home-skeleton')).toHaveCount(0)
  await page.getByRole('button', { name: '咔滋原切薯片', exact: true }).click()
  await expect(page.getByRole('button', { name: '加入购物袋', exact: true })).toBeVisible()
  await page.route('**/api/v1/app/products?*', async route => {
    await blocked
    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ code: 0, success: true, timestamp: now, details: null, message: '成功', data: { items: [], page: 1, pageSize: 6, total: 0 }, traceId: 'home-empty' }) })
  })
  blocked = new Promise<void>(resolve => { release = resolve })
  await page.goBack()
  await expect(page.locator('.home-skeleton')).toBeVisible()
  await expect(page.getByRole('button', { name: '咔滋原切薯片', exact: true })).toHaveCount(0)
  await expect(page.locator('uni-toast')).not.toBeVisible()
  release()
  await expect(page.locator('.home-skeleton')).toHaveCount(0)
  await expect(page.getByText('商品正在准备中', { exact: true })).toBeVisible()
})

test('home leaves the skeleton on failure without restoring previous products and reports only an error toast', async ({ page }) => {
  await installApi(page)
  await page.goto('/')
  await page.getByRole('button', { name: '咔滋原切薯片', exact: true }).click()
  await expect(page.getByRole('button', { name: '加入购物袋', exact: true })).toBeVisible()
  let release!: () => void
  const blocked = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/products?*', async route => {
    await blocked
    await route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ code: 50301, success: false, timestamp: now, details: null, message: '首页商品暂时不可用', data: null, traceId: 'home-skeleton' }) })
  })
  await page.goBack()
  await expect(page.locator('.home-skeleton')).toBeVisible()
  await expect(page.locator('uni-toast')).not.toBeVisible()
  release()
  await expect(page.locator('.home-skeleton')).toHaveCount(0)
  await expect(page.locator('uni-toast')).toContainText('首页商品暂时不可用')
  await expect(page.getByRole('button', { name: '咔滋原切薯片', exact: true })).toHaveCount(0)
  await expect(page.locator('.empty-state')).toBeVisible()
  await expect(page.getByText('商品正在准备中', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: /重试/ })).toHaveCount(0)
})

test('anonymous startup does not probe the profile endpoint', async ({ page }) => {
  const state = await installApi(page, false)
  const profileRequests: string[] = []
  page.on('request', request => { if (new URL(request.url()).pathname === '/api/v1/app/me') profileRequests.push(request.method()) })
  await page.goto('/')
  await expect(page.getByRole('button', { name: '咔滋原切薯片', exact: true })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('button', { name: '咔滋原切薯片', exact: true })).toBeVisible()
  expect(profileRequests).toEqual([])
  expect(state.requests.filter(call => call.path === '/account/addresses' || call.path === '/account')).toEqual([])
  expect(state.requests.every(call => call.headers['x-client-type'] === 'h5')).toBe(true)
})

test('login and nickname survive reload without a profile probe; logout clears persistence', async ({ page }) => {
  await installApi(page, false)
  const profileReads: string[] = []
  page.on('request', request => { if (request.method() === 'GET' && new URL(request.url()).pathname === '/api/v1/app/me') profileReads.push(request.url()) })
  await page.goto('/#/pages/auth/login')
  await page.locator('[aria-label="账号"] input').fill('student_1')
  await page.locator('[aria-label="密码"] input').fill('valid test password')
  await page.getByRole('button', { name: '登 录', exact: true }).click()
  await expect(page).toHaveURL(/#\/(?:pages\/home\/index)?$/)
  await expect(page.getByRole('heading', { name: '寝口袋', exact: true })).toBeVisible()
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '昵称', exact: true }).click()
  await page.locator('[aria-label="昵称"] input').fill('持久化昵称')
  await page.getByRole('dialog', { name: '修改昵称', exact: true }).getByRole('button', { name: '保存', exact: true }).click()
  await expect(page.getByText('昵称已更新', { exact: true })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('button', { name: '昵称', exact: true })).toContainText('持久化昵称')
  expect(profileReads).toEqual([])
  const cached = await page.evaluate(() => localStorage.getItem('dorm-pocket:session:development:/api/v1/app'))
  expect(cached).toContain('持久化昵称')
  expect(cached).not.toContain('valid test password')
  expect(cached).toContain(sessionToken)
  const addresses = page.waitForRequest('**/api/v1/app/account/addresses')
  await page.goto('/#/pages/address/index')
  expect((await addresses).headers().authorization).toBe('Bearer ' + sessionToken)
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '退出登录', exact: true }).click()
  await expect(page.getByRole('heading', { name: '寝口袋', exact: true })).toBeVisible()
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:session:development:/api/v1/app'))).toBeNull()
  await page.goto('/#/pages/settings/index')
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
})

test('a server 401 removes the persisted session and reload stays anonymous', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/settings/index')
  await expect(page.getByRole('button', { name: '昵称', exact: true })).toContainText('阿眠同学')
  state.authenticated = false
  await page.goto('/#/pages/order/index')
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:session:development:/api/v1/app'))).toBeNull()
  await page.reload()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
})

test('an expired cached session redirects locally without a profile probe', async ({ page }) => {
  await installApi(page)
  await page.addInitScript(({ key, value }) => localStorage.setItem(key, value), { key: sessionKey, value: savedSession(undefined, '2000-01-01T00:00:00Z') })
  const privateReads: string[] = []
  page.on('request', request => { if (/\/api\/v1\/app\/(me|account|orders)/.test(new URL(request.url()).pathname)) privateReads.push(request.url()) })
  await page.goto('/#/pages/settings/index')
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(privateReads).toEqual([])
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:session:development:/api/v1/app'))).toBeNull()
})

test('page loading uses a request overlay and clears it after success or failure', async ({ page }) => {
  await installApi(page)
  let release!: () => void
  let pending = new Promise<void>(resolve => { release = resolve })
  let failing = false
  await page.route('**/api/v1/app/products/101', async route => {
    await pending
    if (failing) await route.fulfill({ status: 500, contentType: 'application/json', body: JSON.stringify({ code: 50001, success: false, timestamp: now, details: null, message: '商品服务暂时不可用，请稍后再试', data: null, traceId: 'loading' }) })
    else await route.fallback()
  })
  await page.goto('/#/pages/product/index?id=101')
  await expect(page.locator('uni-toast')).toContainText('加载中')
  await expect(page.locator('.page-shell').getByText(/加载中/)).toHaveCount(0)
  release()
  await expect(page.locator('uni-toast')).not.toBeVisible()
  await expect(page.getByRole('button', { name: '加入购物袋', exact: true })).toBeEnabled()
  failing = true
  pending = new Promise<void>(resolve => { release = resolve })
  await page.reload()
  await expect(page.locator('uni-toast')).toContainText('加载中')
  release()
  await expect(page.locator('uni-toast')).toContainText('商品服务暂时不可用，请稍后再试')
  await expect(page.locator('uni-modal')).not.toBeVisible()
  await expect(page.locator('uni-toast')).not.toContainText('加载中')
})

test('catalog failures display the backend message in a toast without inline errors or retry controls', async ({ page }) => {
  await installApi(page)
  let failing = true
  await page.route('**/api/v1/app/products?*', route => failing ? route.fulfill({ status: 500, contentType: 'application/json', body: JSON.stringify({ code: 50001, success: false, timestamp: now, details: null, message: '商品服务暂时不可用，请稍后再试', data: null, traceId: 'internal-trace' }) }) : route.fallback())
  await page.goto('/')
  const toast = page.locator('uni-toast')
  await expect(toast).toBeVisible()
  await expect(toast).toContainText('商品服务暂时不可用，请稍后再试')
  await expect(page.locator('uni-modal')).not.toBeVisible()
  await expect(page.getByText(/SQLSyntaxErrorException|internal-trace/)).toHaveCount(0)
  await expect(toast).not.toBeVisible()
  await expect(page.getByRole('alert')).toHaveCount(0)
  await expect(page.getByRole('button', { name: '重试', exact: true })).toHaveCount(0)
  failing = false
  await page.getByRole('button', { name: '分类', exact: true }).click()
  await expect(page.getByRole('button', { name: '咔滋原切薯片', exact: true })).toBeVisible()
})

test('login business errors use a toast and preserve the entered form', async ({ page }) => {
  await installApi(page, false)
  await page.route('**/api/v1/app/auth/login', route => route.fulfill({ status: 401, contentType: 'application/json', body: JSON.stringify({ code: 40102, success: false, timestamp: now, details: null, message: '账号或密码错误', data: null, traceId: 'login-failed' }) }))
  await page.goto('/#/pages/auth/login')
  await page.locator('[aria-label="账号"] input').fill('student_1')
  await page.locator('[aria-label="密码"] input').fill('wrong-password')
  await page.getByRole('button', { name: '登 录', exact: true }).click()
  await expect(page.locator('uni-toast')).toContainText('账号或密码错误')
  await expect(page.getByRole('alert')).toHaveCount(0)
  await expect(page.locator('[aria-label="密码"] input')).toHaveValue('wrong-password')
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeEnabled()
})

test('a late failure from a page already left does not interrupt the current page', async ({ page }) => {
  await installApi(page)
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/products/101', async route => {
    await pending
    await route.fulfill({ status: 500, contentType: 'application/json', body: JSON.stringify({ code: 50001, success: false, timestamp: now, details: null, message: '商品服务暂时不可用，请稍后再试', data: null, traceId: 'late' }) })
  })
  const started = page.waitForRequest(request => request.url().endsWith('/api/v1/app/products/101'))
  await page.goto('/#/pages/product/index?id=101')
  await started
  // 模拟系统/程序路由变化，加载遮罩会阻止普通点击。
  await page.evaluate(() => uni.reLaunch({ url: '/pages/home/index' }))
  await expect(page.getByRole('heading', { name: '寝口袋', exact: true })).toBeVisible()
  const response = page.waitForResponse(value => value.url().endsWith('/api/v1/app/products/101'))
  release()
  await (await response).finished()
  // 跨过响应回调及渲染，确认离开页面后的错误不会弹到新页面。
  await page.waitForTimeout(200)
  await expect(page.locator('uni-modal')).not.toBeVisible()
  await expect(page.locator('uni-toast')).not.toBeVisible()
})

test('authentication pages report public service failures in a toast', async ({ page }) => {
  await installApi(page, false)
  await page.route('**/api/v1/app/shop', route => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ code: 50301, success: false, timestamp: now, details: null, message: '商品服务暂时不可用，请稍后再试', data: null, traceId: 'store-failed' }) }))
  await page.goto('/#/pages/auth/login')
  await expect(page.locator('uni-toast')).toContainText('商品服务暂时不可用，请稍后再试')
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeEnabled()
})

test('a late card-add failure does not interrupt a page opened after the click', async ({ page }) => {
  await installApi(page)
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/products/101', async route => {
    await pending
    await route.fulfill({ status: 500, contentType: 'application/json', body: JSON.stringify({ code: 50001, success: false, timestamp: now, details: null, message: '商品服务暂时不可用，请稍后再试', data: null, traceId: 'late-add' }) })
  })
  await page.goto('/')
  const started = page.waitForRequest(request => request.url().endsWith('/api/v1/app/products/101'))
  await page.getByRole('button', { name: '添加咔滋原切薯片', exact: true }).click()
  await started
  await page.evaluate(() => uni.reLaunch({ url: '/pages/category/index' }))
  await expect(page.getByRole('heading', { name: '零食分类', exact: true })).toBeVisible()
  const response = page.waitForResponse(value => value.url().endsWith('/api/v1/app/products/101'))
  release()
  await (await response).finished()
  await page.waitForTimeout(200)
  await expect(page.locator('uni-modal')).not.toBeVisible()
  await expect(page.locator('uni-toast')).not.toBeVisible()
})

test('empty cart shows the designed content and dynamic recommendations with working browse actions', async ({ page }) => {
  const state = await installApi(page)
  const queries: string[] = []
  page.on('request', request => { if (new URL(request.url()).pathname === '/api/v1/app/products') queries.push(new URL(request.url()).search) })
  await page.goto('/#/pages/cart/index')
  await expect(page.getByText('购物袋空空如也，快去给寝室补充快乐吧！', { exact: true })).toBeVisible()
  await expect(page.getByText('每一份深夜嘴馋，都有零食来治愈', { exact: true })).toBeVisible()
  await expect(page.locator('.cart-empty .product-card')).toHaveCount(2)
  await expect(page.locator('.cart-empty .product-card').first()).toContainText('海盐味 · 65g')
  await expect(page.locator('.cart-empty .price').first()).toHaveText('¥6.9')
  expect(queries).toEqual(['?page=1&pageSize=2'])
  expect(state.requests.some(call => call.path === '/categories')).toBe(false)
  await expect(page.locator('.address-card, .group-card')).toHaveCount(0)
  await expect(page.getByText('暂无可用优惠券', { exact: true })).toHaveCount(0)
  await expect(page.getByRole('heading', { name: '购物袋', exact: true })).toBeVisible()
  await page.screenshot({ path: test.info().outputPath('empty-cart-390.png'), fullPage: true })
  await page.getByRole('button', { name: '去逛逛零食站', exact: true }).click()
  await expect(page).toHaveURL(/\/pages\/category\/index$/)
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await page.getByRole('button', { name: '更多推荐', exact: true }).click()
  await expect(page).toHaveURL(/\/pages\/category\/index$/)
})

test('empty cart adds the first variant and returns to recommendations after removing the last item', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/cart/index')
  await page.getByRole('button', { name: '添加咔滋原切薯片', exact: true }).click()
  await expect(page.locator('.items-list')).toContainText('海盐味 · 65g')
  await expect(page.locator('.cart-empty')).toHaveCount(0)
  await expect(page.getByRole('button', { name: '去结算（1）', exact: true })).toBeEnabled()
  const reads = state.requests.filter(call => call.path === '/products').length
  await page.getByRole('button', { name: '我的', exact: true }).click()
  const refreshed = page.waitForResponse(response => response.url().endsWith('/variants/batch-query'))
  await page.getByRole('button', { name: /购物袋$/ }).click()
  await refreshed
  await expect(page.locator('.items-list')).toContainText('海盐味 · 65g')
  expect(state.requests.filter(call => call.path === '/products')).toHaveLength(reads)
  await page.getByRole('button', { name: '管理', exact: true }).click()
  await page.getByRole('button', { name: '移除', exact: true }).click()
  await expect(page.locator('.cart-empty .product-card')).toHaveCount(2)
  await expect(page.getByRole('button', { name: '去结算（1）', exact: true })).toHaveCount(0)
  expect(state.writes.filter(call => call.path.startsWith('/orders') || call.path.startsWith('/groups'))).toEqual([])
  await page.getByRole('button', { name: '咔滋原切薯片', exact: true }).click()
  await expect(page).toHaveURL(/\/pages\/product\/index\?id=101$/)
})

for (const failed of [false, true]) {
  test(`empty cart stays usable when recommendations ${failed ? 'fail' : 'are empty'}`, async ({ page }) => {
    await installApi(page)
    await page.route('**/api/v1/app/products?*', route => route.fulfill({ status: failed ? 500 : 200, contentType: 'application/json', body: JSON.stringify(failed ? result(null, 50001, '商品暂不可用') : result({ items: [], total: 0, page: 1, pageSize: 2 })) }))
    await page.goto('/#/pages/cart/index')
    await expect(page.getByRole('button', { name: '去逛逛零食站', exact: true })).toBeVisible()
    if (failed) await expect(page.locator('uni-toast')).toContainText('商品暂不可用')
    await expect(page.locator('uni-loading')).not.toBeVisible()
    await expect(page.locator('.cart-empty .product-card')).toHaveCount(0)
    await expect(page.getByText('室友都在囤', { exact: true })).toHaveCount(0)
    await expect(page.getByRole('button', { name: /重试/ })).toHaveCount(0)
  })
}

test('empty cart fits narrow screens and long sold-out product content', async ({ page }) => {
  const state = await installApi(page)
  state.products[0].name = '给整个寝室囤的超长名称快乐零食组合装'
  state.products[0].variants[0].name = '经典海盐口味 · 独立小包装家庭分享装'
  state.products[0].variants[0].availability = 'sold_out'
  state.products[0].variants[0].availableQuantity = 0
  await page.goto('/#/pages/cart/index')
  const card = page.locator('.cart-empty .product-card').first()
  await expect(card).toContainText('售罄')
  await expect(card.getByRole('button', { name: /^添加/ })).toHaveCount(0)
  for (const width of [320, 560]) {
    await page.setViewportSize({ width, height: 844 })
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    await card.scrollIntoViewIfNeeded()
    const name = await card.locator('.product-name').boundingBox()
    const spec = await card.locator('.spec').boundingBox()
    const price = await card.locator('.price').boundingBox()
    const bounds = await card.boundingBox()
    expect(name!.y + name!.height).toBeLessThanOrEqual(price!.y)
    expect(spec!.y + spec!.height).toBeLessThanOrEqual(price!.y)
    expect(price!.y + price!.height).toBeLessThanOrEqual(bounds!.y + bounds!.height)
    await page.evaluate(() => document.scrollingElement!.scrollTo(0, document.scrollingElement!.scrollHeight))
    const visiblePrice = await card.locator('.price').boundingBox()
    const dock = await page.locator('.page-dock').boundingBox()
    expect(visiblePrice!.y + visiblePrice!.height).toBeLessThanOrEqual(dock!.y)
    await page.screenshot({ path: test.info().outputPath(`empty-cart-${width}.png`), fullPage: true })
  }
})

for (const entry of ['home', 'category']) {
  test(`${entry} cards show and directly add the first variant for single and multiple specifications`, async ({ page }) => {
    await installApi(page)
    await page.goto(`/#/pages/${entry}/index`)
    const chips = page.locator('.product-card').filter({ hasText: '咔滋原切薯片' })
    const cookies = page.locator('.product-card').filter({ hasText: '浓醇可可曲奇' })
    await expect(chips).toContainText('海盐味 · 65g')
    await expect(cookies).toContainText('巧克力味 · 100g')
    await expect(chips.locator('.price')).toHaveText('¥6.9')
    await chips.getByRole('button', { name: '添加咔滋原切薯片', exact: true }).click()
    await expect(page.getByText('已加入购物袋', { exact: true })).toBeVisible()
    await expect(page).toHaveURL(new RegExp(`/pages/${entry}/index$`))
    await cookies.getByRole('button', { name: '添加浓醇可可曲奇', exact: true }).click()
    await page.getByRole('button', { name: /购物袋$/ }).click()
    await expect(page.getByText('海盐味 · 65g', { exact: true })).toBeVisible()
    await expect(page.getByText('巧克力味 · 100g', { exact: true })).toBeVisible()
    await expect(page.getByText('浓郁番茄 · 65g', { exact: true })).toHaveCount(0)
  })
}

test('a first variant that sells out after listing is not replaced by another specification', async ({ page }) => {
  await installApi(page)
  await page.route('**/api/v1/app/products/101', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ code: 0, success: true, timestamp: now, details: null, message: '操作成功', traceId: 'test', data: { ...products[0], variants: products[0].variants.map((sku, index) => index === 0 ? { ...sku, availability: 'sold_out' } : sku) } }) }))
  await page.goto('/')
  await page.getByRole('button', { name: '添加咔滋原切薯片', exact: true }).click()
  await expect(page.getByText('商品不可售或数量超限', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await expect(page.getByText('购物袋空空如也，快去给寝室补充快乐吧！', { exact: true })).toBeVisible()
})

test('a sold-out first variant keeps its own price and detail entry even when another variant is available', async ({ page }) => {
  await installApi(page)
  await page.setViewportSize({ width: 320, height: 700 })
  await page.route('**/api/v1/app/products?*', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ page: 1, pageSize: 20, total: 1, items: [{ ...summaries[0], defaultVariant: { ...products[0].variants[0], availableQuantity: 0, availability: 'sold_out' } }] })) }))
  await page.goto('/#/pages/category/index')
  const card = page.locator('.product-card')
  await expect(card).toContainText('海盐味 · 65g')
  await expect(card.locator('.price')).toHaveText('¥6.9')
  await expect(card.getByRole('button', { name: '添加咔滋原切薯片' })).toHaveCount(0)
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)
  await card.getByRole('button', { name: '咔滋原切薯片', exact: true }).click()
  await expect(page.getByRole('heading', { name: '商品详情', exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: /浓郁番茄/ })).toBeEnabled()
})

test('account login keeps the password intact, sends directly and returns to the product', async ({ page }) => {
  const requests: string[] = []
  page.on('request', request => requests.push(request.url()))
  const state = await installApi(page, false)
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  const submit = page.getByRole('button', { name: '登 录', exact: true })
  await expect(submit).toBeVisible()
  await submit.click()
  await expect(page.getByRole('alert')).toContainText('账号须为')
  await page.locator('[aria-label="账号"] input').fill('Student_1')
  await page.locator('[aria-label="密码"] input').fill('  secret password with spaces  ')
  await submit.click()
  await expect(page.getByRole('heading', { name: '商品详情', exact: true })).toBeVisible()
  const login = state.writes.find(call => call.path === '/auth/login')!
  expect(login.data).toEqual({ username: 'student_1', password: '  secret password with spaces  ' })
  expect(login.headers['x-csrf-token']).toBeUndefined()
  expect(requests.some(url => url.endsWith('/auth/csrf'))).toBe(false)
  expect(login.headers.authorization).toBeUndefined()
  expect(login.headers['x-client-type']).toBe('h5')
})

test('product quantity stays within one to ten without requesting the API', async ({ page }, testInfo) => {
  const state = await installApi(page)
  await page.goto('/#/pages/product/index?id=101')
  const decrease = page.getByRole('button', { name: '减少数量', exact: true })
  const increase = page.getByRole('button', { name: '增加数量', exact: true })
  await expect(page.locator('.quantity-row .quantity')).toHaveText('1')
  await expect(decrease).toBeDisabled()
  await expect(increase).toBeEnabled()
  await page.locator('.flavor-panel').screenshot({ path: testInfo.outputPath('quantity-card-390.png') })
  await page.screenshot({ path: testInfo.outputPath('product-390.png'), fullPage: true })
  await page.setViewportSize({ width: 320, height: 700 })
  await page.locator('.quantity-row').evaluate(element => element.scrollIntoView({ block: 'center' }))
  await expect.poll(async () => {
    const row = await page.locator('.quantity-row').boundingBox()
    const footer = await page.locator('.purchase-bar').boundingBox()
    return !!row && !!footer && row.y + row.height <= footer.y
  }).toBe(true)
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)
  await page.locator('.flavor-panel').screenshot({ path: testInfo.outputPath('quantity-card-320.png') })
  await page.screenshot({ path: testInfo.outputPath('product-320.png'), fullPage: true })
  const requestsBefore = state.requests.length
  for (let count = 1; count < 10; count++) await increase.click()
  await expect(page.locator('.quantity-row .quantity')).toHaveText('10')
  await expect(increase).toBeDisabled()
  await decrease.click()
  await expect(page.locator('.quantity-row .quantity')).toHaveText('9')
  await expect(increase).toBeEnabled()
  expect(state.requests).toHaveLength(requestsBefore)
})

for (const entry of ['bag', 'direct'] as const) {
  test(`product quantity reaches the ${entry} quote and submitted order`, async ({ page }) => {
    const state = await installApi(page)
    await page.goto('/#/pages/product/index?id=101')
    await page.getByRole('button', { name: /浓郁番茄/ }).click()
    await page.getByRole('button', { name: '增加数量', exact: true }).click()
    await page.getByRole('button', { name: '增加数量', exact: true }).click()
    if (entry === 'bag') {
      await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
      await expect(page.getByText('已加入购物袋', { exact: true })).toBeVisible()
      await page.getByRole('button', { name: '购物袋', exact: true }).click()
      await page.getByRole('button', { name: /去结算/ }).click()
    } else await page.getByRole('button', { name: '立即购买', exact: true }).click()
    const submit = page.getByRole('button', { name: '提交订单', exact: true })
    await expect(submit).toBeEnabled()
    expect(state.writes.find(call => call.path === '/checkout/quote')?.data).toEqual({ mode: 'individual', addressId: '201', items: [{ variantId: '1002', quantity: 3 }] })
    await submit.click()
    await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
    await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
    expect(state.orders[0].items[0]).toMatchObject({ variantId: '1002', quantity: 3, linePayableCents: 2370 })
  })
}

test('product quantity follows the selected variant stock and disables sold-out purchasing', async ({ page }) => {
  const state = await installApi(page)
  state.products[0].variants[0].availableQuantity = 4
  state.products[0].variants[1].availableQuantity = 1
  await page.goto('/#/pages/product/index?id=101')
  const increase = page.getByRole('button', { name: '增加数量', exact: true })
  for (let count = 1; count < 4; count++) await increase.click()
  await expect(page.locator('.quantity-row .quantity')).toHaveText('4')
  await expect(increase).toBeDisabled()
  await page.getByRole('button', { name: /浓郁番茄/ }).click()
  await expect(page.locator('.quantity-row .quantity')).toHaveText('1')
  await expect(increase).toBeDisabled()
  await expect(page.getByRole('button', { name: '减少数量', exact: true })).toBeDisabled()
  state.products[0].variants[0].availability = 'sold_out'
  state.products[0].variants[0].availableQuantity = 0
  await page.reload()
  await expect(page.getByRole('button', { name: '加入购物袋', exact: true })).toBeDisabled()
  await expect(page.getByRole('button', { name: '立即购买', exact: true })).toBeDisabled()
  await expect(increase).toBeDisabled()
})

test('product quantity adds the selected amount to only the current group member', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  await page.goto('/#/pages/group/index?id=501')
  await expect(page.getByText('室友已加入 1 / 4 人')).toBeVisible()
  await page.evaluate(() => uni.navigateTo({ url: '/pages/product/index?id=101' }))
  await page.getByRole('button', { name: '增加数量', exact: true }).click()
  await page.getByRole('button', { name: '增加数量', exact: true }).click()
  await page.getByRole('button', { name: '加入我的拼单清单', exact: true }).click()
  await expect.poll(() => state.group?.items[0]?.quantity).toBe(3)
  await page.getByRole('button', { name: '加入我的拼单清单', exact: true }).click()
  await expect.poll(() => state.group?.items[0]?.quantity).toBe(6)
  expect(state.writes.filter(call => call.path === '/groups/501/items/1001').map(call => call.data)).toEqual([{ quantity: 3 }, { quantity: 6 }])
})

test('narrow-screen purchase uses selected variant, changed address, server quote and UUID; cancellation refreshes the order', async ({ page }) => {
  const state = await installApi(page)
  await page.setViewportSize({ width: 320, height: 700 })
  await page.goto('/')
  await page.locator('input').fill('薯片')
  await page.getByRole('button', { name: '搜索', exact: true }).click()
  await expect(page.getByRole('button', { name: '浓醇可可曲奇', exact: true })).toHaveCount(0)
  await page.getByRole('button', { name: '咔滋原切薯片', exact: true }).click()
  await expect(page.getByRole('button', { name: /香辣烧烤/ })).toBeDisabled()
  await page.getByRole('button', { name: /浓郁番茄/ }).click()
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await page.getByRole('button', { name: '增加咔滋原切薯片' }).click()
  await page.getByRole('button', { name: /去结算/ }).click()
  await expect(page.getByText('浓郁番茄 · 65g', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: /南苑 6 栋 · 302 寝/ }).click()
  await page.getByRole('button', { name: '北苑 12 栋', exact: true }).click()
  await expect(page.getByRole('button', { name: /北苑 12 栋/ })).toBeVisible()
  await page.locator('textarea').fill('请送到楼下')
  const submit = page.getByRole('button', { name: '提交订单', exact: true })
  await expect(submit).toBeInViewport()
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)
  await submit.click()
  await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
  await expect(page.getByRole('heading', { name: '订单详情' })).toBeVisible()
  await expect(page.locator('.footer-money .total-price')).toHaveText('¥17.80')
  const creation = state.writes.find(call => call.path === '/orders')!
  expect(creation.data).toEqual({ mode: 'individual', addressId: '202', items: [{ variantId: '1002', quantity: 2 }], customerNote: '请送到楼下', confirmation: { groupVersion: null, items: [{ selectedByCustomerId: '11', variantId: '1002', quantity: 2, unitPriceCents: 790, payableUnitPriceCents: 790 }], money: { itemsAmountCents: 1580, discountCents: 0, deliveryFeeCents: 200, totalCents: 1780 } } })
  expect(creation.headers['idempotency-key']).toMatch(/^[0-9a-f-]{36}$/)
  expect(state.orders).toHaveLength(1)
  const refreshed = page.waitForRequest(request => request.method() === 'GET' && request.url().endsWith('/api/v1/app/orders/301'))
  await page.getByRole('button', { name: '取消订单', exact: true }).click()
  await refreshed
  await expect(page.getByText('订单已关闭', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '取消订单', exact: true })).toHaveCount(0)
})

for (const entry of ['bag', 'direct'] as const) {
  test(`${entry} checkout without an address keeps the items visible and quotes after adding an address`, async ({ page }) => {
    const state = await installApi(page)
    state.addresses = []
    await page.setViewportSize({ width: 320, height: 700 })
    await page.goto('/#/pages/product/index?id=101')
    await page.getByRole('button', { name: /浓郁番茄/ }).click()
    if (entry === 'bag') {
      await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
      await page.getByRole('button', { name: '购物袋', exact: true }).click()
      await page.getByRole('button', { name: '增加咔滋原切薯片' }).click()
      await page.getByRole('button', { name: /去结算/ }).click()
    } else {
      await page.getByRole('button', { name: '立即购买', exact: true }).click()
    }
    await expect(page.getByRole('heading', { name: '确认订单', exact: true })).toBeVisible()
    await expect(page.locator('.checkout-content').getByText('浓郁番茄 · 65g', { exact: true })).toBeVisible()
    await expect(page.locator('.empty-state')).toHaveCount(0)
    const submit = page.getByRole('button', { name: '提交订单', exact: true })
    await expect(submit).toBeDisabled()
    await expect(submit).toBeInViewport()
    await expect(page.locator('uni-toast')).not.toBeVisible()
    expect(state.writes.filter(call => call.path === '/checkout/quote' || call.path === '/orders')).toEqual([])
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)

    await page.locator('textarea').fill('请送到楼下')
    await page.getByRole('button', { name: /请选择收货地址/ }).click()
    await page.getByRole('button', { name: '新增地址', exact: true }).click()
    await page.locator('[aria-label="宿舍楼"] input').fill('南苑 6 栋')
    await page.locator('[aria-label="房间号"] input').fill('401')
    await page.locator('[aria-label="联系人"] input').fill('李同学')
    await page.locator('[aria-label="联系电话"] input').fill('13800000001')
    await page.getByRole('button', { name: '保存地址', exact: true }).click()
    await page.getByRole('button', { name: /南苑 6 栋 · 401 寝/ }).click()
    await expect(submit).toBeEnabled()
    await expect(page.locator('textarea')).toHaveValue('请送到楼下')
    const body = { mode: 'individual', addressId: '203', items: [{ variantId: '1002', quantity: entry === 'bag' ? 2 : 1 }] }
    expect(state.writes.filter(call => call.path === '/checkout/quote').map(call => call.data)).toEqual([body])
    await submit.click()
    await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
    await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
    expect(state.writes.find(call => call.path === '/orders')?.data).toMatchObject({ ...body, customerNote: '请送到楼下', confirmation: { groupVersion: null, items: [{ selectedByCustomerId: '11', variantId: '1002', quantity: entry === 'bag' ? 2 : 1, unitPriceCents: 790, payableUnitPriceCents: 790 }] } })
  })
}

test('an address service failure does not become an address-free checkout draft', async ({ page }) => {
  const state = await installApi(page)
  await page.route('**/api/v1/app/account/addresses', route => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ code: 50301, success: false, timestamp: now, details: null, message: '地址服务暂时不可用', data: null, traceId: 'checkout-address-failure' }) }))
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '立即购买', exact: true }).click()
  await expect(page.getByRole('heading', { name: '确认订单', exact: true })).toBeVisible()
  await expect(page.locator('uni-toast')).toContainText('地址服务暂时不可用')
  await expect(page.locator('.empty-state')).toBeVisible()
  await expect(page.locator('.checkout-content')).toHaveCount(0)
  expect(state.writes.filter(call => call.path === '/checkout/quote' || call.path === '/orders')).toEqual([])
})

test('group checkout uses its address snapshot when the host has no saved addresses', async ({ page }) => {
  const state = await installApi(page)
  state.addresses = []
  state.group = makeGroup({
    memberCount: 2,
    members: [{ customerId: '11', nickname: '阿眠同学', isHost: true, joinedAt: now }, { customerId: '12', nickname: '室友', isHost: false, joinedAt: now }],
    items: ['11', '12'].map((id, index) => ({ memberId: String(601 + index), variantId: '1001', selectedByCustomerId: id, selectedByNickname: id === '11' ? '阿眠同学' : '室友', productName: '咔滋原切薯片', variantName: '海盐味 · 65g', coverImageUrl: products[0].coverImageUrl, quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 590, availableQuantity: 20, availability: 'available' })),
    money: { itemsAmountCents: 1380, discountCents: 200, deliveryFeeCents: 200, totalCents: 1380 },
    allowedActions: ['invite', 'edit_own_items', 'cancel', 'checkout'],
  })
  await page.goto('/#/pages/group/index?id=501')
  const checkout = page.getByRole('button', { name: '确认拼单 · 去结算', exact: true })
  await expect(checkout).toBeEnabled()
  const addressReads: string[] = []
  page.on('request', request => { if (new URL(request.url()).pathname === '/api/v1/app/account/addresses') addressReads.push(request.url()) })
  await checkout.click()
  await expect(page.getByRole('heading', { name: '确认订单', exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '提交订单', exact: true })).toBeEnabled()
  await expect(page.getByRole('button', { name: /南苑 6 栋 · 302 寝/ })).toBeVisible()
  expect(state.writes.find(call => call.path === '/checkout/quote')?.data).toEqual({ mode: 'group', groupId: '501' })
  expect(addressReads).toEqual([])
})

test('address management reveals actions only after Manage and keeps selection separate from default', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/address/index')
  await expect(page.getByRole('button', { name: /南苑 6 栋 · 302 寝/ })).toBeVisible()
  await expect(page.getByRole('button', { name: '编辑地址', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '删除地址', exact: true })).toHaveCount(0)
  await page.getByRole('button', { name: '设为默认', exact: true }).click()
  await expect.poll(() => state.addresses[1].isDefault).toBe(true)
  expect(state.writes.find(call => call.method === 'PATCH')?.data).toEqual({ isDefault: true })
  await expect(page).toHaveURL(/pages\/address\/index$/)
  await page.getByRole('button', { name: '管理', exact: true }).click()
  await expect(page.getByRole('button', { name: '编辑地址', exact: true })).toHaveCount(2)
  await expect(page.getByRole('button', { name: '删除地址', exact: true })).toHaveCount(2)
  await expect(page.getByRole('button', { name: '北苑 12 栋', exact: true })).toBeDisabled()
  await page.getByRole('button', { name: '完成', exact: true }).click()
  await expect(page.getByRole('button', { name: '编辑地址', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '删除地址', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '北苑 12 栋', exact: true })).toBeEnabled()
})

test('address create, edit with null room, delete and empty state use real page actions', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/address/index')
  await page.getByRole('button', { name: '新增地址', exact: true }).click()
  await page.locator('[aria-label="宿舍楼"] input').fill('南苑 6 栋')
  await page.locator('[aria-label="房间号"] input').fill('401')
  await page.locator('[aria-label="联系人"] input').fill('李同学')
  await page.locator('[aria-label="联系电话"] input').fill('13800000001')
  await page.getByRole('button', { name: '保存地址', exact: true }).click()
  await expect(page.getByRole('button', { name: /南苑 6 栋 · 401 寝/ })).toBeVisible()
  await page.getByRole('button', { name: '管理', exact: true }).click()
  await page.getByRole('button', { name: '编辑地址', exact: true }).last().click()
  await page.locator('[aria-label="房间号"] input').fill('')
  await page.getByRole('button', { name: '保存地址', exact: true }).click()
  await expect.poll(() => state.writes.filter(call => call.method === 'PATCH').length).toBe(1)
  expect(state.writes.find(call => call.method === 'PATCH')!.data).toMatchObject({ room: null })
  await page.getByRole('button', { name: '删除地址', exact: true }).last().click()
  await page.getByText('删除', { exact: true }).click()
  await expect.poll(() => state.addresses.length).toBe(2)
})

test('a freely entered building is saved without reading a delivery-location catalogue', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/address/index')
  await page.getByRole('button', { name: '新增地址', exact: true }).click()
  await page.locator('[aria-label="宿舍楼"] input').fill('创新公寓 B 座')
  expect(state.requests.map(call => ({ method: call.method, path: call.path }))).toEqual([{ method: 'GET', path: '/account/addresses' }])
  await page.locator('[aria-label="联系人"] input').fill('李同学')
  await page.locator('[aria-label="联系电话"] input').fill('13800000001')
  await page.getByRole('button', { name: '保存地址', exact: true }).click()
  await expect(page.getByRole('button', { name: '创新公寓 B 座', exact: true })).toBeVisible()
  expect(state.requests.filter(call => call.path === '/account/addresses').map(call => call.method)).toEqual(['GET', 'POST', 'GET'])
  expect(state.writes.find(call => call.path === '/account/addresses')?.data).toEqual({ buildingName: '创新公寓 B 座', room: null, recipientName: '李同学', recipientPhone: '13800000001', isDefault: false })
  expect(state.requests.some(call => call.path.includes('service-location') || call.path.includes('delivery-location'))).toBe(false)
  await expect(page.locator('uni-actionsheet')).not.toBeVisible()
})

test('editing contact details preserves the building text and patches only changed fields', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/address/index')
  await page.getByRole('button', { name: '管理', exact: true }).click()
  await page.getByRole('button', { name: '编辑地址', exact: true }).first().click()
  await expect(page.locator('[aria-label="宿舍楼"] input')).toHaveValue('南苑 6 栋')
  await page.locator('[aria-label="联系人"] input').fill('新联系人')
  await page.getByRole('button', { name: '保存地址', exact: true }).click()
  await expect(page.locator('.address-form')).toHaveCount(0)
  await expect(page.getByText('新联系人', { exact: true })).toBeVisible()
  expect(state.writes.find(call => call.method === 'PATCH')?.data).toEqual({ recipientName: '新联系人' })
  expect(state.addresses[0].buildingName).toBe('南苑 6 栋')
})

test('group lets a member add then remove only their own snack', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup({ items: [] })
  await page.goto('/#/pages/group/detail?id=501')
  await expect(page.getByText('室友已加入 1 / 4 人')).toBeVisible()
  await page.getByRole('button', { name: '加购我的零食', exact: true }).click()
  await page.getByText('咔滋原切薯片 · 海盐味 · 65g', { exact: true }).click()
  await expect(page.getByText('海盐味 · 65g', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '移除我选的零食：咔滋原切薯片', exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '增加咔滋原切薯片', exact: true })).toHaveCount(0)
  await page.getByRole('button', { name: '移除我选的零食：咔滋原切薯片', exact: true }).click()
  await expect.poll(() => state.group?.items.length).toBe(0)
  await expect(page.getByRole('button', { name: '等待成员选购', exact: true })).toBeDisabled()
  await page.getByRole('button', { name: '取消拼单', exact: true }).click()
  await expect.poll(() => state.group?.status).toBe('cancelled')
  await expect(page.locator('.group-status')).toHaveText('拼单已取消')
  await expect(page.locator('.clock')).toHaveCount(0)
  expect(state.writes.filter(call => call.path.includes('/items/')).map(call => call.data)).toEqual([{ quantity: 1 }, { quantity: 0 }])
})

test('group creation uses a local selection and sends only selected quantities after creation', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await page.getByRole('button', { name: '发起拼单', exact: true }).click()
  await expect(page.getByRole('heading', { name: '发起拼单', exact: true })).toBeVisible()
  await page.getByRole('button', { name: '增加咔滋原切薯片', exact: true }).click()
  await expect(page.locator('.create-total')).toContainText('¥11.8')
  expect(state.writes.filter(call => call.path.startsWith('/groups'))).toHaveLength(0)
  await page.screenshot({ path: test.info().outputPath('create-group.png'), fullPage: true })
  for (const width of [320, 560]) {
    await page.setViewportSize({ width, height: 844 })
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    await expect(page.getByRole('button', { name: '创建寝室拼单', exact: true })).toBeVisible()
    if (width === 320) await page.screenshot({ path: test.info().outputPath('create-group-320.png'), fullPage: true })
  }
  await page.setViewportSize({ width: 390, height: 844 })
  await page.getByRole('button', { name: '创建寝室拼单', exact: true }).click()
  await expect(page.getByRole('heading', { name: '邀请室友拼单', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path.startsWith('/groups')).map(call => ({ method: call.method, path: call.path, data: call.data }))).toEqual([
    { method: 'POST', path: '/groups', data: { addressId: '201' } },
    { method: 'PUT', path: '/groups/501/items/1001', data: { quantity: 2 } },
  ])
  await expect(page.locator('.invitation-code')).toHaveText('x'.repeat(32))
  await expect(page.locator('.invitation-qr')).toBeVisible()
  await page.screenshot({ path: test.info().outputPath('invite-group.png'), fullPage: true })
  await page.getByRole('button', { name: '查看拼单', exact: true }).click()
  await expect(page.getByText('海盐味 · 65g', { exact: true })).toBeVisible()
  await expect(page.locator('.quantity')).toHaveText('2')
})

test('ended groups can start a distinct new group without reopening or copying the old group', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup({ status: 'cancelled', invitationCode: null, invitationUrl: null, allowedActions: [] })
  const previous = state.group
  await page.goto('/#/pages/group/index?id=501')
  await page.getByRole('button', { name: '发起新拼单', exact: true }).click()
  await expect(page.getByRole('heading', { name: '发起拼单', exact: true })).toBeVisible()
  await page.getByRole('button', { name: '创建寝室拼单', exact: true }).click()
  await expect(page.getByRole('heading', { name: '邀请室友拼单', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path === '/groups')).toHaveLength(1)
  expect(state.group?.id).not.toBe(previous.id)
  expect(previous.status).toBe('cancelled')
  expect(state.group?.items).toEqual([])
  await page.getByRole('button', { name: '查看拼单', exact: true }).click()
  await page.getByRole('button', { name: '返回', exact: true }).click()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await expect(page.getByRole('button', { name: '查看拼单', exact: true })).toBeVisible()
})

test('the invitation page stops sharing and counting down when the group is cancelled remotely', async ({ page }) => {
  const clockTime = Date.parse(now)
  await page.clock.install({ time: new Date(clockTime) })
  await page.clock.pauseAt(new Date(clockTime))
  const state = await installApi(page)
  state.group = makeGroup({ expiresAt: new Date(clockTime + 61000).toISOString() })
  await page.goto('/#/pages/group/invite?id=501')
  await expect(page.locator('.invite-clock')).toContainText('剩余 01:01')
  Object.assign(state.group, { status: 'cancelled', invitationCode: null, invitationUrl: null, allowedActions: [] })
  await page.clock.fastForward(5001)
  await expect(page.locator('.invite-status')).toHaveText('拼单已取消')
  await expect(page.locator('.invite-clock')).toHaveCount(0)
  await expect(page.locator('.invitation-qr')).toHaveCount(0)
  await expect(page.getByRole('button', { name: '复制口令', exact: true })).toBeDisabled()
  await expect(page.getByRole('button', { name: '立即分享到微信', exact: true })).toBeDisabled()
  await page.setViewportSize({ width: 320, height: 740 })
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
})

test('invitation actions copy the actual link and export a usable poster without sharing requests', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  await page.goto('/#/pages/group/invite?id=501')
  await expect(page.getByRole('button', { name: '复制链接', exact: true })).toBeEnabled()
  await page.getByRole('button', { name: '复制链接', exact: true }).click()
  await expect(page.getByText('拼单链接已复制', { exact: true })).toBeVisible()
  const downloadEvent = page.waitForEvent('download')
  await page.getByRole('button', { name: '保存海报', exact: true }).click()
  const download = await downloadEvent
  expect(download.suggestedFilename()).toBe('寝口袋-拼单邀请.png')
  expect(await download.failure()).toBeNull()
  await download.saveAs(test.info().outputPath('invitation-poster.png'))
  expect(state.writes).toEqual([])
  await page.setViewportSize({ width: 320, height: 740 })
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
  await page.screenshot({ path: test.info().outputPath('invite-320.png'), fullPage: true })
})

test('creating a group excludes unchecked bag items and retains selection after choosing an address', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await page.getByRole('button', { name: '发起拼单', exact: true }).click()
  await page.getByRole('checkbox', { name: '选择咔滋原切薯片', exact: true }).click()
  await page.getByRole('button', { name: '选择拼单收货地址', exact: true }).click()
  await page.getByRole('button', { name: '北苑 12 栋', exact: true }).click()
  await expect(page.getByRole('button', { name: '选择拼单收货地址', exact: true })).toContainText('北苑 12 栋')
  await expect(page.getByRole('checkbox', { name: '选择咔滋原切薯片', exact: true })).toHaveAttribute('aria-checked', 'false')
  await page.getByRole('button', { name: '创建寝室拼单', exact: true }).click()
  await expect(page.getByRole('heading', { name: '邀请室友拼单', exact: true })).toBeVisible()
  expect(state.writes.find(call => call.path === '/groups')?.data).toEqual({ addressId: '202' })
  expect(state.writes.filter(call => call.path.includes('/items/'))).toHaveLength(0)
})

test('invitation layout shows live members and rules at the design and narrow viewports', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup({ memberCount: 2, members: [
    { customerId: '11', nickname: '阿眠同学', isHost: true, joinedAt: now },
    { customerId: '12', nickname: '林同学', isHost: false, joinedAt: now },
  ] })
  await page.setViewportSize({ width: 390, height: 896 })
  await page.goto('/#/pages/group/invite?id=501')
  await expect(page.locator('.invitation-qr')).toBeVisible()
  await expect(page.locator('.member-slot')).toHaveCount(4)
  await expect(page.locator('.rules-notice')).toContainText('由发起人统一结算付款')
  await page.screenshot({ path: test.info().outputPath('invite-design.png'), fullPage: true })
  await page.evaluate(() => scrollTo(0, document.documentElement.scrollHeight))
  const rules = await page.locator('.rules-notice').boundingBox()
  const footer = await page.locator('.invite-footer').boundingBox()
  expect(rules!.y + rules!.height).toBeLessThanOrEqual(footer!.y)
  await page.screenshot({ path: test.info().outputPath('invite-rules.png') })
  for (const width of [320, 560]) {
    await page.setViewportSize({ width, height: 896 })
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
  }
})

test('a failed item transfer keeps the created group and opens its detail without creating twice', async ({ page }) => {
  const state = await installApi(page)
  await page.route('**/api/v1/app/groups/501/items/*', route => route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify(result(null, 40902, '商品库存不足')) }))
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await page.getByRole('button', { name: '发起拼单', exact: true }).click()
  await page.getByRole('button', { name: '创建寝室拼单', exact: true }).click()
  await expect(page.getByRole('heading', { name: '宿舍拼单', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path === '/groups')).toHaveLength(1)
  expect(state.group?.id).toBe('501')
  expect(state.group?.status).toBe('open')
  await expect(page.getByRole('button', { name: '创建寝室拼单', exact: true })).toHaveCount(0)
})

for (const scenario of [
  { status: 'cancelled', label: '拼单已取消' },
  { status: 'expired', label: '拼单已过期' },
  { status: 'locked', label: '已生成订单' },
  { status: 'completed', label: '拼单已完成' },
] as const) {
  test(`a ${scenario.status} group never displays its original deadline as a countdown`, async ({ page }) => {
    const state = await installApi(page)
    const hasOrder = scenario.status === 'locked' || scenario.status === 'completed'
    state.group = makeGroup({ status: scenario.status, money: null, invitationCode: null, invitationUrl: null, orderId: hasOrder ? '301' : null, allowedActions: hasOrder ? ['view_order'] : [] })
    await page.goto('/#/pages/group/index?id=501')
    await expect(page.locator('.group-status')).toHaveText(scenario.label)
    await expect(page.locator('.clock')).toHaveCount(0)
    await expect(page.getByRole('button', { name: '加购我的零食', exact: true })).toHaveCount(0)
    await expect(page.getByRole('button', { name: '＋ 邀请室友', exact: true })).toBeDisabled()
    if (hasOrder) await expect(page.getByRole('button', { name: '查看订单', exact: true })).toBeEnabled()
    await page.setViewportSize({ width: 320, height: 740 })
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    if (scenario.status === 'cancelled') await page.screenshot({ path: test.info().outputPath('cancelled-group-320.png'), fullPage: true })
  })
}

test('a roommate stops the active countdown after polling the cancelled group', async ({ page }) => {
  const clockTime = Date.parse(now)
  await page.clock.install({ time: new Date(clockTime - 60000) })
  await page.clock.pauseAt(new Date(clockTime))
  const state = await installApi(page)
  state.group = makeGroup({ isHost: false, expiresAt: new Date(clockTime + 61000).toISOString(), allowedActions: ['invite', 'edit_own_items', 'leave'] })
  await page.goto('/#/pages/group/detail?id=501')
  await expect(page.locator('.clock')).toContainText('剩余 01:01')
  await page.clock.fastForward(2000)
  await expect(page.locator('.clock')).toContainText('剩余 00:59')
  Object.assign(state.group, { status: 'cancelled', money: null, invitationCode: null, invitationUrl: null, allowedActions: [] })
  await page.clock.fastForward(3001)
  await expect(page.locator('.group-status')).toHaveText('拼单已取消')
  await expect(page.locator('.clock')).toHaveCount(0)
  const reads = state.requests.filter(call => call.path === '/groups/501').length
  await page.clock.fastForward(10001)
  expect(state.requests.filter(call => call.path === '/groups/501')).toHaveLength(reads)
  await expect(page.locator('.group-status')).toHaveText('拼单已取消')
})

test('group controls respect each allowed action independently of the host identity', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup({ allowedActions: ['edit_own_items'] })
  await page.goto('/#/pages/group/index?id=501')
  await expect(page.getByRole('button', { name: '加购我的零食', exact: true })).toBeEnabled()
  await expect(page.getByRole('button', { name: '＋ 邀请室友', exact: true })).toBeDisabled()
  await expect(page.getByRole('button', { name: '取消拼单', exact: true })).toHaveCount(0)
  expect(state.writes.filter(call => call.path.endsWith('/cancel'))).toEqual([])
  state.group.isHost = false
  state.group.allowedActions = ['edit_own_items', 'leave']
  await page.reload()
  await expect(page.getByRole('button', { name: '退出拼单', exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '取消拼单', exact: true })).toHaveCount(0)
  await page.getByRole('button', { name: '退出拼单', exact: true }).click()
  await expect(page).toHaveURL(/pages\/group\/index$/)
  expect(state.writes.some(call => call.method === 'DELETE' && call.path.endsWith('/membership'))).toBe(true)
})

test('nickname updates and logout clear the account and its bag', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '昵称', exact: true }).click()
  await page.locator('[aria-label="昵称"] input').fill('新的昵称')
  await page.getByRole('dialog', { name: '修改昵称', exact: true }).getByRole('button', { name: '保存', exact: true }).click()
  await expect.poll(() => state.user.nickname).toBe('新的昵称')
  await page.getByRole('button', { name: '退出登录', exact: true }).click()
  await expect(page.getByRole('heading', { name: '寝口袋', exact: true })).toBeVisible()
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await expect(page.getByText('购物袋空空如也，快去给寝室补充快乐吧！', { exact: true })).toBeVisible()
  expect(state.authenticated).toBe(false)
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:session:development:/api/v1/app'))).toBeNull()
})

test('product header remains fixed and handles its top inset', async ({ page }) => {
  await installApi(page)
  await page.setViewportSize({ width: 390, height: 520 })
  await page.goto('/#/pages/product/index?id=101')
  const title = page.getByRole('heading', { name: '商品详情', exact: true })
  await expect(title).toBeVisible()
  await expect(page.locator('uni-toast')).not.toBeVisible()
  await page.locator('.page-shell').evaluate(el => el.style.setProperty('--status-bar-height', '32px'))
  const titleY = (await title.boundingBox())!.y
  const photo = page.locator('.cover')
  const photoY = (await photo.boundingBox())!.y
  await page.evaluate(() => window.scrollTo(0, 120))
  await expect.poll(async () => (await photo.boundingBox())!.y).toBeLessThan(photoY - 50)
  await expect.poll(async () => (await title.boundingBox())!.y).toBeCloseTo(titleY)
  expect(await page.evaluate(() => getComputedStyle(document.elementFromPoint(20, 16)!).backgroundColor)).toBe('rgb(236, 231, 215)')
})

test('registration has its own request and does not claim the user is logged in', async ({ page }) => {
  const state = await installApi(page, false)
  await page.goto('/#/pages/auth/register')
  await page.locator('[aria-label="账号"] input').fill('Student_2')
  await page.locator('[aria-label="昵称"] input').fill('室友二号')
  await page.locator('[aria-label="密码"] input').fill('a long test password 123')
  await page.locator('[aria-label="确认密码"] input').fill('a long test password 123')
  await page.getByRole('button', { name: '我已阅读并同意', exact: true }).click()
  await page.getByRole('button', { name: '注 册', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.authenticated).toBe(false)
  expect(state.writes.find(call => call.path === '/auth/register')!.data).toEqual({ username: 'student_2', password: 'a long test password 123', nickname: '室友二号', acceptedTerms: true })
})

test('changing password uses the authenticated endpoint then requires a fresh login', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '修改登录密码', exact: true }).click()
  await page.locator('[aria-label="当前密码"] input').fill('old test password 123')
  await page.locator('[aria-label="新密码"] input').fill('new test password 456')
  await page.locator('[aria-label="确认新密码"] input').fill('new test password 456')
  await page.getByRole('button', { name: '确认修改', exact: true }).click()
  await expect(page.getByRole('button', { name: '登 录', exact: true })).toBeVisible()
  expect(state.writes.find(call => call.path === '/account/password')!.data).toEqual({ currentPassword: 'old test password 123', newPassword: 'new test password 456' })
  expect(state.authenticated).toBe(false)
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:session:development:/api/v1/app'))).toBeNull()
})

test('roommate previews and joins an invitation, cannot edit the host items and can leave', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/group/index')
  await page.getByRole('button', { name: '发起拼单', exact: true }).click()
  await page.getByRole('button', { name: '创建寝室拼单', exact: true }).click()
  await page.getByRole('button', { name: '查看拼单', exact: true }).click()
  await expect(page.getByText('室友已加入 1 / 4 人')).toBeVisible()
  state.user.id = '12'; state.user.nickname = '室友二号'
  // 模拟切换为室友账号后的本地会话；刷新不再从 /me 读取夹具中的账号。
  await page.evaluate(({ key, value }) => localStorage.setItem(key, value), { key: sessionKey, value: savedSession(state.user) })
  state.group!.isHost = false
  state.group!.allowedActions = ['edit_own_items', 'leave']
  state.group!.deliveryAddress = { buildingName: '南苑 6 栋', room: null, recipientName: null, recipientPhone: null }
  state.group!.members.push({ customerId: '12', nickname: '室友二号', isHost: false, joinedAt: now })
  state.group!.memberCount = 2
  state.group!.items.push({ memberId: '602', variantId: '1001', selectedByCustomerId: '11', selectedByNickname: '阿眠同学', productName: '发起人的薯片', variantName: '海盐味', coverImageUrl: products[0].coverImageUrl, quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 590, availableQuantity: 20, availability: 'available' })
  await page.goto('/#/pages/group/index?invitationCode=' + 'x'.repeat(32))
  await page.reload()
  await expect(page.getByText('室友 邀请你加入 南苑 6 栋 的拼单')).toBeVisible()
  await page.getByRole('button', { name: '加入拼单', exact: true }).click()
  await expect(page.getByText('发起人的薯片', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '移除我选的零食：发起人的薯片', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '由发起人结算', exact: true })).toBeDisabled()
  await page.getByRole('button', { name: '退出拼单', exact: true }).click()
  await expect(page.getByRole('button', { name: '发起拼单', exact: true })).toBeVisible()
  expect(state.writes.some(call => call.method === 'POST' && call.path.endsWith('/join'))).toBe(true)
  expect(state.writes.some(call => call.method === 'DELETE' && call.path.endsWith('/membership'))).toBe(true)
})

test('live backend proxy supports public reads and Bearer authentication errors', async ({ page }) => {
  test.skip(process.env.LIVE_API !== '1', '设置 LIVE_API=1，连接本地真实后端进行只读和无效凭证验证')
  const failed: string[] = []
  page.on('pageerror', error => failed.push(error.message))
  const categories = page.waitForResponse(response => response.url().includes('/api/v1/app/categories'))
  await page.goto('/')
  expect((await (await categories).json()).code).toBe(0)
  await page.goto('/#/pages/auth/login')
  await page.locator('[aria-label="账号"] input').fill('integration_unknown_user')
  await page.locator('[aria-label="密码"] input').fill('invalid integration password')
  const response = page.waitForResponse(value => value.url().endsWith('/api/v1/app/auth/login'))
  await page.getByRole('button', { name: '登 录', exact: true }).click()
  const login = await response
  expect(login.status()).toBe(401)
  expect((await login.json()).code).toBe(40102)
  await expect(page.locator('uni-toast')).toContainText('账号或密码错误')
  expect(failed).toEqual([])
})

test('an unlisted variant remains visible in the bag and can be removed', async ({ page }) => {
  const state = await installApi(page)
  await page.setViewportSize({ width: 320, height: 700 })
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: /浓郁番茄/ }).click()
  await page.getByRole('button', { name: '加入购物袋', exact: true }).click()
  await expect(page.getByText('已加入购物袋', { exact: true })).toBeVisible()
  state.products[0].variants = state.products[0].variants.filter(item => item.id !== '1002')
  await page.getByRole('button', { name: '购物袋', exact: true }).click()
  await expect(page.getByText('浓郁番茄 · 65g', { exact: true })).toBeVisible()
  await expect(page.getByText('商品暂不可售，可移除后重新选购', { exact: true })).toBeVisible()
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)
  await page.getByRole('button', { name: '管理', exact: true }).click()
  await page.getByRole('button', { name: '移除', exact: true }).click()
  await expect(page.getByText('购物袋空空如也，快去给寝室补充快乐吧！', { exact: true })).toBeVisible()
})

test('a pending submission can be conclusively rejected even when its quote is no longer available', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/checkout/index')
  await page.evaluate(() => localStorage.setItem('dorm-pocket:pending-order:v2:development:/api/v1/app:11', JSON.stringify({ type: 'object', data: { version: 2, submissionKey: '12345678-1234-4123-8123-123456789abc', body: { mode: 'individual', addressId: '201', items: [{ variantId: '1001', quantity: 1 }], confirmation: { groupVersion: null, items: [{ selectedByCustomerId: '11', variantId: '1001', quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 690 }], money: { itemsAmountCents: 690, discountCents: 0, deliveryFeeCents: 200, totalCents: 890 } } } } })))
  await page.route('**/api/v1/app/orders/submissions/**', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ state: 'not_found', orderId: null, orderNo: null, lifecycleStatus: null, totalCents: null, paymentExpiresAt: null })) }))
  await page.route('**/api/v1/app/checkout/quote', route => route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify({ code: 40902, success: false, timestamp: now, details: null, message: '商品库存不足', data: null, traceId: 'quote' }) }))
  await page.route('**/api/v1/app/orders', route => route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify({ code: 40902, success: false, timestamp: now, details: null, message: '商品库存不足', data: null, traceId: 'create' }) }))
  await page.reload()
  const retry = page.getByRole('button', { name: '提交订单', exact: true })
  await expect(page.locator('uni-toast')).toContainText('商品库存不足')
  await expect(page.getByText(/确认上次订单|上次提交结果尚未确认/)).toHaveCount(0)
  await expect(retry).toBeVisible()
  await retry.click()
  await expect(retry).toHaveCount(0)
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:pending-order:v2:development:/api/v1/app:11'))).toBeNull()
  expect(state.orders).toHaveLength(0)
})

test('a pending group item write disables repeated adds and the next add uses its latest quantity', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/group/index')
  await page.getByRole('button', { name: '发起拼单', exact: true }).click()
  await page.getByRole('button', { name: '创建寝室拼单', exact: true }).click()
  await page.getByRole('button', { name: '查看拼单', exact: true }).click()
  await expect(page.getByText('室友已加入 1 / 4 人')).toBeVisible()
  await page.goto('/#/pages/product/index?id=101')
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/groups/501/items/1001', async route => { await pending; await route.fallback() })
  const add = page.getByRole('button', { name: '加入我的拼单清单', exact: true })
  await add.click()
  await expect(add).toBeDisabled()
  release()
  await expect(add).toBeEnabled()
  await expect.poll(() => state.group?.items[0]?.quantity).toBe(1)
  await add.click()
  await expect.poll(() => state.group?.items[0]?.quantity).toBe(2)
})

test('order lists use summary totals, display status and the new order filters', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder({ lifecycleStatus: 'processing', displayStatus: 'delivering', paymentStatus: 'paid', deliveryStatus: 'delivering', receivedAmountCents: 890, allowedActions: ['request_refund'] }))
  await page.goto('/#/pages/order/index')
  await expect(page.locator('.order-card .sum')).toHaveText('订单金额 ¥8.9')
  await expect(page.locator('.order-card .status')).toHaveText('配送中')
  for (const [name, tab] of [['待付款', 'unpaid'], ['配送中', 'delivering'], ['已完成', 'completed'], ['退款 / 售后', 'after_sale']] as const) {
    const read = page.waitForRequest(request => new URL(request.url()).searchParams.get('tab') === tab)
    await page.locator('.order-tabs').getByRole('button', { name, exact: true }).click()
    await read
  }
})

test('unconfigured payment scenes cannot display a successful payment or launch a payment', async ({ page }) => {
  const state = await installApi(page)
  state.shop.paymentScenes = []
  state.shop.canOrder = false
  state.shop.unavailableReason = '支付尚未开放'
  state.orders.push(makeOrder())
  await page.goto('/#/pages/order/detail?id=301')
  await expect(page.getByText('等待付款', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: '去支付', exact: true }).click()
  await expect(page.locator('uni-toast')).toContainText('暂无可用的支付方式')
  await expect(page.getByRole('dialog', { name: '选择支付方式', exact: true })).toHaveCount(0)
  await expect(page.getByText('支付成功', { exact: true })).toHaveCount(0)
  expect(state.writes.filter(call => call.path.endsWith('/payments'))).toEqual([])
})

for (const method of ['微信支付', '支付宝支付']) {
  test('checkout defaults to Wechat and completes with ' + method, async ({ page }) => {
    const state = await installApi(page)
    if (method === '支付宝支付') await page.setViewportSize({ width: 320, height: 640 })
    state.shop.paymentScenes = ['wechat_h5', 'alipay_wap']
    await page.goto('/#/pages/product/index?id=101')
    await page.getByRole('button', { name: '立即购买', exact: true }).click()
    await expect(page.getByRole('button', { name: '选择支付方式，当前微信支付', exact: true })).toBeVisible()
    await expect(page.getByRole('radio')).toHaveCount(0)
    await page.getByRole('button', { name: '选择支付方式，当前微信支付', exact: true }).click()
    const choices = page.getByRole('dialog', { name: '选择支付方式', exact: true })
    await expect(choices.getByRole('radio', { name: '微信支付', exact: true })).toHaveAttribute('aria-checked', 'true')
    expect(state.writes.filter(call => call.path.endsWith('/payments'))).toHaveLength(0)
    await page.screenshot({ path: test.info().outputPath('payment-methods.png') })
    await choices.getByRole('radio', { name: method, exact: true }).click()
    await expect(choices).toHaveCount(0)
    await expect(page.getByRole('button', { name: '选择支付方式，当前' + method, exact: true })).toBeVisible()
    await page.getByRole('button', { name: '选择支付方式，当前' + method, exact: true }).click()
    await expect(choices.getByRole('radio', { name: method, exact: true })).toHaveAttribute('aria-checked', 'true')
    await choices.getByRole('button', { name: '关闭支付方式选择', exact: true }).click()
    await expect(choices).toHaveCount(0)
    await expect(page.getByRole('button', { name: '选择支付方式，当前' + method, exact: true })).toBeVisible()
    expect(state.writes.filter(call => call.path.endsWith('/payments'))).toHaveLength(0)
    await page.getByRole('button', { name: '提交订单', exact: true }).click()
    await expect(page.getByText('请输入支付密码', { exact: true })).toBeVisible()
    await expect(page.getByText(/模拟支付|确认上次订单|上次提交结果尚未确认/)).toHaveCount(0)
    await expect(page.locator('.payment-method-pill')).toContainText(method)
    await expect(page.locator('.payment-amount')).toHaveText('¥8.90')
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(method === '支付宝支付' ? 320 : 390)
    await enterPaymentPassword(page, '012')
    await expect(page.locator('.u-code-input__item__dot')).toHaveCount(3)
    expect(state.writes.filter(call => call.path.endsWith('/confirm'))).toHaveLength(0)
    await page.getByRole('button', { name: '删除一位密码', exact: true }).click()
    await expect(page.locator('.u-code-input__item__dot')).toHaveCount(2)
    await enterPaymentPassword(page, '2')
    await page.screenshot({ path: test.info().outputPath('payment-password.png') })
    await enterPaymentPassword(page, '345')
    await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
    await expect(page.locator('.info-row').filter({ hasText: '支付状态' }).getByText('已付款', { exact: true })).toBeVisible()
    expect(state.orders).toHaveLength(1)
    expect(state.writes.find(call => call.path.endsWith('/payments'))?.data).toEqual({ scene: method === '微信支付' ? 'wechat_h5' : 'alipay_wap' })
    expect(state.writes.filter(call => call.path.endsWith('/confirm'))).toHaveLength(1)
    expect(state.writes.find(call => call.path.endsWith('/confirm'))?.data).toEqual({ password: '012345' })
  })
}

test('cancelling payment leaves one unpaid order and can switch payment method later', async ({ page }) => {
  const state = await installApi(page)
  state.shop.paymentScenes = ['wechat_h5', 'alipay_wap']
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '立即购买', exact: true }).click()
  await page.getByRole('button', { name: '提交订单', exact: true }).click()
  await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
  await expect(page.locator('.info-row').filter({ hasText: '支付状态' }).getByText('未付款', { exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path.endsWith('/confirm'))).toHaveLength(0)
  await expect(page.getByText('等待付款', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: /^(微信支付|支付宝支付)$/ })).toHaveCount(0)
  await page.screenshot({ path: test.info().outputPath('order-unpaid-390.png'), fullPage: true })
  await chooseOrderPayment(page, '支付宝支付')
  await enterPaymentPassword(page, '654321')
  await expect(page.locator('.info-row').filter({ hasText: '支付状态' }).getByText('已付款', { exact: true })).toBeVisible()
  expect(state.orders).toHaveLength(1)
})

test('payment confirmation error uses a toast and keeps the existing unpaid order', async ({ page }) => {
  const state = await installApi(page)
  let confirmations = 0
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/payments/*/confirm', async route => {
    confirmations++
    await pending
    await route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify(result(null, 50301, '服务暂不可用，请稍后重试')) })
  })
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '立即购买', exact: true }).click()
  await page.getByRole('button', { name: '提交订单', exact: true }).click()
  await enterPaymentPassword(page, '123456')
  await expect(page.getByText('支付中…', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '数字1', exact: true })).toBeDisabled()
  await expect(page.getByRole('button', { name: '关闭支付窗口', exact: true })).toBeDisabled()
  await page.screenshot({ path: test.info().outputPath('payment-submitting.png') })
  release()
  await expect(page.locator('uni-toast')).toContainText('服务暂不可用，请稍后重试')
  await expect(page.getByRole('dialog', { name: '请输入支付密码', exact: true })).toBeVisible()
  await expect(page.locator('.password-dot')).toHaveCount(0)
  await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
  await expect(page.locator('.info-row').filter({ hasText: '支付状态' }).getByText('未付款', { exact: true })).toBeVisible()
  expect(confirmations).toBe(1)
  expect(state.orders).toHaveLength(1)
  expect(state.orders[0].paymentStatus).toBe('unpaid')
})

test('a gateway timeout after order creation recovers by submission key without creating another order', async ({ page }) => {
  const state = await installApi(page)
  let creationCount = 0
  await page.route('**/api/v1/app/orders', async route => {
    if (route.request().method() !== 'POST') return route.fallback()
    creationCount++
    // 服务端已创建原单，客户端没有收到创建响应；后续只能按提交键核实。
    state.orders.push(makeOrder())
    state.submissions.set(route.request().headers()['idempotency-key'], '301')
    await route.fulfill({ status: 504, contentType: 'application/json', body: JSON.stringify(result(null, 50301, '提交结果待确认')) })
  })
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '立即购买', exact: true }).click()
  await expect(page.getByRole('button', { name: '提交订单', exact: true })).toBeEnabled()
  await page.getByRole('button', { name: '提交订单', exact: true }).click()
  await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
  await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
  expect(creationCount).toBe(1)
  expect(state.requests.some(call => call.path.startsWith('/orders/submissions/'))).toBe(true)
  expect(state.orders).toHaveLength(1)
  expect(await page.evaluate(() => localStorage.getItem('dorm-pocket:pending-order:v2:development:/api/v1/app:11'))).toBeNull()
})

test('returning from a real payment redirect verifies the payment and keeps an unresolved result unpaid', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder())
  let paymentBody: unknown
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  let checks = 0
  await page.route('**/api/v1/app/orders/301/payments', async route => {
    paymentBody = route.request().postDataJSON()
    state.orders[0].latestPaymentId = '701'
    await route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify(result({ paymentId: '701', orderId: '301', status: 'created', scene: 'wechat_h5', amountCents: 890, expiresAt: paymentExpiresAt, launch: { type: 'redirect', redirectUrl: 'http://127.0.0.1:4174/test-payment-provider' } })) })
  })
  await page.route('**/test-payment-provider', route => route.fulfill({ contentType: 'text/html; charset=utf-8', body: '<!doctype html><meta charset="utf-8"><a href="/#/pages/order/detail?id=301">返回店铺</a>' }))
  await page.route('**/api/v1/app/payments/701', async route => {
    checks++
    await pending
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '701', orderId: '301', scene: 'wechat_h5', status: 'processing', requestedAmountCents: 890, receivedAmountCents: null, succeededAt: null, expiresAt: paymentExpiresAt, isAcceptedForOrder: false, canStartNewPayment: false })) })
  })
  await page.goto('/#/pages/order/detail?id=301')
  await chooseOrderPayment(page)
  await expect(page).toHaveURL(/test-payment-provider$/)
  const checked = page.waitForRequest('**/api/v1/app/payments/701')
  await page.getByRole('link', { name: '返回店铺', exact: true }).click()
  await checked
  release()
  await expect(page.getByText('支付结果确认中', { exact: true })).toBeVisible()
  await expect(page.getByText('支付成功', { exact: true })).toHaveCount(0)
  expect(paymentBody).toEqual({ scene: 'wechat_h5' })
  expect(checks).toBeGreaterThan(0)
  expect(state.orders[0].paymentStatus).toBe('unpaid')
})

test('requesting a refund displays pending review and the actual refunded amount', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder({ lifecycleStatus: 'processing', displayStatus: 'preparing', paymentStatus: 'paid', deliveryStatus: 'preparing', receivedAmountCents: 890, paidAt: now, latestPaymentId: '701', allowedActions: ['request_refund'] }))
  await page.route('**/api/v1/app/payments/701', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '701', orderId: '301', scene: 'wechat_h5', status: 'succeeded', requestedAmountCents: 890, receivedAmountCents: 890, succeededAt: now, expiresAt: paymentExpiresAt, isAcceptedForOrder: true, canStartNewPayment: false })) }))
  let submitted: unknown
  await page.route('**/api/v1/app/orders/301/refund-requests', async route => {
    submitted = route.request().postDataJSON()
    Object.assign(state.orders[0], { displayStatus: 'refund_review', refundStatus: 'in_review', refunds: [{ id: '801', source: 'customer', amountCents: 890, status: 'pending_review', createdAt: now }], allowedActions: [] })
    await route.fulfill({ status: 201, contentType: 'application/json', body: JSON.stringify(result({ refundRequestId: '801', status: 'pending_review', amountCents: 890, createdAt: now })) })
  })
  await page.route('**/api/v1/app/refund-requests/801', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '801', orderId: '301', source: 'customer', reason: '商品包装损坏', amountCents: 890, refundedAmountCents: 0, status: 'pending_review', statusMessage: '申请已提交，等待人工审核', reviewNote: null, createdAt: now, reviewedAt: null, transactions: [] })) }))
  await page.goto('/#/pages/order/detail?id=301')
  await page.locator('[aria-label="退款原因"] textarea').fill('商品包装损坏')
  await page.getByRole('button', { name: '申请退款', exact: true }).click()
  await expect(page.getByText('退款进度 · 待审核', { exact: true })).toBeVisible()
  await expect(page.getByText(/已退款 ¥0(?:\D|$)/)).toBeVisible()
  await expect(page.getByText('退款成功', { exact: true })).toHaveCount(0)
  expect(submitted).toEqual({ reason: '商品包装损坏' })
  expect(state.orders[0].refundedAmountCents).toBe(0)
})

test('an unconfigured SMS service shows its error and keeps password login available', async ({ page }) => {
  const state = await installApi(page, false)
  await page.goto('/#/pages/auth/login')
  await page.getByRole('button', { name: '手机验证码登录', exact: true }).click()
  await page.locator('[aria-label="手机号"] input').fill('13800000002')
  await page.getByRole('button', { name: '获取验证码', exact: true }).click()
  await expect(page.locator('uni-toast')).toContainText('短信服务尚未开放')
  await expect(page.locator('[aria-label="账号"] input')).toBeVisible()
  await expect(page.getByRole('button', { name: '手机验证码登录', exact: true })).toHaveCount(0)
  await expect(page.getByText('验证码发送请求已受理', { exact: true })).toHaveCount(0)
  expect(state.writes.find(call => call.path === '/auth/sms-codes')?.data).toEqual({ phone: '13800000002', purpose: 'login' })
  expect(state.authenticated).toBe(false)
})

test('SMS automatic registration restores a Bearer session with a nullable username after reload', async ({ page }) => {
  const state = await installApi(page, false)
  const customer = { ...state.user, username: null, phone: '13800000002', hasPassword: false, nickname: '手机同学' }
  const challengeId = '12345678-1234-4123-8123-123456789abc'
  let loginBody: unknown
  await page.route('**/api/v1/app/auth/sms-codes', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ challengeId, expiresAt: paymentExpiresAt, resendAfterSeconds: 60 })) }))
  await page.route('**/api/v1/app/auth/sms-login', async route => {
    loginBody = route.request().postDataJSON()
    state.authenticated = true
    state.user = customer
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ customer, isNewCustomer: true, sessionToken, expiresAt: paymentExpiresAt })) })
  })
  await page.goto('/#/pages/auth/login')
  await page.getByRole('button', { name: '手机验证码登录', exact: true }).click()
  await page.locator('[aria-label="手机号"] input').fill('13800000002')
  await page.getByRole('button', { name: '获取验证码', exact: true }).click()
  await page.locator('[aria-label="验证码"] input').fill('001234')
  await page.getByRole('button', { name: '我已阅读并同意', exact: true }).click()
  await page.getByRole('button', { name: '登 录', exact: true }).click()
  await expect(page.getByRole('heading', { name: '寝口袋', exact: true })).toBeVisible()
  await page.goto('/#/pages/settings/index')
  await page.reload()
  await expect(page.getByRole('button', { name: '设置账号密码', exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '昵称', exact: true })).toContainText('手机同学')
  await expect(page.getByRole('button', { name: '绑定手机', exact: true })).toContainText('138****0002')
  expect(loginBody).toEqual({ phone: '13800000002', challengeId, code: '001234', acceptedTerms: true })
  const addressRead = page.waitForRequest('**/api/v1/app/account/addresses')
  await page.goto('/#/pages/address/index')
  expect((await addressRead).headers().authorization).toBe('Bearer ' + sessionToken)
  expect(state.requests.some(call => call.path === '/me' || call.path === '/account' && call.method === 'GET')).toBe(false)
})

test('a price conflict refreshes the quote and requires another confirmation with a new submission key', async ({ page }) => {
  const state = await installApi(page)
  const creations: { submissionKey: string; body: CreateOrderBody }[] = []
  await page.route('**/api/v1/app/orders', async route => {
    if (route.request().method() !== 'POST') return route.fallback()
    creations.push({ submissionKey: route.request().headers()['idempotency-key'], body: route.request().postDataJSON() })
    if (creations.length > 1) return route.fallback()
    state.products[0].variants[0].priceCents = 790
    await route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify(result(null, 40901, '商品价格已变化，请重新确认')) })
  })
  await page.goto('/#/pages/product/index?id=101')
  await page.getByRole('button', { name: '立即购买', exact: true }).click()
  await expect(page.locator('.total-price')).toHaveText('¥8.9')
  await page.locator('[aria-label="订单备注"] textarea').fill('请保留备注')
  const submit = page.getByRole('button', { name: '提交订单', exact: true })
  await submit.click()
  await expect(page.locator('uni-toast')).toContainText('商品价格已变化，请重新确认')
  await expect(page.locator('.total-price')).toHaveText('¥9.9')
  await expect(submit).toBeEnabled()
  await expect(page.getByRole('heading', { name: '确认订单', exact: true })).toBeVisible()
  await expect(page.locator('[aria-label="订单备注"] textarea')).toHaveValue('请保留备注')
  expect(creations).toHaveLength(1)
  expect(state.orders).toHaveLength(0)
  expect(state.writes.filter(call => call.path === '/checkout/quote')).toHaveLength(2)
  await submit.click()
  await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
  await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
  expect(creations).toHaveLength(2)
  expect(creations[0].body.confirmation.items[0]).toEqual({ selectedByCustomerId: '11', variantId: '1001', quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 690 })
  expect(creations[1].body.confirmation).toEqual({ groupVersion: null, items: [{ selectedByCustomerId: '11', variantId: '1001', quantity: 1, unitPriceCents: 790, payableUnitPriceCents: 790 }], money: { itemsAmountCents: 790, discountCents: 0, deliveryFeeCents: 200, totalCents: 990 } })
  expect(creations[1].submissionKey).toMatch(/^[0-9a-f-]{36}$/)
  expect(creations[1].submissionKey).not.toBe(creations[0].submissionKey)
  expect(state.orders).toHaveLength(1)
})

test('an uncertain payment creation reads the existing payment before allowing another payment attempt', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder())
  const calls: string[] = []
  let creations = 0
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  page.on('request', request => {
    const path = new URL(request.url()).pathname
    if (path.endsWith('/orders/301') || path.endsWith('/orders/301/payments') || path.endsWith('/payments/701')) calls.push(request.method() + ' ' + path)
  })
  await page.route('**/api/v1/app/orders/301/payments', async route => {
    creations++
    state.orders[0].latestPaymentId = '701'
    await route.fulfill({ status: 504, contentType: 'application/json', body: JSON.stringify(result(null, 50301, '支付请求结果待确认')) })
  })
  await page.route('**/api/v1/app/payments/701', async route => {
    await pending
    state.orders[0].allowedActions = ['cancel']
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '701', orderId: '301', scene: 'wechat_h5', status: 'processing', requestedAmountCents: 890, receivedAmountCents: null, succeededAt: null, expiresAt: paymentExpiresAt, isAcceptedForOrder: false, canStartNewPayment: false })) })
  })
  await page.goto('/#/pages/order/detail?id=301')
  const pay = page.getByRole('button', { name: '去支付', exact: true })
  await expect(pay).toBeEnabled()
  calls.length = 0
  await pay.click()
  await page.getByRole('dialog', { name: '选择支付方式', exact: true }).getByRole('radio', { name: '微信支付', exact: true }).click()
  await expect.poll(() => calls.includes('GET /api/v1/app/payments/701')).toBe(true)
  await expect(pay).toBeDisabled()
  release()
  await expect(page.locator('.info-row').filter({ hasText: '支付状态' }).getByText('未付款', { exact: true })).toBeVisible()
  await expect(pay).toHaveCount(0)
  expect(calls.slice(0, 3)).toEqual(['POST /api/v1/app/orders/301/payments', 'GET /api/v1/app/orders/301', 'GET /api/v1/app/payments/701'])
  expect(creations).toBe(1)
  await expect(page.getByText('支付成功', { exact: true })).toHaveCount(0)
})

test('a processing payment without launch parameters polls until the server confirms payment', async ({ page }) => {
  await page.clock.install()
  const state = await installApi(page)
  state.orders.push(makeOrder())
  let creations = 0
  let checks = 0
  let settled = false
  await page.route('**/api/v1/app/orders/301/payments', async route => {
    creations++
    state.orders[0].latestPaymentId = '701'
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ paymentId: '701', orderId: '301', status: 'processing', scene: 'wechat_h5', amountCents: 890, expiresAt: paymentExpiresAt, launch: null })) })
  })
  await page.route('**/api/v1/app/payments/701', async route => {
    checks++
    if (settled) Object.assign(state.orders[0], { lifecycleStatus: 'processing', displayStatus: 'preparing', paymentStatus: 'paid', deliveryStatus: 'preparing', receivedAmountCents: 890, paidAt: now, allowedActions: ['request_refund'] })
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '701', orderId: '301', scene: 'wechat_h5', status: settled ? 'succeeded' : 'processing', requestedAmountCents: 890, receivedAmountCents: settled ? 890 : null, succeededAt: settled ? now : null, expiresAt: paymentExpiresAt, isAcceptedForOrder: settled, canStartNewPayment: false })) })
  })
  await page.goto('/#/pages/order/detail?id=301')
  const pay = page.getByRole('button', { name: '去支付', exact: true })
  await chooseOrderPayment(page)
  await expect(page.getByText('支付结果确认中', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '取消订单', exact: true })).toHaveCount(0)
  await page.screenshot({ path: test.info().outputPath('order-confirming.png'), fullPage: true })
  await expect(pay).toHaveCount(0)
  await expect(page.locator('uni-toast')).not.toBeVisible()
  const initialChecks = checks
  expect(initialChecks).toBeGreaterThan(0)
  settled = true
  await page.clock.fastForward(10001)
  await expect.poll(() => checks).toBeGreaterThan(initialChecks)
  await expect(page.locator('.info-row').filter({ hasText: '支付状态' }).getByText('已付款', { exact: true })).toBeVisible()
  await expect(pay).toHaveCount(0)
  expect(creations).toBe(1)
})

for (const outcome of ['quote', 'existing_order'] as const) {
  test(`a group version conflict refreshes the group and resolves to ${outcome}`, async ({ page }) => {
    const state = await installApi(page)
    state.group = makeGroup({
      memberCount: 2,
      members: [{ customerId: '11', nickname: '阿眠同学', isHost: true, joinedAt: now }, { customerId: '12', nickname: '室友', isHost: false, joinedAt: now }],
      items: ['11', '12'].map((customerId, index) => ({ memberId: String(601 + index), selectedByCustomerId: customerId, selectedByNickname: customerId === '11' ? '阿眠同学' : '室友', variantId: '1001', productName: '咔滋原切薯片', variantName: '海盐味 · 65g', coverImageUrl: products[0].coverImageUrl, quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 590, availableQuantity: 20, availability: 'available' })),
      money: { itemsAmountCents: 1380, discountCents: 200, deliveryFeeCents: 200, totalCents: 1380 },
      allowedActions: ['invite', 'edit_own_items', 'cancel', 'checkout'],
    })
    const creations: { submissionKey: string; body: CreateOrderBody }[] = []
    await page.route('**/api/v1/app/orders', async route => {
      if (route.request().method() !== 'POST') return route.fallback()
      creations.push({ submissionKey: route.request().headers()['idempotency-key'], body: route.request().postDataJSON() })
      if (creations.length > 1) return route.fallback()
      state.group!.version = '2'
      if (outcome === 'quote') {
        state.group!.items[1].quantity = 2
        state.group!.money = { itemsAmountCents: 2070, discountCents: 300, deliveryFeeCents: 200, totalCents: 1970 }
      } else {
        state.group!.status = 'locked'
        state.group!.orderId = '301'
        state.group!.allowedActions = ['view_order']
        state.orders.push(makeOrder({ groupId: '501', money: { itemsAmountCents: 1380, discountCents: 200, deliveryFeeCents: 200, totalCents: 1380 }, items: state.group!.items.map((item, index) => ({ id: String(401 + index), selectedByCustomerId: item.selectedByCustomerId, selectedByNickname: item.selectedByNickname, variantId: item.variantId, productName: item.productName, variantName: item.variantName, coverImageUrl: item.coverImageUrl, quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 590, lineAmountCents: 690, lineDiscountCents: 100, linePayableCents: 590 })) }))
      }
      await route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify(result(null, 40903, '拼单清单已更新，请重新确认')) })
    })
    await page.goto('/#/pages/group/index?id=501')
    await page.getByRole('button', { name: '确认拼单 · 去结算', exact: true }).click()
    await expect(page.locator('.total-price')).toHaveText('¥13.8')
    const readsBefore = state.requests.filter(call => call.path === '/groups/501').length
    const submit = page.getByRole('button', { name: '提交订单', exact: true })
    await submit.click()
    await expect.poll(() => state.requests.filter(call => call.path === '/groups/501').length).toBeGreaterThan(readsBefore)
    if (outcome === 'existing_order') {
      await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
      await expect(page).toHaveURL(/order\/detail\?id=301$/)
      expect(creations).toHaveLength(1)
      expect(state.orders).toHaveLength(1)
      return
    }
    await expect(page.locator('.total-price')).toHaveText('¥19.7')
    await expect(submit).toBeEnabled()
    expect(creations).toHaveLength(1)
    expect(state.writes.filter(call => call.path === '/checkout/quote')).toHaveLength(2)
    await submit.click()
    await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
    await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
    expect(creations).toHaveLength(2)
    expect(creations[1].submissionKey).not.toBe(creations[0].submissionKey)
    expect(creations[1].body.confirmation).toEqual({ groupVersion: '2', items: [{ selectedByCustomerId: '11', variantId: '1001', quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 590 }, { selectedByCustomerId: '12', variantId: '1001', quantity: 2, unitPriceCents: 690, payableUnitPriceCents: 590 }], money: { itemsAmountCents: 2070, discountCents: 300, deliveryFeeCents: 200, totalCents: 1970 } })
  })
}

test('order detail uses a live deadline and a single payment entry on narrow screens', async ({ page }) => {
  const clockTime = Date.now()
  await page.clock.install({ time: new Date(clockTime) })
  await page.clock.pauseAt(new Date(clockTime))
  const state = await installApi(page)
  const deadline = new Date(clockTime + 61000).toISOString()
  state.shop.paymentScenes = ['wechat_h5', 'alipay_wap']
  state.orders.push(makeOrder({ paymentExpiresAt: deadline, orderNo: 'QKD-20261130-VERY-LONG-ORDER-NUMBER-301', deliveryAddress: { buildingName: '南苑学生公寓六号楼很长的地址名称', room: '302', recipientName: '张同学', recipientPhone: '13800000000' } }))
  await page.setViewportSize({ width: 320, height: 740 })
  await page.goto('/#/pages/order/detail?id=301')
  await expect(page.getByText('等待付款', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '去支付', exact: true })).toBeEnabled()
  await expect(page.locator('.order-countdown')).toContainText('01:01')
  await page.clock.fastForward(2000)
  await expect(page.locator('.order-countdown')).toContainText('00:59')
  await expect(page.getByText('张同学')).toBeVisible()
  await expect(page.getByText('138****0000')).toBeVisible()
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
  await page.screenshot({ path: test.info().outputPath('order-unpaid-320.png'), fullPage: true })
  await page.getByRole('button', { name: '去支付', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '选择支付方式', exact: true })
  await expect(sheet.locator('.payment-choice-amount')).toHaveText('¥8.90')
  await expect(sheet.getByRole('radio', { name: '微信支付', exact: true })).toHaveAttribute('aria-checked', 'true')
  expect(state.writes).toHaveLength(0)
  await sheet.getByRole('button', { name: '关闭支付方式选择', exact: true }).click()
  await page.clock.fastForward(60000)
  await expect(page.getByRole('button', { name: '去支付', exact: true })).toHaveCount(0)
  await expect(page.getByText('付款时间已截止', { exact: true })).toBeVisible()
  expect(state.writes).toHaveLength(0)
})

test('paid order detail shows preparation, exact received money and recorded payment method', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder({ lifecycleStatus: 'processing', displayStatus: 'preparing', paymentStatus: 'paid', deliveryStatus: 'preparing', receivedAmountCents: 890, paidAt: now, latestPaymentId: '701', allowedActions: ['request_refund', 'contact_support'] }))
  await page.route('**/api/v1/app/payments/701', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '701', orderId: '301', scene: 'alipay_wap', status: 'succeeded', requestedAmountCents: 890, receivedAmountCents: 890, succeededAt: now, expiresAt: paymentExpiresAt, isAcceptedForOrder: true, canStartNewPayment: false })) }))
  await page.goto('/#/pages/order/detail?id=301')
  await expect(page.getByText('商家备货中', { exact: true })).toBeVisible()
  await expect(page.getByText('付款成功，正在为你准备商品', { exact: true })).toBeVisible()
  await expect(page.locator('.received-amount')).toHaveText('¥8.90')
  await expect(page.getByText('支付宝支付', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '去支付', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '取消订单', exact: true })).toHaveCount(0)
  await expect(page.getByRole('button', { name: '申请退款', exact: true })).toBeVisible()
  await page.screenshot({ path: test.info().outputPath('order-preparing.png'), fullPage: true })
  await page.setViewportSize({ width: 320, height: 740 })
  await page.reload()
  await expect(page.getByRole('button', { name: '申请退款', exact: true })).toBeVisible()
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320)
  const refundButton = page.getByRole('button', { name: '申请退款', exact: true })
  await refundButton.scrollIntoViewIfNeeded()
  await page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight))
  const buttonBounds = (await refundButton.boundingBox())!
  const dockBounds = (await page.locator('.page-dock').boundingBox())!
  expect(buttonBounds.y + buttonBounds.height).toBeLessThanOrEqual(dockBounds.y)
  await page.screenshot({ path: test.info().outputPath('order-preparing-bottom-320.png') })
})

test('group members and closed orders never receive payer controls', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder({ isPayer: false, groupId: '501', deliveryAddress: { buildingName: '南苑 6 栋', room: '302', recipientName: null, recipientPhone: null }, allowedActions: ['contact_support'] }))
  await page.goto('/#/pages/order/detail?id=301')
  await expect(page.getByText('等待发起人付款', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '去支付', exact: true })).toHaveCount(0)
  state.orders[0] = makeOrder({ lifecycleStatus: 'closed', displayStatus: 'closed', closeReason: '支付超时', closedAt: now, allowedActions: ['contact_support'] })
  await page.reload()
  await expect(page.getByText('订单已关闭', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: '去支付', exact: true })).toHaveCount(0)
  await expect(page.locator('.order-countdown')).toHaveCount(0)
})

test('a duplicate refund response reads and displays the existing application', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder({ lifecycleStatus: 'processing', displayStatus: 'preparing', paymentStatus: 'paid', deliveryStatus: 'preparing', receivedAmountCents: 890, paidAt: now, latestPaymentId: '701', allowedActions: ['request_refund'] }))
  let creations = 0
  await page.route('**/api/v1/app/payments/701', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '701', orderId: '301', scene: 'wechat_h5', status: 'succeeded', requestedAmountCents: 890, receivedAmountCents: 890, succeededAt: now, expiresAt: paymentExpiresAt, isAcceptedForOrder: true, canStartNewPayment: false })) }))
  await page.route('**/api/v1/app/orders/301/refund-requests', async route => {
    creations++
    Object.assign(state.orders[0], { displayStatus: 'refund_review', refundStatus: 'in_review', refunds: [{ id: '801', source: 'customer', amountCents: 890, status: 'pending_review', createdAt: now }], allowedActions: [] })
    await route.fulfill({ status: 409, contentType: 'application/json', body: JSON.stringify(result(null, 40908, '已有退款申请，请查看处理进度')) })
  })
  await page.route('**/api/v1/app/refund-requests/801', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ id: '801', orderId: '301', source: 'customer', reason: '商品包装损坏', amountCents: 890, refundedAmountCents: 0, status: 'pending_review', statusMessage: '申请已提交，等待人工审核', reviewNote: null, createdAt: now, reviewedAt: null, transactions: [] })) }))
  await page.goto('/#/pages/order/detail?id=301')
  await page.locator('[aria-label="退款原因"] textarea').fill('商品包装损坏')
  await page.getByRole('button', { name: '申请退款', exact: true }).click()
  await expect(page.getByText('退款进度 · 待审核', { exact: true })).toBeVisible()
  await expect(page.locator('.panel').getByText('申请已提交，等待人工审核', { exact: true })).toBeVisible()
  await expect(page.getByText(/已退款 ¥0(?:\D|$)/)).toBeVisible()
  await expect(page.getByRole('button', { name: '申请退款', exact: true })).toHaveCount(0)
  expect(creations).toBe(1)
})
