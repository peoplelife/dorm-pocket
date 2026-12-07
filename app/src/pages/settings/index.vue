<script setup lang="ts">
import { ApiError, showError } from '@/api/request'
import { sendSmsCode } from '@/api/auth'
import { computed, onUnmounted, ref, watch } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import type { SendSmsCodeResponse } from '@/types/api/auth'

const session = useSessionStore()
const shop = useShopStore()
const nickname = ref('')
const username = ref('')
const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const phone = ref('')
const bindPassword = ref('')
const bindCode = ref('')
const setupCode = ref('')
const bindChallenge = ref<SendSmsCodeResponse | null>(null)
const setupChallenge = ref<SendSmsCodeResponse | null>(null)
const bindResendAt = ref(0)
const setupResendAt = ref(0)
const now = ref(Date.now())
const bindCooldown = computed(() => Math.max(0, Math.ceil((bindResendAt.value - now.value) / 1000)))
const setupCooldown = computed(() => Math.max(0, Math.ceil((setupResendAt.value - now.value) / 1000)))
const smsUnavailable = ref(false)
const busy = ref(false)
const timer = setInterval(() => { now.value = Date.now() }, 1000)
onUnmounted(() => clearInterval(timer))
watch(phone, () => { bindChallenge.value = null; bindCode.value = ''; bindResendAt.value = 0 })
const maskedPhone = computed(() => session.user?.phone?.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') || '未绑定')
onShow(async () => {
  try { if (await session.ensure()) { nickname.value = session.user?.nickname ?? ''; await shop.loadStore() } }
  catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
})
async function sendCode(purpose: 'bind_phone' | 'set_password') {
  const cooldown = purpose === 'bind_phone' ? bindCooldown.value : setupCooldown.value
  if (busy.value || cooldown || smsUnavailable.value) return
  const targetPhone = purpose === 'bind_phone' ? phone.value.trim() : session.user?.phone
  if (!targetPhone || !/^1[3-9]\d{9}$/.test(targetPhone)) { showError(new Error('请输入有效的11位手机号')); return }
  busy.value = true
  try {
    const result = await sendSmsCode({ phone: targetPhone, purpose })
    if (purpose === 'bind_phone') { bindChallenge.value = result; bindResendAt.value = Date.now() + result.resendAfterSeconds * 1000 }
    else { setupChallenge.value = result; setupResendAt.value = Date.now() + result.resendAfterSeconds * 1000 }
    now.value = Date.now()
    uni.showToast({ title: '验证码发送请求已受理', icon: 'none' })
  } catch (cause) {
    if (cause instanceof ApiError && cause.code === 50302) smsUnavailable.value = true
    else if (!(cause instanceof ApiError)) showError(cause)
  } finally { busy.value = false }
}
function validChallenge(challenge: SendSmsCodeResponse | null, code: string) {
  if (!challenge || !(Date.parse(challenge.expiresAt) > Date.now()) || !/^\d{6}$/.test(code)) throw new Error('请获取并填写有效的6位验证码')
  return challenge.challengeId
}
async function act(action: 'rename' | 'password' | 'bind' | 'logout') {
  if (busy.value) return
  busy.value = true
  try {
    if (action === 'rename') {
      if (!nickname.value.trim()) throw new Error('请输入昵称')
      await session.rename(nickname.value.trim())
      uni.showToast({ title: '昵称已更新', icon: 'none' })
    } else if (action === 'bind') {
      if (!/^1[3-9]\d{9}$/.test(phone.value.trim()) || !bindPassword.value) throw new Error('请填写有效手机号和当前密码')
      const challengeId = validChallenge(bindChallenge.value, bindCode.value)
      await session.bindPhone({ phone: phone.value.trim(), currentPassword: bindPassword.value, challengeId, code: bindCode.value })
      phone.value = ''; bindPassword.value = ''; bindCode.value = ''; bindChallenge.value = null
      uni.showToast({ title: '手机号已绑定', icon: 'none' })
    } else if (action === 'password') {
      if (Array.from(newPassword.value).length < 15 || Array.from(newPassword.value).length > 128) throw new Error('新密码须为15～128个字符')
      if (newPassword.value !== confirmPassword.value) throw new Error('两次输入的密码不一致')
      if (session.user?.hasPassword) {
        if (!currentPassword.value) throw new Error('请输入当前密码')
        await session.changePassword({ currentPassword: currentPassword.value, newPassword: newPassword.value })
      } else {
        const account = username.value.trim().toLowerCase()
        if (!/^[a-z0-9_]{4,32}$/.test(account)) throw new Error('账号须为4～32位字母、数字或下划线')
        const challengeId = validChallenge(setupChallenge.value, setupCode.value)
        await session.changePassword({ username: account, newPassword: newPassword.value, challengeId, code: setupCode.value })
      }
      currentPassword.value = ''; newPassword.value = ''; confirmPassword.value = ''; setupCode.value = ''
      uni.reLaunch({ url: '/pages/auth/login' })
    } else {
      try { await session.logout() } finally { uni.reLaunch({ url: '/pages/home/index' }) }
    }
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { busy.value = false }
}
function copyLink(url: string | null | undefined) {
  if (url) uni.setClipboardData({ data: url })
  else uni.showToast({ title: '暂未配置，请联系经营者', icon: 'none' })
}
</script>

<template>
  <PageShell>
    <template #header><AppHeader title="账号设置" back /></template>
    <view v-if="session.user" class="content stack settings">
      <view class="surface panel stack">
        <text class="section-title">个人资料</text><text>账号：{{ session.user.username || '尚未设置' }}</text><text>登录手机号：{{ maskedPhone }}</text>
        <input v-model="nickname" aria-label="昵称" placeholder="昵称" maxlength="64" /><UiButton class="primary-button" :disabled="busy" @click="act('rename')">保存昵称</UiButton>
      </view>
      <view v-if="!session.user.phone && session.user.hasPassword" class="surface panel stack">
        <text class="section-title">首次绑定手机号</text>
        <input v-model="phone" type="tel" aria-label="绑定手机号" placeholder="11位手机号" maxlength="11" />
        <input v-model="bindPassword" password aria-label="绑定当前密码" placeholder="当前账号密码" maxlength="-1" />
        <template v-if="!smsUnavailable"><input v-model="bindCode" type="number" aria-label="绑定验证码" placeholder="6位验证码" maxlength="6" /><UiButton class="soft-button" :disabled="busy || bindCooldown > 0" @click="sendCode('bind_phone')">{{ bindCooldown ? bindCooldown + '秒后重发' : '获取绑定验证码' }}</UiButton><UiButton class="primary-button" :disabled="busy" @click="act('bind')">绑定手机号</UiButton></template>
        <text v-else class="muted">短信服务暂未开放</text>
      </view>
      <view class="surface panel stack">
        <text class="section-title">{{ session.user.hasPassword ? '修改密码' : '首次设置账号密码' }}</text>
        <input v-if="session.user.hasPassword" v-model="currentPassword" password aria-label="当前密码" placeholder="当前密码" maxlength="-1" />
        <template v-else>
          <input v-model="username" aria-label="设置登录账号" placeholder="4～32位字母、数字或下划线" maxlength="32" />
          <text class="muted">验证码发送到已绑定手机号 {{ maskedPhone }}</text>
          <template v-if="!smsUnavailable"><input v-model="setupCode" type="number" aria-label="设置密码验证码" placeholder="6位验证码" maxlength="6" /><UiButton class="soft-button" :disabled="busy || setupCooldown > 0" @click="sendCode('set_password')">{{ setupCooldown ? setupCooldown + '秒后重发' : '获取设置密码验证码' }}</UiButton></template>
          <text v-else class="muted">短信服务暂未开放</text>
        </template>
        <input v-model="newPassword" password aria-label="新密码" placeholder="新密码：15～128个字符" maxlength="-1" />
        <input v-model="confirmPassword" password aria-label="确认新密码" placeholder="再次输入新密码" maxlength="-1" />
        <text class="muted">成功后全部旧会话失效，需要重新登录。</text>
        <UiButton v-if="session.user.hasPassword || !smsUnavailable" class="primary-button" :disabled="busy" @click="act('password')">{{ session.user.hasPassword ? '修改密码' : '设置账号密码' }}</UiButton>
      </view>
      <UiButton class="soft-button" @click="copyLink(shop.store?.userAgreementUrl)">复制用户协议链接</UiButton>
      <UiButton class="soft-button" @click="copyLink(shop.store?.privacyPolicyUrl)">复制隐私政策链接</UiButton>
      <UiButton class="soft-button" @click="copyLink(shop.store?.accountClosureUrl)">复制账户注销指引链接</UiButton>
      <UiButton class="soft-button" @click="copyLink(shop.store?.supportContact)">复制客服联系入口</UiButton>
      <UiButton class="primary-button" :disabled="busy" @click="act('logout')">退出登录</UiButton>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
.settings input { min-height: 44px; padding: 8px; border: 1px solid #dce2d5; border-radius: 8px; font-size: 14px; }
</style>
