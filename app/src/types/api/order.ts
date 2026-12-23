import type { DeliveryAddress, Id, Money, PageQuery, PageResult, UtcTime, Version } from './common'
import type { PaymentScene } from './payment'

export interface CartItem {
  /** 规格ID。 */
  variantId: Id
  /** 选购数量1～99。 */
  quantity: number
}
/** 报价只传购买来源，不携带备注或确认结果。 */
export type CheckoutRequest = {
  /** 个人购买。 */
  mode: 'individual'
  /** 本人地址ID。 */
  addressId: Id
  /** 1～100行不重复规格。 */
  items: CartItem[]
  /** 个人单禁止传团ID。 */
  groupId?: never
} | {
  /** 拼单购买。 */
  mode: 'group'
  /** 当前拼单ID。 */
  groupId: Id
  /** 团单使用建团收货快照，禁止传个人地址。 */
  addressId?: never
  /** 团单清单由服务端读取，禁止传个人规格。 */
  items?: never
}
export interface ConfirmationItem {
  /** 选购客户ID。 */
  selectedByCustomerId: Id
  /** 确认规格ID。 */
  variantId: Id
  /** 确认数量。 */
  quantity: number
  /** 确认原单价，整数分。 */
  unitPriceCents: number
  /** 确认成交单价，整数分。 */
  payableUnitPriceCents: number
}
export interface OrderConfirmation {
  /** 已确认的团版本，个人单必须null。 */
  groupVersion: Version | null
  /** 报价的逐行数量及单价。 */
  items: ConfirmationItem[]
  /** 已确认四项金额，服务端重新计算。 */
  money: Money
}
export type CreateOrderBody = CheckoutRequest & {
  /** 购物袋结算为true，新建个人订单时扣除本次购买数量；立即购买/拼单省略。 */
  clearCart?: boolean
  /** 客户备注，最多500字符，可空。 */
  customerNote?: string | null
  /** 用户确认的完整报价。 */
  confirmation: OrderConfirmation
}
export interface QuoteItem extends ConfirmationItem {
  /** 当前选购人昵称。 */
  selectedByNickname: string
  /** 当前商品名称。 */
  productName: string
  /** 当前规格名称。 */
  variantName: string
  /** 主图，可空。 */
  coverImageUrl: string | null
  /** 原价行金额，整数分。 */
  lineAmountCents: number
  /** 行优惠，整数分。 */
  lineDiscountCents: number
  /** 行成交金额，整数分。 */
  linePayableCents: number
}
export interface CheckoutPreview {
  /** 购买模式。 */
  mode: 'individual' | 'group'
  /** 拼单ID，个人单null。 */
  groupId: Id | null
  /** 团版本，个人单null。 */
  groupVersion: Version | null
  /** 本次报价收货快照。 */
  deliveryAddress: DeliveryAddress
  /** 按选购人及规格排序的明细。 */
  items: QuoteItem[]
  /** 本次报价费用。 */
  money: Money
  /** 预计送达开始。 */
  etaStart: UtcTime
  /** 预计送达结束。 */
  etaEnd: UtcTime
  /** 当前端展示的支付选项；现阶段微信、支付宝为占位。 */
  paymentScenes: PaymentScene[]
}
export type LifecycleStatus = 'pending_payment' | 'processing' | 'completed' | 'closed'
export type DeliveryStatus = 'preparing' | 'delivering' | 'delivered' | 'stopped'
export type RefundStatus = 'none' | 'in_review' | 'processing' | 'partially_refunded' | 'refunded' | 'rejected' | 'failed'
export interface OrderCreated {
  /** 新建或复用原订单ID。 */
  orderId: Id
  /** 对客订单号。 */
  orderNo: string
  /** 当前订单业务阶段。 */
  lifecycleStatus: LifecycleStatus
  /** 成交总额，整数分。 */
  totalCents: number
  /** 原单付款截止时间。 */
  paymentExpiresAt: UtcTime
}
export type OrderSubmissionResult = ({
  /** 已生成原单。 */
  state: 'found'
} & OrderCreated) | {
  /** 暂未找到原单，不代表原事务失败。 */
  state: 'not_found'
  /** 未找到时null。 */
  orderId: null
  /** 未找到时null。 */
  orderNo: null
  /** 未找到时null。 */
  lifecycleStatus: null
  /** 未找到时null。 */
  totalCents: null
  /** 未找到时null。 */
  paymentExpiresAt: null
}
export interface OrderItemPreview {
  /** 商品名称快照。 */
  productName: string
  /** 规格名称快照。 */
  variantName: string
  /** 图片快照，可空。 */
  coverImageUrl: string | null
  /** 成交数量。 */
  quantity: number
}
export interface OrderItem extends QuoteItem {
  /** 订单明细ID。 */
  id: Id
}
export interface OrderSummary {
  /** 订单ID。 */
  id: Id
  /** 对客编号。 */
  orderNo: string
  /** 团ID，个人单null。 */
  groupId: Id | null
  /** 本人是否付款人。 */
  isPayer: boolean
  /** 订单业务阶段。 */
  lifecycleStatus: LifecycleStatus
  /** 综合展示状态。 */
  displayStatus: string
  /** 收款状态。 */
  paymentStatus: 'unpaid' | 'paid'
  /** 配送阶段，无任务null。 */
  deliveryStatus: DeliveryStatus | null
  /** 售后汇总状态。 */
  refundStatus: RefundStatus
  /** 全部商品件数。 */
  itemCount: number
  /** 最多3行成交预览。 */
  itemPreviews: OrderItemPreview[]
  /** 成交总额，整数分。 */
  totalCents: number
  /** 下单时间。 */
  createdAt: UtcTime
  /** 原支付截止。 */
  paymentExpiresAt: UtcTime
  /** 当前客户可执行操作。 */
  allowedActions: string[]
}
export interface OrderDelivery {
  /** 配送联系人，成员不可读。 */
  courierName: string | null
  /** 配送电话，成员不可读。 */
  courierPhone: string | null
  /** 开始配送时间，可空。 */
  startedAt: UtcTime | null
  /** 送达时间，可空。 */
  deliveredAt: UtcTime | null
  /** 中止时间，可空。 */
  stoppedAt: UtcTime | null
}
export interface OrderRefundSummary {
  /** 退款申请ID。 */
  id: Id
  /** 申请来源。 */
  source: 'customer' | 'system'
  /** 申请金额，整数分。 */
  amountCents: number
  /** 申请阶段。 */
  status: string
  /** 申请时间。 */
  createdAt: UtcTime
}
export interface Order extends Omit<OrderSummary, 'itemCount' | 'itemPreviews' | 'totalCents'> {
  /** 成交地址快照，成员隐藏私密字段。 */
  deliveryAddress: DeliveryAddress
  /** 全部成交明细。 */
  items: OrderItem[]
  /** 成交费用。 */
  money: Money
  /** 核验实收金额，整数分。 */
  receivedAmountCents: number
  /** 渠道成功已退金额，整数分。 */
  refundedAmountCents: number
  /** 付款人备注，成员读取null。 */
  customerNote: string | null
  /** 预计送达开始。 */
  etaStart: UtcTime
  /** 预计送达结束。 */
  etaEnd: UtcTime
  /** 履约收款确认时间，可空。 */
  paidAt: UtcTime | null
  /** 交付完成时间，可空。 */
  completedAt: UtcTime | null
  /** 关闭时间，可空。 */
  closedAt: UtcTime | null
  /** 关闭原因，可空。 */
  closeReason: string | null
  /** 配送任务，无任务null。 */
  delivery: OrderDelivery | null
  /** 退款摘要，团成员为空数组。 */
  refunds: OrderRefundSummary[]
  /** 最近支付ID，成员或无记录时null。 */
  latestPaymentId: Id | null
}
export type PreviewCheckoutRequest = CheckoutRequest
export type PreviewCheckoutResponse = CheckoutPreview
export interface CreateOrderRequest {
  /** 创建订单正文。 */
  body: CreateOrderBody
  /** 本次购买UUID，仅订单使用，放Idempotency-Key请求头。 */
  submissionKey: string
}
export type CreateOrderResponse = OrderCreated
export type OrderTab = 'all' | 'unpaid' | 'delivering' | 'completed' | 'after_sale'
export interface GetOrdersRequest extends PageQuery {
  /** 列表业务分组。 */
  tab?: OrderTab
}
export type GetOrdersResponse = PageResult<OrderSummary>
export interface GetOrderRequest {
  /** 待读订单ID。 */
  orderId: Id
}
export type GetOrderResponse = Order
export interface RecoverOrderRequest {
  /** 原下单UUID。 */
  submissionKey: string
}
export type RecoverOrderResponse = OrderSubmissionResult
export interface CancelOrderRequest extends GetOrderRequest {
  /** 取消原因，最多240字符，可空。 */
  reason?: string | null
}
export interface CancelOrderResponse {
  /** 已取消订单ID。 */
  orderId: Id
  /** 当前订单阶段。 */
  lifecycleStatus: LifecycleStatus
  /** 关闭时间。 */
  closedAt: UtcTime
  /** 关闭原因。 */
  closeReason: string
}
