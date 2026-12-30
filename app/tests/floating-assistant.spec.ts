import { expect, test, type Locator, type Page } from '@playwright/test'
import { installApi, makeGroup, makeOrder } from './fixtures/api'

const runtimeErrors = new WeakMap<Page, string[]>()
test.beforeEach(async ({ page }) => {
  const errors: string[] = []
  runtimeErrors.set(page, errors)
  page.on('pageerror', error => errors.push(error.message))
  page.on('console', message => { if (message.type() === 'error' && /TypeError|ReferenceError/.test(message.text())) errors.push(message.text()) })
})
test.afterEach(async ({ page }) => { expect(runtimeErrors.get(page)).toEqual([]) })

async function touchDrag(page: Page, handle: Locator, dx: number, dy: number) {
  await handle.click({ trial: true })
  const box = (await handle.boundingBox())!
  const protocol = await page.context().newCDPSession(page)
  try {
    const start = { x: box.x + box.width / 2, y: box.y + box.height / 2 }
    await protocol.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [start] })
    await protocol.send('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [{ x: start.x + dx, y: start.y + dy }] })
    await protocol.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] })
  } finally { await protocol.detach() }
}

test('the floating mascot appears across all page shells and does not block payment controls', async ({ page }) => {
  const state = await installApi(page)
  state.group = makeGroup()
  state.orders.push(makeOrder())
  const routes = ['home/index', 'category/index', 'product/index?id=101', 'cart/index',
    'profile/index', 'group/index', 'group/detail?id=501', 'group/create', 'group/invite?id=501',
    'order/index', 'order/detail?id=301', 'address/index', 'address/edit', 'settings/index',
    'checkout/index', 'auth/login', 'auth/register']
  for (const route of routes) {
    await page.goto('/#/pages/' + route)
    await expect(page.getByRole('button', { name: '小袋助手，可拖动', exact: true })).toBeVisible()
    await expect(page.locator('.floating-assistant')).toHaveCount(1)
  }
  await page.goto('/#/pages/order/detail?id=301')
  await page.getByRole('button', { name: '去支付', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '选择支付方式', exact: true })
  await expect(sheet).toBeVisible()
  await sheet.getByRole('button', { name: '关闭支付方式选择', exact: true }).click()
  await expect(sheet).toHaveCount(0)
})

test('touch dragging snaps, persists across navigation and reload, and never activates on release', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/home/index')
  const handle = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await expect(handle).toBeVisible()
  await touchDrag(page, handle, -260, -230)
  const floater = page.locator('.floating-assistant')
  await expect(floater).toHaveClass(/is-left/)
  await expect(page.locator('.is-waving')).toHaveCount(0)
  await expect.poll(async () => Math.round((await floater.boundingBox())!.x)).toBe(12)
  const previous = (await floater.boundingBox())!
  await page.getByRole('button', { name: '分类', exact: true }).click()
  await expect(page).toHaveURL(/category\/index/)
  await expect(floater).toHaveClass(/is-left/)
  await expect.poll(async () => Math.round((await floater.boundingBox())!.y)).toBe(Math.round(previous.y))
  await page.reload()
  await expect(floater).toHaveClass(/is-left/)
  await expect.poll(async () => Math.round((await floater.boundingBox())!.y)).toBe(Math.round(previous.y))
  await page.screenshot({ path: test.info().outputPath('assistant-left.png') })
})

test('old collapsed preferences keep the mascot visible; clicking opens the assistant sheet', async ({ page }) => {
  const state = await installApi(page)
  await page.addInitScript(() => {
    localStorage.setItem('dorm-pocket:assistant-position:v1', JSON.stringify({ type: 'object', data: { version: 1, edge: 'left', ratio: 0.5, collapsed: true } }))
  })
  await page.goto('/#/pages/home/index')
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await expect(sheet).toHaveCount(0)
  await expect(page.locator('.floating-assistant')).toHaveClass(/is-left/)
  await expect(page.locator('.floating-assistant [role="button"]')).toHaveCount(1)
  await expect(page.getByRole('button', { name: /收起小袋助手|展开小袋助手/ })).toHaveCount(0)
  await page.getByRole('button', { name: '我的', exact: true }).click()
  await expect(page.getByRole('button', { name: '小袋助手，可拖动', exact: true })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('button', { name: '小袋助手，可拖动', exact: true })).toBeVisible()
  expect(state.requests.filter(call => /ai|chat|assistant/.test(call.path) && call.path !== '/assistant/events')).toHaveLength(0)
  expect(state.requests.filter(call => call.path === '/assistant/events')).toHaveLength(1)
})

test('viewport changes keep the mascot in the page column and above the footer', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/home/index')
  const floater = page.locator('.floating-assistant')
  await expect(floater).toBeVisible()
  for (const size of [{ width: 320, height: 568 }, { width: 844, height: 390 }, { width: 1200, height: 800 }]) {
    await page.setViewportSize(size)
    await expect.poll(async () => {
      const box = (await floater.boundingBox())!
      const footer = (await page.locator('.page-dock').boundingBox())!
      const columnLeft = (size.width - Math.min(size.width, 560)) / 2
      return box.x >= columnLeft && box.x + box.width <= size.width - columnLeft &&
        box.y >= 0 && box.y + box.height <= Math.min(footer.y, size.height)
    }).toBe(true)
  }
  await page.screenshot({ path: test.info().outputPath('assistant-wide.png') })
})

test('back navigation restores one active mascot and mouse dragging does not become a click', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '咔滋原切薯片', exact: true }).click()
  await expect(page).toHaveURL(/product\/index\?id=101/)
  const handle = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await handle.click({ trial: true })
  const box = (await handle.boundingBox())!
  await page.mouse.move(box.x + 32, box.y + 32)
  await page.mouse.down()
  await page.mouse.move(48, 180, { steps: 8 })
  await page.mouse.up()
  await expect(page.locator('.floating-assistant:visible')).toHaveClass(/is-left/)
  await expect(page.locator('.is-waving')).toHaveCount(0)
  await page.getByRole('button', { name: '返回', exact: true }).click()
  await expect(page).toHaveURL(/category\/index/)
  await expect(page.locator('.floating-assistant:visible')).toHaveCount(1)
  await expect(page.locator('.floating-assistant:visible')).toHaveClass(/is-left/)
})

test('the mascot rises above an opened keyboard and returns afterwards', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/home/index')
  const floater = page.locator('.floating-assistant')
  await expect(floater).toBeVisible()
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).click({ trial: true })
  const previous = (await floater.boundingBox())!
  await page.evaluate(() => {
    Object.defineProperty(window.visualViewport!, 'height', { configurable: true, value: 420 })
    window.visualViewport!.dispatchEvent(new Event('resize'))
  })
  await expect.poll(async () => { const box = (await floater.boundingBox())!; return box.y + box.height <= 420 }).toBe(true)
  await page.evaluate(() => {
    Reflect.deleteProperty(window.visualViewport!, 'height')
    window.visualViewport!.dispatchEvent(new Event('resize'))
  })
  await expect.poll(async () => Math.round((await floater.boundingBox())!.y)).toBe(Math.round(previous.y))
})

test('thought dots lead into a readable bubble, then fade; dragging and page changes respect the cooldown', async ({ page }) => {
  const state = await installApi(page)
  await page.goto('/#/pages/category/index')
  const handle = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await handle.click({ trial: true })
  await page.clock.install()
  await page.clock.fastForward(1600)
  const thought = page.locator('.assistant-thought')
  await expect(thought).toBeVisible()
  await expect(thought.getByText('问问我', { exact: true })).toBeVisible()
  await expect(thought.locator('image, uni-image')).toHaveCount(3)
  const bubble = (await thought.boundingBox())!
  expect(bubble.x).toBeGreaterThanOrEqual(0)
  expect(bubble.x + bubble.width).toBeLessThanOrEqual(390)
  await page.screenshot({ path: test.info().outputPath('assistant-thought-right.png') })
  await page.clock.fastForward(4000)
  await expect(thought).toHaveCount(0)
  await page.clock.fastForward(60000)
  await expect(thought).toBeVisible()
  await touchDrag(page, handle, -280, -180)
  await expect(thought).toHaveCount(0)
  await page.getByRole('button', { name: '我的', exact: true }).click()
  await page.clock.fastForward(1800)
  await expect(page.locator('.assistant-thought:visible')).toHaveCount(0)
  await page.clock.fastForward(60000)
  const leftThought = page.locator('.assistant-thought:visible')
  await expect(leftThought).toBeVisible()
  await expect(page.locator('.floating-assistant:visible')).toHaveClass(/is-left/)
  const leftBox = (await leftThought.boundingBox())!
  expect(leftBox.x).toBeGreaterThanOrEqual(0)
  expect(leftBox.x + leftBox.width).toBeLessThanOrEqual(390)
  await page.screenshot({ path: test.info().outputPath('assistant-thought-left.png') })
  await leftThought.getByRole('button', { name: '问问小袋助手', exact: true }).click()
  await expect(leftThought).toHaveCount(0)
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await expect(sheet).toHaveCount(0)
  expect(state.requests.filter(call => /ai|chat|assistant/.test(call.path) && call.path !== '/assistant/events')).toHaveLength(0)
  expect(state.requests.find(call => call.path === '/assistant/events')?.data).toMatchObject({ eventName: 'assistant_open', source: 'bubble' })
})

test('thought prompts stay static with reduced motion and hide for keyboard or insufficient headroom', async ({ page }) => {
  await installApi(page)
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/#/pages/category/index')
  const handle = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await handle.click({ trial: true })
  await page.clock.install()
  await page.clock.fastForward(1600)
  const thought = page.locator('.assistant-thought')
  await expect(thought).toBeVisible()
  expect(await page.locator('.thought-bubble').evaluate(element => getComputedStyle(element).animationName)).toBe('none')
  await page.evaluate(() => {
    Object.defineProperty(window.visualViewport!, 'height', { configurable: true, value: 420 })
    window.visualViewport!.dispatchEvent(new Event('resize'))
  })
  await expect(thought).toHaveCount(0)
  await page.clock.fastForward(61000)
  await expect(thought).toHaveCount(0)
  await page.evaluate(() => {
    Reflect.deleteProperty(window.visualViewport!, 'height')
    window.visualViewport!.dispatchEvent(new Event('resize'))
  })
  await touchDrag(page, handle, 0, -800)
  await page.clock.fastForward(61000)
  await expect(thought).toHaveCount(0)
  await expect(handle).toBeVisible()
})
