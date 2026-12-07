<script setup lang="ts">
const props = defineProps<{ disabled?: boolean }>()
const emit = defineEmits<{ click: [] }>()

function activate(event: KeyboardEvent) {
  if (!props.disabled && !event.repeat) emit('click')
}
</script>

<template>
  <button
    hover-class="none"
    role="button"
    :tabindex="disabled ? -1 : 0"
    :disabled="disabled"
    :aria-disabled="disabled || undefined"
    @click="$emit('click')"
    @keydown.enter.prevent="activate"
    @keydown.space.prevent="activate"
  ><slot /></button>
</template>
