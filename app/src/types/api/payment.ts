import type { Id, UtcTime } from './common'

export type PaymentScene = 'wechat_app' | 'wechat_h5' | 'alipay_app' | 'alipay_wap'
export type PaymentStatus = 'created' | 'processing' | 'succeeded' | 'closed'
export type PaymentLaunch = {
  /** 使用站内密码确认的支付授权方式；SDK和网页支付由各自渠道拉起。 */
  type: 'password'
} | {
  /** 微信原生拉起。 */
  type: 'wechat_app'
  /** 微信开放平台应用标识。 */
  appId: string
  /** 商户号。 */
  partnerId: string
  /** 预支付标识。 */
  prepayId: string
  /** SDK package值。 */
  packageValue: string
  /** 本次随机串。 */
  nonceStr: string
  /** 签名时间戳字符串。 */
  timeStamp: string
  /** 临时支付签名。 */
  sign: string
} | {
  /** 支付宝原生拉起。 */
  type: 'alipay_app'
  /** 已签名订单字符串。 */
  orderString: string
} | {
  /** 网页跳转支付。 */
  type: 'redirect'
  /** 服务端渠道支付地址。 */
  redirectUrl: string
}
export interface CreatePaymentRequest {
  /** 本人付款订单ID。 */
  orderId: Id
  /** 用户选择的支付场景，默认微信。 */
  scene: PaymentScene
}
export interface CreatePaymentResponse {
  /** 新建或复用的支付记录ID。 */
  paymentId: Id
  /** 所属订单ID。 */
  orderId: Id
  /** 支付状态，仅服务端确认。 */
  status: PaymentStatus
  /** 实际支付场景。 */
  scene: PaymentScene
  /** 本次请求金额，整数分。 */
  amountCents: number
  /** 支付截止时间。 */
  expiresAt: UtcTime
  /** 可用拉起参数，未决或终态null。 */
  launch: PaymentLaunch | null
}
export interface GetPaymentRequest {
  /** 支付记录ID。 */
  paymentId: Id
}
export interface ConfirmPaymentRequest {
  /** 已创建的支付记录ID。 */
  paymentId: Id
  /** 六位支付确认输入，仅密码确认型占位渠道使用，不保存、不记录。 */
  password: string
}
export interface GetPaymentResponse {
  /** 支付记录ID。 */
  id: Id
  /** 所属订单ID。 */
  orderId: Id
  /** 实际支付场景。 */
  scene: PaymentScene
  /** 服务端已确认的真实状态。 */
  status: PaymentStatus
  /** 请求金额，整数分。 */
  requestedAmountCents: number
  /** 实收金额，未确认null。 */
  receivedAmountCents: number | null
  /** 渠道确认成功时间，可空。 */
  succeededAt: UtcTime | null
  /** 原支付截止时间。 */
  expiresAt: UtcTime
  /** 是否订单唯一履约付款。 */
  isAcceptedForOrder: boolean
  /** 原单明确关闭且订单可付款时true。 */
  canStartNewPayment: boolean
}
