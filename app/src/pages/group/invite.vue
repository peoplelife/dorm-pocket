<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { onHide, onLoad, onShow } from '@dcloudio/uni-app'
import { ApiError, serverNow, showError } from '@/api/request'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import EmptyState from '@/components/EmptyState.vue'
import GroupRulesNotice from './components/GroupRulesNotice.vue'
import InvitationQr from './components/InvitationQr.vue'
import { useShopStore } from '@/stores/shop'
import { useSessionStore } from '@/stores/session'
import type { GroupBuy } from '@/types/api/group'
import { addressView } from '@/utils/display'
import { copyInvitation, saveInvitationPoster, shareInvitation } from '@/platform/group-invitation'

const shop = useShopStore()
const session = useSessionStore()
const group = ref<GroupBuy | null>(null)
const id = ref('')
const loading = ref(true)
const failed = ref(false)
const saving = ref(false)
const qr = ref<InstanceType<typeof InvitationQr> | null>(null)
const seconds = ref(0)
const active = computed(() => group.value?.status === 'open' && seconds.value > 0)
const canShare = computed(() => active.value && !failed.value && !!group.value?.invitationCode && group.value.allowedActions.includes('invite'))
const remaining = computed(() => [Math.floor(seconds.value / 60), seconds.value % 60].map(part => String(part).padStart(2, '0')).join(':'))
const status = computed(() => group.value ? ({ open: '选购时间已截止', cancelled: '拼单已取消', expired: '拼单已过期', locked: '已生成订单', completed: '拼单已完成' })[group.value.status] : '')
const title = computed(() => group.value?.deliveryAddress.room ? '快来加入 ' + group.value.deliveryAddress.room + ' 寝拼单' : '快来加入宿舍拼单')
const slots = computed(() => group.value ? Array.from({ length: group.value.maxMembers }, (_, i) => group.value!.members[i] ?? null) : [])
const shareOptions = [{ name: '微信好友', icon: 'wechat', target: '微信' }, { name: 'QQ好友', icon: 'qq', target: 'QQ' }, { name: '复制链接', icon: 'link' }, { name: '保存海报', icon: 'poster' }] as const
let visible = false
let generation = 0
let timer: ReturnType<typeof setInterval> | undefined
let poll: ReturnType<typeof setTimeout> | undefined
function tick() {
  seconds.value = group.value?.status === 'open' ? Math.max(0, Math.ceil((Date.parse(group.value.expiresAt) - serverNow()) / 1000)) || 0 : 0
  if (!seconds.value) { clearInterval(timer); timer = undefined }
}
function startClock() { clearInterval(timer); tick(); if (visible && active.value) timer = setInterval(tick, 1000) }
async function refresh() {
  const current = generation
  const value = await shop.refreshGroup(id.value)
  if (current !== generation || !visible || !value) return
  group.value = value; failed.value = false; startClock()
}
function schedule() {
  clearTimeout(poll)
  if (!visible || group.value?.status !== 'open' || failed.value) return
  poll = setTimeout(async () => {
    try { await refresh() } catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
    finally { schedule() }
  }, 5000)
}
async function load() {
  loading.value = true; failed.value = false
  try {
    if (!await session.ensure() || !id.value) return
    await Promise.all([shop.loadStore(), refresh()])
  } catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
  finally { loading.value = false; schedule() }
}
async function share(icon: string) {
  if (!canShare.value || !group.value || saving.value) return
  if (icon === 'link') { if (group.value.invitationUrl) copyInvitation(group.value.invitationUrl, '拼单链接已复制'); return }
  if (icon === 'wechat' || icon === 'qq') { shareInvitation(group.value, icon === 'wechat' ? '微信' : 'QQ'); return }
  if (!qr.value) return
  saving.value = true
  try { await saveInvitationPoster(await qr.value.poster()) }
  catch { uni.showToast({ title: '海报未保存，请检查相册权限或浏览器下载设置', icon: 'none' }) }
  finally { saving.value = false }
}
function viewGroup() { if (group.value) uni.redirectTo({ url: '/pages/group/detail?id=' + group.value.id }) }
function startNewGroup() { uni.redirectTo({ url: '/pages/group/create' }) }
function stop() { visible = false; ++generation; clearInterval(timer); clearTimeout(poll) }
watch(() => session.user?.id, () => { group.value = null; stop() })
onLoad(params => { id.value = params?.id ?? shop.group?.id ?? '' })
onShow(() => { visible = true; startClock(); void load() })
onHide(stop)
onBeforeUnmount(stop)
</script>

<template>
  <PageShell class="invite-page" header-background="#F9FAF6">
    <template #header><AppHeader title="邀请室友拼单" back><template #back-icon><image class="back-icon" src="/static/group/back.svg" mode="aspectFit" /></template><template #action><UiButton class="view-group" :disabled="!group" @click="viewGroup">查看拼单</UiButton></template></AppHeader></template>
    <view class="invite-content">
      <template v-if="group">
        <view class="invite-ticket">
          <view class="ticket-heading"><text class="ticket-kicker">{{ group.deliveryAddress.room ? 'ROOM ' + group.deliveryAddress.room + ' / ' : '' }}SNACK TOGETHER</text><text class="ticket-title">{{ title }}</text><view class="ticket-location"><image src="/static/group/location.svg" mode="aspectFit" /><text>{{ addressView(group.deliveryAddress).label }}</text></view></view>
          <view class="member-row"><view class="member-area"><text class="member-count">室友已加入 {{ group.memberCount }} / {{ group.maxMembers }} 人</text><view class="member-list"><view v-for="(member, i) in slots" :key="member?.customerId ?? 'empty-' + i" class="member-slot"><view class="avatar" :class="{ self: member?.customerId === session.user?.id, waiting: !member }"><template v-if="member">{{ member.customerId === session.user?.id ? '我' : member.nickname.slice(0, 1) }}</template><template v-else><image class="add-member" src="/static/group/add-member.svg" mode="aspectFit" /><image class="member-ring" src="/static/group/member-ring.svg" mode="aspectFit" /></template></view><text>{{ member ? member.isHost ? '发起人' : '已加入' : '待加入' }}</text></view></view></view><view v-if="active" class="invite-clock"><image src="/static/group/clock.svg" mode="aspectFit" /><text>剩余 {{ remaining }}</text></view><text v-else class="invite-status">{{ status }}</text></view>
          <view class="ticket-divider"><image src="/static/group/divider.svg" mode="scaleToFill" /></view>
          <view class="code-row"><view class="code-copy"><text class="code-label">拼单口令</text><text class="invitation-code">{{ group.invitationCode || '邀请已结束' }}</text></view><UiButton class="copy-code" :disabled="!canShare" @click="copyInvitation(group.invitationCode!, '拼单口令已复制')"><image src="/static/group/copy.svg" mode="aspectFit" />复制口令</UiButton></view>
        </view>
        <view v-if="canShare" class="qr-card"><InvitationQr ref="qr" :value="group.invitationUrl || group.invitationCode!" :title="title" /><text>{{ group.invitationUrl ? '室友扫码打开邀请，确认后即可加入本次拼单' : '室友可用寝口袋扫码或输入口令加入本次拼单' }}</text></view>
        <view v-else class="qr-card"><EmptyState :title="active ? '邀请暂不可用' : status || '邀请暂不可用'" description="前往拼单页查看当前成员与选购清单" icon="bagGreen" /><UiButton v-if="group.status === 'cancelled' || group.status === 'expired'" class="text-button" @click="startNewGroup">发起新拼单</UiButton></view>
        <view class="share-card"><text class="share-title">分享给室友</text><view class="share-options"><UiButton v-for="option in shareOptions" :key="option.icon" class="share-option" :disabled="!canShare || saving || (option.icon === 'link' && !group.invitationUrl)" @click="share(option.icon)"><view class="share-icon" :class="option.icon"><image :src="'/static/group/' + option.icon + '.svg'" mode="aspectFit" /></view><text>{{ option.name }}</text></UiButton></view></view>
        <GroupRulesNotice compact :rules="{ minMembers: group.minMembers, maxMembers: group.maxMembers, durationMinutes: shop.store?.groupRules.durationMinutes ?? 0 }" :threshold="shop.store?.freeDeliveryThresholdCents" />
      </template>
      <EmptyState v-else-if="!loading" title="暂无拼单" description="发起拼单后，再邀请室友一起选购吧" icon="bagGreen" />
    </view>
    <template #footer><view class="invite-footer"><UiButton class="share-button" :disabled="!canShare || saving" @click="share('wechat')"><image src="/static/group/share.svg" mode="aspectFit" />立即分享到微信</UiButton></view></template>
  </PageShell>
</template>

<style scoped lang="scss">
.invite-page { background: #F9FAF6; color: #1A1C1A; }
.back-icon { width: 24px; height: 24px; }
.invite-page :deep(.app-header) { padding: 6px 16px; min-height: 56px; box-shadow: 0 1px 8px rgba(0,0,0,.03); }
.view-group { min-height: 44px; color: #234D34; font-size: 12px; }
.invite-content { display: flex; flex-direction: column; gap: 12px; padding: 12px 16px 24px; }
.invite-ticket { display: flex; flex-direction: column; gap: 16px; padding: 16px; overflow: hidden; border-radius: 12px; background: #234D34; color: white; box-shadow: 0 4px 6px rgba(0,0,0,.1); }
.ticket-heading { display: flex; flex-direction: column; gap: 4px; }
.ticket-kicker { color: #D4ED79; font-size: 12px; line-height: 16px; letter-spacing: .6px; overflow-wrap: anywhere; }
.ticket-title { font-size: 22px; font-weight: 700; line-height: 28px; overflow-wrap: anywhere; }
.ticket-location { display: flex; gap: 4px; align-items: flex-start; color: #BFEECB; font-size: 12px; line-height: 16px; }
.ticket-location image { flex: none; width: 15px; height: 15px; }
.ticket-location text { min-width: 0; overflow-wrap: anywhere; }
.member-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; flex-wrap: wrap; }
.member-area { min-width: 0; flex: 1; }
.member-count { font-size: 12px; color: #BFEECB; line-height: 16px; }
.member-list { display: flex; flex-wrap: wrap; gap: 8px; padding-top: 4px; }
.member-slot { display: flex; flex-direction: column; gap: 4px; align-items: center; color: #BFEECB; font-size: 10px; line-height: 14px; }
.avatar { position: relative; display: flex; justify-content: center; align-items: center; width: 36px; height: 36px; border-radius: 50%; background: #BFEECB; color: #09361F; font-size: 12px; }
.avatar.self { background: #D4ED79; }
.avatar.waiting { background: transparent; }
.add-member { width: 16px; height: 16px; }
.member-ring { position: absolute; inset: 0; width: 36px; height: 36px; }
.invite-clock, .invite-status { flex: none; display: flex; align-items: center; gap: 4px; padding: 4px 12px; background: #D4ED79; color: #171E00; border-radius: 999px; font-size: 12px; line-height: 16px; }
.invite-clock image { width: 15px; height: 15px; }
.ticket-divider { position: relative; height: 2px; }
.ticket-divider image { display: block; width: 100%; height: 2px; }
.ticket-divider::before, .ticket-divider::after { content: ''; position: absolute; top: -7px; width: 16px; height: 16px; border-radius: 50%; background: #F9FAF6; }
.ticket-divider::before { left: -24px; }
.ticket-divider::after { right: -24px; }
.code-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.code-copy { min-width: 0; flex: 1; display: flex; flex-direction: column; gap: 2px; }
.code-label { color: rgba(191,238,203,.8); font-size: 10px; line-height: 14px; }
.invitation-code { font-size: 18px; font-weight: 600; line-height: 24px; letter-spacing: .45px; overflow-wrap: anywhere; }
.copy-code { flex: none; display: flex; align-items: center; justify-content: center; gap: 4px; padding: 8px 16px; min-height: 36px; background: #D4ED79; color: #171E00; border-radius: 999px; font-size: 14px; }
.copy-code image { width: 16px; height: 16px; }
.qr-card, .share-card { display: flex; flex-direction: column; gap: 12px; padding: 16px; background: white; border-radius: 12px; box-shadow: 0 1px 2px rgba(0,0,0,.05); }
.qr-card { align-items: center; }
.qr-card > text { text-align: center; font-size: 12px; line-height: 16px; color: #414942; }
.share-title { font-size: 18px; line-height: 24px; }
.share-options { display: flex; gap: 12px; width: 100%; }
.share-option { display: flex; flex: 1; flex-direction: column; align-items: center; gap: 4px; min-width: 0; font-size: 10px; line-height: 14px; color: #414942; }
.share-icon { display: flex; justify-content: center; align-items: center; width: 48px; height: 48px; border-radius: 50%; background: #F3F4F0; }
.share-icon image { width: 24px; height: 24px; }
.share-icon.wechat { background: #BFEECB; }
.share-icon.qq { background: #D4ED79; }
.share-icon.link { background: #234D34; }
.invite-footer { padding: 12px 16px max(12px, env(safe-area-inset-bottom)); background: rgba(249,250,246,.95); box-shadow: 0 -4px 16px rgba(0,0,0,.04); }
.share-button { display: flex; justify-content: center; align-items: center; gap: 8px; width: 100%; min-height: 48px; border-radius: 12px; background: #234D34; color: white; font-size: 14px; }
.share-button image { width: 20px; height: 20px; }
@media (max-width: 355px) { .ticket-title { font-size: 20px; } .invite-clock, .invite-status { padding-inline: 8px; } .share-options { gap: 6px; } .copy-code { padding-inline: 12px; } }
</style>
