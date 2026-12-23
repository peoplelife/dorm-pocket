<script setup lang="ts">
const props = defineProps<{ disabled?: boolean }>()
const emit = defineEmits<{ click: [] }>()

function activate(event: KeyboardEvent) {
  if (!props.disabled && !event.repeat) emit('click')
}
</script>

<template>
  <up-button
    class="ui-button"
    type=""
    size=""
    shape=""
    :hairline="false"
    :throttle-time="0"
    hover-class="none"
    role="button"
    :tabindex="disabled ? -1 : 0"
    :disabled="disabled"
    :aria-disabled="disabled || undefined"
    @click="$emit('click')"
    @keydown.enter.prevent="activate"
    @keydown.space.prevent="activate"
  ><slot /></up-button>
</template>

<style scoped>
.ui-button { width: auto; height: auto; white-space: normal; }
</style>
