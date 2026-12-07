import assert from 'node:assert/strict'
import test from 'node:test'
import { checkoutConfirmation } from '../src/utils/checkout.ts'

test('submission confirms the quoted customer, variant, quantities and integer prices without leaking display fields', () => {
  const quote = {
    groupVersion: '7',
    items: [{ selectedByCustomerId: '9007199254740993', variantId: '901', quantity: 2, unitPriceCents: 690, payableUnitPriceCents: 650, productName: '薯片', selectedByNickname: '室友' }],
    money: { itemsAmountCents: 1380, discountCents: 80, deliveryFeeCents: 200, totalCents: 1500 },
  }
  const confirmed = checkoutConfirmation(quote)
  assert.deepEqual(confirmed, {
    groupVersion: '7', items: [{ selectedByCustomerId: '9007199254740993', variantId: '901', quantity: 2, unitPriceCents: 690, payableUnitPriceCents: 650 }],
    money: { itemsAmountCents: 1380, discountCents: 80, deliveryFeeCents: 200, totalCents: 1500 },
  })
  quote.items[0].quantity = 3
  quote.money.totalCents = 9999
  assert.equal(confirmed.items[0].quantity, 2)
  assert.equal(confirmed.money.totalCents, 1500)
})

test('individual order confirmation explicitly includes null groupVersion', () => {
  assert.equal(checkoutConfirmation({ groupVersion: null, items: [], money: { itemsAmountCents: 0, discountCents: 0, deliveryFeeCents: 0, totalCents: 0 } }).groupVersion, null)
})
