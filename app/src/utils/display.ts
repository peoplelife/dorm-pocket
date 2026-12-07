import type { ShopAddress, OrderLine } from '@/types/shop'
import type { OrderItem } from '@/types/api/order'

export function addressView(value: { id?: string; buildingName: string; room: string | null; recipientName: string | null; recipientPhone: string | null } | null | undefined): ShopAddress {
  if (!value) return { id: '', label: '请选择收货地址', contact: '', detail: '填写宿舍楼与房间号' }
  return {
    id: value.id ?? '',
    label: [value.buildingName, value.room && value.room + ' 寝'].filter(Boolean).join(' · '),
    contact: [value.recipientName, value.recipientPhone].filter(Boolean).join(' '),
    detail: [value.buildingName, value.room].filter(Boolean).join(' '),
  }
}

export function orderLineView(item: Pick<OrderItem, 'variantId' | 'productName' | 'variantName' | 'quantity' | 'payableUnitPriceCents' | 'coverImageUrl' | 'selectedByNickname'>): OrderLine {
  return { id: item.variantId, name: item.productName, specName: item.variantName, quantity: item.quantity, priceCents: item.payableUnitPriceCents, coverImageUrl: item.coverImageUrl ?? '', member: item.selectedByNickname }
}

export function dateTime(value: string | null | undefined): string {
  if (!value) return '待确认'
  const date = new Date(value)
  if (!Number.isFinite(date.getTime())) return '待确认'
  const pad = (part: number) => String(part).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

export function etaLabel(start: string | null | undefined, end: string | null | undefined): string {
  return start && end ? `${dateTime(start)} — ${dateTime(end)}` : '送达时间以结算为准'
}

export function orderStatusLabel(status: string): string {
  return ({
    pending_payment: '待付款', preparing: '备货中', delivering: '配送中',
    delivered: '已送达', stopped: '已中止', completed: '已完成', closed: '已关闭',
    refund_review: '退款待审核', in_review: '待审核', refund_processing: '退款处理中',
    partially_refunded: '部分退款', refunded: '已退款', pending_review: '待审核',
    approved: '已同意', created: '已创建', processing: '处理中', succeeded: '已完成',
    rejected: '已拒绝', failed: '处理失败', none: '无退款',
  } as Record<string, string>)[status] ?? status
}
