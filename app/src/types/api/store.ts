import type { PaymentScene } from './payment'

export interface GroupRules {
  /** 最少不同成员数。 */
  minMembers: number
  /** 最多成员数。 */
  maxMembers: number
  /** 开放时长，分钟。 */
  durationMinutes: number
}
export interface StoreInfo {
  /** 店铺名称。 */
  name: string
  /** 店铺配置及下单选项是否齐备，不代表已接通支付。 */
  canOrder: boolean
  /** 当前不可下单原因，可空。 */
  unavailableReason: string | null
  /** 基础配送费，整数分。 */
  deliveryFeeCents: number
  /** 优惠后商品免配送门槛，整数分，null为无门槛优惠。 */
  freeDeliveryThresholdCents: number | null
  /** 最短预计送达分钟数。 */
  etaMinMinutes: number
  /** 最长预计送达分钟数。 */
  etaMaxMinutes: number
  /** 付款时限，分钟。 */
  paymentTimeoutMinutes: number
  /** 新团人数及有效期规则。 */
  groupRules: GroupRules
  /** 当前端可选的支付场景；微信、支付宝当前通过渠道占位完成付款流程，不发生真实扣款。 */
  paymentScenes: PaymentScene[]
  /** 客服联系说明，可空。 */
  supportContact: string | null
  /** 用户协议地址，可空。 */
  userAgreementUrl: string | null
  /** 隐私政策地址，可空。 */
  privacyPolicyUrl: string | null
  /** 账户注销指引地址，可空。 */
  accountClosureUrl: string | null
}
export type GetStoreResponse = StoreInfo
