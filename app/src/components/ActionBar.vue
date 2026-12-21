<script setup lang="ts">
defineProps<{ aboveTab?: boolean }>()
</script>

<template>
  <view class="action-bar" :class="{ 'above-tab': aboveTab }"><slot /></view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.action-bar { display: flex; align-items: center; justify-content: space-between; gap: 10px; min-height: 68px; padding: 10px theme.$page-gutter calc(10px + env(safe-area-inset-bottom, 0px)); background: white; }
.above-tab { padding-bottom: 6px; }
@media (max-width: 355px) { .action-bar { padding-inline: 12px; gap: 6px; flex-wrap: wrap; } }
</style>
