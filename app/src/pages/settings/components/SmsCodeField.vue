<script setup lang="ts">
import { computed } from 'vue'
import UiButton from '@/components/UiButton.vue'

const props = withDefaults(defineProps<{ modelValue: string; label?: string; sendLabel?: string; cooldown: number; disabled?: boolean; sending?: boolean }>(), { label: '短信验证码', sendLabel: '获取验证码' })
const emit = defineEmits<{ 'update:modelValue': [value: string]; send: [] }>()
const value = computed({ get: () => props.modelValue, set: value => emit('update:modelValue', value) })
</script>

<template>
  <view class="sms-field">
    <text class="field-label">{{ label }}</text>
    <view class="sms-control">
      <input v-model="value" type="number" :aria-label="label" placeholder="请输入6位验证码" :maxlength="6" :disabled="disabled" />
      <UiButton class="send-code" :aria-label="sendLabel" :disabled="disabled || sending || cooldown > 0" @click="$emit('send')">{{ sending ? '发送中' : cooldown > 0 ? cooldown + '秒后重发' : '获取验证码' }}</UiButton>
    </view>
  </view>
</template>

<style scoped lang="scss">
.sms-field { display: flex; flex-direction: column; gap: 8px; width: 100%; min-width: 0; }
.field-label { color: #1a1c1a; font-size: 14px; line-height: 18px; }
.sms-control { display: flex; align-items: center; min-width: 0; min-height: 48px; background: #f3f4f0; border-radius: 12px; }
.sms-control input { flex: 1; width: 0; min-width: 0; height: 48px; padding: 0 4px 0 16px; color: #1a1c1a; font-size: 14px; }
.send-code { display: flex; flex: none; align-items: center; justify-content: center; min-height: 44px; max-width: 118px; padding: 0 12px; margin-right: 4px; color: #234d34; font-size: 12px; border-radius: 8px; }
@media (max-width: 350px) { .send-code { padding-inline: 8px; } .sms-control input { font-size: 12px; } }
</style>
