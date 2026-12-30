import { expect, test } from '@playwright/test'
import { installApi, result, products, paymentExpiresAt } from './fixtures/api'

const conversationId = '11111111-1111-4111-8111-111111111111'
const messageId = '22222222-2222-4222-8222-222222222222'

test('real assistant cards use server quantities and group add submits one atomic CA02 with correlation headers', async ({ page }) => {
  const state = await installApi(page)
  const events: Record<string, unknown>[] = []
  let completeMessage: (() => Promise<void>) | undefined
  await page.route('**/api/v1/app/assistant/events', async route => { events.push(route.request().postDataJSON()); await route.fulfill({ contentType: 'application/json', body: JSON.stringify(result(null)) }) })
  await page.route('**/api/v1/app/assistant/messages/stream', route => { completeMessage = () => route.fulfill({ contentType: 'text/event-stream', body: `event: start\ndata: ${JSON.stringify({ conversationId, messageId })}\n\nevent: delta\ndata: ${JSON.stringify({ text: '按你的口味查询了当前商品。' })}\n\nevent: done\ndata: ${JSON.stringify({ conversationId, messageId, expiresAt: paymentExpiresAt, replyType: 'recommendation', text: '按你的口味查询了当前商品。', recommendation: {
    mode: 'recommend', budgetCents: 3000, budgetBasis: 'items',
    items: products.map((product, index) => ({ productId: product.id, variantId: product.variants[0].id, productName: product.name, variantName: product.variants[0].name, coverImageUrl: product.coverImageUrl, quantity: index ? 1 : 2, unitPriceCents: product.variants[0].priceCents, lineAmountCents: product.variants[0].priceCents * (index ? 1 : 2), availableQuantity: 20, reason: index ? '可可风味' : '海盐咸口' })),
    baseCartItems: [], baseItemsAmountCents: 0, addedItemsAmountCents: 2270, estimatedItemsAmountCents: 2270, estimatedDeliveryFeeCents: 0, estimatedTotalCents: 2270, freeDeliveryThresholdCents: 1900, remainingForFreeDeliveryCents: 0,
  } })}\n\n` }) })
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).tap()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet.locator('.assistant-snack')).toHaveCount(0)
  await sheet.getByRole('textbox').fill('三十元以内推荐咸甜零食')
  await sheet.getByRole('button', { name: '发送', exact: true }).click()
  await expect(sheet.getByText('正在为你挑选零食…', { exact: true })).toBeVisible()
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await expect(sheet).toHaveCount(0)
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).tap()
  await expect(sheet.getByText('正在为你挑选零食…', { exact: true })).toBeVisible()
  await expect.poll(() => !!completeMessage).toBe(true)
  await completeMessage!()
  await expect(sheet.locator('.assistant-snack')).toHaveCount(2)
  await expect(sheet.getByText('¥6.90 × 2', { exact: true })).toBeVisible()
  await expect(sheet.getByText('预计合计 ¥22.70', { exact: true })).toBeVisible()
  await sheet.getByRole('button', { name: '一键加入购物袋', exact: true }).click()
  await expect.poll(() => state.requests.filter(call => call.path === '/cart/items' && call.method === 'POST').length).toBe(1)
  expect(state.cart).toEqual([{ variantId: '1001', quantity: 2, selected: true }, { variantId: '1004', quantity: 1, selected: true }])
  const write = state.requests.find(call => call.path === '/cart/items' && call.method === 'POST')!
  expect(write.headers['x-assistant-message-id']).toBe(messageId)
  expect(write.headers['x-assistant-action']).toBe('group')
  await sheet.getByRole('textbox').fill('还想换个口味')
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).tap()
  await expect(sheet.getByRole('textbox')).toHaveValue('还想换个口味')
  await expect(sheet.locator('.assistant-snack')).toHaveCount(2)
  await expect(sheet.getByRole('textbox')).toBeInViewport()
  await expect(page.getByText('已加入购物袋', { exact: true })).toBeHidden()
  await sheet.getByText('按你的口味查询了当前商品。', { exact: true }).scrollIntoViewIfNeeded()
  await page.screenshot({ path: test.info().outputPath('assistant-real-cards.png') })
  expect(events.some(event => event.eventName === 'assistant_open' && event.source === 'avatar')).toBe(true)
  expect(events.some(event => event.eventName === 'assistant_message_submit')).toBe(true)
})

test('guest draft survives login navigation and is never automatically sent', async ({ page }) => {
  const state = await installApi(page, false)
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).tap()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await sheet.getByRole('textbox').fill('想吃海盐薯片')
  await sheet.getByRole('button', { name: '发送', exact: true }).click()
  await expect(page).toHaveURL(/pages\/auth\/login/)
  expect(state.requests.filter(call => call.path.startsWith('/assistant/'))).toHaveLength(0)
})

test('streamed text follows the bottom, pauses when reading earlier text and resumes at the bottom', async ({ page }) => {
  await installApi(page)
  await page.addInitScript(() => {
    const original = window.fetch.bind(window)
    const bridge = window as typeof window & { assistantTestStream?: { emit: (event: string, data: unknown) => void; close: () => void } }
    window.fetch = (input, init) => {
      const url = typeof input === 'string' ? input : input instanceof URL ? input.href : input.url
      if (!url.endsWith('/assistant/messages/stream')) return original(input, init)
      const stream = new ReadableStream<Uint8Array>({ start(controller) {
        bridge.assistantTestStream = {
          emit(event, data) { controller.enqueue(new TextEncoder().encode(`event: ${event}\ndata: ${JSON.stringify(data)}\n\n`)) },
          close() { controller.close() },
        }
      } })
      return Promise.resolve(new Response(stream, { headers: { 'content-type': 'text/event-stream' } }))
    }
  })
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).tap()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await sheet.getByRole('textbox').fill('介绍这些零食')
  await sheet.getByRole('button', { name: '发送', exact: true }).click()
  await page.waitForFunction(() => !!(window as any).assistantTestStream)
  await page.evaluate(({ conversationId, messageId }) => {
    const stream = (window as any).assistantTestStream
    stream.emit('start', { conversationId, messageId })
    stream.emit('delta', { text: Array.from({ length: 45 }, (_, index) => `第${index + 1}种零食的口味介绍。`).join('\n') })
  }, { conversationId, messageId })
  const scroller = sheet.locator('.assistant-chat > .uni-scroll-view > .uni-scroll-view')
  await expect(sheet.getByText(/第45种零食的口味介绍/)).toBeVisible()
  await expect.poll(() => scroller.evaluate(element => element.scrollHeight - element.clientHeight)).toBeGreaterThan(300)
  await expect.poll(() => scroller.evaluate(element => element.scrollHeight - element.clientHeight - element.scrollTop)).toBeLessThan(65)
  await scroller.evaluate(element => { element.scrollTop = 100 })
  await expect.poll(() => scroller.evaluate(element => element.scrollTop)).toBe(100)
  await page.evaluate(() => (window as any).assistantTestStream.emit('delta', { text: '\n继续介绍下一种零食。'.repeat(15) }))
  await expect(sheet.getByText(/继续介绍下一种零食/)).toBeVisible()
  await expect.poll(() => scroller.evaluate(element => element.scrollTop)).toBe(100)
  await scroller.evaluate(element => { element.scrollTop = element.scrollHeight })
  await expect.poll(() => scroller.evaluate(element => element.scrollHeight - element.clientHeight - element.scrollTop)).toBeLessThan(65)
  await page.evaluate(() => (window as any).assistantTestStream.emit('delta', { text: '\n这是最后一段口味介绍。'.repeat(10) }))
  await expect.poll(() => scroller.evaluate(element => element.scrollHeight - element.clientHeight - element.scrollTop)).toBeLessThan(65)
  await page.evaluate(({ conversationId, messageId }) => {
    const stream = (window as any).assistantTestStream
    stream.emit('done', { conversationId, messageId, expiresAt: new Date().toISOString(), replyType: 'information', text: '完整介绍已生成。', recommendation: null })
    stream.close()
  }, { conversationId, messageId })
  await expect(sheet.getByText('完整介绍已生成。', { exact: true })).toBeVisible()
  await expect(sheet.getByRole('textbox')).toHaveValue('')
})
