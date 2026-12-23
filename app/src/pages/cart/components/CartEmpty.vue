<script setup lang="ts">
import { onMounted, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import ProductCard from '@/components/ProductCard.vue'
import UiButton from '@/components/UiButton.vue'
import { getProducts } from '@/api/catalog'
import type { ProductSummary } from '@/types/api/catalog'

defineProps<{ addingProducts: string[]; busy?: boolean }>()
defineEmits<{ browse: []; open: [id: string]; add: [productId: string, variantId: string] }>()
const products = ref<ProductSummary[]>([])

onMounted(async () => {
  try { products.value = (await getProducts({ page: 1, pageSize: 2 })).items }
  catch { /* 请求层统一提示错误，空态仍可前往分类。 */ }
})

function hasGroupDiscount(product: ProductSummary) {
  const variant = product.defaultVariant
  return variant.groupPriceCents !== null && variant.groupPriceCents < variant.priceCents
}
</script>

<template>
  <view class="cart-empty">
    <view class="cart-empty__hero">
      <EmptyState title="购物袋空空如也，快去给寝室补充快乐吧！" description="每一份深夜嘴馋，都有零食来治愈">
        <template #illustration>
          <view class="cart-empty__circle"><image src="/static/cart/empty-bag.svg" mode="aspectFit" /></view>
        </template>
        <UiButton class="cart-empty__browse" @click="$emit('browse')">
          <text>去逛逛零食站</text><image src="/static/cart/browse-arrow.svg" mode="aspectFit" aria-hidden="true" />
        </UiButton>
      </EmptyState>
    </view>
    <view v-if="products.length" class="cart-empty__recommendations">
      <view class="cart-empty__heading">
        <view class="cart-empty__title"><image src="/static/cart/recommendation-flame.svg" mode="aspectFit" aria-hidden="true" /><text>室友都在囤</text></view>
        <UiButton class="cart-empty__more" @click="$emit('browse')">更多推荐</UiButton>
      </view>
      <view class="cart-empty__grid">
        <ProductCard v-for="product in products" :key="product.id" :product="product" appearance="recommendation" :adding="busy || addingProducts.includes(product.id)" @open="id => $emit('open', id)" @add="(id, variantId) => $emit('add', id, variantId)">
          <template #badge>{{ hasGroupDiscount(product) ? '拼单优惠' : '寝室必备' }}</template>
          <template #add-icon><image class="cart-empty__plus" src="/static/cart/product-add.svg" mode="aspectFit" aria-hidden="true" /></template>
        </ProductCard>
      </view>
    </view>
  </view>
</template>

<style scoped lang="scss">
.cart-empty { display: flex; flex-direction: column; gap: 16px; min-width: 0; color: #1A1C1A; }
.cart-empty__hero { padding-block: 8px; }
.cart-empty :deep(.empty-state) { min-height: 0; padding: 48px 16px; border-radius: 16px; background: #F9FAF6; }
.cart-empty :deep(.empty-state__illustration) { width: 80px; height: 80px; margin-bottom: 20px; }
.cart-empty :deep(.empty-state__title) { color: #1A1C1A; font-size: 16px; font-weight: 400; line-height: 24px; }
.cart-empty :deep(.empty-state__description) { max-width: 100%; margin-top: 8px; color: #414942; font-size: 16px; line-height: 24px; }
.cart-empty :deep(.empty-state__actions) { margin-top: 28px; }
.cart-empty__circle { display: flex; align-items: center; justify-content: center; width: 80px; height: 80px; border-radius: 50%; background: #EBF2EA; box-shadow: 0 1px 1px rgb(0 0 0 / 5%); }
.cart-empty__circle image { width: 44px; height: 44px; }
.cart-empty__browse { display: flex; align-items: center; justify-content: center; gap: 6px; max-width: 100%; padding: 12px 28px; border-radius: 999px; background: #234D34; color: white; font-size: 16px; line-height: 24px; box-shadow: 0 1px 1px rgb(0 0 0 / 5%); }
.cart-empty__browse image { flex: none; width: 16px; height: 16px; }
.cart-empty__recommendations { padding-top: 8px; }
.cart-empty__heading { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 12px; min-height: 24px; }
.cart-empty__title { display: flex; align-items: center; gap: 6px; min-width: 0; font-size: 16px; line-height: 24px; }
.cart-empty__title image { flex: none; width: 24px; height: 24px; }
.cart-empty__more { flex: none; position: relative; color: #09361F; font-size: 16px; line-height: 24px; }
.cart-empty__more::before { content: ''; position: absolute; inset: -10px 0; }
.cart-empty__grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.cart-empty__plus { width: 14.02px; height: 20px; }
</style>
