import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type { AddCartItemsRequest, CartSnapshot, RemoveCartItemsRequest, SetCartQuantityRequest, SetCartSelectionRequest } from '@/types/api/cart'

export const getCart = (options: RequestFeedbackOptions = {}) => request<CartSnapshot>('/cart', options)
export const addCartItems = (body: AddCartItemsRequest, headers?: Record<string, string>) => request<CartSnapshot>('/cart/items', { method: 'POST', data: body, headers })
export const setCartQuantity = ({ variantId, ...body }: SetCartQuantityRequest) => request<CartSnapshot>(`/cart/items/${encodeURIComponent(variantId)}`, { method: 'PUT', data: body })
export const setCartSelection = (body: SetCartSelectionRequest) => request<CartSnapshot>('/cart/selection', { method: 'PUT', data: body })
export const removeCartItems = (body: RemoveCartItemsRequest) => request<CartSnapshot>('/cart/items', { method: 'DELETE', data: body })
