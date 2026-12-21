import { expect, test } from '@playwright/test'
import { installApi } from './fixtures/api'

test('opening the assistant focuses its panel without highlighting the close button; Tab and Escape still work', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '小袋助手，可拖动', exact: true }).tap()
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  const close = sheet.getByRole('button', { name: '关闭零食搭子', exact: true })
  await expect(sheet).toBeVisible()
  await expect(sheet).toBeFocused()
  expect(await close.evaluate(element => getComputedStyle(element).outlineStyle)).toBe('none')
  await page.keyboard.press('Tab')
  await expect(close).toBeFocused()
  expect(await close.evaluate(element => getComputedStyle(element).outlineStyle)).toBe('solid')
  await page.keyboard.press('Escape')
  await expect(sheet).toHaveCount(0)
})
