<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { computed, ref, watch } from 'vue'
import { onLoad, onShow, onHide } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import ProductCard from '@/components/ProductCard.vue'
import SearchBar from '@/components/SearchBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getProducts } from '@/api/catalog'
import type { ProductSummary } from '@/types/api/catalog'
import { useShopStore } from '@/stores/shop'
import { openPage } from '@/utils/navigation'

const shop = useShopStore()
const selected = ref('')
const keyword = ref('')
const sections = computed(() => [{ id: '', name: '全部推荐' }, ...shop.categories])
const results = ref<ProductSummary[]>([])
const loading = ref(false)
const failed = ref(false)
const page = ref(0)
const total = ref(0)
let revision = 0
let debounce: ReturnType<typeof setTimeout> | undefined
async function fetchProducts(more = false) {
  const current = ++revision
  loading.value = true; failed.value = false
  if (!more) results.value = []
  try {
    const response = await getProducts({ page: more ? page.value + 1 : 1, pageSize: 20, categoryId: selected.value || undefined, keyword: keyword.value.trim() || undefined })
    if (current !== revision) return
    results.value = more ? [...results.value, ...response.items] : response.items
    page.value = response.page; total.value = response.total
  } catch { if (current === revision) { failed.value = true } }
  finally { if (current === revision) loading.value = false }
}
watch([selected, keyword], () => {
  ++revision; clearTimeout(debounce)
  debounce = setTimeout(() => { void fetchProducts() }, 300)
})
onShow(async () => {
  loading.value = true
  try { await shop.loadCategories(); await fetchProducts() }
  catch { failed.value = true }
  finally { loading.value = false }
})
onHide(() => { clearTimeout(debounce); ++revision })
onLoad((params) => {
  if (params?.category) selected.value = params.category
  if (params?.q) keyword.value = params.q
})
</script>

<template>
  <PageShell class="category-page" tab="category">
    <template #header>
      <AppHeader title="零食分类" subtitle="每一种嘴馋，都有答案" brand />
    </template>
    <view class="content search-wrap"><SearchBar v-model="keyword" /></view>
    <view class="catalog">
      <view class="sidebar">
        <UiButton v-for="entry in sections" :key="entry.id" :class="{ active: selected === entry.id }" @click="selected = entry.id">{{ entry.name }}</UiButton>
      </view>
      <view class="selection">
        <view class="callout">
          <image src="/static/icons/c7dec.svg" mode="scaleToFill" />
          <view><text class="callout-title">嘴馋补给 · 人气精选</text><text class="label">小份不纠结，室友一起囤</text></view>
          <image class="callout-icon" src="/static/icons/b9a10.svg" mode="aspectFit" />
        </view>
        <view v-if="results.length" class="items-list">
          <ProductCard v-for="item in results" :key="item.id" :product="item" :adding="shop.cartBusy || shop.addingProducts.includes(item.id)" row @open="id => openPage('product/index?id=' + id)" @add="shop.addProduct" />
        </view>
        <EmptyState v-if="!loading && !results.length" title="没有找到符合条件的零食" description="换个分类或关键词看看吧" icon="search" />
        <UiButton v-if="results.length && results.length < total && !loading && !failed" class="text-button" @click="fetchProducts(true)">加载更多</UiButton>
      </view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.category-page { height: 100vh; height: 100dvh; min-height: 0; overflow: hidden; }
.category-page :deep(.page-content) { display: flex; flex-direction: column; min-height: 0; overflow: hidden; }
.category-page :deep(.page-dock) { flex: none; }
.search-wrap { flex: none; padding-top: 2px; padding-bottom: 18px; }
.catalog { flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(75px, 25%) minmax(0, 1fr); }
.sidebar { min-height: 0; overflow-y: auto; display: flex; flex-direction: column; align-items: stretch; gap: 16px; background: theme.$color-input-fill; padding: 8px 9px; }
.sidebar button { flex: none; display: flex; align-items: center; min-height: 48px; text-align: left; padding: 6px 9px; font-size: 12px; color: theme.$color-text-secondary; }
.sidebar button.active { position: relative; border-radius: 14px 4px 16px 4px; background: white; font-weight: 700; color: theme.$color-primary; }
.sidebar button.active::before { content: ''; position: absolute; left: -9px; top: 13px; width: 4px; height: 23px; border-radius: 3px; background: theme.$color-primary; }
.selection { min-width: 0; min-height: 0; overflow-y: auto; padding: 0 20px 22px 14px; }
.callout { min-height: 64px; margin-bottom: theme.$space-medium; position: relative; display: flex; align-items: center; padding: 8px 26px 8px 13px; isolation: isolate; color: theme.$color-primary; }
.callout > image:first-child { position: absolute; inset: 0; height: 100%; width: 100%; z-index: -1; }
.callout > view { display: flex; flex-direction: column; }
.callout-title { font-weight: 700; }
.callout-icon { flex: none; width: 23px; height: 27px; margin-left: auto; }
@media (max-width: 355px) { .selection { padding-inline: 8px; } .callout-icon { display: none; } }
</style>
