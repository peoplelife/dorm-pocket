<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { onHide, onLoad, onShow } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageShell from '@/components/PageShell.vue'
import QuantityStepper from '@/components/QuantityStepper.vue'
import UiButton from '@/components/UiButton.vue'
import UiIcon from '@/components/UiIcon.vue'
import UiSearch from '@/components/UiSearch.vue'
import * as catalogApi from '@/api/catalog'
import * as groupApi from '@/api/group'
import { ApiError, showError } from '@/api/request'
import type { Category, ProductSort, ProductSummary } from '@/types/api/catalog'
import type { GroupBuy } from '@/types/api/group'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import { formatPrice } from '@/utils/money'

interface SnackRow {
  productId: string
  categoryId: string
  name: string
  coverImageUrl: string
  variantId: string
  variantName: string
  priceCents: number
  groupPriceCents: number | null
  availableQuantity: number
  availability: 'available' | 'sold_out' | 'unavailable'
}

const session = useSessionStore()
const shop = useShopStore()
const groupId = ref('')
const group = ref<GroupBuy | null>(null)
const categories = ref<Category[]>([])
const products = ref<ProductSummary[]>([])
const total = ref(0)
const page = ref(0)
const keyword = ref('')
const categoryId = ref('')
const sortBy = ref<ProductSort>('default')
const quantities = ref<Record<string, number>>({})
const originalQuantities = ref<Record<string, number>>({})
const prices = ref<Record<string, number>>({})
const selectedProductIds = ref<Record<string, string>>({})
const loading = ref(false)
const loadingProducts = ref(false)
const failed = ref(false)
const saving = ref(false)
const visible = ref(false)
const initialized = ref(false)
let loadRevision = 0
let productsRevision = 0
let debounce: ReturnType<typeof setTimeout> | undefined

const editable = computed(() => group.value?.status === 'open' && group.value.allowedActions.includes('edit_own_items'))
const selectedCount = computed(() => Object.values(quantities.value).reduce((sum, quantity) => sum + quantity, 0))
const selectedTotal = computed(() => Object.entries(quantities.value).reduce((sum, [variantId, quantity]) => sum + (prices.value[variantId] ?? 0) * quantity, 0))
const rows = computed<SnackRow[]>(() => {
  const result: SnackRow[] = products.value.map(product => ({
    productId: product.id,
    categoryId: product.categoryId,
    name: product.name,
    coverImageUrl: product.coverImageUrl,
    variantId: product.defaultVariant.id,
    variantName: product.defaultVariant.name,
    priceCents: product.defaultVariant.priceCents,
    groupPriceCents: product.defaultVariant.groupPriceCents,
    availableQuantity: product.defaultVariant.availableQuantity,
    availability: product.defaultVariant.availability,
  }))
  const displayedVariants = new Set(result.map(row => row.variantId))
  const currentProducts = new Map(products.value.map(product => [product.id, product]))
  for (const item of group.value?.items ?? []) {
    if (item.selectedByCustomerId !== session.user?.id || displayedVariants.has(item.variantId)) continue
    const product = currentProducts.get(selectedProductIds.value[item.variantId])
    if (!product) continue
    result.push({
      productId: product.id,
      categoryId: product.categoryId,
      name: item.productName,
      coverImageUrl: item.coverImageUrl ?? product.coverImageUrl,
      variantId: item.variantId,
      variantName: item.variantName,
      priceCents: item.unitPriceCents ?? item.payableUnitPriceCents ?? 0,
      groupPriceCents: item.payableUnitPriceCents,
      availableQuantity: item.availableQuantity,
      availability: item.availability,
    })
    displayedVariants.add(item.variantId)
  }
  return result
})

function initializeSelection(value: GroupBuy) {
  const nextQuantities: Record<string, number> = {}
  const nextPrices: Record<string, number> = {}
  for (const item of value.items) {
    if (item.selectedByCustomerId !== session.user?.id) continue
    nextQuantities[item.variantId] = item.quantity
    nextPrices[item.variantId] = item.payableUnitPriceCents ?? item.unitPriceCents ?? 0
  }
  quantities.value = { ...nextQuantities }
  originalQuantities.value = { ...nextQuantities }
  prices.value = { ...nextPrices }
}

async function fetchProducts(more = false) {
  if (more && (loadingProducts.value || page.value === 0 || products.value.length >= total.value)) return
  const current = ++productsRevision
  if (!more) {
    page.value = 0
    total.value = 0
    products.value = []
  }
  loadingProducts.value = true
  failed.value = false
  try {
    const result = await catalogApi.getProducts({
      page: more ? page.value + 1 : 1,
      pageSize: 20,
      categoryId: categoryId.value || undefined,
      keyword: keyword.value.trim() || undefined,
      sortBy: sortBy.value,
    }, { loading: false })
    if (current !== productsRevision || !visible.value) return
    products.value = more ? [...products.value, ...result.items] : result.items
    page.value = result.page
    total.value = result.total
    for (const product of result.items) {
      prices.value[product.defaultVariant.id] = product.defaultVariant.groupPriceCents ?? product.defaultVariant.priceCents
    }
  } catch (cause) {
    if (current === productsRevision) {
      failed.value = true
      if (!(cause instanceof ApiError)) showError(cause)
    }
  } finally {
    if (current === productsRevision) loadingProducts.value = false
  }
}

async function load() {
  const current = ++loadRevision
  initialized.value = false
  if (!groupId.value) {
    uni.showToast({ title: '拼单信息不存在', icon: 'none' })
    uni.navigateBack()
    return
  }
  if (!await session.ensure()) return
  loading.value = true
  failed.value = false
  try {
    const [value, categoryList] = await Promise.all([
      groupApi.getGroup({ groupId: groupId.value }, { loading: false }),
      catalogApi.getCategories({ loading: false }),
    ])
    if (current !== loadRevision || !visible.value) return
    const variantIds = [...new Set(value.items.filter(item => item.selectedByCustomerId === session.user?.id).map(item => item.variantId))]
    const variants = variantIds.length ? await catalogApi.batchQueryVariants({ variantIds }, { loading: false }) : []
    if (current !== loadRevision || !visible.value) return
    group.value = value
    shop.group = value
    categories.value = categoryList
    selectedProductIds.value = Object.fromEntries(variants.flatMap(variant => variant.productId ? [[variant.variantId, variant.productId]] : []))
    initializeSelection(value)
    initialized.value = true
    await fetchProducts()
  } catch (cause) {
    if (current === loadRevision) {
      failed.value = true
      if (!(cause instanceof ApiError)) showError(cause)
    }
  } finally {
    if (current === loadRevision) loading.value = false
  }
}

function changeQuantity(row: SnackRow, delta: number) {
  if (!editable.value || saving.value) return
  const current = quantities.value[row.variantId] ?? 0
  const next = Math.max(0, Math.min(99, current + delta))
  if (next > current && (row.availability !== 'available' || next > row.availableQuantity)) return
  prices.value[row.variantId] = row.groupPriceCents ?? row.priceCents
  quantities.value = { ...quantities.value, [row.variantId]: next }
}

function titleParts(name: string) {
  const query = keyword.value.trim()
  const index = query ? name.indexOf(query) : -1
  if (index < 0) return [{ text: name, highlighted: false }]
  return [
    { text: name.slice(0, index), highlighted: false },
    { text: name.slice(index, index + query.length), highlighted: true },
    { text: name.slice(index + query.length), highlighted: false },
  ].filter(part => part.text)
}

async function submit() {
  if (!editable.value || saving.value || loading.value) return
  const changed = Object.entries(quantities.value).filter(([variantId, quantity]) => quantity !== (originalQuantities.value[variantId] ?? 0))
  if (!changed.length) {
    uni.navigateBack()
    return
  }
  saving.value = true
  let wrote = false
  try {
    const result = await shop.mutateGroup(async () => {
      for (const [variantId, quantity] of changed) {
        await groupApi.setGroupItem({ groupId: groupId.value, variantId, quantity })
        wrote = true
      }
      return groupApi.getGroup({ groupId: groupId.value })
    })
    if (result) {
      group.value = result
      uni.navigateBack()
    }
  } catch (cause) {
    if (wrote) {
      try {
        const current = await groupApi.getGroup({ groupId: groupId.value }, { loading: false })
        group.value = current
        shop.group = current
        initializeSelection(current)
      } catch { /* Keep the last readable selection while the request layer reports the failure. */ }
    }
    if (!(cause instanceof ApiError)) showError(cause)
  } finally {
    saving.value = false
  }
}

watch([keyword, categoryId, sortBy], () => {
  if (!visible.value || !initialized.value) return
  ++productsRevision
  page.value = 0
  total.value = 0
  products.value = []
  loadingProducts.value = true
  failed.value = false
  clearTimeout(debounce)
  debounce = setTimeout(() => { void fetchProducts() }, 300)
}, { flush: 'sync' })

onLoad(params => { groupId.value = params?.id ?? '' })
onShow(() => { visible.value = true; void load() })
function stop() {
  visible.value = false
  initialized.value = false
  ++loadRevision
  ++productsRevision
  clearTimeout(debounce)
}
onHide(stop)
onBeforeUnmount(stop)
</script>

<template>
  <PageShell class="group-snack-picker">
    <template #header>
      <AppHeader title="加购我的零食" back />
    </template>

    <view class="picker-content">
      <view class="search-wrap">
        <UiSearch v-model="keyword" class="search-box" :class="{ searching: keyword }" placeholder="搜零食、口味、快乐" aria-label="搜索零食" :maxlength="-1" :icon-gap="8" :search-icon-size="18" color="#1a1c1a" placeholder-color="#717972">
          <template #suffix><UiButton v-if="keyword" class="clear-search" aria-label="清除搜索" @click="keyword = ''">×</UiButton></template>
        </UiSearch>
      </view>

      <scroll-view v-if="!keyword.trim()" class="category-strip" scroll-x :show-scrollbar="false" aria-label="零食分类">
        <view class="category-row">
          <UiButton class="filter-chip" :class="{ selected: !categoryId }" :aria-pressed="!categoryId" @click="categoryId = ''">全部推荐</UiButton>
          <UiButton v-for="category in categories" :key="category.id" class="filter-chip" :class="{ selected: categoryId === category.id }" :aria-pressed="categoryId === category.id" @click="categoryId = category.id">{{ category.name }}</UiButton>
        </view>
      </scroll-view>

      <view v-if="keyword.trim()" class="search-summary">
        共找到 <strong>{{ total }}</strong> 款“<span>{{ keyword.trim() }}</span>”相关零食
      </view>
      <view v-if="keyword.trim()" class="sort-row" role="group" aria-label="商品排序">
        <UiButton class="sort-chip" :class="{ selected: sortBy === 'default' }" :aria-pressed="sortBy === 'default'" @click="sortBy = 'default'">综合</UiButton>
        <UiButton class="sort-chip" :class="{ selected: sortBy === 'sales' }" :aria-pressed="sortBy === 'sales'" @click="sortBy = 'sales'">销量</UiButton>
        <UiButton class="sort-chip" :class="{ selected: sortBy === 'group_price' }" :aria-pressed="sortBy === 'group_price'" @click="sortBy = 'group_price'">拼单价</UiButton>
      </view>

      <scroll-view class="snack-list" :class="{ 'search-results': keyword.trim() }" scroll-y :show-scrollbar="false" @scrolltolower="products.length < total && !loadingProducts && fetchProducts(true)">
        <view v-if="rows.length" class="product-stack">
          <view v-for="row in rows" :key="row.variantId" class="snack-card">
            <view class="snack-image-wrap">
              <image class="snack-image" :src="row.coverImageUrl" mode="aspectFill" />
              <text v-if="!row.availability || row.availability === 'sold_out'" class="sold-out-label">暂时售罄</text>
            </view>
            <view class="snack-copy">
              <view class="snack-heading">
                <text class="snack-name"><text v-for="(part, index) in titleParts(row.name)" :key="index" :class="{ highlighted: part.highlighted }">{{ part.text }}</text></text>
                <text class="snack-variant">{{ row.variantName }}</text>
              </view>
              <view class="snack-meta">
                <view class="price-row">
                  <text class="group-price">{{ formatPrice(row.groupPriceCents ?? row.priceCents) }}</text>
                  <text v-if="row.groupPriceCents !== null && row.groupPriceCents < row.priceCents" class="original-price">{{ formatPrice(row.priceCents) }}</text>
                </view>
                <QuantityStepper
                  v-if="quantities[row.variantId]" class="quantity-control" :quantity="quantities[row.variantId]" :label="row.name"
                  :min="0" :max="row.availability === 'available' ? Math.min(99, row.availableQuantity) : 0" :disabled="!editable || saving"
                  @change="changeQuantity(row, $event - quantities[row.variantId])"
                >
                  <template #minus><UiIcon name="minus" :size="16" /></template>
                  <template #plus><UiIcon name="plus" :size="16" /></template>
                </QuantityStepper>
                <UiButton v-else class="quantity-button add" :disabled="!editable || saving || row.availability !== 'available' || row.availableQuantity < 1" :aria-label="'增加' + row.name" @click="changeQuantity(row, 1)"><UiIcon name="plus" :size="18" /></UiButton>
              </view>
            </view>
          </view>
        </view>
        <EmptyState v-else-if="!loadingProducts && !loading" :title="failed ? '零食暂时无法加载' : '没有找到相关零食'" :description="failed ? '' : '换个分类或关键词看看吧'" icon="search" />
        <view v-else-if="loadingProducts || loading" class="loading-placeholder" aria-label="正在加载零食" aria-busy="true" role="status"><up-skeleton v-for="n in 3" :key="n" class="skeleton-card" :title="false" avatar avatar-shape="square" :avatar-size="80" :rows="3" :rows-width="['70%', '45%', '55%']" :rows-height="[16, 12, 20]" /></view>
        <text v-if="products.length < total && loadingProducts" class="load-more">正在加载…</text>
      </scroll-view>
    </view>

    <template #footer>
      <view class="selection-footer">
        <view class="selection-summary"><text>已选{{ selectedCount }}件 · 合计</text><strong>{{ formatPrice(selectedTotal) }}</strong></view>
        <UiButton class="confirm-button" :disabled="!editable || saving || loading" @click="submit">{{ saving ? '正在加入…' : '选好了，加入拼单' }}</UiButton>
      </view>
    </template>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;

.group-snack-picker { height: 100vh; height: 100dvh; min-height: 0; overflow: hidden; background: #f9faf6; }
.group-snack-picker :deep(.page-header) { min-height: 56px; background: #f9faf6; box-shadow: 0 1px 2px #0000000d; }
.group-snack-picker :deep(.app-header) { min-height: 56px; padding-top: 0; padding-bottom: 0; }
.group-snack-picker :deep(.page-content) { display: flex; flex: 1; min-height: 0; overflow: hidden; }
.group-snack-picker :deep(.page-dock) { flex: none; border-top: 1px solid #e8ebe5; box-shadow: 0 -8px 24px #132b1810; }
.picker-content { display: flex; flex: 1; min-height: 0; flex-direction: column; background: #f9faf6; }
.search-wrap { flex: none; padding: 12px 16px 0; }
.search-box { display: flex; height: 44px; align-items: center; gap: 8px; padding: 0 14px; border-radius: 24px; background: #e7e9e5; color: #717972; }
.search-box.searching { background: #fff; box-shadow: 0 0 0 1px #234d3440, 0 1px 2px #0000000d; }
.clear-search { display: flex; flex: none; width: 22px; height: 22px; align-items: center; justify-content: center; border: 0; border-radius: 50%; background: #e2e3df; color: #414942; font-size: 16px; line-height: 1; }
.category-strip { flex: none; height: 44px; margin-top: 8px; white-space: nowrap; }
.category-row { display: inline-flex; gap: 8px; align-items: center; min-width: 100%; padding: 6px 16px; box-sizing: border-box; }
.filter-chip, .sort-chip { flex: none; min-height: 28px; padding: 5px 16px; border: 0; border-radius: 18px; background: #fff; color: #414942; font-size: 12px; line-height: 18px; white-space: nowrap; }
.filter-chip.selected, .sort-chip.selected { background: #234d34; color: #fff; }
.search-summary { flex: none; padding: 16px 16px 0; color: #414942; font-size: 12px; line-height: 18px; }
.search-summary strong { color: #1a1c1a; font-weight: 700; }
.search-summary span { color: #09361f; font-weight: 600; }
.sort-row { display: flex; flex: none; gap: 8px; align-items: center; padding: 8px 16px 0; }
.sort-chip { min-height: 28px; padding-inline: 14px; }
.snack-list { flex: 1; min-height: 0; margin-top: 8px; }
.product-stack { display: flex; flex-direction: column; gap: 12px; padding: 4px 16px 20px; }
.snack-card { display: flex; min-height: 104px; gap: 12px; align-items: center; padding: 12px; border-radius: 12px; background: #fff; box-shadow: 0 1px 1px #0000000d; box-sizing: border-box; }
.snack-image-wrap { position: relative; flex: none; width: 80px; height: 80px; overflow: hidden; border-radius: 8px; background: #f3f4f0; }
.snack-image { display: block; width: 100%; height: 100%; }
.sold-out-label { position: absolute; inset: auto 0 0; padding: 3px 2px; background: #1a1c1a9c; color: #fff; text-align: center; font-size: 10px; }
.snack-copy { display: flex; flex: 1; min-width: 0; min-height: 80px; flex-direction: column; justify-content: space-between; }
.search-results .snack-image-wrap { width: 96px; height: 96px; }
.search-results .snack-copy { min-height: 96px; }
.snack-heading { display: flex; min-width: 0; flex-direction: column; gap: 2px; }
.snack-name { display: block; overflow: hidden; color: #1a1c1a; font-size: 15px; font-weight: 600; line-height: 21px; text-overflow: ellipsis; white-space: nowrap; }
.snack-name :deep(.highlighted) { border-radius: 3px; background: #bfeecb80; color: #09361f; }
.snack-variant { overflow: hidden; color: #717972; font-size: 12px; line-height: 17px; text-overflow: ellipsis; white-space: nowrap; }
.snack-meta { display: flex; min-width: 0; align-items: center; justify-content: space-between; gap: 8px; padding-top: 4px; }
.price-row { display: flex; min-width: 0; align-items: baseline; gap: 6px; white-space: nowrap; }
.group-price { color: #812900; font-size: 18px; font-weight: 700; line-height: 24px; }
.original-price { color: #717972; font-size: 11px; text-decoration: line-through; }
.quantity-control { flex: none; gap: 8px; padding: 4px; border-radius: 20px; background: #f3f4f0; }
.snack-meta .quantity-control :deep(button) { flex: none; width: 28px; height: 28px; min-height: 28px; border-radius: 50%; background: #fff; color: #717972; }
.snack-meta .quantity-control :deep(.u-number-box__slot:last-child button) { background: #234d34; color: #fff; }
.quantity-control :deep(button[disabled]) { opacity: .45; }
.quantity-control :deep(.quantity) { width: 16px; color: #1a1c1a; text-align: center; font-size: 14px; }
.quantity-button { display: flex; flex: none; width: 28px; height: 28px; align-items: center; justify-content: center; padding: 0; border: 0; border-radius: 50%; background: #234d34; color: #fff; }
.quantity-button:disabled { opacity: .45; }
.selection-footer { display: flex; min-height: 68px; align-items: center; justify-content: space-between; gap: 12px; padding: 10px 16px calc(10px + env(safe-area-inset-bottom, 0px)); background: #fff; box-sizing: border-box; }
.selection-summary { display: flex; min-width: 0; align-items: baseline; flex-wrap: wrap; gap: 4px; color: #414942; font-size: 14px; line-height: 20px; }
.selection-summary strong { color: #812900; font-size: 18px; font-weight: 700; white-space: nowrap; }
.confirm-button { display: flex; flex: none; min-height: 44px; max-width: 56%; align-items: center; justify-content: center; padding: 0 18px; border: 0; border-radius: 24px; background: #234d34; color: #fff; font-size: 14px; font-weight: 400; line-height: 20px; white-space: nowrap; }
.confirm-button:disabled { opacity: .5; }
.loading-placeholder { display: flex; flex-direction: column; gap: 12px; padding: 4px 16px; }
.skeleton-card { flex: none; height: 104px; padding: 12px; border-radius: 12px; background: #fff; }
.skeleton-card :deep(.u-skeleton__wrapper__avatar) { margin-right: 12px; border-radius: 8px; }
.load-more { display: block; padding: 8px 0 16px; color: #717972; text-align: center; font-size: 12px; }
@media (prefers-reduced-motion: reduce) { .skeleton-card :deep(.animate) { animation: none; } }
@media (max-width: 350px) {
  .snack-card { gap: 9px; padding: 10px; }
  .snack-image-wrap { width: 72px; height: 72px; }
  .search-results .snack-image-wrap { width: 72px; height: 72px; }
  .search-results .snack-copy { min-height: 80px; }
  .snack-copy { min-height: 80px; }
  .quantity-control { gap: 4px; }
  .selection-footer { gap: 6px; padding-inline: 12px; }
  .selection-summary { font-size: 12px; }
  .selection-summary strong { font-size: 16px; }
  .confirm-button { padding-inline: 12px; font-size: 12px; }
}
</style>
