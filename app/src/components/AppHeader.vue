<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiIcon from './UiIcon.vue'
import { goBack } from '@/utils/navigation'

defineProps<{ title: string; subtitle?: string; back?: boolean; brand?: boolean }>()
</script>

<template>
  <view class="app-header" :class="{ centered: back && !brand, brand }">
    <UiButton v-if="back" class="icon-button back" aria-label="返回" @click="goBack"><slot name="back-icon"><UiIcon name="back" :size="20" /></slot></UiButton>
    <view class="heading">
      <text class="title" role="heading">{{ title }}</text>
      <text v-if="subtitle" class="muted subtitle">{{ subtitle }}</text>
    </view>
    <view v-if="$slots.action" class="action"><slot name="action" /></view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.app-header { padding: 10px theme.$page-gutter 8px; display: flex; min-height: 54px; align-items: center; gap: 10px; }
.heading { display: flex; flex: 1; min-width: 0; align-items: baseline; gap: 12px; flex-wrap: wrap; }
.title { font-size: 18px; font-weight: 700; }
.brand .title { font-size: 25px; color: theme.$color-primary; }
.subtitle { font-size: 11px; }
.centered { display: grid; grid-template-columns: 67px minmax(0, 1fr) 67px; }
.centered .heading { justify-content: center; text-align: center; }
.action { justify-self: end; flex: none; }
.centered .action { max-width: 100%; }
.back { margin-left: -10px; }
.brand .back { margin-left: 0; width: 36px; min-height: 36px; border-radius: 50%; background: white; }
</style>
