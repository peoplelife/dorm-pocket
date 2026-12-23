<script setup lang="ts">
import theme from '@/styles/ui-theme.module.scss'

defineOptions({ inheritAttrs: false })
defineProps<{ percentage: number }>()
</script>

<template>
  <up-line-progress
    class="ui-progress" :active-color="theme.primary" :inactive-color="theme.border" :show-text="false"
    v-bind="$attrs" :percentage="percentage" :style="{ '--ui-progress-width': percentage + '%' }"
    role="progressbar" :aria-valuenow="Math.round(percentage)" :aria-valuemin="0" :aria-valuemax="100"
  >
    <template v-for="(_, name) in $slots" #[name]="slotProps"><slot :name="name" v-bind="slotProps" /></template>
  </up-line-progress>
</template>

<style scoped>
.ui-progress :deep(.u-line-progress__line) { width: var(--ui-progress-width) !important; }
</style>
