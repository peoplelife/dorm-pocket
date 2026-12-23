<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import UiSearch from '@/components/UiSearch.vue'

withDefaults(defineProps<{ placeholder?: string; submitButton?: boolean }>(), { placeholder: '搜索零食、口味、快乐' })
const value = defineModel<string>({ required: true })
const emit = defineEmits<{ search: [keyword: string] }>()

function search(keyword: string) {
  emit('search', keyword.trim())
}
</script>

<template>
  <UiSearch v-model="value" class="search-bar" :placeholder="placeholder" :aria-label="placeholder" @search="search">
    <template v-if="submitButton" #suffix><UiButton class="search-button" @click="search(value)">搜索</UiButton></template>
  </UiSearch>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;

.search-button { flex: none; display: grid; place-items: center; min-height: 44px; margin-left: 10px; padding: 0 14px; background: theme.$color-primary; color: white; font-size: 12px; border-radius: 12px; background-clip: padding-box; border-block: 6px solid transparent; }
</style>
