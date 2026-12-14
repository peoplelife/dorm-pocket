<script setup lang="ts">
import { onBeforeUnmount, reactive, ref, watch } from 'vue'
import { onHide, onLoad, onShow } from '@dcloudio/uni-app'
import { getGroups } from '@/api/group'
import { ApiError, serverNow, showError } from '@/api/request'
import AppHeader from '@/components/AppHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import GroupSummaryCard from './components/GroupSummaryCard.vue'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import type { GroupScope, GroupSummary } from '@/types/api/group'
import { invitationCodeFromText } from '@/utils/invitation'
import { openPage, showPreview } from '@/utils/navigation'
import { formatPrice } from '@/utils/money'

const shop = useShopStore()
const session = useSessionStore()
const inviteCode = ref('')
const focusInvitation = ref(false)
const now = ref(serverNow())
const sections = reactive<Record<GroupScope, { items: GroupSummary[]; page: number; total: number; loading: boolean }>>({
  current: { items: [], page: 0, total: 0, loading: true },
  history: { items: [], page: 0, total: 0, loading: true },
})
const titles = { current: '当前拼单', history: '历史拼单' }
const scopes: GroupScope[] = ['current', 'history']
let generation = 0
let visible = false
let redirecting = false
let historyRefreshPending = false
let timer: ReturnType<typeof setInterval> | undefined
let poll: ReturnType<typeof setTimeout> | undefined

function report(cause: unknown) { if (!(cause instanceof ApiError)) showError(cause) }
function clear() {
  historyRefreshPending = false
  for (const scope of scopes) Object.assign(sections[scope], { items: [], page: 0, total: 0, loading: false })
}
async function loadSection(scope: GroupScope, more = false) {
  const section = sections[scope]
  if (more && section.loading) return
  const revision = generation
  const owner = session.user?.id
  if (!owner) return
  section.loading = true
  try {
    const value = await getGroups({ scope, page: more ? section.page + 1 : 1, pageSize: 20 })
    if (generation !== revision || session.user?.id !== owner || !visible) return
    section.items = more ? [...section.items, ...value.items] : value.items
    section.page = value.page; section.total = value.total
  } catch (cause) { report(cause) }
  finally {
    if (generation === revision) {
      section.loading = false
      if (scope === 'history' && historyRefreshPending && visible) {
        historyRefreshPending = false
        void loadSection('history')
      }
    }
  }
}
function startClock() {
  clearInterval(timer)
  now.value = serverNow()
  if (!visible) return
  if (sections.current.items.some(item => item.status === 'open' && Date.parse(item.expiresAt) > now.value)) {
    timer = setInterval(() => {
      now.value = serverNow()
      if (!sections.current.items.some(item => item.status === 'open' && Date.parse(item.expiresAt) > now.value)) clearInterval(timer)
    }, 1000)
  }
}
function schedule() {
  clearTimeout(poll)
  if (!visible || !session.user || !sections.current.items.length) return
  poll = setTimeout(async () => {
    const revision = generation
    const owner = session.user?.id
    if (sections.current.loading) { schedule(); return }
    sections.current.loading = true
    try {
      const pages = await Promise.all(Array.from({ length: sections.current.page }, (_, i) => getGroups({ scope: 'current', page: i + 1, pageSize: 20 }, { loading: false })))
      if (generation !== revision || !visible || session.user?.id !== owner) return
      const before = sections.current.items.map(item => item.id).join(',')
      sections.current.items = pages.flatMap(value => value.items)
      sections.current.total = pages[0]?.total ?? 0
      if (before !== sections.current.items.map(item => item.id).join(',')) {
        if (sections.history.loading) historyRefreshPending = true
        else await loadSection('history')
      }
      if (generation === revision && visible && session.user?.id === owner) startClock()
    } catch (cause) { report(cause) }
    finally {
      if (generation === revision && visible && session.user?.id === owner) {
        sections.current.loading = false
        schedule()
      }
    }
  }, 5000)
}
async function load() {
  await session.restore()
  if (!visible) return
  const revision = ++generation
  clear()
  for (const scope of scopes) sections[scope].loading = true
  const tasks: Promise<unknown>[] = [shop.loadStore().catch(report)]
  if (session.user) tasks.push(...scopes.map(scope => loadSection(scope)))
  else for (const scope of scopes) sections[scope].loading = false
  await Promise.all(tasks)
  if (revision === generation && visible) { startClock(); schedule() }
}
function preview() {
  const code = invitationCodeFromText(inviteCode.value)
  if (!code) { uni.showToast({ title: '请输入有效的拼单口令或邀请链接', icon: 'none' }); return }
  openPage('group/detail?invitationCode=' + encodeURIComponent(code))
}
async function create() { if (await session.ensure()) openPage('group/create') }
function rules() {
  const value = shop.store?.groupRules
  const threshold = shop.store?.freeDeliveryThresholdCents
  showPreview('拼单规则', '各成员分别选购，由发起人统一结算付款。'
    + (value ? `满${value.minMembers}人可结算，最多${value.maxMembers}人；新拼单选购期限${value.durationMinutes}分钟。` : '人数和选购期限以当前拼单为准。')
    + (threshold != null ? `商品优惠后满${formatPrice(threshold)}免配送费。` : '')
    + '取消或过期后不可继续加入或选购，可以重新发起新拼单。')
}
function scanInvitation() {
  uni.scanCode({ scanType: ['qrCode'], success: value => {
    const code = invitationCodeFromText(value.result)
    if (!code) { uni.showToast({ title: '这不是寝口袋拼单邀请', icon: 'none' }); return }
    inviteCode.value = code; preview()
  } })
}
function stop() { visible = false; ++generation; clearInterval(timer); clearTimeout(poll) }
watch(() => session.user?.id, () => { clear(); ++generation; clearInterval(timer); clearTimeout(poll) })
onLoad(params => {
  // 兼容既有分享链接，详情与入口页分别承担自己的职责。
  if (params?.id || params?.invitationCode) {
    redirecting = true
    const query = params.id ? 'id=' + encodeURIComponent(params.id) : 'invitationCode=' + encodeURIComponent(params.invitationCode!)
    uni.redirectTo({ url: '/pages/group/detail?' + query })
  }
  focusInvitation.value = params?.join === '1'
})
onShow(() => { if (!redirecting) { visible = true; void load() } })
onHide(stop)
onBeforeUnmount(stop)
</script>

<template>
  <PageShell class="group-hub" header-background="#F9FAF6">
    <template #header><AppHeader title="宿舍拼单" back><template #back-icon><image class="hub-back" src="/static/group/hub-back.svg" mode="aspectFit" /></template><template #action><UiButton class="hub-rules" @click="rules">规则</UiButton></template></AppHeader></template>
    <view class="hub-content">
      <view class="invitation-entry">
        <view class="entry-label"><image src="/static/group/hub-key.svg" mode="aspectFit" /><text>口令极速加入</text></view>
        <view class="entry-input"><input v-model="inviteCode" aria-label="拼单口令" placeholder="输入室友分享的拼单口令" placeholder-style="color:rgba(144,189,157,.8)" :focus="focusInvitation" confirm-type="search" @confirm="preview" /><UiButton class="preview-button" @click="preview">查看</UiButton></view>
        <!-- #ifdef APP-PLUS -->
        <UiButton class="scan-invitation" @click="scanInvitation">扫码查看邀请</UiButton>
        <!-- #endif -->
      </view>
      <template v-if="session.user">
        <view v-for="scope in scopes" :key="scope" class="group-section" :class="scope">
          <text class="hub-section-title" role="heading">{{ titles[scope] }}</text>
          <view class="group-cards">
            <GroupSummaryCard v-for="group in sections[scope].items" :key="group.id" :group="group" :history="scope === 'history'" :now="now" :threshold="shop.store?.freeDeliveryThresholdCents" @view="openPage('group/detail?id=' + group.id)" @restart="create" />
            <EmptyState v-if="!sections[scope].loading && !sections[scope].items.length" :title="scope === 'current' ? '暂无当前拼单' : '暂无历史拼单'" :description="scope === 'current' ? '发起拼单或输入室友的口令，一起选零食吧' : '结束的拼单会展示在这里'" icon="bagGreen" />
            <UiButton v-if="sections[scope].items.length < sections[scope].total" class="more-groups" :disabled="sections[scope].loading" @click="loadSection(scope, true)">查看更多{{ titles[scope] }}</UiButton>
          </view>
        </view>
      </template>
      <EmptyState v-else title="登录后查看我的拼单" description="也可以先输入室友的口令查看邀请" icon="bagGreen"><UiButton class="primary-button" @click="session.ensure()">去登录</UiButton></EmptyState>
    </view>
    <template #footer><view class="hub-footer"><view class="footer-copy"><text class="footer-title">和室友一起选零食</text><text>自己做主，邀请室友一起省</text></view><UiButton class="create-group" @click="create">发起拼单</UiButton></view></template>
  </PageShell>
</template>

<style scoped lang="scss">
.group-hub { background: #F9FAF6; color: #1A1C1A; }
.group-hub :deep(.app-header) { min-height: 56px; padding: 6px 16px; color: #09361F; }
.group-hub :deep(.app-header .title) { font-weight: 500; letter-spacing: -.45px; }
.group-hub :deep(.app-header .back) { margin-left: -8px; }
.hub-back { width: 22px; height: 22px; }
.hub-rules { padding: 4px 8px; border-radius: 8px; font-size: 14px; line-height: 20px; color: #414942; }
.hub-content { display: flex; flex-direction: column; gap: 16px; padding: 8px 16px 36px; }
.invitation-entry { position: relative; isolation: isolate; overflow: hidden; display: flex; flex-direction: column; gap: 10px; padding: 16px; border-radius: 18px; background: #234D34; box-shadow: 0 1px 2px rgba(0,0,0,.05); }
.invitation-entry::before { content: ''; position: absolute; z-index: -1; right: -24px; top: -24px; width: 96px; height: 96px; border-radius: 50%; background: rgba(212,237,121,.1); pointer-events: none; }
.entry-label { display: flex; align-items: center; gap: 8px; color: #D4ED79; font-size: 12px; line-height: 18px; letter-spacing: .3px; }
.entry-label image { flex: none; width: 18px; height: 18px; }
.entry-input { display: flex; align-items: center; gap: 8px; padding: 7px 7px 7px 12px; border: 1px solid rgba(255,255,255,.15); border-radius: 12px; background: rgba(255,255,255,.1); }
.entry-input input { flex: 1; min-width: 0; height: 24px; color: white; font-size: 14px; line-height: 20px; background: transparent; }
.preview-button { flex: none; padding: 8px 16px; border-radius: 8px; color: #171E00; background: #D4ED79; font-size: 14px; line-height: 18px; }
.scan-invitation { align-self: flex-start; color: #D4ED79; font-size: 12px; }
.group-section { display: flex; flex-direction: column; gap: 16px; }
.hub-section-title { padding-top: 4px; font-size: 18px; font-weight: 500; line-height: 24px; }
.history .hub-section-title { padding-top: 8px; }
.group-cards { display: flex; flex-direction: column; gap: 12px; }
.more-groups { align-self: center; padding: 10px; font-size: 12px; color: #234D34; }
.hub-footer { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 12px; padding: 12px 16px calc(12px + env(safe-area-inset-bottom, 0px)); background: rgba(255,255,255,.95); box-shadow: 0 -4px 20px rgba(9,54,31,.06); }
.footer-copy { display: flex; flex: 1; min-width: 0; flex-direction: column; color: #414942; font-size: 12px; line-height: 16px; overflow-wrap: anywhere; }
.footer-title { color: #1A1C1A; font-size: 14px; line-height: 20px; }
.create-group { flex: none; padding: 12px 20px; border-radius: 999px; background: #234D34; color: white; font-size: 14px; line-height: 18px; }
.group-hub :deep(.empty-state) { min-height: 200px; }
@media (max-width: 355px) { .entry-input { gap: 6px; padding-left: 10px; } .entry-input input { font-size: 12px; } .preview-button { padding-inline: 12px; } .hub-footer { gap: 8px; } .create-group { padding-inline: 16px; } }
</style>
