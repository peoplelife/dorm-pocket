<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import UiButton from './UiButton.vue'

const props = defineProps<{ open: boolean; title: string; closeLabel?: string; disabled?: boolean; closePosition?: 'left' | 'right'; handle?: boolean; closeIcon?: string }>()
const emit = defineEmits<{ close: [] }>()
const rendered = ref(props.open)
let exitTimer: ReturnType<typeof setTimeout> | undefined
watch(() => props.open, open => {
  clearTimeout(exitTimer)
  if (open) rendered.value = true
  // 退场结束后再移除节点；重新打开时取消旧定时器。
  else if (rendered.value) exitTimer = setTimeout(() => { rendered.value = false }, 220)
})
onBeforeUnmount(() => clearTimeout(exitTimer))
function close() { if (props.open && !props.disabled) emit('close') }
</script>

<template>
  <view v-if="rendered" class="sheet-overlay" :class="{ 'close-right': closePosition === 'right', 'is-entering': open, 'is-leaving': !open }" :aria-hidden="!open || undefined" :inert="!open || undefined" @touchmove.stop.prevent @keydown.esc.stop.prevent="close">
    <view class="sheet-backdrop" aria-hidden="true" @click="close" />
    <view class="bottom-sheet-panel" role="dialog" :aria-label="title" aria-modal="true" :aria-busy="disabled || undefined" @touchmove.stop>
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
    </view>
  </view>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.sheet-overlay { position: fixed; inset: 0; z-index: 1000; display: flex; align-items: flex-end; justify-content: center; }
.sheet-overlay.is-leaving { pointer-events: none; }
.is-entering > .sheet-backdrop { animation: sheet-fade-in 280ms ease-out both; }
.is-entering > .bottom-sheet-panel { animation: sheet-slide-in 280ms cubic-bezier(.22, 1, .36, 1) both; }
.is-leaving > .sheet-backdrop { animation: sheet-fade-out 220ms ease-in both; }
.is-leaving > .bottom-sheet-panel { animation: sheet-slide-out 220ms cubic-bezier(.4, 0, 1, 1) both; }
@keyframes sheet-fade-in { from { opacity: 0; } to { opacity: 1; } }
@keyframes sheet-fade-out { from { opacity: 1; } to { opacity: 0; } }
@keyframes sheet-slide-in { from { transform: translateY(100%); } to { transform: translateY(0); } }
@keyframes sheet-slide-out { from { transform: translateY(0); } to { transform: translateY(100%); } }
@media (prefers-reduced-motion: reduce) {
  .sheet-overlay > .sheet-backdrop, .sheet-overlay > .bottom-sheet-panel { animation: none; }
}
.sheet-backdrop { position: absolute; inset: 0; background: rgba(0, 0, 0, .6); backdrop-filter: blur(2px); }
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
