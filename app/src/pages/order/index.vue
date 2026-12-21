<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiIcon from '@/components/UiIcon.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getOrders } from '@/api/order'
import { useShopStore } from '@/stores/shop'
import { useSessionStore } from '@/stores/session'
import type { OrderSummary, OrderTab } from '@/types/api/order'
import { dateTime, orderStatusLabel } from '@/utils/display'
import { formatPrice } from '@/utils/money'
import { openPage, openTab, showPreview } from '@/utils/navigation'

const shop = useShopStore()
const session = useSessionStore()
const tabs = [
  { id: 'all', name: '全部' }, { id: 'unpaid', name: '待付款' },
  { id: 'delivering', name: '配送中' }, { id: 'completed', name: '已完成' },
  { id: 'after_sale', name: '退款 / 售后' },
] as const
const selected = ref<OrderTab>('all')
const visibleOrders = ref<OrderSummary[]>([])
const loading = ref(false)
const failed = ref(false)
const page = ref(0)
const total = ref(0)
let revision = 0
async function load(more = false) {
  const current = ++revision
  loading.value = true; failed.value = false
  if (!more) visibleOrders.value = []
  try {
    if (!await session.ensure()) return
    const response = await getOrders({ tab: selected.value, page: more ? page.value + 1 : 1, pageSize: 20 })
    if (current !== revision) return
    visibleOrders.value = more ? [...visibleOrders.value, ...response.items] : response.items
    page.value = response.page; total.value = response.total
  } catch { if (current === revision) { failed.value = true } }
  finally { if (current === revision) loading.value = false }
}
function select(tab: OrderTab) { selected.value = tab; void load() }
onShow(() => { void load() })

onLoad((params) => {
  const tab = tabs.find(item => item.id === params?.status)
  if (tab) selected.value = tab.id
})
</script>

<template>
  <PageShell>
    <template #header>
      <AppHeader title="我的订单" back>
        <template #action><UiButton class="text-button muted" @click="showPreview('校园客服', shop.store?.supportContact || '暂未配置客服联系方式')">客服</UiButton></template>
      </AppHeader>
    </template>
    <view class="content">
      <view class="order-tabs" aria-label="订单筛选">
        <UiButton v-for="tab in tabs" :key="tab.id" :class="{ active: selected === tab.id }" :aria-pressed="selected === tab.id" @click="select(tab.id)">{{ tab.name }}</UiButton>
      </view>
      <view v-if="visibleOrders.length" class="stack">
        <view v-for="order in visibleOrders" :key="order.id" class="surface order-card">
          <view class="split-row"><text class="shop-name">{{ shop.storeInfo.name }}</text><text class="status" :class="order.displayStatus">{{ orderStatusLabel(order.displayStatus) }}</text></view>
          <text class="muted label">{{ dateTime(order.createdAt) }}</text>
          <view class="order-products">
            <view class="thumbnails"><template v-for="(line, index) in order.itemPreviews" :key="index"><image v-if="line.coverImageUrl" :src="line.coverImageUrl" mode="aspectFill" /></template></view>
            <view class="order-items">
              <text>{{ order.itemPreviews[0]?.productName }} · 共 {{ order.itemCount }} 件</text>
              <text class="sum">订单金额 {{ formatPrice(order.totalCents) }}</text>
            </view>
          </view>
          <view class="order-actions">
            <UiButton class="primary-button" @click="openPage('order/detail?id=' + order.id)">查看订单</UiButton>
          </view>
        </view>
      </view>
      <EmptyState v-if="!loading && session.user && !visibleOrders.length" title="这里还没有订单" description="暂时没有可展示的订单记录" />
      <UiButton v-if="visibleOrders.length && visibleOrders.length < total && !loading && !failed" class="text-button" @click="load(true)">加载更多</UiButton>
      <view class="support split-row">
        <text class="muted">订单遇到问题？</text>
        <UiButton class="text-button" @click="showPreview('校园客服', shop.store?.supportContact || '暂未配置客服联系方式')">联系校园客服</UiButton>
      </view>
    </view>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.order-tabs { display: flex; justify-content: space-between; gap: 4px; margin: 2px 0 14px; }
.order-tabs button { position: relative; display: grid; place-items: center; min-height: 44px; font-size: 12px; color: theme.$color-text-secondary; }
.order-tabs .active { color: theme.$color-primary; font-weight: 700; }
.order-tabs .active::after { content: ''; height: 3px; width: 24px; background: theme.$color-primary; border-radius: 9px; position: absolute; bottom: 3px; left: 50%; transform: translateX(-50%); }
.order-card { display: flex; flex-direction: column; gap: 9px; padding: 14px; }
.shop-name { font-size: 13px; font-weight: 700; }
.status { flex: none; font-size: 11px; color: theme.$color-text-secondary; }
.status.delivering { color: theme.$color-primary; }
.status.pending_payment { color: theme.$color-warning; }
.delivery { display: flex; flex-direction: column; gap: 3px; padding: 13px; border-radius: 13px; color: theme.$color-primary; background: #EDF2E4; }
.delivery .section-title { font-size: 21px; }
.track { height: 3px; margin: 15px 10px 4px 0; background: #B9CCA9; border-radius: 3px; }
.track view { width: 83%; height: 3px; position: relative; background: theme.$color-primary; }
.track view::after, .track view::before { content: ''; position: absolute; width: 9px; height: 9px; top: -3px; border-radius: 50%; background: theme.$color-primary; }
.track view::after { right: 0; }
.order-products { display: flex; align-items: center; gap: 10px; }
.thumbnails { display: flex; gap: 6px; flex: none; }
.thumbnails image { width: clamp(39px, 14vw, 55px); height: clamp(39px, 14vw, 55px); border-radius: 10px; }
.order-items { display: flex; flex: 1; min-width: 0; flex-direction: column; gap: 7px; font-size: 12px; overflow-wrap: anywhere; }
.sum { font-weight: 700; text-align: right; }
.order-note { overflow-wrap: anywhere; }
.order-actions { display: flex; justify-content: flex-end; flex-wrap: wrap; gap: 8px; }
.order-actions button { min-width: 91px; font-size: 11px; }
.support { background: #EDF0E6; border-radius: 14px; margin: 25px 0; padding: 0 14px; font-size: 12px; }
.shop-link { display: flex; margin: 6px auto 0; }
</style>
