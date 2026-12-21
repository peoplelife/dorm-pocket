<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'

withDefaults(defineProps<{ title: string; icon?: string }>(), { icon: '/static/settings/back.svg' })
</script>

<template>
  <AppHeader :title="title" back class="settings-header">
    <template #back-icon><image class="back-icon" :src="icon" mode="aspectFit" aria-hidden="true" /></template>
  </AppHeader>
</template>

<style scoped lang="scss">
.settings-header { min-height: 56px; padding: 8px 16px; grid-template-columns: 40px minmax(0, 1fr) 40px; }
.settings-header :deep(.title) { color: #09361f; font-size: 18px; font-weight: 500; line-height: 24px; letter-spacing: -.45px; }
.settings-header :deep(.back) { width: 40px; min-height: 40px; margin-left: -8px; }
.back-icon { width: 24px; height: 24px; }
</style>
