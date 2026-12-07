<script setup lang="ts">
import BottomNav from './BottomNav.vue'

defineProps<{
  tab?: 'home' | 'category' | 'cart' | 'profile'
  headerBackground?: string
}>()
</script>

<template>
  <view class="page-shell">
    <view v-if="$slots.header" class="page-header" :style="{ backgroundColor: headerBackground }">
      <slot name="header" />
    </view>
    <view v-else class="top-inset" aria-hidden="true" />
    <view class="page-content"><slot /></view>
    <view v-if="tab || $slots.footer" class="page-dock">
      <slot name="footer" />
      <BottomNav v-if="tab" :active="tab" />
    </view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.page-shell { display: flex; flex-direction: column; width: 100%; max-width: 560px; margin: 0 auto; min-height: 100vh; }
.page-header, .top-inset {
  flex: none;
  padding-top: max(var(--status-bar-height, 0px), env(safe-area-inset-top, 0px));
}
.page-header {
  position: sticky;
  top: 0;
  z-index: 6;
  background-color: theme.$color-background;
}
.page-content { flex: 1; min-width: 0; }
.page-dock {
  position: sticky;
  bottom: 0;
  width: 100%;
  z-index: 5;
  background: theme.$color-surface;
}
</style>
