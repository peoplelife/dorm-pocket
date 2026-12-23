<script setup lang="ts">
import { computed, ref } from 'vue'
import UiButton from '@/components/UiButton.vue'
import UiInput from '@/components/UiInput.vue'

const props = defineProps<{ modelValue: string; label: string; placeholder: string; disabled?: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const visible = ref(false)
const value = computed({ get: () => props.modelValue, set: value => emit('update:modelValue', value) })

function syncOnBlur(latestValue: string) {
  // uni-h5 的输入同步有节流，失焦时立即同步，确保紧接着提交使用最新密码。
  value.value = latestValue
}
</script>

<template>
  <view class="password-field">
    <text class="field-label">{{ label }}</text>
    <UiInput v-model="value" class="password-control" :password="!visible" :aria-label="label" :placeholder="placeholder" :disabled="disabled" :maxlength="-1" @blur="syncOnBlur">
      <template #suffix><UiButton class="visibility-button" :aria-label="(visible ? '隐藏' : '显示') + label" :aria-pressed="visible" :disabled="disabled" @click="visible = !visible">
        <image class="visibility-icon" src="/static/settings/password-hidden.svg" mode="aspectFit" aria-hidden="true" />
      </UiButton></template>
    </UiInput>
  </view>
</template>

<style scoped lang="scss">
.password-field { display: flex; flex-direction: column; gap: 8px; width: 100%; min-width: 0; }
.field-label { color: #1a1c1a; font-size: 14px; line-height: 18px; }
.password-control { min-height: 44px; padding: 0 0 0 16px; background: #f3f4f0; }
.visibility-button { display: flex; flex: none; width: 44px; min-height: 42px; margin-right: 6px; align-items: center; justify-content: center; border-radius: 50%; }
.visibility-icon { width: 20px; height: 20px; }
</style>
