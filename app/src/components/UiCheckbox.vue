<script setup lang="ts">
import theme from '@/styles/ui-theme.module.scss'

defineOptions({ inheritAttrs: false })
const props = defineProps<{ checked?: boolean; disabled?: boolean }>()
const emit = defineEmits<{ 'update:checked': [checked: boolean]; change: [checked: boolean] }>()

function change(checked: boolean) {
  if (props.disabled) return
  emit('update:checked', checked)
  emit('change', checked)
}
function activate(event: KeyboardEvent) {
  if (!event.repeat) change(!props.checked)
}
</script>

<template>
  <up-checkbox
    class="ui-checkbox" :active-color="theme.primary" :inactive-color="theme.border" :label-color="theme.text"
    v-bind="$attrs" used-alone :checked="!!checked" :disabled="disabled"
    role="checkbox" :aria-checked="!!checked" :aria-disabled="disabled || undefined" :tabindex="disabled ? -1 : 0"
    @change="change" @keydown.enter.stop.prevent="activate" @keydown.space.stop.prevent="activate"
  >
    <template v-for="(_, name) in $slots" #[name]="slotProps"><slot :name="name" v-bind="slotProps" /></template>
  </up-checkbox>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.ui-checkbox[aria-disabled='true'] { opacity: .6; }
.ui-checkbox:focus-visible { outline: 2px solid theme.$color-primary; outline-offset: 2px; }
</style>
