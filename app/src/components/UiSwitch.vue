<script setup lang="ts">
import theme from '@/styles/ui-theme.module.scss'

defineOptions({ inheritAttrs: false })
const props = withDefaults(defineProps<{ modelValue?: boolean; disabled?: boolean; loading?: boolean }>(), { modelValue: false })
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; change: [value: boolean] }>()

function change(value: boolean) {
  if (props.disabled || props.loading) return
  emit('update:modelValue', value)
  emit('change', value)
}
function activate(event: KeyboardEvent) {
  if (!event.repeat) change(!props.modelValue)
}
</script>

<template>
  <up-switch
    class="ui-switch" :active-color="theme.primary" :inactive-color="theme.border"
    v-bind="$attrs" :model-value="modelValue" :disabled="disabled" :loading="loading"
    role="switch" :aria-checked="modelValue" :aria-disabled="disabled || loading || undefined" :tabindex="disabled || loading ? -1 : 0"
    @change="change" @keydown.enter.stop.prevent="activate" @keydown.space.stop.prevent="activate"
  >
    <template v-for="(_, name) in $slots" #[name]="slotProps"><slot :name="name" v-bind="slotProps" /></template>
  </up-switch>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.ui-switch:focus-visible { outline: 2px solid theme.$color-primary; outline-offset: 2px; }
</style>
