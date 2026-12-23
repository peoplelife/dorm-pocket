<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import ProductCard from '@/components/ProductCard.vue'
import SearchBar from '@/components/SearchBar.vue'
import SnackBanner from '@/components/SnackBanner.vue'
import UiIcon from '@/components/UiIcon.vue'
import HomeSkeleton from '@/components/HomeSkeleton.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getProducts } from '@/api/catalog'
import type { ProductSummary } from '@/types/api/catalog'
import { useShopStore } from '@/stores/shop'
import { openPage, openTab, showPreview } from '@/utils/navigation'

const shop = useShopStore()
const products = ref<ProductSummary[]>([])
const loading = ref(false)
async function load() {
  if (loading.value) return
  loading.value = true
  products.value = []
  shop.store = null
  shop.categories = []
  try {
    const options = { loading: false }
    await Promise.allSettled([
      shop.loadStore(options), shop.loadCategories(options), shop.loadAddresses(options),
      getProducts({ page: 1, pageSize: 6 }, options).then(result => { products.value = result.items }),
    ])
  } finally { loading.value = false }
}
onShow(load)
const keyword = ref('')
function search(value: string) {
  openTab('category', '?q=' + encodeURIComponent(value))
}
function selectCategory(id: string) {
  openTab('category', '?category=' + encodeURIComponent(id))
}
</script>

<template>
  <PageShell tab="home">
    <AppHeader brand title="寝口袋" subtitle="把快乐，送到寝">
      <template #action>
        <UiButton class="icon-button" aria-label="消息" @click="showPreview('消息', '消息功能暂未开放。')"><UiIcon name="bell" :size="22" /></UiButton>
      </template>
    </AppHeader>
    <HomeSkeleton v-if="loading" />
    <view v-else class="content home">
      <view class="location">
        <UiButton class="address-button" @click="shop.chooseAddress()">
          <UiIcon name="pinSmall" :size="15" />
          <text>{{ shop.address.label }}</text>
          <UiIcon name="down" :size="15" />
        </UiButton>
        <text v-if="shop.store" class="muted delivery">全天营业</text>
      </view>
      <SearchBar v-model="keyword" placeholder="今晚追剧，想吃点什么？" submit-button @search="search" />
      <SnackBanner class="hero" :title="'今晚的快乐\n一袋就到位'" action="夜宵补给站" ticket @open="selectCategory('')" />

      <view class="categories">
        <UiButton v-for="entry in shop.categories" :key="entry.id" class="category" @click="selectCategory(entry.id)">
          <view class="category-icon" aria-hidden="true">
            <image v-if="entry.iconUrl" class="category-image" :src="entry.iconUrl" mode="aspectFit" />
            <text v-else>{{ entry.name.slice(0, 1) }}</text>
          </view>
          <text>{{ entry.name }}</text>
        </UiButton>
      </view>
      <view class="recommendation">
        <view class="split-row">
          <text class="section-title">室友都在囤</text>
          <UiButton class="text-button muted" @click="selectCategory('')">更多推荐 ↗</UiButton>
        </view>
        <text class="muted label">一起追剧的标配，闭眼选不踩雷</text>
      </view>
      <view class="products">
        <ProductCard
          v-for="item in products" :key="item.id" :product="item" :adding="shop.cartBusy || shop.addingProducts.includes(item.id)"
          @open="id => openPage('product/index?id=' + id)" @add="shop.addProduct"
        />
      </view>
      <EmptyState v-if="!products.length" title="商品正在准备中" description="暂时没有可展示的零食" />
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.home { padding-bottom: 18px; }
.location { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: -4px; margin-bottom: 5px; font-size: 12px; }
.address-button { display: flex; align-items: center; gap: 6px; min-height: 39px; min-width: 0; color: theme.$color-primary; text-align: left; }
.address-button text { overflow-wrap: anywhere; }
.delivery { font-size: 11px; flex: none; }
.hero { margin-top: 14px; }
.categories { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 3px; margin: 17px 0 14px; }
.category { display: flex; align-items: center; flex-direction: column; gap: 6px; min-width: 0; font-size: 11px; }
.category-icon { display: flex; align-items: center; justify-content: center; width: 46px; max-width: 100%; height: 46px; padding: 7px; overflow: hidden; border-radius: 23px 6px 23px 6px; font-size: 23px; background: #EEF0E5; }
.category-image { display: block; width: 28px; max-width: 100%; height: 28px; max-height: 100%; }
.category:nth-child(even) .category-icon { border-radius: 6px 23px 6px 23px; }
.recommendation { margin-bottom: 14px; }
.recommendation .section-title { font-size: 21px; }
.recommendation .text-button { min-height: 35px; }
.products { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
</style>
