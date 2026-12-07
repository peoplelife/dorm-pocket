<script setup lang="ts">
import { reactive, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { ApiError, showError } from '@/api/request'
import { createAddress, updateAddress } from '@/api/address'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import EmptyState from '@/components/EmptyState.vue'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import type { Address, AddressInput } from '@/types/api/address'
import { goBack } from '@/utils/navigation'

const session = useSessionStore()
const shop = useShopStore()
const editingId = ref('')
const original = ref<Address | null>(null)
const ready = ref(false)
const loading = ref(true)
const saving = ref(false)
const form = reactive<AddressInput>({ recipientName: '', recipientPhone: '', buildingName: '', room: '', isDefault: false })

onLoad(async params => {
  editingId.value = params?.id ?? ''
  try {
    if (!await session.ensure()) return
    if (editingId.value) {
      await shop.loadAddresses()
      const address = shop.addresses.find(item => item.id === editingId.value)
      if (!address) throw new Error('收货地址不存在或已被删除')
      original.value = { ...address }
      Object.assign(form, { recipientName: address.recipientName, recipientPhone: address.recipientPhone, buildingName: address.buildingName, room: address.room ?? '', isDefault: address.isDefault })
    } else form.isDefault = !shop.addresses.length
    ready.value = true
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { loading.value = false }
})

async function save() {
  if (saving.value || !ready.value) return
  if (!form.buildingName.trim() || !form.recipientName.trim() || !form.recipientPhone.trim()) {
    showError(new Error('请填写楼栋、联系人和联系电话'))
    return
  }
  saving.value = true
  try {
    const body = { ...form, buildingName: form.buildingName.trim(), recipientName: form.recipientName.trim(), recipientPhone: form.recipientPhone.trim(), room: form.room?.trim() || null }
    let address: Address
    if (original.value) {
      const previous = original.value
      const changes: Partial<AddressInput> = {}
      if (body.buildingName !== previous.buildingName) changes.buildingName = body.buildingName
      if (body.room !== previous.room) changes.room = body.room
      if (body.recipientName !== previous.recipientName) changes.recipientName = body.recipientName
      if (body.recipientPhone !== previous.recipientPhone) changes.recipientPhone = body.recipientPhone
      if (body.isDefault !== previous.isDefault) changes.isDefault = body.isDefault
      address = Object.keys(changes).length ? await updateAddress({ addressId: previous.id, body: changes }) : previous
    } else address = await createAddress(body)
    shop.selectedAddressId = address.id
    goBack()
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { saving.value = false }
}
</script>

<template>
  <PageShell>
    <template #header>
      <AppHeader class="editor-header" :title="editingId ? '编辑收货地址' : '新增收货地址'" back>
        <template #back-icon><image class="editor-back-icon" src="/static/icons/address-form-back.svg" mode="aspectFit" aria-hidden="true" /></template>
      </AppHeader>
    </template>
    <view v-if="ready" class="address-form">
      <view class="form-card">
        <view class="field"><text class="field-label">联系人</text><view class="input-box"><input v-model="form.recipientName" aria-label="联系人" placeholder="请输入联系人姓名" maxlength="80" :disabled="saving" /></view></view>
        <view class="field"><text class="field-label">联系电话</text><view class="input-box"><input v-model="form.recipientPhone" aria-label="联系电话" type="tel" placeholder="请输入联系电话" maxlength="32" :disabled="saving" /></view></view>
        <view class="field"><text class="field-label">宿舍楼</text><view class="input-box"><input v-model="form.buildingName" aria-label="宿舍楼" placeholder="请输入宿舍楼" maxlength="80" :disabled="saving" /></view></view>
        <view class="field"><text class="field-label">房间号</text><view class="input-box"><input v-model="form.room" aria-label="房间号" placeholder="请输入房间号（选填）" maxlength="40" :disabled="saving" @confirm="save" /></view></view>
      </view>
      <view class="default-card">
        <view class="default-copy"><text class="default-title">设为默认地址</text><text class="default-note">每次下单默认送至该寝室</text></view>
        <UiButton class="default-switch" :class="{ active: form.isDefault }" role="switch" aria-label="设为默认地址" :aria-checked="!!form.isDefault" :disabled="saving" @click="form.isDefault = !form.isDefault"><view class="switch-thumb" /></UiButton>
      </view>
    </view>
    <EmptyState v-else-if="!loading" title="暂无可编辑的地址" description="返回地址列表后重新选择或新增" icon="pin" />
    <template #footer>
      <view class="editor-footer"><UiButton class="save-address" aria-label="保存地址" :disabled="saving || !ready" @click="save">{{ saving ? '保存中…' : editingId ? '保存修改并使用' : '保存并使用' }}</UiButton></view>
    </template>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.editor-header { min-height: 56px; padding: 6px 16px; }
.editor-header :deep(.title) { font-size: 17px; font-weight: 500; letter-spacing: -.425px; }
.editor-header :deep(.back) { margin-left: 0; width: 36px; }
.editor-back-icon { width: 11.775px; height: 20px; }
.address-form { display: flex; flex-direction: column; gap: 14px; padding: 6px 16px 20px; }
.form-card, .default-card { padding: 16px; border: 1px solid rgba(theme.$color-border, .4); border-radius: 18px; background: theme.$color-surface; box-shadow: 0 2px 6px #00000008; }
.form-card { display: flex; flex-direction: column; gap: 16px; }
.field { display: flex; flex-direction: column; gap: 6px; min-width: 0; }
.field-label { font-size: 12px; line-height: 16px; }
.input-box { display: flex; align-items: center; min-height: 42px; padding: 10px 15px; border: 1px solid rgba(theme.$color-border, .6); border-radius: 12px; background: theme.$color-surface-muted; }
.input-box input { flex: 1; min-width: 0; width: 100%; height: 20px; font-size: 14px; line-height: 20px; }
.default-card { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.default-copy { display: flex; flex-direction: column; gap: 2px; min-width: 0; overflow-wrap: anywhere; }
.default-title { font-size: 14px; line-height: 20px; }
.default-note { color: theme.$color-text-secondary; font-size: 12px; line-height: 16px; }
.default-switch { flex: none; display: flex; align-items: center; width: 48px; height: 28px; padding: 2px; border-radius: 999px; background: #D1D5DB; }
.default-switch.active { background: theme.$color-primary; }
.switch-thumb { width: 24px; height: 24px; border-radius: 50%; background: white; box-shadow: 0 4px 6px -1px #0000001A, 0 2px 4px -2px #0000001A; transition: transform .15s; }
.active .switch-thumb { transform: translateX(20px); }
.editor-footer { padding: 9px 20px calc(20px + env(safe-area-inset-bottom, 0px)); border-top: 1px solid rgba(theme.$color-border, .5); background: theme.$color-background; }
.save-address { display: flex; align-items: center; justify-content: center; width: 100%; min-height: 52px; padding: 14px; border-radius: 14px; background: theme.$color-primary; color: white; font-size: 16px; line-height: 24px; box-shadow: 0 6px 8px rgba(theme.$color-primary, .25); }
</style>
