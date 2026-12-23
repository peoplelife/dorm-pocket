<script setup lang="ts">
import { ApiError, showError } from '@/api/request'
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import { updateAddress, deleteAddress } from '@/api/address'
import type { Address } from '@/types/api/address'
import { addressView } from '@/utils/display'
import { goBack, openPage } from '@/utils/navigation'

const session = useSessionStore()
const shop = useShopStore()
const loading = ref(false)
const saving = ref(false)
const managing = ref(false)
async function load() {
  loading.value = true
  try {
    if (!await session.ensure()) return
    await shop.loadAddresses()
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { loading.value = false }
}
onShow(load)
function edit(item?: Address) {
  openPage('address/edit' + (item ? '?id=' + encodeURIComponent(item.id) : ''))
}
async function setDefault(item: Address) {
  if (saving.value) return
  saving.value = true
  try {
    await updateAddress({ addressId: item.id, body: { isDefault: true } })
    await shop.loadAddresses()
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { saving.value = false }
}
async function remove(item: Address) {
  if (saving.value) return
  const answer = await uni.showModal({ title: '删除地址', content: '历史订单与拼单中的地址快照不受影响。', confirmText: '删除', cancelText: '取消' })
  if (!answer.confirm) return
  saving.value = true
  try {
    await deleteAddress({ addressId: item.id })
    if (shop.selectedAddressId === item.id) shop.selectedAddressId = ''
    await shop.loadAddresses()
  }
  catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { saving.value = false }
}
function choose(item: Address) {
  if (managing.value || saving.value) return
  shop.selectedAddressId = item.id
  goBack()
}
function maskedPhone(phone: string) { return phone.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') }
</script>

<template>
  <PageShell class="address-page">
    <template #header>
      <AppHeader class="address-header" title="收货地址" back>
        <template #back-icon><image class="list-back-icon" src="/static/icons/address-back.svg" mode="aspectFit" aria-hidden="true" /></template>
        <template #action><UiButton class="manage-button" :disabled="saving" :aria-pressed="managing" @click="managing = !managing">{{ managing ? '完成' : '管理' }}</UiButton></template>
      </AppHeader>
    </template>
    <view class="address-list">
      <view v-for="item in shop.addresses" :key="item.id" class="address-card">
        <view class="address-summary">
          <UiButton class="address-title" :aria-label="addressView(item).label" :disabled="managing || saving" @click="choose(item)">
            <text v-if="item.isDefault" class="default-badge">默认</text>
            <text class="address-label">{{ addressView(item).label }}</text>
          </UiButton>
          <view class="address-contact"><text class="recipient">{{ item.recipientName }}</text><text class="phone">{{ maskedPhone(item.recipientPhone) }}</text></view>
        </view>
        <view class="address-actions">
          <UiButton v-if="!item.isDefault" class="set-default" :disabled="saving" @click="setDefault(item)">设为默认</UiButton>
          <template v-if="managing">
            <UiButton class="address-icon-button" aria-label="编辑地址" :disabled="saving" @click="edit(item)"><image class="address-action-icon" src="/static/icons/address-edit.svg" mode="aspectFit" aria-hidden="true" /></UiButton>
            <UiButton class="address-icon-button" aria-label="删除地址" :disabled="saving" @click="remove(item)"><image class="address-action-icon" src="/static/icons/address-delete.svg" mode="aspectFit" aria-hidden="true" /></UiButton>
          </template>
        </view>
      </view>
      <EmptyState v-if="!loading && session.user && !shop.addresses.length" title="暂无收货地址，请先添加" description="添加宿舍地址，方便下次选购" icon="pin" />
    </view>
    <template #footer>
      <view class="address-footer">
        <UiButton class="add-address" aria-label="新增地址" :disabled="saving || loading" @click="edit()"><image class="add-icon" src="/static/icons/address-add.svg" mode="aspectFit" aria-hidden="true" /><text>新增收货地址</text></UiButton>
      </view>
    </template>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.address-header { padding: 6px 16px; min-height: 56px; }
.address-header :deep(.title) { font-weight: 500; letter-spacing: .45px; color: #111827; }
.address-header :deep(.back) { margin-left: 0; width: 32px; }
.list-back-icon { width: 24px; height: 24px; }
.manage-button { display: flex; align-items: center; min-height: 44px; color: #234D34; font-size: 14px; }
.address-list { display: flex; flex-direction: column; gap: 12px; padding: 8px 16px 20px; }
.address-card { display: flex; flex-wrap: wrap; align-items: flex-start; gap: 8px; padding: 16px; background: theme.$color-surface; border: 1px solid #F3F4F6; border-radius: 16px; }
.address-summary { flex: 1; min-width: min(160px, 100%); }
.address-title { display: flex; align-items: flex-start; justify-content: flex-start; gap: 8px; min-height: 24px; width: 100%; text-align: left; }
.address-title[disabled] { opacity: 1; background: transparent; }
.address-label { min-width: 0; color: #111827; font-size: 16px; line-height: 24px; font-weight: 700; overflow-wrap: anywhere; }
.default-badge { flex: none; margin-top: 2px; padding: 2px 6px; background: #234D34; border-radius: 4px; color: white; font-size: 12px; line-height: 16px; font-weight: 400; }
.address-contact { display: flex; flex-wrap: wrap; gap: 4px 8px; margin-top: 4px; font-size: 14px; line-height: 20px; overflow-wrap: anywhere; }
.recipient { color: #4B5563; }
.phone { color: #9CA3AF; }
.address-actions { display: flex; flex-wrap: wrap; align-items: center; justify-content: flex-end; gap: 4px; margin: -6px -6px -6px auto; }
.set-default { display: inline-flex; align-items: center; justify-content: center; min-height: 22px; margin: 10px 6px; padding: 2px 9px; border: 1px solid #D1D5DB; border-radius: 999px; color: #6B7280; font-size: 12px; line-height: 16px; white-space: nowrap; }
.address-icon-button { display: flex; align-items: center; justify-content: center; width: 28px; min-height: 40px; }
.address-action-icon { width: 16px; height: 16px; }
.address-footer { padding: 8px 16px calc(24px + env(safe-area-inset-bottom, 0px)); background: #F7F8F4; }
.add-address { display: flex; align-items: center; justify-content: center; gap: 4px; min-height: 52px; padding: 14px; border-radius: 12px; color: white; background: #234D34; font-size: 16px; line-height: 24px; box-shadow: 0 4px 6px -1px #0000001A, 0 2px 4px -2px #0000001A; }
.add-icon { width: 20px; height: 20px; }
</style>
