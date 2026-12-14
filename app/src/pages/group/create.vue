<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { ApiError, showError } from '@/api/request'
import * as api from '@/api/group'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import EmptyState from '@/components/EmptyState.vue'
import GroupRulesNotice from './components/GroupRulesNotice.vue'
import GroupSnackCard from './components/GroupSnackCard.vue'
import { useShopStore } from '@/stores/shop'
import { useSessionStore } from '@/stores/session'
import { formatPrice } from '@/utils/money'
import { openPage } from '@/utils/navigation'

const shop = useShopStore()
const session = useSessionStore()
const quantities = ref<Record<string, number>>({})
const selected = ref<string[]>([])
const loading = ref(false)
const failed = ref(false)
const submitting = ref(false)
let draftOwner: string | undefined
let initialized = false
const rules = computed(() => shop.store?.groupRules)
const lines = computed(() => shop.bagLines.filter(line => quantities.value[line.id] != null).map(line => ({ ...line, quantity: quantities.value[line.id], priceCents: shop.variantFor(line.id)?.groupPriceCents ?? line.priceCents })))
const chosen = computed(() => lines.value.filter(line => selected.value.includes(line.id) && line.availability === 'available'))
const count = computed(() => chosen.value.reduce((total, line) => total + line.quantity, 0))
const amount = computed(() => chosen.value.reduce((total, line) => total + line.quantity * line.priceCents, 0))
const canCreate = computed(() => !loading.value && !failed.value && !submitting.value && !shop.groupBusy && !!shop.addressRecord && !!session.user && !!rules.value)

async function load() {
  loading.value = true; failed.value = false
  try {
    await Promise.all([shop.loadStore(), shop.loadAddresses(), shop.refreshBag()])
    if (!initialized || draftOwner !== session.user?.id) {
      quantities.value = Object.fromEntries(shop.bagLines.map(line => [line.id, line.quantity]))
      selected.value = shop.selectedLines.map(line => line.id)
      initialized = true; draftOwner = session.user?.id
    }
    for (const line of lines.value) {
      const maximum = maxQuantity(line.id)
      if (maximum > 0 && quantities.value[line.id] > maximum) quantities.value[line.id] = maximum
    }
  } catch { failed.value = true }
  finally { loading.value = false }
}
function toggle(id: string) { selected.value = selected.value.includes(id) ? selected.value.filter(key => key !== id) : [...selected.value, id] }
function maxQuantity(id: string) { return Math.min(99, shop.variantFor(id)?.availableQuantity ?? 0) }
function change(id: string, quantity: number) {
  if (quantity >= 1 && quantity <= maxQuantity(id)) quantities.value[id] = quantity
}
async function create() {
  if (!canCreate.value || !shop.addressRecord) return
  submitting.value = true
  const owner = session.user?.id
  const addressId = shop.addressRecord.id
  const items = chosen.value.map(line => ({ variantId: line.id, quantity: line.quantity }))
  let createdId = ''
  try {
    const result = await shop.mutateGroup(async () => {
      const created = await api.createGroup({ addressId })
      createdId = created.groupId
      for (const item of items) {
        if (session.user?.id !== owner) throw new Error('账号已切换，请重新打开拼单')
        await api.setGroupItem({ groupId: createdId, ...item })
      }
      if (session.user?.id !== owner) return null
      return api.getGroup({ groupId: createdId })
    })
    if (result) uni.redirectTo({ url: '/pages/group/invite?id=' + result.id })
  } catch (cause) {
    if (!(cause instanceof ApiError)) showError(cause)
    // 已收到新团ID时保留这次创建，商品写入失败也不能再次开团。
    if (createdId && session.user?.id === owner) uni.redirectTo({ url: '/pages/group/detail?id=' + createdId })
  } finally { submitting.value = false }
}
onShow(() => { void load() })
</script>

<template>
  <PageShell class="create-page" header-background="#F9FAF6">
    <template #header><AppHeader title="发起拼单" back><template #back-icon><image class="back-icon" src="/static/group/back.svg" mode="aspectFit" /></template></AppHeader></template>
    <view class="create-content">
      <view class="create-banner">
        <image class="banner-decoration" src="/static/group/decoration.svg" mode="aspectFit" />
        <view class="banner-copy"><text class="brand-tag">寝口袋 · 宿舍团购</text><text class="banner-title">和室友一起吃零食更快乐</text><text class="banner-subtitle">发起寝室专属零食拼单，邀请室友一起选购，由发起人统一付款。</text></view>
        <view class="create-settings">
          <view class="setting-row"><view class="setting-label"><image src="/static/group/dorm.svg" mode="aspectFit" /><text>寝室号</text></view><UiButton class="address-select" aria-label="选择拼单收货地址" :disabled="submitting" @click="shop.chooseAddress()">{{ shop.addressRecord ? shop.address.label : '选择收货地址' }}</UiButton></view>
          <view class="setting-row"><view class="setting-label"><image src="/static/group/members.svg" mode="aspectFit" /><text>拼单人数</text></view><text class="member-limit">{{ rules ? rules.minMembers + '–' + rules.maxMembers + ' 人' : '—' }}</text></view>
        </view>
      </view>
      <GroupRulesNotice :rules="rules" :threshold="shop.store?.freeDeliveryThresholdCents" />
      <view class="selected-heading"><text class="selected-title">已选零食 ({{ lines.length }})</text><text>可勾选加入拼单</text></view>
      <view class="snack-list"><GroupSnackCard v-for="line in lines" :key="line.id" :item="line" :selected="selected.includes(line.id) && line.availability === 'available'" :max="maxQuantity(line.id)" :disabled="submitting || loading || failed" @select="toggle(line.id)" @change="value => change(line.id, value)" /></view>
      <EmptyState v-if="!loading && !lines.length" title="还没有选购零食" description="可以先创建拼单，再和室友一起挑选" icon="bagGreen" />
      <UiButton class="text-button join-link" :disabled="submitting" @click="openPage('group/index?join=1')">加入室友的拼单</UiButton>
    </view>
    <template #footer><view class="create-footer"><view class="create-total"><text class="total-count">共计 {{ count }} 件商品</text><view class="price-row"><text>预计拼单价:</text><text class="draft-price">{{ formatPrice(amount) }}</text></view><text class="price-note">不含配送费，以结算报价为准</text></view><UiButton class="create-button" :disabled="!canCreate" @click="create"><image src="/static/group/create.svg" mode="aspectFit" />创建寝室拼单</UiButton></view></template>
  </PageShell>
</template>

<style scoped lang="scss">
.create-page { background: #F9FAF6; color: #1A1C1A; }
.back-icon { width: 24px; height: 24px; }
.create-page :deep(.app-header) { min-height: 56px; padding-block: 6px; color: #09361F; box-shadow: 0 1px 2px rgba(0,0,0,.05); }
.create-content { display: flex; flex-direction: column; gap: 16px; padding: 16px 20px 24px; }
.create-banner { position: relative; overflow: hidden; display: flex; flex-direction: column; padding: 20px; border-radius: 18px; background: #234D34; color: white; box-shadow: 0 1px 2px rgba(0,0,0,.05); }
.banner-decoration { position: absolute; right: -24px; bottom: -24px; width: 140px; height: 146px; pointer-events: none; }
.banner-copy { position: relative; display: flex; flex-direction: column; align-items: flex-start; gap: 4px; padding-bottom: 16px; }
.brand-tag { padding: 2px 10px; border-radius: 999px; background: #D4ED79; color: #3E4C00; font-size: 16px; line-height: 24px; letter-spacing: .8px; }
.banner-title { padding-top: 4px; font-size: 22px; line-height: 28px; }
.banner-subtitle { font-size: 12px; line-height: 16px; color: #90BD9D; }
.create-settings { position: relative; display: flex; flex-direction: column; gap: 12px; padding: 15px; border: 1px solid rgba(255,255,255,.1); border-radius: 12px; background: rgba(249,250,246,.1); }
.setting-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; min-width: 0; }
.setting-label { display: flex; align-items: center; gap: 6px; flex: none; font-size: 14px; }
.setting-label image { width: 14px; height: 20px; }
.address-select, .member-limit { min-width: 80px; max-width: 65%; padding: 7px 12px; border: 1px solid rgba(255,255,255,.2); border-radius: 8px; background: rgba(249,250,246,.2); font-size: 14px; line-height: 20px; text-align: right; overflow-wrap: anywhere; }
.selected-heading { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; padding-inline: 4px; font-size: 12px; color: #717972; }
.selected-title { font-size: 18px; font-weight: 600; color: #1A1C1A; }
.snack-list { display: flex; flex-direction: column; gap: 10px; margin-top: -4px; }
.join-link { align-self: center; color: #09361F; }
.create-footer { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 10px; padding: 12px 20px max(12px, env(safe-area-inset-bottom)); border-top: 1px solid rgba(226,227,223,.2); background: rgba(249,250,246,.95); box-shadow: 0 -4px 16px rgba(0,0,0,.04); }
.create-total { display: flex; flex-direction: column; gap: 2px; color: #414942; }
.total-count { font-size: 12px; line-height: 16px; }
.price-row { display: flex; align-items: baseline; gap: 4px; font-size: 14px; }
.draft-price { font-size: 22px; font-weight: 700; line-height: 28px; color: #BA1A1A; }
.price-note { font-size: 10px; color: #717972; }
.create-button { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 12px 20px; min-height: 48px; background: #09361F; color: white; border-radius: 999px; font-size: 16px; box-shadow: 0 4px 6px rgba(0,0,0,.1); }
.create-button image { width: 14px; height: 20px; }
@media (max-width: 355px) { .create-content { padding-inline: 16px; } .create-banner { padding: 16px; } .create-settings { padding: 12px; } .create-footer { padding-inline: 16px; } .create-button { padding-inline: 14px; font-size: 14px; } .banner-title { font-size: 20px; } }
</style>
