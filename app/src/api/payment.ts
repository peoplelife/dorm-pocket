import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/payment'

export const createPayment = ({ orderId, scene }: T.CreatePaymentRequest) => request<T.CreatePaymentResponse>('/orders/' + encodeURIComponent(orderId) + '/payments', { method: 'POST', data: { scene } })
export const getPayment = ({ paymentId }: T.GetPaymentRequest, options: RequestFeedbackOptions = {}) => request<T.GetPaymentResponse>('/payments/' + encodeURIComponent(paymentId), options)
export const confirmPayment = ({ paymentId, password }: T.ConfirmPaymentRequest) => request<T.GetPaymentResponse>('/payments/' + encodeURIComponent(paymentId) + '/confirm', { method: 'POST', data: { password } })
