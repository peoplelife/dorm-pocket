<script setup lang="ts">
import { ref, watch } from 'vue'
import { onHide, onLoad, onShow, onUnload } from '@dcloudio/uni-app'
import { ApiError, showError } from '@/api/request'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import UiInput from '@/components/UiInput.vue'
import { useSessionStore } from '@/stores/session'
import SettingsHeader from './components/SettingsHeader.vue'
import PasswordField from './components/PasswordField.vue'
import SmsCodeField from './components/SmsCodeField.vue'
import { useSmsChallenge } from './composables/useSmsChallenge'

const session = useSessionStore()
const phone = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const busy = ref(false)
const sms = useSmsChallenge(() => 'reset_password', () => phone.value)
const { code, cooldown, sending } = sms
onLoad(() => { phone.value = session.user?.phone ?? '' })
watch(phone, () => { newPassword.value = ''; confirmPassword.value = '' })
let visit = 0
onShow(() => { ++visit })
function leave() { ++visit; newPassword.value = ''; confirmPassword.value = ''; sms.clear() }
onHide(leave)
onUnload(leave)
function goLogin() { uni.reLaunch({ url: '/pages/auth/login' }) }

async function submit() {
  if (busy.value || sending.value) return
  const currentVisit = visit
  busy.value = true
  try {
    const target = phone.value.trim()
    if (!/^1[3-9]\d{9}$/.test(target)) throw new Error('请输入有效的11位手机号')
    const length = Array.from(newPassword.value).length
    if (length < 15 || length > 128) throw new Error('新密码须为15～128个字符')
    if (newPassword.value !== confirmPassword.value) throw new Error('两次输入的密码不一致')
    const applied = await session.resetPassword({ phone: target, challengeId: sms.validId(), code: code.value, newPassword: newPassword.value })
    if (!applied || visit !== currentVisit) return
    newPassword.value = ''; confirmPassword.value = ''; sms.clear()
    uni.showToast({ title: '密码已重置，请重新登录', icon: 'none' })
    uni.reLaunch({ url: '/pages/auth/login' })
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { busy.value = false }
}
</script>

<template>
  <PageShell class="settings-page" header-background="#f9faf6">
    <template #header><SettingsHeader title="重置密码" icon="/static/settings/reset-back.svg" /></template>
    <view class="settings-main reset-main">
      <view class="form-card">
        <view class="form-field"><text class="field-label">手机号</text><UiInput v-model="phone" class="text-input" type="tel" aria-label="手机号" placeholder="请输入绑定的手机号" :maxlength="11" :disabled="busy" /></view>
        <SmsCodeField v-model="code" :cooldown="cooldown" :sending="sending" :disabled="busy" @send="sms.send" />
        <PasswordField v-model="newPassword" label="新密码" placeholder="输入15～128个字符的新密码" :disabled="busy" />
        <PasswordField v-model="confirmPassword" label="确认新密码" placeholder="再次输入新密码" :disabled="busy" />
      </view>
      <view class="security-tip"><image class="tip-icon" src="/static/settings/password-info.svg" mode="aspectFit" aria-hidden="true" /><text>请验证已绑定的手机号。密码长度为15～128个字符，重置后所有设备需要重新登录。</text></view>
      <view class="form-actions">
        <UiButton class="submit-button" :disabled="busy || sending" @click="submit">{{ busy ? '重置中' : '确认重置' }}</UiButton>
        <UiButton class="auxiliary" :disabled="busy" @click="goLogin">想起密码了？<text>去登录</text></UiButton>
      </view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use './settings-form';
.reset-main { padding-top: 16px; gap: 12px; }
.reset-main .form-card { border-radius: 16px; }
.reset-main .form-field, .reset-main :deep(.password-field), .reset-main :deep(.sms-field) { gap: 6px; }
.reset-main :deep(.password-control) { min-height: 48px; }
.reset-main .form-actions { padding-top: 12px; gap: 20px; }
</style>
