<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import BottomSheet from '@/components/BottomSheet.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import SettingsRow from './components/SettingsRow.vue'
import SettingsHeader from './components/SettingsHeader.vue'
import { ApiError, showError } from '@/api/request'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import manifestSource from '@/manifest.json?raw'

const session = useSessionStore()
const shop = useShopStore()
const nickname = ref('')
const nicknameOpen = ref(false)
const busy = ref(false)
const manifest: { versionName: string } = typeof manifestSource === 'string' ? JSON.parse(manifestSource) : manifestSource
const version = manifest.versionName
const maskedPhone = computed(() => session.user?.phone?.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') || '未绑定')

onShow(async () => {
  if (!await session.ensure()) return
  const results = await Promise.allSettled([shop.loadStore(), shop.loadAddresses()])
  for (const result of results) {
    if (result.status === 'rejected' && !(result.reason instanceof ApiError)) showError(result.reason)
  }
})

function navigate(page: 'phone' | 'password' | 'about') {
  if (!busy.value) uni.navigateTo({ url: '/pages/settings/' + page })
}
function openNickname() {
  if (busy.value) return
  nickname.value = session.user?.nickname ?? ''
  nicknameOpen.value = true
}
async function saveNickname() {
  if (busy.value) return
  const value = nickname.value.trim()
  if (!value || Array.from(value).length > 64) {
    showError(new Error('昵称须为1～64个字符'))
    return
  }
  const customerId = session.user?.id
  busy.value = true
  try {
    await session.rename(value)
    if (session.user?.id !== customerId) return
    nicknameOpen.value = false
    uni.showToast({ title: '昵称已更新', icon: 'none' })
  } catch (cause) {
    if (!(cause instanceof ApiError)) showError(cause)
  } finally { busy.value = false }
}
function comingSoon() { uni.showToast({ title: '功能筹备中', icon: 'none' }) }
async function logout() {
  if (busy.value) return
  busy.value = true
  try { await session.logout() }
  catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally {
    nicknameOpen.value = false
    busy.value = false
    uni.reLaunch({ url: '/pages/home/index' })
  }
}
</script>

<template>
  <PageShell class="settings-page" header-background="#f9faf6">
    <template #header><SettingsHeader class="overview-header" title="账号设置" /></template>
    <view v-if="session.user" class="settings-content">
      <view class="settings-card">
        <view class="avatar-row">
          <text>头像</text>
          <view class="avatar-wrap"><image class="avatar" src="/static/assistant/avatar.png" mode="aspectFit" aria-label="默认头像" /></view>
          <view class="avatar-divider" aria-hidden="true" />
        </view>
        <SettingsRow label="昵称" :value="session.user.nickname" :disabled="busy" @click="openNickname" />
        <SettingsRow label="绑定手机" :value="maskedPhone" :disabled="busy" @click="navigate('phone')">
          <text v-if="session.user.phone" class="phone-badge">已绑定</text>
        </SettingsRow>
        <SettingsRow label="我的宿舍" :value="shop.address.id ? shop.address.label : '去设置'" value-tone="primary" :disabled="busy" @click="shop.chooseAddress()" />
      </view>
      <view class="settings-card">
        <SettingsRow :label="session.user.hasPassword ? '修改登录密码' : '设置账号密码'" :disabled="busy" @click="navigate('password')" />
        <SettingsRow label="支付密码设置" value="待开放" small @click="comingSoon" />
        <SettingsRow label="第三方账号绑定" value="微信：待开放" small @click="comingSoon" />
      </view>
      <view class="settings-card preferences-card">
        <view class="notification-row">
          <text>消息通知设置</text>
          <view class="notification-switch" role="switch" aria-label="消息通知设置" :aria-checked="false" :aria-disabled="true"><view class="switch-thumb" /></view>
          <view class="notification-divider" aria-hidden="true" />
        </view>
        <SettingsRow label="清除缓存" value="—" small @click="comingSoon" />
        <SettingsRow label="关于寝口袋" :value="'v' + version" small :disabled="busy" @click="navigate('about')" />
      </view>
      <UiButton class="logout-button" :disabled="busy" @click="logout">退出登录</UiButton>
    </view>
    <BottomSheet :open="nicknameOpen" title="修改昵称" close-position="right" :disabled="busy" @close="nicknameOpen = false">
      <view class="nickname-form">
        <text class="nickname-label">昵称</text>
        <input v-model="nickname" class="nickname-input" aria-label="昵称" placeholder="请输入昵称" maxlength="64" :disabled="busy" confirm-type="done" @confirm="saveNickname" />
        <text class="nickname-hint">1～64个字符，取一个喜欢的名字吧</text>
        <UiButton class="save-button" aria-label="保存" :disabled="busy" @click="saveNickname">{{ busy ? '保存中…' : '保存' }}</UiButton>
      </view>
    </BottomSheet>
  </PageShell>
</template>

<style scoped lang="scss">
.settings-page { background: #f9faf6; }
.overview-header { box-shadow: 0 1px 1px #0000000d; }
.settings-content { display: flex; flex-direction: column; gap: 16px; padding: 16px 16px calc(32px + env(safe-area-inset-bottom, 0px)); }
.settings-card { overflow: hidden; border-radius: 12px; background: #fff; box-shadow: 0 1px 2px #0000000d; }
.avatar-row { position: relative; display: flex; min-height: 73px; align-items: center; justify-content: space-between; padding: 14px 16px; color: #1a1c1a; font-size: 14px; line-height: 20px; }
.avatar-wrap { display: flex; width: 44px; height: 44px; align-items: center; justify-content: center; overflow: hidden; border-radius: 50%; background: #bfeecb; }
.avatar { width: 38px; height: 38px; }
.avatar-divider, .notification-divider { position: absolute; right: 16px; bottom: 0; left: 16px; height: 1px; background: #edeeea; }
.phone-badge { flex: none; padding: 2px 8px; border-radius: 99px; background: #d4ed79; color: #3e4c00; font-size: 10px; line-height: 14px; white-space: nowrap; }
.preferences-card { padding-bottom: 16px; }
.notification-row { position: relative; display: flex; min-height: 49px; align-items: center; justify-content: space-between; gap: 12px; padding: 12px 16px; color: #1a1c1a; font-size: 14px; line-height: 20px; }
.notification-switch { display: flex; flex: none; width: 44px; height: 24px; align-items: center; padding: 2px; border-radius: 99px; background: #d4d9d2; }
.switch-thumb { width: 20px; height: 20px; border-radius: 50%; background: #fff; box-shadow: 0 1px 2px #0000000d; }
.logout-button { display: flex; width: 100%; min-height: 48px; align-items: center; justify-content: center; border-radius: 99px; background: #fff; color: #ba1a1a; font-size: 14px; line-height: 18px; box-shadow: 0 1px 1px #0000000d; }
.nickname-form { display: flex; flex-direction: column; gap: 12px; padding: 12px 20px calc(24px + env(safe-area-inset-bottom, 0px)); }
.nickname-label { color: #1a1c1a; font-size: 14px; line-height: 20px; }
.nickname-input { width: 100%; height: 48px; padding: 0 16px; border-radius: 12px; background: #f3f4f0; color: #1a1c1a; font-size: 14px; }
.nickname-hint { color: #717972; font-size: 12px; line-height: 18px; }
.save-button { display: flex; width: 100%; min-height: 48px; align-items: center; justify-content: center; border-radius: 99px; background: #234d34; color: #fff; font-size: 14px; line-height: 20px; }
</style>
