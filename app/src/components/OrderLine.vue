<script setup lang="ts">
import type { OrderLine } from '@/types/shop'
import { formatPrice } from '@/utils/money'

defineProps<{ item: OrderLine; compact?: boolean; priceInline?: boolean }>()
</script>

<template>
  <view class="line-item" :class="{ compact }">
    <slot name="leading" />
    <image v-if="item.coverImageUrl" class="line-photo" :src="item.coverImageUrl" mode="aspectFill" />
    <view class="line-copy">
      <text class="line-name">{{ item.name }}</text>
      <text class="muted">{{ item.specName }}</text>
      <text v-if="item.member" class="member">{{ item.member }}</text>
      <text v-if="priceInline" class="line-price">{{ item.priceUnavailable ? '暂不可售' : formatPrice(item.priceCents) }}</text>
    </view>
    <view class="end">
      <slot name="end">
        <text class="line-amount">{{ item.priceUnavailable ? '暂不可售' : formatPrice(item.priceCents * item.quantity) }}</text>
        <text class="muted">× {{ item.quantity }}</text>
      </slot>
    </view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.line-item { display: flex; align-items: center; gap: 10px; min-width: 0; }
.line-photo { flex: none; width: 66px; height: 66px; border-radius: 12px; }
.compact .line-photo { width: 51px; height: 51px; border-radius: 10px; }
.line-copy { min-width: 0; flex: 1; display: flex; flex-direction: column; gap: 3px; }
.line-name { font-weight: 700; overflow-wrap: anywhere; }
.muted, .member { font-size: 11px; }
.member { color: theme.$color-primary; }
.line-price { color: theme.$color-price-small; font-weight: 700; }
.end { flex: none; display: flex; flex-direction: column; gap: 6px; align-items: flex-end; }
.line-amount { font-weight: 700; }
@media (max-width: 355px) { .line-item { gap: 6px; } .line-photo { width: 48px; height: 48px; } }
</style>
