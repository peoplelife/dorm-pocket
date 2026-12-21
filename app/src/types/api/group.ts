import type { Availability } from './catalog'
import type { DeliveryAddress, Id, Money, PageQuery, PageResult, UtcTime, Version } from './common'

export type GroupStatus = 'open' | 'locked' | 'completed' | 'cancelled' | 'expired'
export type GroupScope = 'current' | 'history'
export interface GroupSummary {
  /** 拼单ID。 */
  id: Id
  /** 服务端有效状态。 */
  status: GroupStatus
  /** 本人是否发起人。 */
  isHost: boolean
  /** 发起人当前昵称。 */
  hostNickname: string
  /** 建团时填写的楼栋。 */
  buildingName: string
  /** 房间快照，非发起人或未填写时null。 */
  room: string | null
  /** 最低成团人数。 */
  minMembers: number
  /** 人数上限。 */
  maxMembers: number
  /** 当前未退出人数，含发起人。 */
  memberCount: number
  /** 选购截止时间。 */
  expiresAt: UtcTime
  /** 拼单创建时间。 */
  createdAt: UtcTime
  /** 已生成订单ID，否则null。 */
  orderId: Id | null
  /** 在团成员选购的商品总件数。 */
  itemCount: number
  /** 最多两张不重复商品图，没有图片则空数组。 */
  previewImageUrls: string[]
  /** 开放且可计算时预计金额，整数分；其他情况null。 */
  money: Money | null
}
export interface GetGroupsRequest extends PageQuery {
  /** current当前、history历史，缺省current。 */
  scope?: GroupScope
}
export type GetGroupsResponse = PageResult<GroupSummary>
export interface GroupMember {
  /** 成员客户ID。 */
  customerId: Id
  /** 当前昵称。 */
  nickname: string
  /** 是否发起人。 */
  isHost: boolean
  /** 本次加入时间。 */
  joinedAt: UtcTime
}
export interface GroupItem {
  /** 成员记录ID。 */
  memberId: Id
  /** 选购客户ID。 */
  selectedByCustomerId: Id
  /** 选购人当前昵称。 */
  selectedByNickname: string
  /** 选购规格ID。 */
  variantId: Id
  /** 商品名称。 */
  productName: string
  /** 规格名称。 */
  variantName: string
  /** 商品图片，可空。 */
  coverImageUrl: string | null
  /** 本成员数量，1～99。 */
  quantity: number
  /** 当前单买价，整数分，不可售时null。 */
  unitPriceCents: number | null
  /** 预计成交单价，整数分，不可售时null。 */
  payableUnitPriceCents: number | null
  /** 当前可售数量，尚未占用。 */
  availableQuantity: number
  /** 规格可售状态。 */
  availability: Exclude<Availability, 'not_found'>
}
export interface GroupBuy {
  /** 拼单ID。 */
  id: Id
  /** 服务端有效团状态。 */
  status: GroupStatus
  /** 清单与成员版本，字符串。 */
  version: Version
  /** 发起客户ID。 */
  hostCustomerId: Id
  /** 本人是否发起人。 */
  isHost: boolean
  /** 最低人数快照。 */
  minMembers: number
  /** 最高人数快照。 */
  maxMembers: number
  /** 当前未退出人数。 */
  memberCount: number
  /** 截止时间。 */
  expiresAt: UtcTime
  /** 开放期邀请码，其余阶段null。 */
  invitationCode: string | null
  /** 实际公开邀请地址，未配置null。 */
  invitationUrl: string | null
  /** 已生成订单ID，否则null。 */
  orderId: Id | null
  /** 建团收货快照，成员的私密信息为null。 */
  deliveryAddress: DeliveryAddress
  /** 当前在团成员。 */
  members: GroupMember[]
  /** 当前在团成员选购明细。 */
  items: GroupItem[]
  /** 可计算时预计金额，否则null。 */
  money: Money | null
  /** 当前客户允许的操作。 */
  allowedActions: string[]
}
export interface CreateGroupRequest {
  /** 发起人本人常用地址ID。 */
  addressId: Id
}
export interface CreateGroupResponse {
  /** 新团ID。 */
  groupId: Id
  /** 初始团版本。 */
  version: Version
  /** 截止时间。 */
  expiresAt: UtcTime
}
export interface GetGroupRequest {
  /** 拼单ID。 */
  groupId: Id
}
export type GetGroupResponse = GroupBuy
export interface PreviewInviteRequest {
  /** 公开邀请码。 */
  invitationCode: string
}
export interface PreviewInviteResponse {
  /** 发起人昵称。 */
  hostNickname: string
  /** 楼栋公开快照。 */
  buildingName: string
  /** 当前人数。 */
  memberCount: number
  /** 人数上限。 */
  maxMembers: number
  /** 有效团状态。 */
  status: GroupStatus
  /** 截止时间。 */
  expiresAt: UtcTime
  /** 当前是否允许加入。 */
  canJoin: boolean
}
export type JoinGroupRequest = PreviewInviteRequest
export interface JoinGroupResponse {
  /** 已加入团ID。 */
  groupId: Id
  /** 加入后团版本。 */
  version: Version
  /** 加入时间。 */
  joinedAt: UtcTime
}
export interface SetGroupItemRequest extends GetGroupRequest {
  /** 本人选购规格ID。 */
  variantId: Id
  /** 绝对数量0～99，0为移除。 */
  quantity: number
}
export interface SetGroupItemResponse extends SetGroupItemRequest {
  /** 变更后的版本。 */
  version: Version
}
export type LeaveGroupRequest = GetGroupRequest
export type LeaveGroupResponse = null
export type CancelGroupRequest = GetGroupRequest
export interface CancelGroupResponse extends GetGroupRequest {
  /** 取消后团状态。 */
  status: GroupStatus
  /** 取消后的版本。 */
  version: Version
}
