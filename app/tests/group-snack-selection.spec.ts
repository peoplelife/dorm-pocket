import { expect, test } from '@playwright/test'
import type { Route } from '@playwright/test'
import { installApi, makeGroup, now, products, result } from './fixtures/api'

test('group snack picker loads categories and applies search, category, and sales sorting', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 884 })
  const state = await installApi(page)
  state.group = makeGroup()

  await page.goto('/#/pages/group/detail?id=501')
  await page.getByRole('button', { name: '加购我的零食', exact: true }).click()
  await expect(page.getByRole('heading', { name: '加购我的零食', exact: true })).toBeVisible()
  await expect(page.getByText('浓醇可可曲奇', { exact: true })).toBeVisible()
  await expect(page.locator('.category-strip')).toBeVisible()

  const firstSearch = page.waitForRequest(request => new URL(request.url()).searchParams.get('keyword') === '薯片')
  await page.getByRole('searchbox').fill('薯片')
  await firstSearch
  await expect(page.locator('.category-strip')).toHaveCount(0)
  const flavorSearch = page.waitForRequest(request => new URL(request.url()).searchParams.get('keyword') === '海盐味')
  await page.getByRole('searchbox').fill('海盐味')
  await flavorSearch
  await expect(page.getByText('共找到 1 款“海盐味”相关零食')).toBeVisible()
  const salesRequest = page.waitForRequest(request => new URL(request.url()).searchParams.get('sortBy') === 'sales')
  await page.getByRole('button', { name: '销量', exact: true }).click()
  expect(new URL((await salesRequest).url()).searchParams.get('sortBy')).toBe('sales')

  await page.getByRole('button', { name: '清除搜索', exact: true }).click()
  await expect(page.locator('.category-strip')).toBeVisible()
  const categoryRequest = page.waitForRequest(request => new URL(request.url()).searchParams.get('categoryId') === '10')
  await page.getByRole('button', { name: '膨化快乐', exact: true }).click()
  expect(new URL((await categoryRequest).url()).searchParams.get('page')).toBe('1')

  const searchRequest = page.waitForRequest(request => new URL(request.url()).searchParams.get('keyword') === '可可')
  await page.getByRole('searchbox').fill('可可')
  expect(new URL((await searchRequest).url()).searchParams.get('page')).toBe('1')
})

test('group snack picker saves absolute quantities, removes zero quantity, and returns to group detail', async ({ page }) => {
  const state = await installApi(page)
  const product = products[0]
  state.group = makeGroup({
    items: [{
      memberId: '601',
      selectedByCustomerId: '11',
      selectedByNickname: '阿眠同学',
      variantId: '1001',
      productName: product.name,
      variantName: product.variants[0].name,
      coverImageUrl: product.coverImageUrl,
      quantity: 1,
      unitPriceCents: 690,
      payableUnitPriceCents: 590,
      availableQuantity: 20,
      availability: 'available',
    }],
  })

  await page.goto('/#/pages/group/detail?id=501')
  await page.getByRole('button', { name: '加购我的零食', exact: true }).click()
  await expect(page.getByText('已选1件', { exact: false })).toBeVisible()
  await page.getByRole('button', { name: '减少咔滋原切薯片', exact: true }).click()
  await page.getByRole('button', { name: '增加浓醇可可曲奇', exact: true }).click()
  await expect(page.locator('.selection-summary')).toContainText('已选1件 · 合计')
  await expect(page.locator('.selection-summary strong')).toHaveText('¥8.9')

  await page.getByRole('button', { name: '选好了，加入拼单', exact: true }).click()
  await expect(page).toHaveURL(/#\/pages\/group\/detail\?id=501/)
  await expect(page.getByText('浓醇可可曲奇', { exact: true })).toBeVisible()

  expect(state.writes.filter(call => call.path.startsWith('/groups/501/items/')).map(call => ({ path: call.path, quantity: (call.data as { quantity: number }).quantity }))).toEqual([
    { path: '/groups/501/items/1001', quantity: 0 },
    { path: '/groups/501/items/1004', quantity: 1 },
  ])
})

test('group snack picker prevents adding beyond the available stock', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  state.products[0].variants[0].availableQuantity = 1

  await page.goto('/#/pages/group/detail?id=501')
  await page.getByRole('button', { name: '加购我的零食', exact: true }).click()
  await page.getByRole('button', { name: '增加咔滋原切薯片', exact: true }).click()

  await expect(page.locator('.snack-card .stepper .quantity')).toHaveText('1')
  await expect(page.getByRole('button', { name: '增加咔滋原切薯片', exact: true })).toBeDisabled()
})

test('group snack picker associates selected variants by product ID when product names match', async ({ page }) => {
  const state = await installApi(page)
  const product = state.products[0]
  const variant = product.variants[1]
  state.products[1].name = product.name
  state.group = makeGroup({ items: [{
    memberId: '601', selectedByCustomerId: '11', selectedByNickname: '阿眠同学',
    variantId: variant.id, productName: product.name, variantName: variant.name,
    coverImageUrl: product.coverImageUrl, quantity: 1, unitPriceCents: variant.priceCents,
    payableUnitPriceCents: variant.groupPriceCents ?? variant.priceCents,
    availableQuantity: variant.availableQuantity, availability: variant.availability,
  }] })

  await page.goto('/#/pages/group/snacks?id=501')
  await expect(page.locator('.snack-variant').getByText(variant.name, { exact: true })).toBeVisible()
  await page.getByRole('button', { name: '饼干糕点', exact: true }).click()
  await expect(page.locator('.snack-card')).toHaveCount(1)
  await expect(page.locator('.snack-variant').getByText(variant.name, { exact: true })).toHaveCount(0)
  await expect(page.locator('.selection-summary')).toContainText('已选1件')
  await page.getByRole('button', { name: '全部推荐', exact: true }).click()
  await expect(page.locator('.snack-variant').getByText(variant.name, { exact: true })).toBeVisible()
  expect(state.requests.filter(call => call.path === '/variants/batch-query').map(call => call.data)).toEqual([{ variantIds: [variant.id] }])
})

test('group snack picker discards an old response as soon as search changes during debounce', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  let delayed: Route | undefined
  await page.route('**/api/v1/app/products?*', async route => {
    if (new URL(route.request().url()).searchParams.get('keyword') === '薯片') delayed = route
    else await route.fallback()
  })
  await page.goto('/#/pages/group/snacks?id=501')
  await expect(page.locator('.snack-card')).toHaveCount(2)
  const clockTime = Date.now()
  await page.clock.install({ time: new Date(clockTime - 1000) })
  await page.clock.pauseAt(new Date(clockTime))

  await page.getByRole('searchbox').fill('薯片')
  await page.clock.runFor(300)
  await expect.poll(() => !!delayed).toBe(true)
  await page.getByRole('searchbox').fill('可可')
  const oldResponse = page.waitForResponse(response => new URL(response.url()).searchParams.get('keyword') === '薯片')
  const product = state.products[0]
  await delayed!.fulfill({ contentType: 'application/json', body: JSON.stringify(result({
    items: [{ id: product.id, categoryId: product.categoryId, name: product.name, coverImageUrl: product.coverImageUrl, defaultVariant: product.variants[0] }],
    page: 1, pageSize: 20, total: 1,
  })) })
  await (await oldResponse).finished()
  await page.clock.runFor(50)
  await expect(page.locator('.snack-card')).toHaveCount(0)
  await page.clock.runFor(300)
  await expect(page.locator('.snack-name')).toHaveText('浓醇可可曲奇')
})

test('group snack picker does not request a new filter with the previous page number', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  const queries: URLSearchParams[] = []
  await page.route('**/api/v1/app/products?*', async route => {
    const query = new URL(route.request().url()).searchParams
    queries.push(query)
    const source = state.products[0]
    const items = query.get('keyword') ? [] : Array.from({ length: 20 }, (_, index) => ({
      id: String(200 + index), categoryId: source.categoryId, name: '零食' + index, coverImageUrl: source.coverImageUrl,
      defaultVariant: { ...source.variants[0], id: String(2000 + index) },
    }))
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ items, page: Number(query.get('page')), pageSize: 20, total: query.get('keyword') ? 0 : 40 })) })
  })
  await page.goto('/#/pages/group/snacks?id=501')
  await expect(page.locator('.snack-card')).toHaveCount(20)
  await page.getByRole('button', { name: '增加零食0', exact: true }).click()
  const clockTime = Date.now()
  await page.clock.install({ time: new Date(clockTime - 1000) })
  await page.clock.pauseAt(new Date(clockTime))

  await page.getByRole('searchbox').fill('可可')
  await page.locator('.snack-list').evaluate(element => {
    const scroll = element.querySelector('.uni-scroll-view-scrollbar-hidden')!
    scroll.scrollTop = scroll.scrollHeight
    scroll.dispatchEvent(new Event('scroll'))
  })
  await page.clock.runFor(50)
  expect(queries.filter(query => query.get('keyword') === '可可')).toHaveLength(0)
  await page.clock.runFor(300)
  await expect.poll(() => queries.filter(query => query.get('keyword') === '可可').length).toBe(1)
  expect(queries.filter(query => query.get('keyword') === '可可').map(query => query.get('page'))).toEqual(['1'])
  await expect(page.locator('.selection-summary')).toContainText('已选1件')
})
