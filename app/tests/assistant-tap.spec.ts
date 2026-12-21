import { expect, test } from '@playwright/test'
import { installApi } from './fixtures/api'

test('a real touch tap opens the assistant and does not immediately dismiss it', async ({ page }) => {
  await installApi(page)
  await page.goto('/#/pages/category/index')
  const mascot = page.getByRole('button', { name: '小袋助手，可拖动', exact: true })
  await mascot.click({ trial: true })
  await mascot.tap()
  await page.waitForTimeout(650)
  const sheet = page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })
  await expect(sheet).toBeVisible()
  // The delayed compatibility click must not dismiss the sheet, but a new tap can.
  await page.locator('.assistant-sheet .sheet-backdrop').tap({ position: { x: 10, y: 10 } })
  await expect(sheet).toHaveCount(0)
})

test('a real touch tap on the thought bubble opens the same assistant', async ({ page }) => {
  await installApi(page)
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/#/pages/category/index')
  await page.getByRole('button', { name: '问问小袋助手', exact: true }).tap()
  await page.waitForTimeout(650)
  await expect(page.getByRole('dialog', { name: '寝口袋 · 零食搭子 AI', exact: true })).toBeVisible()
})
