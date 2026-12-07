import type { Id, UtcTime } from './common'

export interface AddressInput {
  /** 自由填写楼栋，trim后1～80字符。 */
  buildingName: string
  /** 房间号，最多40字符，null或空白清空。 */
  room?: string | null
  /** 收货人，trim后1～80字符。 */
  recipientName: string
  /** 收货电话，7～32字符，与登录手机号独立。 */
  recipientPhone: string
  /** 是否默认，创建缺省false。 */
  isDefault?: boolean
}
export interface Address extends Required<AddressInput> {
  /** 本人地址ID。 */
  id: Id
  /** 创建时间。 */
  createdAt: UtcTime
  /** 最后修改时间。 */
  updatedAt: UtcTime
}
export type GetAddressesResponse = Address[]
export type CreateAddressRequest = AddressInput
export type CreateAddressResponse = Address
export interface UpdateAddressRequest {
  /** 待修改本人地址ID。 */
  addressId: Id
  /** 仅包含变化字段，至少一项；仅room允许null。 */
  body: Partial<AddressInput>
}
export type UpdateAddressResponse = Address
export interface DeleteAddressRequest {
  /** 待删除本人地址ID。 */
  addressId: Id
}
export type DeleteAddressResponse = null
