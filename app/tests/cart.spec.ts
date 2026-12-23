import { expect, test } from '@playwright/test'
import { installApi } from './fixtures/api'

test('server cart survives reload and stores quantity, selection and removal through the API', async ({ page }) => {
  const state = await installApi(page)
  state.cart = [{ variantId: '1001', quantity: 2, selected: true }, { variantId: '1004', quantity: 1, selected: false }]
  await page.goto('/#/pages/cart/index')
  await expect(page.getByRole('button', { name: '去结算（2）', exact: true })).toBeEnabled()
  await page.getByRole('button', { name: '增加咔滋原切薯片', exact: true }).click()
  await expect(page.getByRole('button', { name: '去结算（3）', exact: true })).toBeEnabled()
  expect(state.writes.find(call => call.path === '/cart/items/1001')?.data).toEqual({ quantity: 3 })
  await page.getByRole('checkbox', { name: '选择浓醇可可曲奇', exact: true }).click()
  await expect(page.getByRole('button', { name: '去结算（4）', exact: true })).toBeEnabled()
  expect(state.writes.find(call => call.path === '/cart/selection')?.data).toEqual({ variantIds: ['1004'], selected: true })
  await page.reload()
  await expect(page.getByRole('button', { name: '去结算（4）', exact: true })).toBeEnabled()
  await page.getByRole('button', { name: '管理', exact: true }).click()
  await page.locator('.line-item').filter({ hasText: '咔滋原切薯片' }).getByRole('button', { name: '移除', exact: true }).click()
  await expect(page.getByRole('button', { name: '去结算（1）', exact: true })).toBeEnabled()
  expect(state.writes.find(call => call.method === 'DELETE' && call.path === '/cart/items')?.data).toEqual({ variantIds: ['1001'] })
  await page.goto('/#/pages/settings/index')
  await page.getByRole('button', { name: '退出登录', exact: true }).click()
  expect(state.cart).toEqual([{ variantId: '1004', quantity: 1, selected: true }])
  expect(state.writes.filter(call => call.method === 'DELETE' && call.path.startsWith('/cart'))).toHaveLength(1)
})

for (const entry of ['bag', 'direct'] as const) {
  test(`${entry} checkout sends the cart source and leaves cart consumption to the server`, async ({ page }) => {
    const state = await installApi(page)
    state.cart = [{ variantId: '1001', quantity: 3, selected: true }, { variantId: '1004', quantity: 1, selected: false }]
    if (entry === 'bag') {
      await page.goto('/#/pages/cart/index')
      await page.getByRole('button', { name: '去结算（3）', exact: true }).click()
    } else {
      await page.goto('/#/pages/product/index?id=101')
      await page.getByRole('button', { name: '立即购买', exact: true }).click()
    }
    await page.getByRole('button', { name: '提交订单', exact: true }).click()
    await page.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
    await expect(page.getByRole('heading', { name: '订单详情', exact: true })).toBeVisible()
    const submitted = state.writes.find(call => call.path === '/orders')!.data as { clearCart?: boolean }
    expect(submitted.clearCart ?? false).toBe(entry === 'bag')
    expect(state.cart).toEqual(entry === 'bag' ? [{ variantId: '1004', quantity: 1, selected: false }] : [{ variantId: '1001', quantity: 3, selected: true }, { variantId: '1004', quantity: 1, selected: false }])
    expect(state.writes.filter(call => call.path.startsWith('/cart'))).toEqual([])
    await page.goto('/#/pages/cart/index')
    await expect(page.getByRole('button', { name: entry === 'bag' ? '去结算（0）' : '去结算（3）', exact: true })).toBeVisible()
  })
}
