<script setup lang="ts">
import BottomSheet from './BottomSheet.vue'
import { formatMoney } from '@/utils/money'
import type { PaymentScene } from '@/types/api/payment'

const props = defineProps<{ open: boolean; scenes: PaymentScene[]; selected: PaymentScene | null; amountCents?: number; merchantName?: string; disabled?: boolean }>()
const emit = defineEmits<{ select: [scene: PaymentScene]; close: [] }>()
function label(scene: PaymentScene) { return scene.startsWith('wechat_') ? '微信支付' : '支付宝支付' }
function select(scene: PaymentScene) { if (!props.disabled) emit('select', scene) }
</script>

<template>
  <BottomSheet :open="open" title="选择支付方式" close-label="关闭支付方式选择" close-position="right" close-icon="/static/icons/payment-choice-close.svg" handle :disabled="disabled" @close="emit('close')">
    <view class="payment-choice-summary">
      <view class="payment-merchant"><image src="/static/icons/payment-sheet-shop.svg" mode="aspectFit" aria-hidden="true" /><text>{{ merchantName || '寝口袋' }}</text></view>
      <text v-if="amountCents !== undefined" class="payment-choice-amount">{{ formatMoney(amountCents) }}</text>
    </view>
    <up-radio-group class="payment-choices" :model-value="selected || ''" placement="column" icon-placement="right" :size="20" :icon-size="10" :gap="12" role="radiogroup" aria-label="支付方式" :disabled="disabled" @change="select">
      <up-radio v-for="scene in scenes" :key="scene" :name="scene" class="payment-choice" :class="{ selected: selected === scene }" active-color="#09361F" inactive-color="#E2E3DF" :custom-style="{ margin: '0' }" role="radio" :aria-label="label(scene)" :aria-checked="selected === scene" :aria-disabled="!!disabled" :tabindex="disabled ? -1 : 0" @keydown.enter.stop.prevent="select(scene)" @keydown.space.stop.prevent @keyup.space.stop.prevent="select(scene)">
        <template #label><view class="payment-choice-content">
          <view class="payment-provider" :class="{ alipay: scene.startsWith('alipay_') }"><image :src="'/static/icons/payment-' + (scene.startsWith('wechat_') ? 'wechat' : 'alipay') + '.svg'" mode="aspectFit" aria-hidden="true" /></view>
          <text class="payment-choice-label">{{ label(scene) }}</text>
        </view></template>
      </up-radio>
    </up-radio-group>
    <text class="payment-choice-hint">点击支付方式即确认选择</text>
  </BottomSheet>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.payment-choice-summary { display: flex; flex-direction: column; align-items: center; gap: 4px; margin: 0 20px; padding: 16px; border-radius: 16px; background: rgba(243, 244, 240, .6); }
.payment-merchant { display: flex; align-items: center; justify-content: center; gap: 4px; max-width: 100%; color: theme.$color-text-secondary; font-size: 11px; text-align: center; overflow-wrap: anywhere; }
.payment-merchant image { flex: none; width: 10.5px; height: 9.333px; }
.payment-choice-amount { max-width: 100%; color: theme.$color-price; font-family: Arial, theme.$font-family-base; font-size: 34px; font-weight: 700; line-height: 42px; font-variant-numeric: tabular-nums; overflow-wrap: anywhere; }
.payment-choices { display: flex; flex-direction: column; gap: 12px; padding: 14px 20px 0; }
.payment-choice { display: flex; align-items: center; gap: 14px; width: 100%; min-height: 68px; padding: 14px; border-radius: 16px; background: rgba(243, 244, 240, .4); text-align: left; }
.payment-choice.selected { background: rgba(191, 238, 203, .2); box-shadow: 0 1px 2px rgba(0, 0, 0, .05); }
.payment-choice:focus-visible { outline: 2px solid theme.$color-primary; outline-offset: 2px; }
.payment-choice[aria-disabled='true'] { opacity: .6; }
.payment-choice :deep(.u-radio__label-wrap) { flex: 1; min-width: 0; }
.payment-choice-content { display: flex; align-items: center; gap: 14px; min-width: 0; }
.payment-provider { display: flex; flex: none; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 12px; background: #07c160; }
.payment-provider.alipay { background: #1677ff; }
.payment-provider image { width: 24px; height: 24px; }
.payment-choice-label { flex: 1; min-width: 0; font-size: 15px; overflow-wrap: anywhere; }
.payment-choice-hint { display: block; padding: 24px 20px max(28px, env(safe-area-inset-bottom, 0px)); color: #717972; font-size: 12px; text-align: center; }
</style>
