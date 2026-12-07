import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/catalog'

export const getCategories = (options: RequestFeedbackOptions = {}) => request<T.GetCategoriesResponse>('/categories', options)
export const getProducts = (query: T.GetProductsRequest = {}, options: RequestFeedbackOptions = {}) => request<T.GetProductsResponse>('/products', { ...options, query })
export const getProduct = ({ productId }: T.GetProductRequest, options: RequestFeedbackOptions = {}) => request<T.GetProductResponse>(`/products/${encodeURIComponent(productId)}`, options)
export const batchQueryVariants = (body: T.BatchQueryVariantsRequest, options: RequestFeedbackOptions = {}) => request<T.BatchQueryVariantsResponse>('/variants/batch-query', { ...options, method: 'POST', data: body })
