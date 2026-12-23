<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import UiButton from './UiButton.vue'
import BottomSheet from './BottomSheet.vue'
import type { CreatePaymentResponse } from '@/types/api/payment'

const props = defineProps<{ payment: CreatePaymentResponse | null; confirming: boolean; merchantName?: string }>()
const emit = defineEmits<{ confirm: [password: string]; cancel: [] }>()
const password = ref('')
const submitted = ref(false)
// 关闭时 payment 会立即清空，退场期间保留最后的展示金额和渠道。
const summary = ref({ amountCents: 0, scene: '' })
watch(() => props.payment, payment => {
  if (payment) summary.value = { amountCents: payment.amountCents, scene: payment.scene }
}, { immediate: true })
const amount = computed(() => (summary.value.amountCents / 100).toFixed(2))
const paymentLabel = computed(() => summary.value.scene.startsWith('wechat_') ? '微信支付' : '支付宝支付')
const digits = [
  { value: '1', letters: '' }, { value: '2', letters: 'ABC' }, { value: '3', letters: 'DEF' },
  { value: '4', letters: 'GHI' }, { value: '5', letters: 'JKL' }, { value: '6', letters: 'MNO' },
  { value: '7', letters: 'PQRS' }, { value: '8', letters: 'TUV' }, { value: '9', letters: 'WXYZ' },
]

function reset() { password.value = ''; submitted.value = false }
watch(() => props.payment?.paymentId, reset)
watch(() => props.confirming, (busy, wasBusy) => { if (wasBusy && !busy) reset() })

function enterDigit(digit: string) {
  if (!props.payment || props.confirming || submitted.value || password.value.length >= 6) return
  password.value += digit
  if (password.value.length === 6) {
    submitted.value = true
    emit('confirm', password.value)
  }
}
function removeDigit() {
  if (!props.confirming && !submitted.value) password.value = password.value.slice(0, -1)
}
function onKeydown(event: KeyboardEvent) {
  if (/^[0-9]$/.test(event.key)) { event.preventDefault(); enterDigit(event.key) }
  else if (event.key === 'Backspace' || event.key === 'Delete') { event.preventDefault(); removeDigit() }
}
</script>

<template>
  <BottomSheet :open="!!payment" title="请输入支付密码" close-label="关闭支付窗口" close-position="right" close-icon="/static/icons/payment-password-close.svg" handle :disabled="confirming" @close="emit('cancel')" @keydown="onKeydown">
    <view class="payment-summary">
      <text class="payment-description">{{ merchantName || '寝口袋' }}</text>
      <view class="payment-amount"><text class="payment-currency">¥</text><text class="payment-value">{{ amount }}</text></view>
      <view class="payment-method-pill"><view class="payment-method-dot" aria-hidden="true" /><text>支付方式：{{ paymentLabel }}</text></view>
    </view>
    <view class="password-entry">
      <view class="password-boxes" role="group" aria-label="六位支付密码" tabindex="0">
        <up-code-input
          class="password-code" :class="!confirming && password.length < 6 ? 'active-' + password.length : ''"
          :model-value="password" :maxlength="6" dot disabled-keyboard :focus="false"
          :size="48" :space="4" border-color="transparent" color="#09361f" aria-hidden="true"
        />
      </view>
      <view class="password-help">
        <view v-if="confirming" class="password-status" role="status"><image src="/static/icons/payment-loading.svg" class="payment-spinner" mode="aspectFit" aria-hidden="true" /><text>支付中…</text></view>
      </view>
    </view>
    <view class="payment-keypad" role="group" aria-label="支付数字键盘">
      <view class="keypad-grid">
        <UiButton v-for="digit in digits" :key="digit.value" class="keypad-key" :aria-label="'数字' + digit.value" :disabled="confirming" @click="enterDigit(digit.value)">
          <text class="keypad-digit">{{ digit.value }}</text><text class="keypad-letters">{{ digit.letters }}</text>
        </UiButton>
        <view class="keypad-blank" aria-hidden="true" />
        <UiButton class="keypad-key keypad-zero" aria-label="数字0" :disabled="confirming" @click="enterDigit('0')"><text class="keypad-digit">0</text></UiButton>
        <UiButton class="keypad-delete" aria-label="删除一位密码" :disabled="confirming" @click="removeDigit"><image src="/static/icons/payment-password-backspace.svg" class="keypad-delete-icon" mode="aspectFit" aria-hidden="true" /></UiButton>
      </view>
    </view>
  </BottomSheet>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.payment-summary { display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 8px 24px 12px; }
.payment-description { max-width: 100%; color: theme.$color-text-secondary; font-size: 14px; line-height: 20px; text-align: center; overflow-wrap: anywhere; }
.payment-amount { display: flex; align-items: baseline; justify-content: center; gap: 2px; max-width: 100%; color: #09361f; font-family: Arial, theme.$font-family-base; font-weight: 700; font-variant-numeric: tabular-nums; }
.payment-currency { font-size: 22px; line-height: 30px; }
.payment-value { font-size: 30px; line-height: 38px; letter-spacing: -.75px; overflow-wrap: anywhere; }
.payment-method-pill { display: flex; align-items: center; justify-content: center; gap: 6px; max-width: 100%; margin-top: 2px; padding: 3px 12px; border-radius: 999px; background: #bfeecb; color: #09361f; font-size: 12px; line-height: 18px; text-align: center; }
.payment-method-dot { flex: none; width: 7px; height: 7px; border-radius: 50%; background: #09361f; }
.password-entry { padding: 0 40px; }
.password-boxes { display: flex; justify-content: center; }
.password-code { flex: 1; min-width: 0; justify-content: center; }
.password-code :deep(.u-code-input__item) { flex: 1; min-width: 0; max-width: 48px; border-radius: 10px; background: #f3f4f0; }
.password-code :deep(.u-code-input__item__dot) { width: 13px; height: 13px; background: #1a1c1a; }
@for $index from 0 through 5 {
  .password-code.active-#{$index} :deep(.u-code-input__item:nth-child(#{$index + 1})) {
    background: white;
    box-shadow: inset 0 0 0 2px #09361f;
    &::after { content: ''; position: absolute; width: 2px; height: 22px; background: #09361f; }
  }
}
.password-help { display: flex; align-items: center; justify-content: center; min-height: 48px; font-size: 14px; line-height: 20px; }
.password-status { display: flex; align-items: center; gap: 8px; color: theme.$color-text-secondary; }
.payment-spinner { width: 16px; height: 16px; animation: payment-spin 1s linear infinite; }
.payment-keypad { padding: 8px 8px max(8px, env(safe-area-inset-bottom, 0px)); background: #e7e9e5; }
.keypad-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 6px; }
.keypad-key, .keypad-delete { display: flex; flex-direction: column; align-items: center; justify-content: center; min-width: 0; height: 48px; border-radius: 8px; }
.keypad-key { background: theme.$color-surface; color: #1a1c1a; box-shadow: 0 1px 1px rgba(0, 0, 0, .05); }
.keypad-key[disabled] { background: white; opacity: .45; }
.keypad-digit { font-family: Arial, theme.$font-family-base; font-size: 22px; font-weight: 400; line-height: 24px; }
.keypad-letters { min-height: 11px; padding-top: 2px; color: #717972; font-family: Arial, theme.$font-family-base; font-size: 9px; line-height: 9px; letter-spacing: .9px; }
.keypad-zero .keypad-digit { line-height: 32px; }
.keypad-blank { min-width: 0; height: 48px; background: rgba(231, 233, 229, .4); }
.keypad-delete-icon { width: 20px; height: 16px; }
@keyframes payment-spin { to { transform: rotate(360deg); } }
@media (max-width: 355px) { .password-entry { padding-inline: 24px; } }
@media (prefers-reduced-motion: reduce) { .payment-spinner { animation: none; } }
</style>
