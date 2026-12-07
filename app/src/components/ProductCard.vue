<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiIcon from './UiIcon.vue'
import type { ProductSummary } from '@/types/api/catalog'
import { formatPrice } from '@/utils/money'

defineProps<{ product: ProductSummary; row?: boolean; adding?: boolean; appearance?: 'recommendation' }>()
defineEmits<{ open: [id: string]; add: [productId: string, variantId: string] }>()
</script>

<template>
  <view class="product-card" :class="{ row, recommendation: appearance === 'recommendation' }">
    <UiButton class="product-link" :aria-label="product.name" @click="$emit('open', product.id)">
      <view class="product-image">
        <image :src="product.coverImageUrl" mode="aspectFill" />
        <view v-if="$slots.badge" class="product-badge"><slot name="badge" /></view>
      </view>
      <view class="product-copy">
        <text class="product-name">{{ product.name }}</text>
        <text class="muted spec">{{ product.defaultVariant.name }}</text>
        <text class="price" :class="{ large: !row }">{{ formatPrice(product.defaultVariant.priceCents) }}</text>
      </view>
    </UiButton>
    <UiButton v-if="product.defaultVariant.availability === 'available'" class="add" :disabled="adding" :aria-label="'添加' + product.name" @click="$emit('add', product.id, product.defaultVariant.id)"><view class="add-tile"><slot name="add-icon"><UiIcon name="plus" :size="19" /></slot></view></UiButton>
    <text v-else class="sold-out muted">售罄</text>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.product-card { position: relative; min-width: 0; background: white; border-radius: 18px 6px 26px 6px; overflow: hidden; }
.product-link { width: 100%; text-align: left; display: flex; flex-direction: column; }
.product-image { flex: none; width: 100%; aspect-ratio: 169 / 125; position: relative; border-radius: 15px; overflow: hidden; background: theme.$color-surface-muted; }
.product-image image { display: block; height: 100%; width: 100%; }
.product-copy { width: 100%; min-width: 0; display: flex; flex-direction: column; align-items: flex-start; gap: 3px; padding: 8px 12px 12px; }
.product-name { font-weight: 700; overflow-wrap: anywhere; font-size: 15px; }
.spec { font-size: 11px; }
.price { margin-top: 10px; color: theme.$color-price-small; font-weight: 700; padding-right: 38px; }
.price.large { color: theme.$color-price; font-size: 21px; }
.tag { position: absolute; left: 9px; top: 9px; font-size: 10px; padding: 3px 6px; border-radius: 7px; color: theme.$color-primary; background: theme.$color-accent; }
.tag.cream { background: theme.$color-warning-surface; }
.add { position: absolute; right: 5px; bottom: 8px; width: 44px; height: 44px; display: grid; place-items: center; }
.add-tile { width: 31px; height: 31px; display: grid; place-items: center; color: white; background: theme.$color-primary; border-radius: 11px; }
.sold-out { position: absolute; bottom: 12px; right: 9px; font-size: 11px; }
.row .product-link { flex-direction: row; align-items: center; gap: 10px; padding: 10px 9px; }
.row .product-image { width: clamp(48px, 20vw, 78px); aspect-ratio: 1; border-radius: 12px; }
.row .product-copy { padding: 0; }
.row .price { margin-top: 3px; }
.row .add { bottom: 3px; right: 4px; }
.row-badge { color: theme.$color-primary; font-size: 10px; }
.recommendation { padding: 12px; border-radius: 12px; box-shadow: 0 1px 1px rgb(0 0 0 / 5%); }
.recommendation .product-link { height: 100%; }
.recommendation .product-image { height: 128px; aspect-ratio: auto; border-radius: 8px; }
.recommendation .product-badge { position: absolute; top: 8px; left: 8px; max-width: calc(100% - 16px); padding: 2px 8px; border-radius: 999px; color: #596C00; background: #D4ED79; font-size: 16px; line-height: 24px; overflow-wrap: anywhere; }
.recommendation .product-copy { flex: 1; gap: 0; padding: 8px 0 0; }
.recommendation .product-name { color: #1A1C1A; font-size: 16px; font-weight: 400; line-height: 24px; }
.recommendation .spec { color: #414942; font-size: 16px; line-height: 24px; overflow-wrap: anywhere; }
.recommendation .price { width: 100%; margin-top: auto; padding-top: 12px; padding-right: 36px; color: #1A1C1A; font-size: 16px; line-height: 32px; overflow-wrap: anywhere; }
.recommendation .add { right: 6px; bottom: 6px; }
.recommendation .add-tile { width: 32px; height: 32px; border-radius: 50%; background: #09361F; box-shadow: 0 1px 1px rgb(0 0 0 / 5%); }
.recommendation .sold-out { right: 12px; bottom: 16px; color: #414942; font-size: 12px; }
@media (max-width: 353px) { .product-copy { padding-inline: 8px; } .row .product-image { width: 50px; } }
</style>
