import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/store'

export const getStore = (options: RequestFeedbackOptions = {}) => request<T.GetStoreResponse>('/shop', options)
