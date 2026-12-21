import { expect, test, type Page } from '@playwright/test'
import { installApi, makeGroup, products, result } from './fixtures/api'

const summary = (id: string, status = 'open', overrides = {}) => ({
  id, status, isHost: true, hostNickname: '阿眠', buildingName: '南苑 6 栋', room: '302',
  minMembers: 3, maxMembers: 4, memberCount: 2,
  expiresAt: new Date(Date.now() + 765000).toISOString(), createdAt: new Date().toISOString(),
  orderId: null, itemCount: 2,
  previewImageUrls: products.map(item => item.coverImageUrl),
  money: status === 'open' ? { itemsAmountCents: 1680, discountCents: 200, deliveryFeeCents: 200, totalCents: 1680 } : null,
  ...overrides,
})

async function listApi(page: Page, current = [summary('501')], history = [summary('502', 'cancelled'), summary('503', 'expired')]) {
  await page.route('**/api/v1/app/groups?*', async route => {
    const query = new URL(route.request().url()).searchParams
    const items = query.get('scope') === 'history' ? history : current
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ items, page: 1, pageSize: 20, total: items.length })) })
  })
}

test('group entrance reads real lists, shows calculated progress, and opens the selected group', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  await listApi(page)
  await page.goto('/#/pages/group/index')
  const current = page.locator('.current .group-summary-card').first()
  await expect(current).toContainText('还差 1 人')
  await expect(current).toContainText('¥4.20')
  await expect(current).toContainText('78%')
  await expect(current.locator('.group-countdown')).toBeVisible()
  const history = page.locator('.group-summary-card.is-history')
  await expect(history).toHaveCount(2)
  await expect(history.locator('.group-countdown')).toHaveCount(0)
  await expect(history.first().getByText('已取消', { exact: true })).toHaveCount(1)
  expect(state.requests.filter(call => call.path === '/account/addresses')).toEqual([])
  await page.screenshot({ path: test.info().outputPath('group-hub-390.png'), fullPage: true })
  await current.getByRole('button', { name: '查看拼单', exact: true }).click()
  await expect(page).toHaveURL(/group\/detail\?id=501/)
  await expect(page.getByText('一个寝室，一起快乐', { exact: true })).toBeVisible()
})

test('profile offers direct access to current and historical groups', async ({ page }) => {
  await installApi(page)
  await listApi(page)
  await page.goto('/#/pages/profile/index')
  await page.getByRole('button', { name: /宿舍拼单.*查看当前和历史拼单/ }).click()
  await expect(page).toHaveURL(/pages\/group\/index/)
  await expect(page.locator('.current .group-summary-card')).toHaveCount(1)
  await expect(page.locator('.history .group-summary-card')).toHaveCount(2)
})

test('entering a code previews it without joining, and restarting a historical group only opens creation', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  await listApi(page)
  await page.goto('/#/pages/group/index')
  await page.locator('[aria-label="拼单口令"] input').fill('x'.repeat(32))
  await page.getByRole('button', { name: '查看', exact: true }).click()
  await expect(page.getByText('室友 邀请你加入 南苑 6 栋 的拼单')).toBeVisible()
  expect(state.writes.filter(call => call.path.endsWith('/join'))).toEqual([])
  await page.getByRole('button', { name: '加入拼单', exact: true }).click()
  await expect(page.getByText('一个寝室，一起快乐', { exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path.endsWith('/join'))).toHaveLength(1)
  await page.goto('/#/pages/group/index')
  await page.locator('.is-history').first().getByRole('button', { name: '重新发起', exact: true }).click()
  await expect(page.getByRole('heading', { name: '发起拼单', exact: true })).toBeVisible()
  expect(state.writes.filter(call => call.path === '/groups')).toEqual([])
})

test('empty and failed lists use the shared empty state with no inline error or retry', async ({ page }) => {
  await installApi(page)
  await listApi(page, [], [])
  await page.goto('/#/pages/group/index')
  await expect(page.getByText('暂无当前拼单', { exact: true })).toBeVisible()
  await expect(page.getByText('暂无历史拼单', { exact: true })).toBeVisible()
  await page.route('**/api/v1/app/groups?*', route => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify(result(null, 50301, '拼单服务暂不可用')) }))
  await page.reload()
  await expect(page.locator('uni-toast')).toContainText('拼单服务暂不可用')
  await expect(page.getByText('暂无当前拼单', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: /重试/ })).toHaveCount(0)
})

test('anonymous entrance allows invitation preview without reading private lists', async ({ page }) => {
  const state = await installApi(page, false)
  await page.goto('/#/pages/group/index')
  await expect(page.getByText('登录后查看我的拼单', { exact: true })).toBeVisible()
  expect(state.requests.filter(call => call.path === '/groups' || call.path === '/account/addresses')).toEqual([])
  await expect(page.getByRole('button', { name: '发起拼单', exact: true })).toBeVisible()
})

test('current pagination appends its next page independently of history', async ({ page }) => {
  await installApi(page)
  const groups = Array.from({ length: 21 }, (_, i) => summary(String(501 + i)))
  const reads: string[] = []
  await page.route('**/api/v1/app/groups?*', async route => {
    const query = new URL(route.request().url()).searchParams
    const scope = query.get('scope')!
    const number = Number(query.get('page'))
    reads.push(scope + ':' + number)
    const items = scope === 'current' ? groups.slice((number - 1) * 20, number * 20) : [summary('800', 'cancelled')]
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ items, page: number, pageSize: 20, total: scope === 'current' ? groups.length : 1 })) })
  })
  await page.goto('/#/pages/group/index')
  await expect(page.locator('.current .group-summary-card')).toHaveCount(20)
  await page.getByRole('button', { name: '查看更多当前拼单', exact: true }).click()
  await expect(page.locator('.current .group-summary-card')).toHaveCount(21)
  await expect(page.locator('.history .group-summary-card')).toHaveCount(1)
  await expect(page.getByRole('button', { name: '查看更多当前拼单', exact: true })).toHaveCount(0)
  expect(reads).toContain('current:2')
  expect(reads).not.toContain('history:2')
  const restart = page.locator('.history').getByRole('button', { name: '重新发起', exact: true })
  await restart.scrollIntoViewIfNeeded()
  const bounds = await restart.boundingBox()
  const dock = await page.locator('.hub-footer').boundingBox()
  expect(bounds!.y + bounds!.height).toBeLessThanOrEqual(dock!.y)
})

test('polling moves a cancelled group into history and removes its countdown', async ({ page }) => {
  await page.clock.install()
  await installApi(page)
  const current = [summary('501')]
  const history = [summary('502', 'expired')]
  await listApi(page, current, history)
  await page.goto('/#/pages/group/index')
  await expect(page.locator('.current .group-countdown')).toHaveCount(1)
  history.unshift({ ...current[0]!, status: 'cancelled', money: null })
  current.splice(0)
  await page.clock.runFor(5100)
  await expect(page.getByText('暂无当前拼单', { exact: true })).toBeVisible()
  await expect(page.locator('.history .group-summary-card')).toHaveCount(2)
  await expect(page.locator('.history .group-summary-card').first()).toContainText('已取消')
  await expect(page.locator('.group-countdown')).toHaveCount(0)
})

test('polling continues after one transient list failure', async ({ page }) => {
  await page.clock.install()
  await installApi(page)
  let currentReads = 0
  await page.route('**/api/v1/app/groups?*', async route => {
    const history = new URL(route.request().url()).searchParams.get('scope') === 'history'
    if (!history && ++currentReads === 2) {
      await route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify(result(null, 50301, '拼单服务暂不可用')) })
      return
    }
    const items = history ? [] : [summary('501', 'open', { memberCount: currentReads >= 3 ? 3 : 2 })]
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ items, page: 1, pageSize: 20, total: items.length })) })
  })
  await page.goto('/#/pages/group/index')
  await expect(page.locator('.current .group-summary-card')).toContainText('还差 1 人')
  await page.clock.runFor(5100)
  await expect.poll(() => currentReads).toBe(2)
  await expect(page.locator('uni-toast')).toContainText('拼单服务暂不可用')
  await page.clock.runFor(5100)
  await expect(page.locator('.current .group-summary-card')).toContainText('人数已满足')
})

test('background refreshing cannot overwrite a newly loaded current page', async ({ page }) => {
  await page.clock.install()
  await installApi(page)
  const groups = Array.from({ length: 21 }, (_, i) => summary(String(501 + i)))
  let refreshStarted = false
  let firstPageReads = 0
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/groups?*', async route => {
    const query = new URL(route.request().url()).searchParams
    const history = query.get('scope') === 'history'
    const number = Number(query.get('page'))
    if (!history && number === 1 && ++firstPageReads === 2) { refreshStarted = true; await pending }
    const items = history ? [] : groups.slice((number - 1) * 20, number * 20)
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ items, page: number, pageSize: 20, total: history ? 0 : groups.length })) })
  })
  await page.goto('/#/pages/group/index')
  await expect(page.locator('.current .group-summary-card')).toHaveCount(20)
  await page.clock.runFor(5100)
  await expect.poll(() => refreshStarted).toBe(true)
  const more = page.getByRole('button', { name: '查看更多当前拼单', exact: true })
  try { await expect(more).toBeDisabled() } finally { release() }
  await expect(more).toBeEnabled()
  await more.click()
  await expect(page.locator('.current .group-summary-card')).toHaveCount(21)
})

test('a group ending during history pagination is refreshed into history afterwards', async ({ page }) => {
  await page.clock.install()
  await installApi(page)
  const current = [summary('501')]
  const history = Array.from({ length: 21 }, (_, i) => summary(String(801 + i), 'expired'))
  let paging = false
  let release!: () => void
  const pending = new Promise<void>(resolve => { release = resolve })
  await page.route('**/api/v1/app/groups?*', async route => {
    const query = new URL(route.request().url()).searchParams
    const isHistory = query.get('scope') === 'history'
    const number = Number(query.get('page'))
    const source = isHistory ? history : current
    const items = source.slice((number - 1) * 20, number * 20)
    const total = source.length
    if (isHistory && number === 2) { paging = true; await pending }
    await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result({ items, page: number, pageSize: 20, total })) })
  })
  await page.goto('/#/pages/group/index')
  await expect(page.locator('.history .group-summary-card')).toHaveCount(20)
  const click = page.getByRole('button', { name: '查看更多历史拼单', exact: true }).click()
  await expect.poll(() => paging).toBe(true)
  history.unshift({ ...current[0]!, status: 'cancelled', money: null })
  current.splice(0)
  try {
    await page.clock.runFor(5100)
    await expect(page.getByText('暂无当前拼单', { exact: true })).toBeVisible()
  } finally { release() }
  await click
  await expect(page.locator('.history .group-summary-card').first()).toContainText('已取消')
})

for (const width of [320, 390, 560]) {
  test(`group entrance has no horizontal overflow at ${width}px and keeps ended groups free of countdowns`, async ({ page }) => {
    await installApi(page)
    await listApi(page, [summary('501', 'open', { buildingName: '一所大学名称很长的宿舍园区研究生公寓十二栋', room: 'A-302', money: null })])
    await page.setViewportSize({ width, height: 844 })
    await page.goto('/#/pages/group/index')
    await expect(page.locator('.group-summary-card')).toHaveCount(3)
    await expect(page.locator('.free-delivery-progress')).toHaveCount(0)
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true)
    await expect(page.locator('.is-history .group-countdown')).toHaveCount(0)
    await page.screenshot({ path: test.info().outputPath(`group-hub-long-${width}.png`), fullPage: true })
  })
}
