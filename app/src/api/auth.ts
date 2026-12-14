import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/auth'

export const register = (body: T.RegisterRequest) => request<T.RegisterResponse>('/auth/register', { method: 'POST', data: body })
export const login = (body: T.LoginRequest) => request<T.LoginResponse>('/auth/login', { method: 'POST', data: body })
export const logout = () => request<T.LogoutResponse>('/auth/logout', { method: 'POST' })
export const updateProfile = (body: T.UpdateProfileRequest) => request<T.UpdateProfileResponse>('/account', { method: 'PATCH', data: body })
export const changePassword = (body: T.ChangePasswordRequest) => request<T.ChangePasswordResponse>('/account/password', { method: 'PUT', data: body })
export const sendSmsCode = (body: T.SendSmsCodeRequest) => request<T.SendSmsCodeResponse>('/auth/sms-codes', { method: 'POST', data: body })
export const smsLogin = (body: T.SmsLoginRequest) => request<T.SmsLoginResponse>('/auth/sms-login', { method: 'POST', data: body })
export const bindPhone = (body: T.BindPhoneRequest) => request<T.BindPhoneResponse>('/account/phone', { method: 'PUT', data: body })
export const changePhone = (body: T.ChangePhoneRequest) => request<T.ChangePhoneResponse>('/account/phone', { method: 'PATCH', data: body })
export const resetPassword = (body: T.ResetPasswordRequest) => request<T.ResetPasswordResponse>('/auth/password-reset', { method: 'POST', data: body })
