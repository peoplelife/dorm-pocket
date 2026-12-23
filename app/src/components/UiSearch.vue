<script setup lang="ts">
import { ref, useAttrs, type StyleValue } from 'vue'
import theme from '@/styles/ui-theme.module.scss'

defineOptions({ inheritAttrs: false })
const props = withDefaults(defineProps<{ modelValue?: string; disabled?: boolean; iconGap?: number }>(), { modelValue: '', iconGap: 10 })
const emit = defineEmits<{ 'update:modelValue': [value: string]; focus: [value: string]; blur: [value: string] }>()
const attrs = useAttrs()
const focused = ref(false)
function fieldAttrs() { const { class: className, style, ...searchAttrs } = attrs; return searchAttrs }
function focus(value: string) { focused.value = true; emit('focus', value) }
function blur(value: string) { focused.value = false; emit('blur', value) }
</script>

<template>
  <view class="ui-search" :class="[attrs.class, { 'is-focused': focused, 'is-disabled': disabled }]" :style="[attrs.style as StyleValue, { '--ui-search-icon-gap': iconGap + 'px' }]">
    <up-search v-input-label class="ui-search__field" :show-action="false" :animation="false" :clearabled="false" :maxlength="50" :height="44" search-icon="/static/icons/e0f21.svg" :search-icon-size="20" :color="theme.text" :placeholder-color="theme.secondary" :input-style="{ fontSize: '13px' }" v-bind="fieldAttrs()" bg-color="transparent" :model-value="props.modelValue" :disabled="disabled" @update:model-value="emit('update:modelValue', $event)" @focus="focus" @blur="blur" />
    <slot name="suffix" />
  </view>
</template>

<style scoped lang="scss">
@use "../styles/control";
@use "../styles/tokens" as theme;
.ui-search { @include control.field; & { min-height: 44px; padding: 0 7px 0 13px; border: 0; border-radius: 16px; background: theme.$color-input-fill; } }
.ui-search__field { flex: 1; min-width: 0; width: 0; }
.ui-search :deep(.u-search__content) { min-width: 0; padding: 0; border: 0; }
.ui-search :deep(.u-search__content__input) { min-width: 0; margin: 0 0 0 var(--ui-search-icon-gap); }
</style>
