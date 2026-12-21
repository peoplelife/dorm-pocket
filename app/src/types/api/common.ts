/** API ID 使用十进制字符串，禁止转换为 JS Number。 */
export type Id = string
/** 团版本使用十进制字符串，禁止数值运算。 */
export type Version = string
/** UTC ISO 8601 时间。 */
export type UtcTime = string
/** 当前运行端，由请求层统一确定。 */
export type ClientType = 'h5' | 'ios' | 'android'
export interface FieldError {
  /** 请求字段路径。 */
  field: string
  /** 可展示的校验说明。 */
  message: string
}
export interface ErrorDetails {
  /** 字段校验失败明细，仅40001使用。 */
  fields: FieldError[]
}
export interface ApiResponse<T> {
  /** 业务码，0成功。 */
  code: number
  /** 与业务码一致的成功标记。 */
  success: boolean
  /** 用户可读说明。 */
  message: string
  /** 成功业务结果，失败时null。 */
  data: T
  /** 请求追踪标识。 */
  traceId: string
  /** 服务端响应时间。 */
  timestamp: UtcTime
  /** 受控错误详情，成功时null。 */
  details: ErrorDetails | null
}
export interface PageQuery {
  /** 页码，从1开始，缺省1。 */
  page?: number
  /** 每页1～50条，缺省20。 */
  pageSize?: number
}
export interface PageResult<T> {
  /** 本页数据。 */
  items: T[]
  /** 当前页码。 */
  page: number
  /** 每页条数。 */
  pageSize: number
  /** 筛选后总条数。 */
  total: number
}
export interface Money {
  /** 商品原价合计，整数分。 */
  itemsAmountCents: number
  /** 商品优惠，整数分。 */
  discountCents: number
  /** 配送费，整数分。 */
  deliveryFeeCents: number
  /** 最终应付，整数分。 */
  totalCents: number
}
export interface DeliveryAddress {
  /** 用户填写的楼栋快照。 */
  buildingName: string
  /** 房间快照，成员查看时null。 */
  room: string | null
  /** 联系人快照，成员查看时null。 */
  recipientName: string | null
  /** 收货电话快照，成员查看时null。 */
  recipientPhone: string | null
}
