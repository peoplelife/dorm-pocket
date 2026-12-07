import type { Id, UtcTime } from './common'

export type RefundRequestStatus = 'pending_review' | 'approved' | 'processing' | 'succeeded' | 'rejected' | 'failed'
export interface CreateRefundRequest {
  /** 原付款订单ID。 */
  orderId: Id
  /** 原因，trim后1～500字符；不传金额或渠道。 */
  reason: string
}
export interface CreateRefundResponse {
  /** 退款申请ID。 */
  refundRequestId: Id
  /** 创建后为待审核。 */
  status: RefundRequestStatus
  /** 服务端计算的申请金额，整数分。 */
  amountCents: number
  /** 申请时间。 */
  createdAt: UtcTime
}
export interface RefundTransaction {
  /** 渠道退款记录ID。 */
  id: Id
  /** 本次请求金额，整数分。 */
  amountCents: number
  /** 真实渠道进度。 */
  status: 'created' | 'processing' | 'succeeded' | 'failed'
  /** 渠道请求创建时间。 */
  createdAt: UtcTime
  /** 渠道成功时间，未成功null。 */
  succeededAt: UtcTime | null
}
export interface GetRefundRequest {
  /** 本人退款申请ID。 */
  refundRequestId: Id
}
export interface GetRefundResponse {
  /** 退款申请ID。 */
  id: Id
  /** 关联订单ID。 */
  orderId: Id
  /** 申请来源。 */
  source: 'customer' | 'system'
  /** 申请原因。 */
  reason: string
  /** 申请金额，整数分。 */
  amountCents: number
  /** 本申请渠道成功金额合计，整数分。 */
  refundedAmountCents: number
  /** 审核及处理状态，申请成功不等于到账。 */
  status: RefundRequestStatus
  /** 服务端用户可读进度说明。 */
  statusMessage: string
  /** 人工审核说明，未审核null。 */
  reviewNote: string | null
  /** 申请时间。 */
  createdAt: UtcTime
  /** 完成审核时间，可空。 */
  reviewedAt: UtcTime | null
  /** 真实渠道退款记录，ID升序。 */
  transactions: RefundTransaction[]
}
