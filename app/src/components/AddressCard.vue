<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiIcon from './UiIcon.vue'
import type { ShopAddress } from '@/types/shop'

defineProps<{ address: ShopAddress; deliveryNote?: string; contact?: boolean }>()
defineEmits<{ choose: [] }>()
</script>

<template>
  <UiButton class="surface address-card" @click="$emit('choose')">
    <UiIcon name="pin" :size="19" />
    <view class="details">
      <text class="address-label">{{ address.label }}</text>
      <text v-if="contact" class="muted">{{ address.contact }}</text>
      <text class="delivery" :class="{ muted: !contact }">{{ address.detail }}<template v-if="deliveryNote"> · {{ deliveryNote }}</template></text>
    </view>
    <UiIcon name="arrow" :size="15" />
  </UiButton>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.address-card { display: flex; align-items: center; width: 100%; padding: 13px 15px; gap: 12px; text-align: left; min-height: 64px; }
.details { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.address-label { font-weight: 700; font-size: 15px; overflow-wrap: anywhere; }
.details > .muted { font-size: 12px; }
.delivery { font-size: 11px; color: theme.$color-primary; }
.delivery.muted { color: theme.$color-text-secondary; }
</style>
