import type { Id, UtcTime } from './common'

export interface Customer {
  /** 客户ID。 */
  id: Id
  /** 登录账号，短信新账户未设密码时null。 */
  username: string | null
  /** 展示昵称。 */
  nickname: string
  /** 已验证登录手机号，未绑定为null。 */
  phone: string | null
  /** 是否已有账号密码。 */
  hasPassword: boolean
  /** 注册时间。 */
  createdAt: UtcTime
}
/** 客户本人资料，字段完全采用新后端Customer DTO。 */
export type Profile = Customer
export interface RegisterRequest {
  /** 4～32位ASCII字母、数字或下划线，trim后转小写。 */
  username: string
  /** 15～128个Unicode字符，原样处理。 */
  password: string
  /** 1～64字符昵称。 */
  nickname: string
  /** 用户已确认阅读协议，必须true。 */
  acceptedTerms: true
}
export interface RegisterResponse {
  /** 新客户ID。 */
  customerId: Id
  /** 规范化账号。 */
  username: string
  /** 注册昵称。 */
  nickname: string
  /** 注册时未绑定手机号。 */
  phone: null
  /** 账号密码注册固定true。 */
  hasPassword: boolean
  /** 注册时间。 */
  createdAt: UtcTime
}
export interface LoginRequest {
  /** 登录账号，同注册规范。 */
  username: string
  /** 原样密码，不trim。 */
  password: string
}
export interface LoginResponse {
  /** 当前客户本人资料。 */
  customer: Customer
  /** 三端均返回的非空opaque会话令牌。 */
  sessionToken: string
  /** 会话到期时间。 */
  expiresAt: UtcTime
}
export type LogoutResponse = null
export interface UpdateProfileRequest {
  /** 新昵称，trim后1～64字符。 */
  nickname: string
}
export type UpdateProfileResponse = Customer
export type ChangePasswordRequest = {
  /** 新密码，15～128个Unicode字符。 */
  newPassword: string
} & ({
  /** 已有密码时必须验证当前密码。 */
  currentPassword: string
  /** 已有密码时禁止同时设置账号。 */
  username?: never
  /** 已有密码时禁止短信挑战。 */
  challengeId?: never
  /** 已有密码时禁止短信验证码。 */
  code?: never
} | {
  /** 首次设置的登录账号。 */
  username: string
  /** set_password用途的短信校验UUID。 */
  challengeId: string
  /** 6位数字验证码，保留前导0。 */
  code: string
  /** 首次设置没有旧密码，禁止伪造该字段。 */
  currentPassword?: never
})
export type ChangePasswordResponse = null
export type SmsPurpose = 'login' | 'bind_phone' | 'set_password' | 'change_phone' | 'reset_password'
export interface SendSmsCodeRequest {
  /** 大陆11位已填写手机号。 */
  phone: string
  /** 验证用途，禁止跨用途消费。 */
  purpose: SmsPurpose
}
export interface SendSmsCodeResponse {
  /** 本次短信校验UUID。 */
  challengeId: string
  /** 验证码失效时间。 */
  expiresAt: UtcTime
  /** 后端规定的重发等待秒数。 */
  resendAfterSeconds: number
}
export interface SmsLoginRequest {
  /** login用途对应的手机号。 */
  phone: string
  /** 本次短信校验UUID。 */
  challengeId: string
  /** 6位数字验证码字符串。 */
  code: string
  /** 已同意协议，新号码会自动注册。 */
  acceptedTerms: true
}
export interface SmsLoginResponse extends LoginResponse {
  /** 本次是否自动注册新客户。 */
  isNewCustomer: boolean
}
export interface BindPhoneRequest {
  /** 待首次绑定的手机号。 */
  phone: string
  /** 当前原样密码。 */
  currentPassword: string
  /** bind_phone用途短信校验UUID。 */
  challengeId: string
  /** 6位数字验证码字符串。 */
  code: string
}
export type BindPhoneResponse = Customer

export type ChangePhoneRequest = {
  /** 待换绑的新手机号，不得与当前号码相同。 */
  phone: string
  /** 新号码的change_phone用途短信校验UUID。 */
  challengeId: string
  /** 新号码的6位数字验证码，保留前导0。 */
  code: string
} & ({
  /** 已设置密码时核验当前原样密码。 */
  currentPassword: string
  oldChallengeId?: never
  oldCode?: never
} | {
  /** 未设置密码时，核验原绑定手机号的change_phone挑战。 */
  oldChallengeId: string
  /** 原号码的6位数字验证码。 */
  oldCode: string
  currentPassword?: never
})
/** 换绑成功后全部会话失效，须重新登录。 */
export type ChangePhoneResponse = null
export interface ResetPasswordRequest {
  /** 已绑定且已有账号密码的手机号，不创建新账户。 */
  phone: string
  /** reset_password用途短信校验UUID。 */
  challengeId: string
  /** 6位数字验证码，保留前导0。 */
  code: string
  /** 15～128个Unicode字符，原样处理。 */
  newPassword: string
}
/** 重置成功撤销目标客户全部会话，不自动登录。 */
export type ResetPasswordResponse = null
