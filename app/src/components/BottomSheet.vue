<script setup lang="ts">
import { ref, watch } from 'vue'
import UiButton from './UiButton.vue'

const props = defineProps<{ open: boolean; title: string; closeLabel?: string; disabled?: boolean; closePosition?: 'left' | 'right'; handle?: boolean; closeIcon?: string }>()
const emit = defineEmits<{ close: [] }>()
const rendered = ref(props.open)
watch(() => props.open, open => {
  if (open) rendered.value = true
})
function finishClose() { if (!props.open) rendered.value = false }
function close() { if (props.open && !props.disabled) emit('close') }
</script>

<template>
  <view v-if="rendered" class="sheet-overlay" :class="{ 'close-right': closePosition === 'right', 'is-entering': open, 'is-leaving': !open }" :aria-hidden="!open || undefined" :inert="!open || undefined" @touchmove.stop.prevent @keydown.esc.stop.prevent="close">
    <up-overlay :show="open" :duration="open ? 280 : 220" :z-index="0" :opacity="closePosition === 'right' ? 0.5 : 0.6" class="sheet-backdrop" aria-hidden="true" @click="close" />
    <up-transition :show="open" mode="slide-up" :duration="open ? 280 : 220" class="bottom-sheet-panel" role="dialog" :aria-label="title" aria-modal="true" :aria-busy="disabled || undefined" @after-leave="finishClose" @touchmove.stop>
      <view v-if="handle" class="sheet-handle" aria-hidden="true" />
      <slot name="header">
        <view class="sheet-header">
          <UiButton class="sheet-close" :aria-label="closeLabel || '关闭弹窗'" :disabled="disabled" @click="close">
            <view class="sheet-close-circle"><image :src="closeIcon || '/static/icons/payment-close.svg'" class="sheet-close-icon" mode="aspectFit" aria-hidden="true" /></view>
          </UiButton>
          <text class="sheet-title">{{ title }}</text>
          <view v-if="$slots.action" class="sheet-header-action"><slot name="action" /></view>
        </view>
      </slot>
      <slot />
    </up-transition>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.sheet-overlay { position: fixed; inset: 0; z-index: 1000; display: flex; align-items: flex-end; justify-content: center; }
.sheet-overlay.is-leaving { pointer-events: none; }
@media (prefers-reduced-motion: reduce) {
  .sheet-overlay :deep(.u-transition) { transition-duration: 0ms !important; transform: none !important; }
}
.sheet-backdrop { backdrop-filter: blur(2px); }
.bottom-sheet-panel { position: relative; width: 100%; max-width: 560px; max-height: 100%; overflow-y: auto; overscroll-behavior: contain; background: theme.$color-surface; border-top: 1px solid rgba(255, 255, 255, .4); border-radius: 28px 28px 0 0; box-shadow: 0 25px 50px -12px rgba(0, 0, 0, .25); }
.sheet-header { position: relative; flex: none; min-height: 48px; padding: 16px 80px 8px; text-align: center; }
.sheet-title { display: block; color: #111827; font-size: 16px; font-weight: 500; line-height: 24px; letter-spacing: -.4px; }
.sheet-close { position: absolute; left: 8px; top: 8px; width: 44px; height: 44px; display: flex; align-items: center; justify-content: center; }
.sheet-close[disabled] { background: transparent; opacity: .45; }
.sheet-close-circle { width: 28px; height: 28px; display: flex; align-items: center; justify-content: center; border-radius: 50%; background: #f3f4f6; }
.sheet-close-icon { width: 16px; height: 16px; }
.sheet-header-action { position: absolute; right: 16px; top: 16px; color: theme.$color-primary; font-size: 12px; line-height: 16px; }
.sheet-handle { position: absolute; top: 8px; left: calc(50% - 18px); width: 36px; height: 4px; border-radius: 99px; background: #e7e9e5; }
.close-right .sheet-backdrop { background: rgba(0, 0, 0, .5); backdrop-filter: blur(1px); }
.close-right .bottom-sheet-panel { border-radius: 24px 24px 0 0; }
.close-right .sheet-header { min-height: 60px; padding: 20px 60px 12px; }
.close-right .sheet-title { color: theme.$color-text; font-size: 17px; letter-spacing: 0; }
.close-right .sheet-close { left: auto; right: 8px; top: 8px; }
.close-right .sheet-close-circle { background: transparent; }
.close-right .sheet-close-icon { width: 11.667px; height: 11.667px; }
</style>
