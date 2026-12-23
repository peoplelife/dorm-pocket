<script setup lang="ts">
import { ref, useAttrs, type StyleValue } from 'vue'

defineOptions({ inheritAttrs: false })
const props = withDefaults(defineProps<{ modelValue?: string | number | null; disabled?: boolean; appearance?: 'default' | 'plain' }>(), { modelValue: '', appearance: 'default' })
const emit = defineEmits<{ 'update:modelValue': [value: string]; focus: []; blur: [value: string] }>()
const attrs = useAttrs()
const focused = ref(false)

function fieldAttrs() {
  const { class: className, style, ...inputAttrs } = attrs
  return inputAttrs
}
function focus() { focused.value = true; emit('focus') }
function blur(value: string) { focused.value = false; emit('blur', value) }
</script>

<template>
  <view class="ui-input" :class="[attrs.class, { 'is-plain': appearance === 'plain', 'is-focused': focused, 'is-disabled': disabled }]" :style="attrs.style as StyleValue">
    <up-input v-input-label class="ui-input__field" color="inherit" font-size="inherit" v-bind="fieldAttrs()" border="none" :model-value="props.modelValue ?? ''" :disabled="disabled" @update:model-value="emit('update:modelValue', $event)" @focus="focus" @blur="blur">
      <template v-if="$slots.prefix" #prefix><slot name="prefix" /></template>
      <template v-if="$slots.suffix" #suffix><slot name="suffix" /></template>
    </up-input>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/control";
.ui-input { @include control.field; }
.ui-input__field { flex: 1; min-width: 0; width: 100%; }
.ui-input :deep(.u-input__content__field-wrapper) { min-width: 0; }
.ui-input :deep(.u-input__content__field-wrapper__field) { height: 20px; line-height: 20px; }
.ui-input :deep(.u-input__content__prefix-icon), .ui-input :deep(.u-input__content__subfix-icon) { display: flex; flex: none; align-items: center; gap: 8px; }
</style>
