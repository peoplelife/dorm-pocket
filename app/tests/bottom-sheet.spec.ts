import { expect, test } from '@playwright/test'
import { installApi, makeOrder } from './fixtures/api'

test('shared sheets slide in and retain the closing panel until its exit completes', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder())
  await page.goto('/#/pages/order/detail?id=301')
  await page.getByRole('button', { name: '去支付', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '选择支付方式', exact: true })
  await expect(sheet).toBeVisible()
  // Sample the real animation at its midpoint, independent of machine speed.
  const entrance = await sheet.evaluate(element => {
    const animation = element.getAnimations()[0]
    const backdrop = element.parentElement!.querySelector('.sheet-backdrop')!
    const fade = backdrop.getAnimations()[0]
    if (!animation || !fade) return null
    animation.pause()
    animation.currentTime = Number(animation.effect!.getTiming().duration) / 2
    fade.pause()
    fade.currentTime = Number(fade.effect!.getTiming().duration) / 2
    return { y: new DOMMatrixReadOnly(getComputedStyle(element).transform).m42, height: element.getBoundingClientRect().height, opacity: Number(getComputedStyle(backdrop).opacity) }
  })
  expect(entrance).not.toBeNull()
  expect(entrance!.y).toBeGreaterThan(0)
  expect(entrance!.y).toBeLessThan(entrance!.height)
  expect(entrance!.opacity).toBeGreaterThan(0)
  expect(entrance!.opacity).toBeLessThan(1)
  await sheet.evaluate(element => {
    // 释放手动采样的进场填充效果，避免其覆盖后续退场动画。
    const backdrop = element.parentElement!.querySelector('.sheet-backdrop')!
    for (const animation of [...element.getAnimations(), ...backdrop.getAnimations()]) {
      animation.finish()
      animation.cancel()
    }
  })
  await page.clock.install()
  await page.clock.pauseAt(new Date())
  await sheet.getByRole('button', { name: '关闭支付方式选择', exact: true }).click()
  const closing = page.locator('.bottom-sheet-panel')
  await expect(closing).toHaveCount(1)
  const exit = await closing.evaluate(element => {
    const animation = element.getAnimations()[0]
    if (!animation) return null
    animation.pause()
    animation.currentTime = Number(animation.effect!.getTiming().duration) / 2
    return { y: new DOMMatrixReadOnly(getComputedStyle(element).transform).m42, height: element.getBoundingClientRect().height }
  })
  expect(exit).not.toBeNull()
  expect(exit!.y).toBeGreaterThan(0)
  expect(exit!.y).toBeLessThan(exit!.height)
  await page.clock.fastForward(400)
  await expect(page.locator('.sheet-overlay')).toHaveCount(0)
})

test('reopening during exit keeps the assistant open and reduced motion suppresses movement', async ({ page }) => {
  await installApi(page)
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/#/pages/category/index')
  const mascot = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await mascot.click()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  await expect.poll(() => sheet.evaluate(element => getComputedStyle(element).transform)).toBe('none')
  await page.clock.install()
  await page.clock.pauseAt(new Date())
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await mascot.dispatchEvent('keydown', { key: 'Enter' })
  await page.clock.fastForward(500)
  await expect(sheet).toBeVisible()
  await expect(page.locator('.assistant-sheet')).toHaveCount(1)
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await page.clock.fastForward(500)
  await expect(page.locator('.sheet-overlay')).toHaveCount(0)
})

test('the payment summary stays unchanged while the password panel exits', async ({ page }) => {
  const state = await installApi(page)
  state.orders.push(makeOrder())
  await page.goto('/#/pages/order/detail?id=301')
  await page.getByRole('button', { name: '去支付', exact: true }).click()
  await page.getByRole('dialog', { name: '选择支付方式', exact: true }).getByRole('radio', { name: '微信支付', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '请输入支付密码', exact: true })
  await expect(sheet).toBeVisible()
  await expect(page.locator('uni-loading')).not.toBeVisible()
  const amount = await sheet.locator('.payment-value').innerText()
  await page.clock.install()
  await page.clock.pauseAt(new Date())
  await sheet.getByRole('button', { name: '关闭支付窗口', exact: true }).click()
  await expect(page.locator('.payment-value')).toHaveText(amount)
  await page.clock.fastForward(400)
  await expect(page.locator('.sheet-overlay')).toHaveCount(0)
  expect(state.writes.filter(call => call.path.endsWith('/confirm'))).toHaveLength(0)
})
