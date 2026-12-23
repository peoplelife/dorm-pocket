<script setup lang="ts">
import { computed, ref } from 'vue'
import { onHide, onShow, onUnload } from '@dcloudio/uni-app'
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
const hasPassword = computed(() => !!session.user?.hasPassword)
const username = ref('')
const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const busy = ref(false)
const sms = useSmsChallenge(() => 'set_password', () => session.user?.phone ?? '')
const { code, cooldown, sending } = sms
const maskedPhone = computed(() => session.user?.phone?.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2'))
let visit = 0
onShow(() => { ++visit; void session.ensure() })
function leave() { ++visit; currentPassword.value = ''; newPassword.value = ''; confirmPassword.value = ''; sms.clear() }
onHide(leave)
onUnload(leave)

async function submit() {
  if (busy.value || sending.value || !session.user) return
  const currentVisit = visit
  busy.value = true
  try {
    const length = Array.from(newPassword.value).length
    if (length < 15 || length > 128) throw new Error('新密码须为15～128个字符')
    if (newPassword.value !== confirmPassword.value) throw new Error('两次输入的密码不一致')
    let applied: boolean
    if (hasPassword.value) {
      if (!currentPassword.value) throw new Error('请输入当前密码')
      applied = await session.changePassword({ currentPassword: currentPassword.value, newPassword: newPassword.value })
    } else {
      const account = username.value.trim().toLowerCase()
      if (!/^[a-z0-9_]{4,32}$/.test(account)) throw new Error('账号须为4～32位字母、数字或下划线')
      applied = await session.changePassword({ username: account, newPassword: newPassword.value, challengeId: sms.validId(), code: code.value })
    }
    if (!applied || visit !== currentVisit) return
    currentPassword.value = ''; newPassword.value = ''; confirmPassword.value = ''; sms.clear()
    uni.showToast({ title: '密码已更新，请重新登录', icon: 'none' })
    uni.reLaunch({ url: '/pages/auth/login' })
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { busy.value = false }
}
function resetPassword() {
  if (session.user?.phone) uni.navigateTo({ url: '/pages/settings/reset-password' })
  else uni.showToast({ title: '请先绑定手机号，或联系经营者协助处理', icon: 'none' })
}
</script>

<template>
  <PageShell class="settings-page" header-background="#f9faf6">
    <template #header><SettingsHeader :title="hasPassword ? '修改登录密码' : '设置账号密码'" icon="/static/settings/password-back.svg" /></template>
    <view v-if="session.user" class="settings-main password-main">
      <view class="form-card">
        <PasswordField v-if="hasPassword" v-model="currentPassword" label="当前密码" placeholder="输入当前登录密码" :disabled="busy" />
        <template v-else>
          <view class="form-field"><text class="field-label">登录账号</text><UiInput v-model="username" class="text-input" aria-label="登录账号" placeholder="4～32位字母、数字或下划线" :maxlength="32" :disabled="busy" /></view>
          <text class="setup-phone">验证码将发送到已绑定手机号 {{ maskedPhone }}</text>
          <SmsCodeField v-model="code" :cooldown="cooldown" :sending="sending" :disabled="busy" @send="sms.send" />
        </template>
        <PasswordField v-model="newPassword" label="新密码" placeholder="输入15～128个字符的新密码" :disabled="busy" />
        <PasswordField v-model="confirmPassword" label="确认新密码" placeholder="再次输入新密码" :disabled="busy" />
      </view>
      <view class="security-tip"><image class="tip-icon" src="/static/settings/password-info.svg" mode="aspectFit" aria-hidden="true" /><text>密码长度为15～128个字符。保存成功后，所有设备都需要重新登录。</text></view>
      <view class="form-actions password-actions">
        <UiButton class="submit-button" :disabled="busy || sending" @click="submit">{{ busy ? '保存中' : hasPassword ? '确认修改' : '确认设置' }}</UiButton>
        <UiButton v-if="hasPassword" class="auxiliary" :disabled="busy" @click="resetPassword">忘记当前密码？<text>通过手机验证码重置</text></UiButton>
      </view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use './settings-form';
.password-main { gap: 12px; }
.password-actions { padding-top: 20px; }
.setup-phone { color: #414942; font-size: 12px; line-height: 20px; overflow-wrap: anywhere; }
</style>
