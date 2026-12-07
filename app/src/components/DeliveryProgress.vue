<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { computed } from 'vue'
import { formatPrice } from '@/utils/money'
const props = defineProps<{ subtotal: number; threshold: number | null }>()
defineEmits<{ browse: [] }>()
const remaining = computed(() => props.threshold === null ? null : Math.max(0, props.threshold - props.subtotal))
const progress = computed(() => props.threshold !== null && props.threshold > 0 ? Math.min(100, props.subtotal / props.threshold * 100) : 100)
</script>

<template>
  <view v-if="threshold !== null" class="delivery-progress">
    <view class="progress-copy">
      <text>{{ remaining ? '再选 ' + formatPrice(remaining) + '，这单就免配送啦' : '已达到免配送门槛' }}</text>
      <UiButton v-if="remaining" class="text-button" @click="$emit('browse')">去凑单 →</UiButton>
    </view>
    <view class="track" role="progressbar" :aria-valuenow="Math.round(progress)" aria-valuemin="0" aria-valuemax="100"><view :style="{ width: progress + '%' }" /></view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.delivery-progress { border-radius: 14px; padding: 6px 13px 13px; background: theme.$color-success-surface; color: theme.$color-primary; }
.progress-copy { display: flex; align-items: center; justify-content: space-between; gap: 8px; font-size: 12px; }
.progress-copy button { flex: none; }
.track, .track view { height: 5px; border-radius: 5px; }
.track { background: #DAE3C8; }
.track view { background: theme.$color-primary; }
</style>
