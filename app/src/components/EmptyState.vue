<script setup lang="ts">
import UiIcon from './UiIcon.vue'

withDefaults(defineProps<{ title?: string; description?: string; icon?: string }>(), {
  title: '暂无数据', description: '', icon: 'box',
})
</script>

<template>
  <view class="empty-state" role="status" aria-live="polite">
    <view class="empty-state__illustration" aria-hidden="true">
      <slot name="illustration">
        <view class="empty-state__halo" />
        <view class="empty-state__tile"><UiIcon :name="icon" :size="42" /></view>
        <view class="empty-state__dot" /><view class="empty-state__spark" />
      </slot>
    </view>
    <text class="empty-state__title">{{ title }}</text>
    <text v-if="description" class="empty-state__description">{{ description }}</text>
    <view v-if="$slots.default" class="empty-state__actions"><slot /></view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; width: 100%; min-width: 0; min-height: 230px; padding: 30px 16px; text-align: center; overflow-wrap: anywhere; }
.empty-state__illustration { position: relative; width: 112px; max-width: 100%; height: 100px; flex: none; margin-bottom: 18px; }
.empty-state__halo { position: absolute; inset: 3px 7px; border-radius: 50%; background: theme.$color-surface-muted; }
.empty-state__tile { position: absolute; inset: 15px 24px; display: flex; align-items: center; justify-content: center; border-radius: 25px 8px 25px 8px; background: theme.$color-success-surface; border: 1px solid theme.$color-border; transform: rotate(-8deg); }
.empty-state__tile :deep(.ui-icon) { transform: rotate(8deg); }
.empty-state__dot { position: absolute; top: 9px; right: 7px; width: 12px; height: 12px; border-radius: 50%; background: theme.$color-accent; }
.empty-state__spark { position: absolute; bottom: 7px; left: 10px; width: 18px; height: 5px; border-radius: 4px; background: theme.$color-border; transform: rotate(-35deg); }
.empty-state__title { max-width: 100%; color: theme.$color-text-secondary; font-size: 15px; font-weight: 600; line-height: 1.6; }
.empty-state__description { max-width: 260px; margin-top: 7px; color: theme.$color-icon-muted; font-size: 12px; line-height: 1.7; }
.empty-state__actions { max-width: 100%; margin-top: 12px; }
</style>
