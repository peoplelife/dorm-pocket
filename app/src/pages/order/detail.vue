<script setup lang="ts">
import { ApiError, showError } from '@/api/request'
import { computed, ref, watch, onBeforeUnmount } from 'vue'
import { onLoad, onShow, onHide } from '@dcloudio/uni-app'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiButton from '@/components/UiButton.vue'
import UiTextarea from '@/components/UiTextarea.vue'
import ActionBar from '@/components/ActionBar.vue'
import OrderLine from '@/components/OrderLine.vue'
import EmptyState from '@/components/EmptyState.vue'
import PaymentPasswordDialog from '@/components/PaymentPasswordDialog.vue'
import PaymentMethodSheet from '@/components/PaymentMethodSheet.vue'
import OrderStatusCard from './components/OrderStatusCard.vue'
import { usePayment } from '@/composables/usePayment'
import { getOrder, cancelOrder } from '@/api/order'
import { createPayment, getPayment } from '@/api/payment'
import { createRefund, getRefund } from '@/api/refund'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import type { Order } from '@/types/api/order'
import type { GetPaymentResponse, PaymentScene } from '@/types/api/payment'
import type { GetRefundResponse } from '@/types/api/refund'
import { dateTime, etaLabel, orderLineView, orderStatusLabel } from '@/utils/display'
import { formatMoney } from '@/utils/money'
import { openTab, showPreview } from '@/utils/navigation'

const session = useSessionStore()
const shop = useShopStore()
const paymentFlow = usePayment()
const order = ref<Order | null>(null)
const payment = ref<GetPaymentResponse | null>(null)
const refund = ref<GetRefundResponse | null>(null)
const id = ref('')
const loading = ref(false)
const acting = ref(false)
const refundReason = ref('')
const scenes = computed(() => shop.store?.paymentScenes ?? [])
const choosingPayment = ref(false)
const selectedScene = ref<PaymentScene | null>(null)
const clock = ref(Date.now())
const secondsLeft = computed(() => order.value ? Math.max(0, Math.ceil((Date.parse(order.value.paymentExpiresAt) - clock.value) / 1000)) : 0)
const checkingPayment = computed(() => order.value?.isPayer && order.value.lifecycleStatus === 'pending_payment' && (payment.value?.status === 'processing' || payment.value?.status === 'succeeded' && !payment.value.isAcceptedForOrder))
const canPay = computed(() => order.value?.isPayer && order.value.allowedActions.includes('pay') && secondsLeft.value > 0 && !checkingPayment.value)
const canCancel = computed(() => order.value?.isPayer && order.value.allowedActions.includes('cancel') && !checkingPayment.value)
const itemCount = computed(() => order.value?.items.reduce((sum, item) => sum + item.quantity, 0) ?? 0)
const contactPhone = computed(() => order.value?.isPayer ? order.value.deliveryAddress.recipientPhone?.replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') : null)
const paymentLabel = computed(() => payment.value ? payment.value.scene.startsWith('wechat_') ? '微信支付' : '支付宝支付' : '')
const state = computed<{ title: string; description: string; tone: 'waiting' | 'checking' | 'success' | 'neutral'; countdown?: string }>(() => {
  const value = order.value
  if (!value) return { title: '', description: '', tone: 'neutral' }
  if (['refund_review', 'refund_processing', 'partially_refunded', 'refunded'].includes(value.displayStatus)) {
    return { title: orderStatusLabel(value.displayStatus), description: refund.value?.statusMessage || '售后进度以实际处理结果为准', tone: 'neutral' }
  }
  if (checkingPayment.value) return { title: '支付结果确认中', description: '正在确认付款结果，请稍候', tone: 'checking' }
  if (value.lifecycleStatus === 'pending_payment') {
    if (!value.isPayer) return { title: '等待发起人付款', description: '由拼单发起人统一完成付款', tone: 'waiting' }
    if (!secondsLeft.value) return { title: '付款时间已截止', description: '正在更新订单状态', tone: 'neutral' }
    return { title: '等待付款', description: '请在付款截止前完成支付，超时订单将自动关闭', tone: 'waiting', countdown: String(Math.floor(secondsLeft.value / 60)).padStart(2, '0') + ':' + String(secondsLeft.value % 60).padStart(2, '0') }
  }
  if (value.lifecycleStatus === 'closed') return { title: '订单已关闭', description: value.closeReason || '本次订单已结束', tone: 'neutral' }
  if (value.displayStatus === 'delivering') return { title: '配送中', description: '商品正在配送，请留意收货通知', tone: 'success' }
  if (value.lifecycleStatus === 'completed') return { title: '订单已完成', description: '商品已送达，感谢你的选购', tone: 'success' }
  return { title: '商家备货中', description: '付款成功，正在为你准备商品', tone: 'success' }
})
let visible = false
let timer: ReturnType<typeof setTimeout> | undefined
let clockTimer: ReturnType<typeof setInterval> | undefined
let revision = 0

watch(() => session.user?.id, () => {
  ++revision; clearTimeout(timer)
  order.value = null; payment.value = null; refund.value = null
  choosingPayment.value = false; selectedScene.value = null; refundReason.value = ''
}, { flush: 'sync' })

function schedulePaymentCheck() {
  clearTimeout(timer)
  if (visible && !acting.value && order.value?.lifecycleStatus === 'pending_payment') {
    timer = setTimeout(() => { void load(true) }, 10000)
  }
}

async function load(silent = false) {
  const current = ++revision
  const customerId = session.user?.id
  if (!silent) {
    loading.value = true
    order.value = null; payment.value = null; refund.value = null
  }
  clearTimeout(timer)
  let succeeded = false
  try {
    if (!await session.ensure()) return
    if (!id.value) throw new Error('缺少订单 ID')
    const options = { loading: !silent }
    let value = await getOrder({ orderId: id.value }, options)
    if (value.latestPaymentId && value.isPayer) {
      const status = await getPayment({ paymentId: value.latestPaymentId }, options)
      // 渠道回跳和SDK回调之后，以服务端核验结果重新读取订单。
      value = await getOrder({ orderId: id.value }, options)
      if (visible && current === revision && customerId === session.user?.id) payment.value = status
    }
    if (!visible || current !== revision || customerId !== session.user?.id) return
    order.value = value
    const latest = value.refunds.slice(-1)[0]
    if (value.isPayer && latest) {
      const detail = await getRefund({ refundRequestId: latest.id }, options)
      if (visible && current === revision && customerId === session.user?.id) refund.value = detail
    } else refund.value = null
    succeeded = true
  } catch (cause) { if (current === revision && !(cause instanceof ApiError)) showError(cause) }
  finally {
    if (current === revision) loading.value = false
    if (current === revision && succeeded) schedulePaymentCheck()
  }
}

async function cancel() {
  if (!canCancel.value || acting.value) return
  acting.value = true; ++revision; clearTimeout(timer)
  try {
    await cancelOrder({ orderId: id.value, reason: null })
    await load()
  } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
  finally { acting.value = false; schedulePaymentCheck() }
}

async function pay(scene: PaymentScene) {
  if (!canPay.value || acting.value || !scenes.value.includes(scene)) return
  acting.value = true; ++revision; clearTimeout(timer)
  const customerId = session.user?.id
  try {
    const result = await createPayment({ orderId: id.value, scene })
    if (!visible || customerId !== session.user?.id) return
    let launchError: unknown
    try {
      await paymentFlow.launch(result)
    } catch (cause) { launchError = cause }
    if (customerId !== session.user?.id) return
    // 网页离站后由返回页核验；原生无论完成、取消都核实原订单的真实支付。
    if (result.launch?.type !== 'redirect' || launchError) await load(true)
    if (launchError) showError(launchError)
  } catch (cause) {
    if (!(cause instanceof ApiError)) showError(cause)
    // 创建超时或未决时，先从原订单取最近支付ID并核验，禁止自动新建收款。
    if (customerId === session.user?.id) await load(true)
  }
  finally { acting.value = false; schedulePaymentCheck() }
}

async function requestRefund() {
  if (!order.value?.allowedActions.includes('request_refund') || acting.value) return
  if (!refundReason.value.trim()) { showError(new Error('请填写退款原因')); return }
  acting.value = true; ++revision; clearTimeout(timer)
  const customerId = session.user?.id
  try {
    const result = await createRefund({ orderId: id.value, reason: refundReason.value.trim() })
    if (customerId !== session.user?.id) return
    const detail = await getRefund({ refundRequestId: result.refundRequestId })
    if (customerId !== session.user?.id) return
    refund.value = detail
    refundReason.value = ''
    uni.showToast({ title: '退款申请已提交，等待审核', icon: 'none' })
    await load()
  } catch (cause) {
    if (!(cause instanceof ApiError)) showError(cause)
    if (customerId === session.user?.id) await load(true)
  }
  finally { acting.value = false }
}

function contactCourier() {
  const phoneNumber = order.value?.delivery?.courierPhone
  if (phoneNumber) uni.makePhoneCall({ phoneNumber })
}

function choosePayment() {
  if (!canPay.value || acting.value || loading.value) return
  if (!scenes.value.length) { showError(new Error('暂无可用的支付方式')); return }
  const previous = payment.value?.scene ?? selectedScene.value
  selectedScene.value = previous && scenes.value.includes(previous) ? previous : scenes.value.find(scene => scene.startsWith('wechat_')) ?? scenes.value[0]!
  choosingPayment.value = true
}
function selectPayment(scene: PaymentScene) {
  choosingPayment.value = false
  selectedScene.value = scene
  void pay(scene)
}
function contactSupport() { showPreview('校园客服', shop.store?.supportContact || '暂未配置客服联系方式') }
function copyOrderNo() { if (order.value) uni.setClipboardData({ data: order.value.orderNo }) }

onLoad(params => { id.value = params?.id ?? '' })
onShow(() => {
  visible = true
  clock.value = Date.now()
  clearInterval(clockTimer)
  clockTimer = setInterval(() => { clock.value = Date.now() }, 1000)
  void load()
  void shop.loadStore().catch(() => {})
})
function stop() { visible = false; ++revision; clearTimeout(timer); clearInterval(clockTimer); choosingPayment.value = false; paymentFlow.cancel() }
onHide(stop)
onBeforeUnmount(stop)
</script>

<template>
  <PageShell>
    <template #header><AppHeader title="订单详情" back><template #action><UiButton class="header-support" aria-label="联系客服" @click="contactSupport"><image src="/static/icons/order-headset.svg" mode="aspectFit" aria-hidden="true" /><text>客服</text></UiButton></template></AppHeader></template>
    <view class="content stack detail">
      <template v-if="order">
        <OrderStatusCard :title="state.title" :description="state.description" :tone="state.tone" :countdown="state.countdown" />
        <view class="surface order-address">
          <view class="address-symbol"><image src="/static/icons/order-pin.svg" mode="aspectFit" aria-hidden="true" /></view>
          <view class="address-copy"><text class="address-title">{{ order.deliveryAddress.buildingName }}<template v-if="order.deliveryAddress.room"> · {{ order.deliveryAddress.room }} 寝</template></text><view v-if="order.isPayer && (order.deliveryAddress.recipientName || contactPhone)" class="address-contact"><text>{{ order.deliveryAddress.recipientName }}</text><text>{{ contactPhone }}</text></view></view>
        </view>
        <view class="surface order-products">
          <view class="split-row product-heading"><view class="merchant-heading"><image src="/static/icons/order-shop.svg" mode="aspectFit" aria-hidden="true" /><text>{{ shop.storeInfo.name }}</text></view><text class="muted item-count">共 {{ itemCount }} 件</text></view>
          <OrderLine v-for="item in order.items" :key="item.id" :item="orderLineView(item)" :price-inline="order.paymentStatus === 'unpaid'">
            <template v-if="order.paymentStatus === 'unpaid'" #end><text class="muted">× {{ item.quantity }}</text></template>
          </OrderLine>
        </view>
        <view class="surface order-amounts">
          <text v-if="order.paymentStatus === 'paid'" class="card-title">费用明细</text>
          <view class="split-row amount-row"><text>商品金额</text><text>{{ formatMoney(order.money.itemsAmountCents) }}</text></view>
          <view class="split-row amount-row"><text>配送费</text><text>{{ formatMoney(order.money.deliveryFeeCents) }}</text></view>
          <view v-if="order.money.discountCents" class="split-row amount-row"><text>优惠</text><text class="discount">-{{ formatMoney(order.money.discountCents) }}</text></view>
          <view class="split-row" :class="order.paymentStatus === 'paid' ? 'amount-row' : 'amount-total'"><text>订单总额</text><text :class="{ 'total-price': order.paymentStatus === 'unpaid' }">{{ formatMoney(order.money.totalCents) }}</text></view>
          <view v-if="order.paymentStatus === 'paid'" class="split-row amount-total"><text>实付金额</text><text class="total-price received-amount">{{ formatMoney(order.receivedAmountCents) }}</text></view>
          <view v-if="order.refundedAmountCents" class="split-row amount-row"><text>已退款金额</text><text>{{ formatMoney(order.refundedAmountCents) }}</text></view>
        </view>
        <view class="surface order-info">
          <text class="card-title">订单信息</text>
          <view class="info-row"><text class="info-label">订单编号</text><view class="order-number"><text>{{ order.orderNo }}</text><UiButton class="copy-order" aria-label="复制订单号" @click="copyOrderNo"><image src="/static/icons/order-copy.svg" mode="aspectFit" aria-hidden="true" /></UiButton></view></view>
          <view class="info-row"><text class="info-label">创建时间</text><text>{{ dateTime(order.createdAt) }}</text></view>
          <view v-if="order.paidAt" class="info-row"><text class="info-label">付款时间</text><text>{{ dateTime(order.paidAt) }}</text></view>
          <view v-if="paymentLabel" class="info-row"><text class="info-label">支付方式</text><text>{{ paymentLabel }}</text></view>
          <view class="info-row"><text class="info-label">支付状态</text><text>{{ order.paymentStatus === 'paid' ? '已付款' : '未付款' }}</text></view>
          <view v-if="order.deliveryStatus" class="info-row"><text class="info-label">配送状态</text><text>{{ orderStatusLabel(order.deliveryStatus) }}</text></view>
          <view v-if="order.lifecycleStatus === 'processing'" class="info-row"><text class="info-label">预计送达</text><text>{{ etaLabel(order.etaStart, order.etaEnd) }}</text></view>
          <view v-if="order.closedAt" class="info-row"><text class="info-label">关闭时间</text><text>{{ dateTime(order.closedAt) }}</text></view>
          <view v-if="order.closeReason" class="info-row"><text class="info-label">关闭原因</text><text>{{ order.closeReason }}</text></view>
          <view v-if="order.customerNote" class="info-row"><text class="info-label">订单备注</text><text>{{ order.customerNote }}</text></view>
        </view>
        <view v-if="order.delivery && order.isPayer && (order.delivery.courierName || order.delivery.courierPhone || order.delivery.deliveredAt)" class="surface panel stack">
          <text v-if="order.delivery.courierName">配送联系人 {{ order.delivery.courierName }}</text>
          <UiButton v-if="order.delivery.courierPhone" class="text-button" @click="contactCourier">联系配送 {{ order.delivery.courierPhone }}</UiButton>
          <text v-if="order.delivery.deliveredAt" class="label">送达时间 {{ dateTime(order.delivery.deliveredAt) }}</text>
        </view>
        <view v-if="order.isPayer && order.allowedActions.includes('request_refund')" class="surface panel stack">
          <UiTextarea v-model="refundReason" appearance="plain" class="refund-reason" aria-label="退款原因" placeholder="请填写退款原因" maxlength="500" auto-height :height="20" />
          <UiButton class="soft-button" :disabled="acting || loading" @click="requestRefund">申请退款</UiButton>
        </view>
        <view v-if="refund" class="surface panel stack">
          <text class="section-title">退款进度 · {{ orderStatusLabel(refund.status) }}</text>
          <text>{{ refund.statusMessage }}</text>
          <text>申请金额 {{ formatMoney(refund.amountCents) }} · 已退款 {{ formatMoney(refund.refundedAmountCents) }}</text>
          <text v-if="refund.reviewNote">审核说明：{{ refund.reviewNote }}</text>
          <text v-for="transaction in refund.transactions" :key="transaction.id" class="muted">{{ orderStatusLabel(transaction.status) }} {{ formatMoney(transaction.amountCents) }}</text>
        </view>
      </template>
      <EmptyState v-else-if="!loading && session.user" title="暂无订单信息" description="暂时没有可展示的订单详情" />
    </view>
    <template v-if="order" #footer>
      <ActionBar v-if="canPay || canCancel" class="order-footer">
        <view v-if="canPay" class="footer-money"><text class="muted">待支付金额</text><text class="total-price">{{ formatMoney(order.money.totalCents) }}</text></view>
        <view class="footer-actions"><UiButton v-if="canCancel" class="soft-button" :disabled="acting || loading" @click="cancel">取消订单</UiButton><UiButton v-if="canPay" class="primary-button pay-button" :disabled="acting || loading" @click="choosePayment">去支付<image src="/static/icons/order-next.svg" mode="aspectFit" aria-hidden="true" /></UiButton></view>
      </ActionBar>
      <ActionBar v-else class="order-footer">
        <text v-if="checkingPayment" class="checking-note">付款结果将自动更新</text>
        <UiButton class="soft-button support-button" @click="contactSupport"><image src="/static/icons/order-headset.svg" mode="aspectFit" aria-hidden="true" />联系客服</UiButton>
        <UiButton v-if="!checkingPayment" class="primary-button home-button" @click="openTab('home')"><image src="/static/icons/order-home.svg" mode="aspectFit" aria-hidden="true" />返回首页</UiButton>
      </ActionBar>
    </template>
    <PaymentMethodSheet :open="choosingPayment" :scenes="scenes" :selected="selectedScene" :amount-cents="order?.money.totalCents" :merchant-name="shop.storeInfo.name" :disabled="acting || loading" @select="selectPayment" @close="choosingPayment = false" />
    <PaymentPasswordDialog :payment="paymentFlow.payment.value" :confirming="paymentFlow.confirming.value" :merchant-name="shop.storeInfo.name" @confirm="paymentFlow.confirm" @cancel="paymentFlow.cancel" />
  </PageShell>
</template>

<style scoped lang="scss">
.detail { padding-bottom: 24px; overflow-wrap: anywhere; }
.detail { gap: 12px; padding-top: 8px; padding-inline: 16px; }
.header-support { display: flex; align-items: center; gap: 4px; min-height: 44px; color: #414942; font-size: 11px; }
.header-support image, .support-button image { width: 15px; height: 13.5px; }
.order-address { display: flex; align-items: flex-start; gap: 12px; padding: 16px; }
.address-symbol { display: flex; flex: none; align-items: center; justify-content: center; width: 36px; height: 36px; margin-top: 2px; border-radius: 50%; background: #edeeea; }
.address-symbol image { width: 13.333px; height: 16.667px; }
.address-copy { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.address-title { font-size: 17px; font-weight: 600; line-height: 24px; }
.address-contact { display: flex; flex-wrap: wrap; gap: 8px; color: #606c5b; font-size: 12px; line-height: 18px; }
.order-products, .order-amounts, .order-info { display: flex; flex-direction: column; gap: 12px; padding: 16px; box-shadow: 0 1px 1px rgba(0, 0, 0, .025); }
.merchant-heading { display: flex; align-items: center; gap: 6px; min-width: 0; font-size: 14px; }
.merchant-heading image { flex: none; width: 15.07px; height: 13.5px; }
.item-count { flex: none; font-size: 11px; }
.order-products :deep(.line-photo) { width: 72px; height: 72px; }
.order-products :deep(.line-name) { font-size: 15px; font-weight: 500; }
.order-products :deep(.line-price) { font-size: 17px; }
.card-title { font-size: 14px; font-weight: 500; line-height: 20px; }
.amount-row { color: #414942; font-size: 13px; line-height: 18px; }
.discount { color: #536500; }
.amount-total { min-height: 40px; padding-top: 12px; border-top: 1px solid #e7e9e5; font-size: 17px; }
.order-info { gap: 10px; }
.info-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; font-size: 12px; line-height: 20px; }
.info-label { flex: none; color: #606c5b; }
.info-row > text:last-child { min-width: 0; text-align: right; }
.order-number { display: flex; align-items: flex-start; justify-content: flex-end; gap: 4px; min-width: 0; text-align: right; }
.order-number > text { min-width: 0; font-family: monospace; }
.copy-order { display: flex; flex: none; align-items: center; justify-content: center; width: 28px; min-height: 28px; margin: -4px -4px -4px 0; }
.copy-order image { width: 10.625px; height: 12.5px; }
.order-footer { padding-inline: 16px; box-shadow: 0 -4px 16px rgba(0, 0, 0, .04); }
.footer-money { display: flex; flex: none; flex-direction: column; font-size: 10px; }
.footer-money .total-price { font-size: 20px; }
.footer-actions { display: flex; flex: 1; align-items: center; justify-content: flex-end; gap: 8px; }
.footer-actions button { min-width: 92px; min-height: 46px; font-size: 14px; font-weight: 500; }
.footer-actions .pay-button { min-width: 116px; }
.pay-button image { width: 5.55px; height: 9px; }
.home-button { flex: 1; min-height: 48px; font-size: 14px; font-weight: 500; }
.home-button image { width: 16.5px; height: 15px; }
.support-button { min-height: 48px; font-size: 12px; font-weight: 500; }
.checking-note { flex: 1; min-width: 0; color: #606c5b; font-size: 11px; }
.refund-reason { width: 100%; min-width: 0; }
@media (max-width: 355px) { .detail { padding-inline: 12px; } .order-address, .order-products, .order-amounts, .order-info { padding: 14px; } .order-products :deep(.line-photo) { width: 58px; height: 58px; } .order-footer { padding-inline: 12px; } .footer-actions button { min-width: 76px; padding-inline: 10px; } .footer-actions .pay-button { min-width: 92px; } }
</style>
