<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiIcon from '@/components/UiIcon.vue'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import { openPage, showPreview } from '@/utils/navigation'

const shop = useShopStore()
const session = useSessionStore()
const storeInfo = computed(() => shop.storeInfo)
async function load() {
  try { await Promise.all([shop.loadStore(), shop.loadAddresses()]) }
  catch {}
}
onShow(load)
const shortcuts = [
  { key: 'unpaid', label: '待付款', icon: 'wallet' },
  { key: 'delivering', label: '配送中', icon: 'bagGreen' },
  { key: 'completed', label: '已完成', icon: 'box' },
  { key: 'after_sale', label: '退款 / 售后', icon: 'refund' },
] as const
const links = [
  { title: '收货地址', detail: '管理你的宿舍地址', icon: 'pin', action: () => shop.chooseAddress() },
  { title: '宿舍拼单', detail: '查看当前和历史拼单', icon: 'bagGreen', action: () => openPage('group/index') },
  { title: '联系校园客服', detail: '有问题，随时找我', icon: 'headset', action: () => showPreview('校园客服', shop.store?.supportContact || '暂未配置客服联系方式') },
]
</script>

<template>
  <PageShell tab="profile">
    <AppHeader title="我的" brand>
      <template #action><UiButton class="icon-button" aria-label="账号设置" @click="openPage('settings/index')"><UiIcon name="gear" :size="21" /></UiButton></template>
    </AppHeader>
    <view class="content stack profile">

      <view class="profile-hero">
        <text class="hero-kicker">HI, SNACK LOVER</text>
        <text class="hero-title">嗨，{{ session.user?.nickname || '同学，请先登录' }}</text>
        <text class="hero-note">今天也要好好吃零食。</text>
        <view class="split-row hero-actions">
          <UiButton class="profile-address" @click="shop.chooseAddress()"><UiIcon name="pinLight" :size="15" /><text>{{ shop.address.label }}</text></UiButton>
          <UiButton class="text-button" @click="openPage(session.user ? 'settings/index' : 'auth/login')">{{ session.user ? '账号设置 ›' : '登录 / 注册 ›' }}</UiButton>
        </view>
      </view>
      <view class="surface panel orders">
        <view class="split-row"><text class="section-title">我的订单</text><UiButton class="text-button muted" @click="openPage('order/index')">全部订单 ›</UiButton></view>
        <view class="shortcuts">
          <UiButton v-for="item in shortcuts" :key="item.key" @click="openPage('order/index?status=' + item.key)">
            <view class="shortcut-icon"><UiIcon :name="item.icon" :size="21" /></view>
            <text class="muted">{{ item.label }}</text>
          </UiButton>
        </view>
      </view>
      <view class="surface link-list">
        <UiButton v-for="link in links" :key="link.title" class="profile-link" @click="link.action">
          <UiIcon :name="link.icon" /><text class="link-title">{{ link.title }}</text><text class="muted link-detail">{{ link.detail }}</text><UiIcon name="arrow" :size="14" />
        </UiButton>
      </view>
      <view v-if="shop.store" class="hours split-row"><text>{{ storeInfo.name }} · 全天营业</text><text class="muted">{{ storeInfo.deliveryNote }}</text></view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.profile { padding-bottom: 18px; }
.profile-hero { background: theme.$color-primary; color: white; padding: 16px 17px 9px; border-radius: 22px; display: flex; flex-direction: column; gap: 7px; }
.hero-kicker { color: theme.$color-accent; font-size: 10px; font-weight: 700; }
.hero-title { font-size: 26px; font-weight: 700; overflow-wrap: anywhere; }
.hero-note { color: #E4ECD9; font-size: 12px; }
.hero-actions .text-button { color: white; flex: none; font-size: 11px; }
.profile-address { display: flex; align-items: center; gap: 5px; min-width: 0; min-height: 38px; padding: 4px 8px; background: #396C4D; border-radius: 8px; color: white; font-size: 11px; text-align: left; }
.profile-address text { overflow-wrap: anywhere; }
.points { padding: 7px 15px; min-height: 58px; border-radius: 18px; background: theme.$color-accent; color: theme.$color-primary; }
.points-value { font-size: 26px; font-weight: 700; }
.orders { padding-top: 4px; }
.shortcuts { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 4px; }
.shortcuts button { min-height: 66px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px; font-size: 11px; }
.shortcut-icon { position: relative; }
.order-count { color: white; background: theme.$color-error; font-size: 9px; border-radius: 8px; min-width: 14px; line-height: 14px; position: absolute; left: 18px; top: -7px; }
.link-list { padding: 0 14px; }
.profile-link { display: flex; align-items: center; width: 100%; min-height: 49px; gap: 10px; text-align: left; }
.profile-link:not(:last-child) { border-bottom: 1px solid theme.$color-surface-muted; }
.link-title { flex: 1; font-size: 13px; }
.link-detail { font-size: 11px; text-align: right; }
.hours { border-radius: 12px; min-height: 40px; background: #EDF0E6; color: theme.$color-primary; padding: 5px 13px; font-size: 11px; flex-wrap: wrap; gap: 8px; overflow-wrap: anywhere; }
</style>
