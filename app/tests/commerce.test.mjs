import assert from 'node:assert/strict'
import test from 'node:test'
import { calculatePreview, formatPrice } from '../src/utils/money.ts'

test('the free-delivery threshold uses the discounted subtotal', () => {
  assert.deepEqual(calculatePreview([{ priceCents: 690, quantity: 1 }, { priceCents: 890, quantity: 1 }], { deliveryFeeCents: 200, freeDeliveryThresholdCents: 1900 }), {
    itemsAmountCents: 1580, deliveryFeeCents: 200, totalCents: 1780, amountToFreeDeliveryCents: 320,
  })
  assert.equal(calculatePreview([{ priceCents: 650, quantity: 3 }], { deliveryFeeCents: 200, freeDeliveryThresholdCents: 1900 }).deliveryFeeCents, 0)
  assert.equal(calculatePreview([], { deliveryFeeCents: 200, freeDeliveryThresholdCents: 1900 }).totalCents, 0)
})

test('formats whole, fractional and zero amounts without losing cents', () => {
  assert.deepEqual([0, 5, 690, 200].map(formatPrice), ['¥0', '¥0.05', '¥6.9', '¥2'])
})

test('a null free-delivery threshold charges the configured fee instead of promising free delivery', () => {
  const result = calculatePreview([{ priceCents: 690, quantity: 1 }], { deliveryFeeCents: 200, freeDeliveryThresholdCents: null })
  assert.equal(result.deliveryFeeCents, 200)
  assert.equal(result.totalCents, 890)
  assert.equal(result.amountToFreeDeliveryCents, null)
})
