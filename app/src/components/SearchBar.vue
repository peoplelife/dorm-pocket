<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiIcon from './UiIcon.vue'

withDefaults(defineProps<{ placeholder?: string; submitButton?: boolean }>(), { placeholder: '搜索零食、口味、快乐' })
const value = defineModel<string>({ required: true })
defineEmits<{ search: [keyword: string] }>()
</script>

<template>
  <view class="search-bar">
    <UiIcon name="search" :size="20" />
    <input v-model="value" type="text" :placeholder="placeholder" :aria-label="placeholder" confirm-type="search" maxlength="50" @confirm="$emit('search', value.trim())" />
    <UiButton v-if="submitButton" class="search-button" @click="$emit('search', value.trim())">搜索</UiButton>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.search-bar { display: flex; align-items: center; gap: 10px; padding: 0 7px 0 13px; min-height: 44px; border-radius: 16px; background: theme.$color-input-fill; }
input { flex: 1; min-width: 0; font-size: 13px; min-height: 44px; }
.search-button { display: grid; place-items: center; min-height: 44px; padding: 0 14px; background: theme.$color-primary; color: white; font-size: 12px; border-radius: 12px; background-clip: padding-box; border-block: 6px solid transparent; }
</style>
