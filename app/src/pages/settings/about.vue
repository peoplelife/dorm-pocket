<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app'
import PageShell from '@/components/PageShell.vue'
import SettingsRow from './components/SettingsRow.vue'
import SettingsHeader from './components/SettingsHeader.vue'
import { ApiError, showError } from '@/api/request'
import { useShopStore } from '@/stores/shop'
import manifestSource from '@/manifest.json?raw'

const shop = useShopStore()
const manifest: { name: string; versionName: string } = typeof manifestSource === 'string' ? JSON.parse(manifestSource) : manifestSource
onShow(async () => {
  try { await shop.loadStore() }
  catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
})
function copy(value: string | null | undefined) {
  if (value) uni.setClipboardData({ data: value })
  else uni.showToast({ title: '暂未配置，请联系经营者', icon: 'none' })
}
</script>

<template>
  <PageShell class="about-page" header-background="#f9faf6">
    <template #header><SettingsHeader class="about-header" title="关于寝口袋" /></template>
    <view class="about-content">
      <view class="brand-card">
        <image class="brand-icon" src="/static/brand/app-icon-1024.png" mode="aspectFit" aria-label="寝口袋图标" />
        <text class="brand-name">{{ manifest.name }}</text>
        <text class="brand-version">版本 v{{ manifest.versionName }}</text>
      </view>
      <view class="about-links">
        <SettingsRow label="用户协议" value="复制链接" small @click="copy(shop.store?.userAgreementUrl)" />
        <SettingsRow label="隐私政策" value="复制链接" small @click="copy(shop.store?.privacyPolicyUrl)" />
        <SettingsRow label="账户注销指引" value="复制链接" small @click="copy(shop.store?.accountClosureUrl)" />
        <SettingsRow label="联系客服" value="复制联系方式" small @click="copy(shop.store?.supportContact)" />
      </view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
.about-page { background: #f9faf6; }
.about-header { box-shadow: 0 1px 1px #0000000d; }
.about-content { display: flex; flex-direction: column; gap: 16px; padding: 16px 16px calc(32px + env(safe-area-inset-bottom, 0px)); }
.brand-card { display: flex; flex-direction: column; align-items: center; gap: 12px; padding: 32px 16px; border-radius: 12px; background: #fff; box-shadow: 0 1px 2px #0000000d; }
.brand-icon { width: 72px; height: 72px; border-radius: 18px; }
.brand-name { color: #09361f; font-size: 20px; line-height: 28px; font-weight: 600; }
.brand-version { color: #717972; font-size: 12px; line-height: 18px; }
.about-links { overflow: hidden; border-radius: 12px; background: #fff; box-shadow: 0 1px 2px #0000000d; }
</style>
