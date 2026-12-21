import { expect, test } from '@playwright/test'
import { installApi } from './fixtures/api'

test('the mascot opens the Figma sheet; static controls never make business requests', async ({ page }) => {
  const state = await installApi(page)
  const errors: string[] = []
  page.on('pageerror', error => errors.push(error.message))
  await page.goto('/#/pages/category/index')
  const mascot = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await mascot.click({ trial: true })
  const position = (await mascot.boundingBox())!
  state.requests.length = 0
  await mascot.click()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  await expect(sheet.getByText('随时为你挑零食', { exact: true })).toBeVisible()
  await expect(sheet.locator('.assistant-snack')).toHaveCount(2)
  await expect(mascot).toBeHidden()
  await page.screenshot({ path: test.info().outputPath('assistant-sheet-390.png') })
  const input = sheet.getByRole('textbox')
  await sheet.getByRole('button', { name: '低卡零食', exact: true }).click()
  await expect(input).toHaveValue('低卡零食')
  await input.fill('想吃一点咸口零食')
  await sheet.getByRole('button', { name: '发送', exact: true }).click()
  await sheet.getByRole('button', { name: '语音输入', exact: true }).click()
  await sheet.getByRole('button', { name: '加购咔滋原切薯片', exact: true }).click()
  await sheet.getByRole('button', { name: '一键加入购物袋', exact: true }).click()
  await expect(input).toHaveValue('想吃一点咸口零食')
  expect(state.requests).toEqual([])
  await sheet.getByRole('button', { name: '关闭零食搭子', exact: true }).click()
  await expect(sheet).toHaveCount(0)
  await expect(mascot).toBeVisible()
  expect((await mascot.boundingBox())!.x).toBeCloseTo(position.x, 0)
  expect((await mascot.boundingBox())!.y).toBeCloseTo(position.y, 0)
  await mascot.click()
  await page.keyboard.press('Escape')
  await expect(sheet).toHaveCount(0)
  expect(errors).toEqual([])
})

test('the sheet follows the visible keyboard viewport and remains centered on wide screens', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  await page.evaluate(() => {
    Object.defineProperty(window.visualViewport!, 'height', { configurable: true, value: 420 })
    Object.defineProperty(window.visualViewport!, 'offsetTop', { configurable: true, value: 20 })
    window.visualViewport!.dispatchEvent(new Event('resize'))
  })
  await expect.poll(async () => {
    const box = (await sheet.getByRole('textbox').boundingBox())!
    return box.y >= 20 && box.y + box.height <= 440
  }).toBe(true)
  await page.evaluate(() => {
    Reflect.deleteProperty(window.visualViewport!, 'height')
    Reflect.deleteProperty(window.visualViewport!, 'offsetTop')
    window.visualViewport!.dispatchEvent(new Event('resize'))
  })
  await page.setViewportSize({ width: 1200, height: 800 })
  await expect.poll(async () => Math.round((await sheet.boundingBox())!.width)).toBe(560)
  await expect.poll(async () => Math.round((await sheet.boundingBox())!.x)).toBe(320)
  await expect(sheet.getByRole('textbox')).toBeVisible()
})

test('the thought bubble opens the same sheet, backdrop closes it and a narrow viewport can scroll', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '问问小袋助手', exact: true }).click()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  await page.setViewportSize({ width: 320, height: 568 })
  await expect(sheet.getByRole('textbox')).toBeVisible()
  const bounds = (await sheet.boundingBox())!
  expect(bounds.x).toBeGreaterThanOrEqual(0)
  expect(bounds.width).toBeLessThanOrEqual(320)
  expect(bounds.y).toBeGreaterThanOrEqual(0)
  await sheet.getByRole('button', { name: '一键加入购物袋', exact: true }).scrollIntoViewIfNeeded()
  await expect(sheet.getByRole('button', { name: '一键加入购物袋', exact: true })).toBeInViewport()
  await page.screenshot({ path: test.info().outputPath('assistant-sheet-320.png') })
  await page.locator('.assistant-sheet .sheet-backdrop').click({ position: { x: 10, y: 10 } })
  await expect(sheet).toHaveCount(0)
  await expect(page.getByRole('button', { name: '小袋助手，可拖动', exact: true })).toBeVisible()
})
