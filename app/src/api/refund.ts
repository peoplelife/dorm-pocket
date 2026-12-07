import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/refund'

export const createRefund = ({ orderId, reason }: T.CreateRefundRequest) => request<T.CreateRefundResponse>('/orders/' + encodeURIComponent(orderId) + '/refund-requests', { method: 'POST', data: { reason } })
export const getRefund = ({ refundRequestId }: T.GetRefundRequest, options: RequestFeedbackOptions = {}) => request<T.GetRefundResponse>('/refund-requests/' + encodeURIComponent(refundRequestId), options)
