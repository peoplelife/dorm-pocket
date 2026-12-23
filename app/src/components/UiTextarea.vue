<script setup lang="ts">
import { ref, useAttrs, type StyleValue } from 'vue'

defineOptions({ inheritAttrs: false })
const props = withDefaults(defineProps<{ modelValue?: string | null; disabled?: boolean; appearance?: 'default' | 'plain'; textAlign?: 'left' | 'center' | 'right'; fontSize?: string | number; lineHeight?: string | number }>(), { modelValue: '', appearance: 'default', textAlign: 'left', fontSize: 14, lineHeight: 20 })
const emit = defineEmits<{ 'update:modelValue': [value: string]; focus: [event: unknown]; blur: [event: unknown] }>()
const attrs = useAttrs()
const focused = ref(false)
function fieldAttrs() { const { class: className, style, ...textareaAttrs } = attrs; return textareaAttrs }
function unit(value: string | number) { return typeof value === 'number' ? value + 'px' : value }
function focus(event: unknown) { focused.value = true; emit('focus', event) }
function blur(event: unknown) { focused.value = false; emit('blur', event) }
</script>

<template>
  <view class="ui-textarea" :class="[attrs.class, { 'is-plain': appearance === 'plain', 'is-focused': focused, 'is-disabled': disabled }]" :style="[attrs.style as StyleValue, { '--ui-field-text-align': textAlign, '--ui-field-font-size': unit(fontSize), '--ui-field-line-height': unit(lineHeight) }]">
    <up-textarea v-input-label class="ui-textarea__field" v-bind="fieldAttrs()" border="none" :custom-style="{ padding: '0', backgroundColor: 'transparent' }" :model-value="props.modelValue ?? ''" :disabled="disabled" @update:model-value="emit('update:modelValue', $event)" @focus="focus" @blur="blur" />
  </view>
</template>

<style scoped lang="scss">
@use "../styles/control";
.ui-textarea { @include control.field; & { align-items: flex-start; } }
.ui-textarea__field { flex: 1; min-width: 0; width: 100%; }
.ui-textarea :deep(.u-textarea__field) { color: inherit; text-align: var(--ui-field-text-align); font-size: var(--ui-field-font-size); line-height: var(--ui-field-line-height); overflow-wrap: anywhere; }
</style>
