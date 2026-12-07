<script setup lang="ts">
import { formatPrice } from '@/utils/money'
defineProps<{ subtotal: number; shipping: number; saving?: number }>()
</script>

<template>
  <view class="surface amount-summary">
    <view class="summary-row"><text class="muted">商品金额</text><text>{{ formatPrice(subtotal + (saving ?? 0)) }}</text></view>
    <view v-if="saving" class="summary-row"><text class="muted">拼单已省</text><text class="saving">{{ formatPrice(-saving) }}</text></view>
    <view class="summary-row"><text class="muted">配送费</text><text>{{ shipping ? formatPrice(shipping) : '免配送费' }}</text></view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.amount-summary { display: flex; flex-direction: column; gap: 11px; padding: 14px 16px; }
.summary-row { display: flex; justify-content: space-between; gap: 8px; font-size: 13px; }
.saving { color: theme.$color-price-small; }
</style>
