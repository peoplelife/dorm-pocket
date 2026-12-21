<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiIcon from './UiIcon.vue'
defineProps<{ quantity: number; label: string; disabled?: boolean; min?: number; max?: number; appearance?: 'pill' }>()
defineEmits<{ change: [quantity: number] }>()
</script>

<template>
  <view class="stepper" :class="{ pill: appearance === 'pill' }">
    <UiButton :disabled="disabled || (min != null && quantity <= min)" :aria-label="'减少' + label" @click="$emit('change', quantity - 1)"><slot name="minus"><UiIcon name="minus" :size="14" /></slot></UiButton>
    <text class="quantity">{{ quantity }}</text>
    <UiButton :disabled="disabled || (max != null && quantity >= max)" :aria-label="'增加' + label" @click="$emit('change', quantity + 1)"><slot name="plus"><UiIcon name="plusGreen" :size="14" /></slot></UiButton>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.stepper { display: flex; align-items: center; justify-content: center; background: theme.$color-surface-muted; border-radius: 8px; font-size: 12px; }
.stepper button { width: 32px; min-height: 38px; display: grid; place-items: center; }
@media (max-width: 355px) { .stepper button { width: 28px; } }
.stepper.pill { flex: none; gap: 8px; padding: 5px; border: 1px solid rgba(#E5E5E5, .5); border-radius: theme.$radius-pill; background: #F1F3ED; color: #262626; font-size: 14px; font-weight: 700; }
.pill button { flex: none; width: 28px; height: 28px; min-height: 28px; border-radius: 50%; background: theme.$color-surface; }
.pill button[disabled] { opacity: .4; }
.pill .quantity { min-width: 24px; text-align: center; line-height: 20px; }
</style>
