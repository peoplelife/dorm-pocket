<script setup lang="ts">
import BottomSheet from './BottomSheet.vue'
import UiButton from './UiButton.vue'
import { formatMoney } from '@/utils/money'
import type { PaymentScene } from '@/types/api/payment'

defineProps<{ open: boolean; scenes: PaymentScene[]; selected: PaymentScene | null; amountCents?: number; merchantName?: string; disabled?: boolean }>()
const emit = defineEmits<{ select: [scene: PaymentScene]; close: [] }>()
function label(scene: PaymentScene) { return scene.startsWith('wechat_') ? '微信支付' : '支付宝支付' }
</script>

<template>
  <BottomSheet :open="open" title="选择支付方式" close-label="关闭支付方式选择" close-position="right" close-icon="/static/icons/payment-choice-close.svg" handle :disabled="disabled" @close="emit('close')">
    <view class="payment-choice-summary">
      <view class="payment-merchant"><image src="/static/icons/payment-sheet-shop.svg" mode="aspectFit" aria-hidden="true" /><text>{{ merchantName || '寝口袋' }}</text></view>
      <text v-if="amountCents !== undefined" class="payment-choice-amount">{{ formatMoney(amountCents) }}</text>
    </view>
    <view class="payment-choices" role="radiogroup" aria-label="支付方式">
      <UiButton v-for="scene in scenes" :key="scene" class="payment-choice" :class="{ selected: selected === scene }" role="radio" :aria-label="label(scene)" :aria-checked="selected === scene" :disabled="disabled" @click="emit('select', scene)">
        <view class="payment-provider" :class="{ alipay: scene.startsWith('alipay_') }"><image :src="'/static/icons/payment-' + (scene.startsWith('wechat_') ? 'wechat' : 'alipay') + '.svg'" mode="aspectFit" aria-hidden="true" /></view>
        <text class="payment-choice-label">{{ label(scene) }}</text>
        <view class="payment-radio" :class="{ selected: selected === scene }" aria-hidden="true"><image v-if="selected === scene" src="/static/icons/payment-selected.svg" mode="aspectFit" /></view>
      </UiButton>
    </view>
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
.payment-provider { display: flex; flex: none; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 12px; background: #07c160; }
.payment-provider.alipay { background: #1677ff; }
.payment-provider image { width: 24px; height: 24px; }
.payment-choice-label { flex: 1; min-width: 0; font-size: 15px; overflow-wrap: anywhere; }
.payment-radio { display: flex; flex: none; align-items: center; justify-content: center; width: 20px; height: 20px; border: 3px solid #e2e3df; border-radius: 50%; background: white; }
.payment-radio.selected { border: 2px solid rgba(163, 209, 176, .4); background: #09361f; }
.payment-radio image { width: 9.696px; height: 7.394px; }
.payment-choice-hint { display: block; padding: 24px 20px max(28px, env(safe-area-inset-bottom, 0px)); color: #717972; font-size: 12px; text-align: center; }
</style>
