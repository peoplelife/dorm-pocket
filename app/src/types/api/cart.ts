import type { Id } from './common'
import type { VariantStatus } from './catalog'

export interface CartLine extends VariantStatus {
  /** 当前购物袋数量，1～99件。 */
  quantity: number
  /** 是否勾选参与本次结算。 */
  selected: boolean
}
export interface CartSnapshot {
  /** 本人购物袋全部条目，包含暂不可售条目。 */
  items: CartLine[]
}
export interface AddCartItemsRequest {
  /** 本次新增数量，1～100种不重复规格，整组一次提交。 */
  items: { variantId: Id; quantity: number }[]
}
export interface SetCartQuantityRequest {
  /** 当前购物袋规格ID。 */
  variantId: Id
  /** 修改后的绝对数量，1～99件。 */
  quantity: number
}
export interface SetCartSelectionRequest {
  /** 本次修改的规格ID，1～100种。 */
  variantIds: Id[]
  /** 目标勾选状态。 */
  selected: boolean
}
export interface RemoveCartItemsRequest {
  /** 本次移除的规格ID，1～100种。 */
  variantIds: Id[]
}
