<script setup lang="ts">
import { computed, ref } from 'vue'
import UiButton from '@/components/UiButton.vue'

const props = defineProps<{ modelValue: string; label: string; placeholder: string; disabled?: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const visible = ref(false)
const value = computed({ get: () => props.modelValue, set: value => emit('update:modelValue', value) })

function syncOnBlur(event: unknown) {
  const detail = (event as { detail?: { value?: unknown } }).detail
  // uni-h5 的输入同步有节流，失焦时立即同步，确保紧接着提交使用最新密码。
  if (typeof detail?.value === 'string') value.value = detail.value
}
</script>

<template>
  <view class="password-field">
    <text class="field-label">{{ label }}</text>
    <view class="password-control">
      <input v-model="value" :password="!visible" :aria-label="label" :placeholder="placeholder" :disabled="disabled" :maxlength="-1" @blur="syncOnBlur" />
      <UiButton class="visibility-button" :aria-label="(visible ? '隐藏' : '显示') + label" :aria-pressed="visible" :disabled="disabled" @click="visible = !visible">
        <image class="visibility-icon" src="/static/settings/password-hidden.svg" mode="aspectFit" aria-hidden="true" />
      </UiButton>
    </view>
  </view>
</template>

<style scoped lang="scss">
.password-field { display: flex; flex-direction: column; gap: 8px; width: 100%; min-width: 0; }
.field-label { color: #1a1c1a; font-size: 14px; line-height: 18px; }
.password-control { display: flex; align-items: center; min-width: 0; min-height: 44px; background: #f3f4f0; border-radius: 12px; }
.password-control input { flex: 1; width: 0; min-width: 0; height: 44px; padding: 0 8px 0 16px; color: #1a1c1a; font-size: 14px; }
.visibility-button { display: flex; flex: none; width: 44px; min-height: 44px; margin-right: 6px; align-items: center; justify-content: center; border-radius: 50%; }
.visibility-icon { width: 20px; height: 20px; }
</style>
