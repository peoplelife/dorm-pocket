<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { computed, onUnmounted, ref, watch } from 'vue'
import { sendSmsCode } from '@/api/auth'
import { ApiError, showError } from '@/api/request'
import { onLoad } from '@dcloudio/uni-app'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import AppHeader from './AppHeader.vue'
import PageShell from './PageShell.vue'
import SnackBanner from './SnackBanner.vue'
import { openPage, openTab, showPreview } from '@/utils/navigation'

const props = defineProps<{ mode: 'login' | 'register' }>()
const registering = computed(() => props.mode === 'register')
const loginMode = ref<'password' | 'sms'>('password')
const smsMode = computed(() => !registering.value && loginMode.value === 'sms')
const phone = ref('')
const code = ref('')
const challenge = ref<{ challengeId: string; expiresAt: string } | null>(null)
const resendAt = ref(0)
const now = ref(Date.now())
const cooldown = computed(() => Math.max(0, Math.ceil((resendAt.value - now.value) / 1000)))
const sending = ref(false)
const smsUnavailable = ref(false)
const timer = setInterval(() => { now.value = Date.now() }, 1000)
onUnmounted(() => clearInterval(timer))
watch(phone, () => { challenge.value = null; code.value = ''; resendAt.value = 0 })
const username = ref('')
const nickname = ref('')
const password = ref('')
const confirmPassword = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)
const accepted = ref(false)
const error = ref('')
const submitting = ref(false)
const next = ref('/pages/home/index')
const session = useSessionStore()
const shop = useShopStore()
onLoad(params => {
  if (params?.next?.startsWith('/pages/') && !params.next.startsWith('/pages/auth/')) next.value = params.next
  void shop.loadStore().catch(() => {})
})

function switchMode() {
  uni.redirectTo({ url: (registering.value ? '/pages/auth/login' : '/pages/auth/register') + '?next=' + encodeURIComponent(next.value) })
}

async function sendCode() {
  if (sending.value || cooldown.value || smsUnavailable.value) return
  if (!/^1[3-9]\d{9}$/.test(phone.value.trim())) { error.value = '请输入有效的11位手机号。'; return }
  sending.value = true; error.value = ''
  try {
    const result = await sendSmsCode({ phone: phone.value.trim(), purpose: 'login' })
    challenge.value = result; resendAt.value = Date.now() + result.resendAfterSeconds * 1000
    now.value = Date.now()
    uni.showToast({ title: '验证码发送请求已受理', icon: 'none' })
  } catch (cause) {
    if (cause instanceof ApiError && cause.code === 50302) { smsUnavailable.value = true; loginMode.value = 'password'; challenge.value = null }
    else if (!(cause instanceof ApiError)) showError(cause)
  } finally { sending.value = false }
}

async function submit() {
  if (submitting.value) return
  error.value = ''
  if (smsMode.value) {
    if (!/^1[3-9]\d{9}$/.test(phone.value.trim())) { error.value = '请输入有效的11位手机号。'; return }
    if (!challenge.value || !(Date.parse(challenge.value.expiresAt) > Date.now()) || !/^\d{6}$/.test(code.value)) { error.value = '请获取并填写有效的6位验证码。'; return }
    if (!accepted.value) { error.value = '请阅读并勾选协议后继续。'; return }
    submitting.value = true
    try {
      await session.smsLogin({ phone: phone.value.trim(), challengeId: challenge.value.challengeId, code: code.value, acceptedTerms: true })
      code.value = ''; uni.reLaunch({ url: next.value })
    } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
    finally { submitting.value = false }
    return
  }
  const account = username.value.trim().toLowerCase()
  if (!/^[a-z0-9_]{4,32}$/.test(account)) {
    error.value = '账号须为 4–32 位字母、数字或下划线。'
    return
  }
  if (registering.value && !nickname.value.trim()) {
    error.value = '请输入昵称。'
    return
  }
  if (!password.value || (registering.value && (Array.from(password.value).length < 15 || Array.from(password.value).length > 128))) {
    error.value = registering.value ? '密码须为 15–128 个字符。' : '请输入密码。'
    return
  }
  if (registering.value && password.value !== confirmPassword.value) {
    error.value = '两次输入的密码不一致。'
    return
  }
  if (registering.value && !accepted.value) {
    error.value = '请阅读并勾选协议后继续。'
    return
  }
  submitting.value = true
  try {
    if (registering.value) {
      await session.register({ username: account, password: password.value, nickname: nickname.value.trim(), acceptedTerms: true })
      password.value = ''; confirmPassword.value = ''
      uni.showToast({ title: '注册成功，请登录', icon: 'none' })
      switchMode()
    } else {
      await session.login(account, password.value)
      password.value = ''
      uni.reLaunch({ url: next.value })
    }
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { submitting.value = false }
}
</script>

<template>
  <PageShell>
    <AppHeader title="寝口袋" back brand>
      <template #action>
        <UiButton class="text-button" @click="registering ? switchMode() : openTab('home')">{{ registering ? '已有账号？' : '先逛逛' }}</UiButton>
      </template>
    </AppHeader>
    <view class="content auth-content">
      <SnackBanner :class="{ 'login-banner': !registering }" :title="registering ? '加入寝口袋' : '嗨，同学\n欢迎回来'" :subtitle="registering ? '把快乐，送到寝。' : '你的零食快乐，马上上线。'" />
      <view class="auth-form" role="form">
        <view v-if="!registering" class="auth-tabs">
          <UiButton class="text-button" :class="{ 'auth-mode': !smsMode }" @click="loginMode = 'password'; error = ''">密码登录</UiButton>
          <UiButton v-if="!smsUnavailable" class="text-button" :class="{ 'auth-mode': smsMode }" @click="loginMode = 'sms'; error = ''">手机验证码登录</UiButton>
        </view>
        <template v-if="smsMode">
          <view class="field"><text class="field-label">手机号</text><view class="field-box"><input v-model="phone" type="tel" aria-label="手机号" placeholder="请输入11位手机号" maxlength="11" /></view></view>
          <view class="field"><text class="field-label">验证码</text><view class="field-box"><input v-model="code" type="number" aria-label="验证码" placeholder="请输入6位验证码" maxlength="6" /><UiButton class="text-button" :disabled="sending || cooldown > 0" @click="sendCode">{{ cooldown ? cooldown + '秒后重发' : '获取验证码' }}</UiButton></view></view>
          <text class="muted label">未注册的手机号验证后会自动创建账号。</text>
        </template>
        <template v-else>
        <view class="field">
          <text class="field-label">账号</text>
          <view class="field-box"><input v-model="username" aria-label="账号" placeholder="4–32 位字母、数字或下划线" maxlength="32" /></view>
        </view>
        <view v-if="registering" class="field">
          <text class="field-label">昵称</text>
          <view class="field-box"><input v-model="nickname" aria-label="昵称" placeholder="给自己取一个昵称" maxlength="64" /></view>
        </view>
        <view class="field">
          <text class="field-label">{{ registering ? '设置密码' : '密码' }}</text>
          <view class="field-box">
            <input v-model="password" aria-label="密码" :password="!showPassword" :placeholder="registering ? '15–128 个字符，支持中文和空格' : '请输入密码'" maxlength="-1" @confirm="!registering && submit()" />
            <UiButton class="text-button reveal" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword">{{ showPassword ? '隐藏' : '显示' }}</UiButton>
          </view>
        </view>
        <view v-if="registering" class="field">
          <text class="field-label">确认密码</text>
          <view class="field-box">
            <input v-model="confirmPassword" aria-label="确认密码" :password="!showConfirmPassword" placeholder="请再次输入密码" maxlength="-1" @confirm="submit" />
            <UiButton class="text-button reveal" :aria-label="showConfirmPassword ? '隐藏确认密码' : '显示确认密码'" @click="showConfirmPassword = !showConfirmPassword">{{ showConfirmPassword ? '隐藏' : '显示' }}</UiButton>
          </view>
        </view>
        </template>
        <UiButton v-if="!registering && !smsMode" class="text-button forgot-password" @click="openPage('settings/reset-password')">忘记密码？</UiButton>
        <view v-if="registering || smsMode" class="consent">
          <UiButton class="consent-toggle" :aria-pressed="accepted" @click="accepted = !accepted"><text class="check" :class="{ accepted }">{{ accepted ? '✓' : '' }}</text><text>我已阅读并同意</text></UiButton>
          <UiButton class="text-button" @click="showPreview('用户协议', shop.store?.userAgreementUrl || '协议链接尚未配置，请联系经营者确认。')">《用户协议》</UiButton>
          <UiButton class="text-button" @click="showPreview('隐私政策', shop.store?.privacyPolicyUrl || '政策链接尚未配置，请联系经营者确认。')">《隐私政策》</UiButton>
        </view>
        <text v-if="error" class="error" role="alert">{{ error }}</text>
        <UiButton class="primary-button auth-submit" :disabled="submitting" @click="submit">{{ submitting ? '提交中…' : registering ? '注 册' : '登 录' }}</UiButton>
      </view>
      <UiButton class="text-button switch-mode" @click="switchMode">{{ registering ? '已有账号？ 去登录 ↗' : '还没有账号？ 立即注册 ↗' }}</UiButton>
      <view class="note"><text class="note-title">{{ registering ? '快乐，从这一袋开始' : '一个寝室，一起快乐' }}</text><text class="muted label">和室友拼一单，快乐不用等。</text></view>
      <text class="auth-footer muted label">寝口袋 · 校园零食补给站</text>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.auth-content { padding-bottom: 24px; }
.login-banner { min-height: 140px; }
.auth-form { display: flex; flex-direction: column; gap: 14px; margin-top: 16px; }
.auth-tabs { display: flex; gap: 20px; align-items: center; }
.auth-mode { width: fit-content; border-bottom: 3px solid theme.$color-primary; color: theme.$color-primary; padding-bottom: 4px; font-size: 17px; font-weight: 700; }
.field { display: flex; flex-direction: column; gap: 5px; }
.field-label { font-size: 13px; }
.field-box { display: flex; align-items: center; min-height: 50px; padding: 0 12px 0 16px; gap: 4px; border: 1px solid theme.$color-border; border-radius: 14px; background: white; }
.field-box:focus-within { border-color: theme.$color-primary; }
.field-box input { min-width: 0; flex: 1; min-height: 46px; font-size: 13px; }
.reveal { flex: none; }
.forgot-password { align-self: flex-end; margin-top: -8px; min-height: 32px; }
.consent { display: flex; flex-wrap: wrap; align-items: center; gap: 4px; }
.consent-toggle { display: flex; align-items: center; gap: 7px; min-height: 41px; font-size: 11px; color: theme.$color-primary; }
.consent > .text-button { font-size: 11px; min-height: 41px; }
.check { display: inline-grid; place-items: center; border: 1px solid #A4B09D; border-radius: 4px; background: white; width: 16px; height: 16px; }
.check.accepted { color: white; background: theme.$color-primary; border-color: theme.$color-primary; }
.error { color: theme.$color-error; font-size: 12px; }
.auth-submit { width: 100%; min-height: 50px; }
.switch-mode { display: flex; margin: 12px auto 18px; }
.note { display: flex; flex-direction: column; gap: 4px; padding: 13px 16px; border-radius: 16px; background: #EDF0E6; }
.note-title { color: theme.$color-primary; font-weight: 700; }
.auth-footer { display: block; text-align: center; margin-top: 38px; }
</style>
