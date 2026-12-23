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
const phone = ref('')
const currentPassword = ref('')
const busy = ref(false)
const bound = computed(() => !!session.user?.phone)
const hasPassword = computed(() => !!session.user?.hasPassword)
const maskedPhone = computed(() => session.user?.phone?.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') ?? '未绑定手机号')
const newSms = useSmsChallenge(() => bound.value ? 'change_phone' : 'bind_phone', () => phone.value)
const oldSms = useSmsChallenge(() => 'change_phone', () => session.user?.phone ?? '')
const { code, cooldown, sending } = newSms
const { code: oldCode, cooldown: oldCooldown, sending: oldSending } = oldSms

let visit = 0
onShow(() => { ++visit; void session.ensure() })
function leave() { ++visit; currentPassword.value = ''; newSms.clear(); oldSms.clear() }
onHide(leave)
onUnload(leave)

async function sendNewCode() {
  if (phone.value.trim() === session.user?.phone) { showError(new Error('新手机号不能与当前手机号相同')); return }
  await newSms.send()
}
async function submit() {
  if (busy.value || sending.value || oldSending.value || !session.user) return
  const changing = bound.value
  const currentVisit = visit
  busy.value = true
  try {
    const target = phone.value.trim()
    if (!/^1[3-9]\d{9}$/.test(target)) throw new Error('请输入有效的11位手机号')
    if (target === session.user.phone) throw new Error('新手机号不能与当前手机号相同')
    if (hasPassword.value && !currentPassword.value) throw new Error('请输入当前密码')
    const challengeId = newSms.validId()
    if (changing) {
      const identity = hasPassword.value
        ? { currentPassword: currentPassword.value }
        : { oldChallengeId: oldSms.validId(), oldCode: oldCode.value }
      const applied = await session.changePhone({ phone: target, challengeId, code: code.value, ...identity })
      if (!applied || visit !== currentVisit) return
      uni.showToast({ title: '手机号已换绑，请重新登录', icon: 'none' })
      uni.reLaunch({ url: '/pages/auth/login' })
    } else {
      const applied = await session.bindPhone({ phone: target, currentPassword: currentPassword.value, challengeId, code: code.value })
      if (!applied || visit !== currentVisit) return
      uni.showToast({ title: '手机号已绑定', icon: 'none' })
      if (getCurrentPages().length > 1) uni.navigateBack()
      else uni.redirectTo({ url: '/pages/settings/index' })
    }
    currentPassword.value = ''; newSms.clear(); oldSms.clear()
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { busy.value = false }
}
</script>

<template>
  <PageShell class="settings-page" header-background="#f9faf6">
    <template #header><SettingsHeader title="绑定手机号" /></template>
    <view v-if="session.user" class="settings-main phone-main">
      <view class="phone-summary">
        <view class="phone-identity">
          <view class="phone-icon-circle"><image class="phone-icon" src="/static/settings/phone.svg" mode="aspectFit" aria-hidden="true" /></view>
          <view class="phone-copy"><text class="phone-caption">{{ bound ? '当前已绑定手机' : '当前账号' }}</text><text class="phone-value">{{ maskedPhone }}</text></view>
        </view>
        <text class="phone-badge">{{ bound ? '已绑定' : '未绑定' }}</text>
      </view>
      <view class="form-card">
        <view class="form-field"><text class="field-label">{{ bound ? '新手机号' : '手机号' }}</text><UiInput v-model="phone" class="text-input" type="tel" aria-label="新手机号" :placeholder="bound ? '请输入新手机号' : '请输入手机号'" :maxlength="11" :disabled="busy" /></view>
        <SmsCodeField v-model="code" :cooldown="cooldown" :sending="sending" :disabled="busy" send-label="获取新手机号验证码" @send="sendNewCode" />
        <PasswordField v-if="hasPassword" v-model="currentPassword" label="当前密码" placeholder="输入当前登录密码以验证身份" :disabled="busy" />
        <SmsCodeField v-else-if="bound" v-model="oldCode" label="原手机号验证码" send-label="获取原手机号验证码" :cooldown="oldCooldown" :sending="oldSending" :disabled="busy" @send="oldSms.send" />
      </view>
      <view class="form-actions">
        <UiButton class="submit-button" :disabled="busy || sending || oldSending" @click="submit">{{ busy ? '绑定中' : '确认绑定' }}</UiButton>
        <text class="phone-notice">{{ bound ? '绑定新手机号后，原手机号将自动解绑，所有设备需要使用新手机号或原账号密码重新登录。' : '验证成功后，可使用该手机号登录当前账号，历史订单和拼单记录会保留。' }}</text>
      </view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use './settings-form';
.phone-main { padding-top: 20px; }
.phone-summary { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 16px; background: #fff; border-radius: 12px; box-shadow: 0 1px 1px #0000000d; }
.phone-identity { display: flex; align-items: center; gap: 12px; min-width: 0; }
.phone-icon-circle { display: flex; flex: none; align-items: center; justify-content: center; width: 40px; height: 40px; border-radius: 50%; background: #bfeecb; }
.phone-icon { width: 24px; height: 24px; }
.phone-copy { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.phone-caption { color: #414942; font-size: 12px; line-height: 16px; }
.phone-value { color: #1a1c1a; font-size: 16px; font-weight: 600; line-height: 22px; letter-spacing: .4px; overflow-wrap: anywhere; }
.phone-badge { flex: none; padding: 4px 10px; color: #3e4c00; background: #d4ed79; border-radius: 999px; font-size: 12px; line-height: 16px; }
.phone-notice { display: block; padding: 0 8px; color: #414942; font-size: 12px; line-height: 19.5px; text-align: center; }
</style>
