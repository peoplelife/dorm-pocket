<script setup lang="ts">
import { ApiError, serverNow, showError } from '@/api/request'
import UiButton from '@/components/UiButton.vue'
import UiInput from '@/components/UiInput.vue'
import { computed, onBeforeUnmount, ref } from 'vue'
import { onHide, onLoad, onShow } from '@dcloudio/uni-app'
import ActionBar from '@/components/ActionBar.vue'
import AddressCard from '@/components/AddressCard.vue'
import AmountSummary from '@/components/AmountSummary.vue'
import AppHeader from '@/components/AppHeader.vue'
import DeliveryProgress from '@/components/DeliveryProgress.vue'
import OrderLine from '@/components/OrderLine.vue'
import PageShell from '@/components/PageShell.vue'
import EmptyState from '@/components/EmptyState.vue'
import UiIcon from '@/components/UiIcon.vue'
import * as api from '@/api/group'
import type { PreviewInviteResponse } from '@/types/api/group'
import { useShopStore } from '@/stores/shop'
import { useSessionStore } from '@/stores/session'
import { addressView } from '@/utils/display'
import { formatPrice } from '@/utils/money'
import { openPage, openTab, showPreview } from '@/utils/navigation'
import { invitationCodeFromText } from '@/utils/invitation'

const shop = useShopStore()
const session = useSessionStore()
const joinMode = ref(false)
const groupId = ref('')
const group = computed(() => !joinMode.value && shop.group?.id === groupId.value ? shop.group : null)
const inviteCode = ref('')
const invite = ref<PreviewInviteResponse | null>(null)
const failed = ref(false)
const loading = ref(false)
const acting = ref(false)
const busy = computed(() => acting.value || shop.groupBusy)
const secondsLeft = ref(0)
const remaining = computed(() => [Math.floor(secondsLeft.value / 60), secondsLeft.value % 60].map(n => String(n).padStart(2, '0')).join(':'))
const countingDown = computed(() => group.value?.status === 'open' && secondsLeft.value > 0)
const statusLabel = computed(() => group.value ? ({ open: '选购时间已截止', locked: '已生成订单', completed: '拼单已完成', cancelled: '拼单已取消', expired: '拼单已过期' })[group.value.status] : '')
const host = computed(() => group.value?.isHost ?? false)
const ready = computed(() => group.value?.allowedActions.includes('checkout') && secondsLeft.value > 0 && !failed.value)
const editable = computed(() => !!group.value?.allowedActions.includes('edit_own_items') && secondsLeft.value > 0)
const lines = computed(() => group.value?.items.map(item => ({ id: item.memberId + ':' + item.variantId, name: item.productName, specName: item.variantName, quantity: item.quantity, priceCents: item.payableUnitPriceCents ?? 0, priceUnavailable: item.payableUnitPriceCents === null, coverImageUrl: item.coverImageUrl ?? '', member: item.selectedByNickname, variantId: item.variantId, selectedByCustomerId: item.selectedByCustomerId, availability: item.availability })) ?? [])
let timer: ReturnType<typeof setInterval> | undefined
let poll: ReturnType<typeof setTimeout> | undefined
let visible = false
let revision = 0
function stopClock() { clearInterval(timer); timer = undefined }
function tick() {
  secondsLeft.value = group.value?.status === 'open' ? Math.max(0, Math.ceil((Date.parse(group.value.expiresAt) - serverNow()) / 1000)) || 0 : 0
  if (!secondsLeft.value) stopClock()
}
function startClock() {
  stopClock()
  tick()
  if (visible && countingDown.value) timer = setInterval(tick, 1000)
}
function accept(value: NonNullable<typeof shop.group>) {
  joinMode.value = false
  shop.group = value
  groupId.value = value.id
  startClock()
}
async function refresh() {
  const id = groupId.value || group.value?.id
  if (!id || busy.value) return
  const current = ++revision
  const value = await shop.refreshGroup(id)
  if (value && current === revision && visible) { accept(value); failed.value = false }
}
function schedule() {
  clearTimeout(poll)
  if (!visible || !group.value || group.value.status !== 'open' || failed.value) return
  poll = setTimeout(async () => {
    try { await refresh() }
    catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
    finally { schedule() }
  }, 5000)
}
async function load() {
  loading.value = true; failed.value = false
  try {
    await shop.loadStore()
    if (inviteCode.value) invite.value = await api.previewInvite({ invitationCode: inviteCode.value.trim() })
    else if (group.value || groupId.value) { if (await session.ensure()) await refresh() }
  } catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
  finally { loading.value = false; schedule() }
}
async function act(action: 'item' | 'join' | 'leave' | 'cancel', variantId?: string, quantity = 1) {
  if (busy.value) return
  acting.value = true; failed.value = false; ++revision
  try {
    if (variantId && group.value) {
      const result = await shop.setGroupQuantity(variantId, quantity)
      if (result) accept(result)
    } else if (action === 'join') {
      if (!await session.ensure()) return
      const result = await shop.mutateGroup(async () => {
        const joined = await api.joinGroup({ invitationCode: inviteCode.value.trim() })
        return api.getGroup({ groupId: joined.groupId })
      })
      if (result) { accept(result); inviteCode.value = ''; invite.value = null }
    } else if (group.value) {
      const currentGroupId = group.value.id
      if (action === 'leave') {
        const result = await shop.mutateGroup(async () => { await api.leaveGroup({ groupId: currentGroupId }); return null })
        if (result === null) { groupId.value = ''; uni.redirectTo({ url: '/pages/group/index' }) }
      } else if (action === 'cancel') {
        const result = await shop.mutateGroup(async () => {
          await api.cancelGroup({ groupId: currentGroupId })
          return api.getGroup({ groupId: currentGroupId })
        })
        if (result) accept(result)
      }
    }
  } catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
  finally { acting.value = false; schedule() }
}
function chooseItem() {
  if (busy.value || !group.value) return
  openPage('group/snacks?id=' + encodeURIComponent(group.value.id))
}
function startNewGroup() { uni.redirectTo({ url: '/pages/group/create' }) }
function scanInvitation() {
  uni.scanCode({ scanType: ['qrCode'], success: result => {
    const code = invitationCodeFromText(result.result)
    if (!code) { uni.showToast({ title: '这不是寝口袋拼单邀请', icon: 'none' }); return }
    inviteCode.value = code
    void load()
  } })
}
onLoad(params => { inviteCode.value = params?.invitationCode ?? ''; groupId.value = params?.id ?? ''; joinMode.value = params?.join === '1' || !!inviteCode.value })
onShow(() => {
  visible = true
  startClock()
  void load()
})
function stop() { visible = false; ++revision; stopClock(); clearTimeout(poll) }
onHide(stop)
onBeforeUnmount(stop)
</script>

<template>
  <PageShell>
    <template #header>
      <AppHeader title="宿舍拼单" back>
        <template #action><UiButton class="text-button muted" @click="showPreview('拼单规则', '人数和截止时间以当前拼单为准，各成员分别选购，由发起人统一结算付款。')">规则</UiButton></template>
      </AppHeader>
    </template>
    <view class="content stack group-content">

      <view v-if="invite" class="surface panel stack"><text>{{ invite.hostNickname }} 邀请你加入 {{ invite.buildingName }} 的拼单</text><text>{{ invite.memberCount }} / {{ invite.maxMembers }} 人</text><UiButton class="primary-button" :disabled="busy || !invite.canJoin" @click="act('join')">加入拼单</UiButton></view>
      <view v-if="!group && !invite && !loading" class="surface panel stack">
        <EmptyState title="暂无拼单" description="和室友一起，装满零食口袋" icon="bagGreen" />
        <AddressCard :address="shop.address" @choose="shop.chooseAddress()" />
        <UiButton class="primary-button" @click="openPage('group/create')">发起拼单</UiButton>
        <UiInput v-model="inviteCode" aria-label="拼单邀请码" placeholder="输入室友分享的 32 位邀请码" maxlength="32" />
        <UiButton class="soft-button" :disabled="busy || inviteCode.length !== 32" @click="load">预览邀请</UiButton>
        <!-- #ifdef APP-PLUS -->
        <UiButton class="text-button" :disabled="busy" @click="scanInvitation">扫码加入拼单</UiButton>
        <!-- #endif -->
      </view>
      <template v-if="group && !invite">
      <view class="group-ticket">
        <image src="/static/icons/1a6a0.svg" class="ticket-back" mode="scaleToFill" />
        <text class="group-kicker">{{ group.deliveryAddress.buildingName }}</text>
        <text class="group-title">一个寝室，一起快乐</text>
        <view class="split-row group-pair"><text>室友已加入 {{ group.members.length }} / {{ group.maxMembers }} 人</text><view v-if="countingDown" class="clock"><UiIcon name="clock" :size="13" />剩余 {{ remaining }}</view><view v-else class="group-status">{{ statusLabel }}</view></view>
        <image class="rule" src="/static/icons/565d9.svg" mode="scaleToFill" />
        <view class="split-row group-pair">
          <view class="members"><text v-for="member in group.members" :key="member.customerId">{{ member.nickname }} · {{ member.isHost ? '发起人' : '室友' }}</text></view>
          <UiButton class="accent-button" :disabled="!group.allowedActions.includes('invite') || secondsLeft === 0 || busy" @click="openPage('group/invite?id=' + group.id)">＋ 邀请室友</UiButton>
        </view>
      </view>
      <AddressCard :address="addressView(group.deliveryAddress)" />
      <DeliveryProgress v-if="group.money" :subtotal="group.money.itemsAmountCents - group.money.discountCents" :threshold="shop.storeInfo.freeDeliveryThresholdCents" @browse="openTab('category')" />
      <view class="surface panel items-list">
        <view class="split-row"><text class="section-title">大家的零食</text><text class="muted label">共 {{ group.items.reduce((n, item) => n + item.quantity, 0) }} 件</text></view>
        <EmptyState v-if="!lines.length && !loading" title="还没有人选零食哦" description="快去挑几包喜欢的零食，和室友一起拼单吧" icon="bagGreen" />
        <OrderLine v-for="line in lines" :key="line.id" :item="line">
          <template v-if="line.selectedByCustomerId === session.user?.id && editable" #end>
            <view class="group-own-line-end">
              <view class="group-own-quantity">
                <text class="group-own-price">{{ line.priceUnavailable ? '暂不可售' : formatPrice(line.priceCents) }}</text>
                <text class="muted">× {{ line.quantity }}</text>
              </view>
              <UiButton class="group-remove-button" :aria-label="'移除我选的零食：' + line.name" :disabled="busy" @click="act('item', line.variantId, 0)"><image src="/static/icons/group-remove.svg" mode="aspectFit" aria-hidden="true" /></UiButton>
            </view>
          </template>
        </OrderLine>
        <view v-if="editable" class="group-add-separator">
          <UiButton class="soft-button group-add-button" :disabled="busy" @click="chooseItem"><UiIcon name="plus" :size="16" />加购我的零食</UiButton>
        </view>
      </view>
      <UiButton v-if="group.allowedActions.includes(host ? 'cancel' : 'leave')" class="group-membership-action" :disabled="busy" @click="act(host ? 'cancel' : 'leave')">{{ host ? '取消拼单' : '退出拼单' }}</UiButton>
      <view v-if="group.money" class="group-summary">
        <AmountSummary :subtotal="group.money.itemsAmountCents" :shipping="group.money.deliveryFeeCents" :saving="group.money.discountCents" />
        <image class="summary-trim" src="/static/icons/d931e.svg" mode="scaleToFill" />
      </view>
      </template>
    </view>
    <template v-if="group && !invite" #footer>
      <ActionBar>
        <view v-if="group.money"><text class="muted label">合计 </text><text class="total-price">{{ formatPrice(group.money.totalCents) }}</text><text class="muted fee">含配送费 {{ formatPrice(group.money.deliveryFeeCents) }}</text></view>
        <text v-else class="muted label">选购有效商品后确认金额</text>
        <UiButton v-if="group.allowedActions.includes('view_order') && group.orderId" class="primary-button" @click="openPage('order/detail?id=' + group.orderId)">查看订单</UiButton>
        <UiButton v-else-if="group.status === 'cancelled' || group.status === 'expired'" class="primary-button" @click="startNewGroup">发起新拼单</UiButton>
        <UiButton v-else class="primary-button" :disabled="!ready || busy" @click="shop.beginCheckout('group')">{{ !editable ? '拼单已锁定或结束' : ready ? '确认拼单 · 去结算' : host ? '等待成员选购' : '由发起人结算' }}</UiButton>
      </ActionBar>
    </template>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.group-content { padding-bottom: 16px; }
.group-ticket { isolation: isolate; position: relative; display: flex; flex-direction: column; gap: 7px; padding: 16px 17px; color: white; }
.ticket-back { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; }
.group-kicker { font-size: 10px; color: theme.$color-accent; }
.group-title { font-size: 23px; font-weight: 700; }
.group-pair { color: #E4ECD9; font-size: 12px; flex-wrap: wrap; }
.clock, .group-status, .members { display: flex; align-items: center; gap: 6px; border-radius: 9px; padding: 5px 8px; background: #396C4D; min-width: 0; }
.members { font-size: 11px; flex-wrap: wrap; }
.group-pair button { min-height: 36px; font-size: 11px; }
.rule { height: 2px; width: 100%; }
.summary-trim { display: block; width: 100%; height: 8px; }
.fee { display: block; font-size: 10px; }
.group-own-line-end { display: flex; align-items: center; gap: 10px; }
.group-own-quantity { display: flex; flex-direction: column; align-items: flex-end; gap: 4px; font-size: 12px; }
.group-own-price { color: #1D2B22; font-size: 15px; font-weight: 700; }
.group-remove-button { display: flex; align-items: center; justify-content: center; width: 28px; height: 28px; min-height: 28px; border-radius: 50%; background: #F7F8F2; }
.group-remove-button image { width: 14px; height: 14px; }
.group-add-separator { width: 100%; border-top: 1px solid #F0F2EC; padding-top: 15px; }
.group-add-button { display: flex; align-items: center; justify-content: center; gap: 6px; min-height: 42px; width: 100%; border: 1px dashed rgba(39, 92, 64, .35); border-radius: 999px; background: #EEF5E6; color: #275C40; font-size: 13px; }
.group-membership-action { display: flex; align-items: center; justify-content: center; min-height: 44px; width: 100%; border: 1px solid #E2E7DA; border-radius: 14px; background: #F0F2EB; color: #606C5B; font-size: 14px; }
</style>
