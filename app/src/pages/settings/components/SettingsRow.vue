<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'

defineProps<{ label: string; value?: string; valueTone?: 'primary'; small?: boolean; disabled?: boolean }>()
defineEmits<{ click: [] }>()
</script>

<template>
  <UiButton class="settings-row" :aria-label="label" :disabled="disabled" @click="$emit('click')">
    <text class="row-label">{{ label }}</text>
    <view class="row-value-wrap">
      <text v-if="value" class="row-value" :class="{ primary: valueTone === 'primary', small }">{{ value }}</text>
      <slot />
      <image class="row-chevron" src="/static/settings/chevron.svg" mode="aspectFit" aria-hidden="true" />
    </view>
    <view class="row-divider" aria-hidden="true" />
  </UiButton>
</template>

<style scoped lang="scss">
.settings-row { position: relative; display: flex; width: 100%; min-height: 57px; align-items: center; justify-content: space-between; gap: 12px; padding: 14px 16px; color: #1a1c1a; font-size: 14px; line-height: 20px; text-align: left; }
.settings-row:last-child { min-height: 56px; }
.row-label { flex: none; }
.row-value-wrap { display: flex; min-width: 0; align-items: center; justify-content: flex-end; gap: 6px; }
.row-value { min-width: 0; color: #414942; overflow-wrap: anywhere; text-align: right; }
.row-value.primary { color: #234d34; }
.row-value.small { font-size: 12px; line-height: 16px; }
.row-chevron { flex: none; width: 20px; height: 28px; }
.row-divider { position: absolute; right: 16px; bottom: 0; left: 16px; height: 1px; background: #edeeea; }
.settings-row:last-child .row-divider { display: none; }
</style>
