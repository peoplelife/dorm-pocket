import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/address'

export const getAddresses = (options: RequestFeedbackOptions = {}) => request<T.GetAddressesResponse>('/account/addresses', options)
export const createAddress = (body: T.CreateAddressRequest) => request<T.CreateAddressResponse>('/account/addresses', { method: 'POST', data: body })
export const updateAddress = ({ addressId, body }: T.UpdateAddressRequest) => request<T.UpdateAddressResponse>(`/account/addresses/${encodeURIComponent(addressId)}`, { method: 'PATCH', data: body })
export const deleteAddress = ({ addressId }: T.DeleteAddressRequest) => request<T.DeleteAddressResponse>(`/account/addresses/${encodeURIComponent(addressId)}`, { method: 'DELETE' })
