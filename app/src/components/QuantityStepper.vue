<script setup lang="ts">
import { computed } from 'vue'
import UiIcon from './UiIcon.vue'

const props = defineProps<{ quantity: number; label: string; disabled?: boolean; min?: number; max?: number; appearance?: 'pill' }>()
const emit = defineEmits<{ change: [quantity: number] }>()
const minusDisabled = computed(() => props.disabled || (props.min != null && props.quantity <= props.min))
const plusDisabled = computed(() => props.disabled || (props.max != null && props.quantity >= props.max))
// A stock refresh may lower the limit below the existing selection; keep reductions possible.
const displayMax = computed(() => Math.max(props.quantity, props.max ?? Number.MAX_SAFE_INTEGER))

function step(type: 'minus' | 'plus') {
  if (type === 'minus' ? minusDisabled.value : plusDisabled.value) return
  emit('change', props.quantity + (type === 'minus' ? -1 : 1))
}

function change(event: { type?: string }) {
  // Bounds can change after a stock refresh; only user actions request a new quantity.
  if (event.type === 'minus' || event.type === 'plus') step(event.type)
}

function activate(event: KeyboardEvent, type: 'minus' | 'plus') {
  if (!event.repeat) step(type)
}
</script>

<template>
  <up-number-box
    class="stepper" :class="{ pill: appearance === 'pill' }"
    :model-value="quantity" :min="min ?? Number.MIN_SAFE_INTEGER" :max="displayMax"
    :disabled="disabled" :disable-minus="minusDisabled" :disable-plus="plusDisabled"
    :long-press="false" async-change disabled-input integer @change="change"
  >
    <template #minus>
      <button hover-class="none" role="button" :disabled="minusDisabled" :tabindex="minusDisabled ? -1 : 0" :aria-disabled="minusDisabled || undefined" :aria-label="'减少' + label" @keydown.enter.prevent="activate($event, 'minus')" @keydown.space.prevent="activate($event, 'minus')"><slot name="minus"><UiIcon name="minus" :size="14" /></slot></button>
    </template>
    <template #input><text class="quantity">{{ quantity }}</text></template>
    <template #plus>
      <button hover-class="none" role="button" :disabled="plusDisabled" :tabindex="plusDisabled ? -1 : 0" :aria-disabled="plusDisabled || undefined" :aria-label="'增加' + label" @keydown.enter.prevent="activate($event, 'plus')" @keydown.space.prevent="activate($event, 'plus')"><slot name="plus"><UiIcon name="plusGreen" :size="14" /></slot></button>
    </template>
  </up-number-box>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.stepper { display: flex; align-items: center; justify-content: center; background: theme.$color-surface-muted; border-radius: 8px; font-size: 12px; }
.stepper button { width: 32px; min-height: 38px; display: grid; place-items: center; }
@media (max-width: 355px) { .stepper button { width: 28px; } }
.stepper.pill { flex: none; gap: 8px; padding: 5px; border: 1px solid rgba(#E5E5E5, .5); border-radius: theme.$radius-pill; background: #F1F3ED; color: #262626; font-size: 14px; font-weight: 700; }
.pill button { flex: none; width: 28px; height: 28px; min-height: 28px; border-radius: 50%; background: theme.$color-surface; }
.pill button[disabled] { opacity: .4; }
.pill .quantity { min-width: 24px; text-align: center; line-height: 20px; }
</style>
