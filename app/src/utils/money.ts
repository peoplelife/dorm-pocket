export function formatPrice(cents: number) {
  const amount = (Math.abs(cents) / 100).toFixed(2).replace(/\.?0+$/, '')
  return `${cents < 0 ? '−' : ''}¥${amount}`
}

/** 订单、支付金额固定显示两位小数。 */
export function formatMoney(cents: number) {
  return `${cents < 0 ? '−' : ''}¥${(Math.abs(cents) / 100).toFixed(2)}`
}

export function calculatePreview(
  lines: { priceCents: number; quantity: number }[],
  settings: { deliveryFeeCents: number; freeDeliveryThresholdCents: number | null },
) {
  const itemsAmountCents = lines.reduce((sum, line) => sum + line.priceCents * line.quantity, 0)
  const amountToFreeDeliveryCents = settings.freeDeliveryThresholdCents === null ? null : Math.max(0, settings.freeDeliveryThresholdCents - itemsAmountCents)
  const deliveryFeeCents = itemsAmountCents > 0 && (amountToFreeDeliveryCents === null || amountToFreeDeliveryCents > 0) ? settings.deliveryFeeCents : 0
  return { itemsAmountCents, deliveryFeeCents, totalCents: itemsAmountCents + deliveryFeeCents, amountToFreeDeliveryCents }
}
