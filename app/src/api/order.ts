import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/order'

export const previewCheckout = (body: T.PreviewCheckoutRequest, options: RequestFeedbackOptions = {}) => request<T.PreviewCheckoutResponse>('/checkout/quote', { ...options, method: 'POST', data: body })
export const createOrder = ({ body, submissionKey }: T.CreateOrderRequest) => request<T.CreateOrderResponse>('/orders', { method: 'POST', data: body, submissionKey })
export const recoverOrder = ({ submissionKey }: T.RecoverOrderRequest) => request<T.RecoverOrderResponse>('/orders/submissions/' + encodeURIComponent(submissionKey))
export const getOrders = (query: T.GetOrdersRequest = {}, options: RequestFeedbackOptions = {}) => request<T.GetOrdersResponse>('/orders', { ...options, query })
export const getOrder = ({ orderId }: T.GetOrderRequest, options: RequestFeedbackOptions = {}) => request<T.GetOrderResponse>('/orders/' + encodeURIComponent(orderId), options)
export const cancelOrder = ({ orderId, reason }: T.CancelOrderRequest) => request<T.CancelOrderResponse>('/orders/' + encodeURIComponent(orderId) + '/cancel', { method: 'POST', data: { reason } })
