import type { Id, PageQuery, PageResult } from './common'

export type Availability = 'available' | 'sold_out' | 'unavailable' | 'not_found'
export interface Category {
  /** 分类ID。 */
  id: Id
  /** 分类名称。 */
  name: string
  /** 分类图标地址，未配置null。 */
  iconUrl: string | null
}
export interface Variant {
  /** 规格ID。 */
  id: Id
  /** 规格名称。 */
  name: string
  /** 单买价，整数分。 */
  priceCents: number
  /** 拼单价，整数分，无优惠时null。 */
  groupPriceCents: number | null
  /** 实存减占用的可售数量。 */
  availableQuantity: number
  /** 启用规格的可售状态。 */
  availability: 'available' | 'sold_out'
}
export interface ProductSummary {
  /** 商品ID。 */
  id: Id
  /** 分类ID。 */
  categoryId: Id
  /** 商品名称。 */
  name: string
  /** 商品主图地址。 */
  coverImageUrl: string
  /** ID最小的启用规格，售罄不切换。 */
  defaultVariant: Variant
}
export interface ProductDetail extends Omit<ProductSummary, 'defaultVariant'> {
  /** 纯文本描述，未填写为null。 */
  description: string | null
  /** 首个启用规格ID。 */
  defaultVariantId: Id
  /** 全部启用规格，按ID升序。 */
  variants: Variant[]
}
export interface VariantStatus {
  /** 原请求规格ID。 */
  variantId: Id
  /** 可公开商品ID，不可售时null。 */
  productId: Id | null
  /** 可公开商品名称，不可用时null。 */
  productName: string | null
  /** 可公开规格名，不可用时null。 */
  variantName: string | null
  /** 可公开主图，不可用时null。 */
  coverImageUrl: string | null
  /** 当前单买价，整数分，不可用时null。 */
  priceCents: number | null
  /** 当前拼单价，整数分，可空。 */
  groupPriceCents: number | null
  /** 可售数量，不可用时0。 */
  availableQuantity: number
  /** 是否可售、售罄、下架或不存在。 */
  availability: Availability
}
export type ProductSort = 'default' | 'sales' | 'group_price'
export type GetCategoriesResponse = Category[]
export interface GetProductsRequest extends PageQuery {
  /** 可选分类筛选。 */
  categoryId?: Id
  /** 可选商品名或启用规格名搜索。 */
  keyword?: string
  /** default推荐顺序、sales累计已付款件数、group_price拼单价升序。 */
  sortBy?: ProductSort
}
export type GetProductsResponse = PageResult<ProductSummary>
export interface GetProductRequest {
  /** 商品ID。 */
  productId: Id
}
export type GetProductResponse = ProductDetail
export interface BatchQueryVariantsRequest {
  /** 1～100个不重复规格ID，响应顺序同输入。 */
  variantIds: Id[]
}
export type BatchQueryVariantsResponse = VariantStatus[]
