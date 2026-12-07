import type { CheckoutPreview, OrderConfirmation } from '@/types/api/order'

/** 固定用户确认的报价内容；提交时仍由后端重新核算。 */
export function checkoutConfirmation(quote: CheckoutPreview): OrderConfirmation {
  return {
    groupVersion: quote.groupVersion,
    items: quote.items.map(item => ({
      selectedByCustomerId: item.selectedByCustomerId,
      variantId: item.variantId,
      quantity: item.quantity,
      unitPriceCents: item.unitPriceCents,
      payableUnitPriceCents: item.payableUnitPriceCents,
    })),
    money: { ...quote.money },
  }
}
