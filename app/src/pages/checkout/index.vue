<script setup lang="ts">
import { ApiError, showError } from '@/api/request'
import UiButton from '@/components/UiButton.vue'
import UiTextarea from '@/components/UiTextarea.vue'
import { computed, ref, watch } from 'vue'
import { onShow, onHide } from '@dcloudio/uni-app'
import ActionBar from '@/components/ActionBar.vue'
import AddressCard from '@/components/AddressCard.vue'
import AmountSummary from '@/components/AmountSummary.vue'
import AppHeader from '@/components/AppHeader.vue'
import OrderLine from '@/components/OrderLine.vue'
import PageShell from '@/components/PageShell.vue'
import EmptyState from '@/components/EmptyState.vue'
import PaymentPasswordDialog from '@/components/PaymentPasswordDialog.vue'
import UiIcon from '@/components/UiIcon.vue'
import PaymentMethodSheet from '@/components/PaymentMethodSheet.vue'
import { usePayment } from '@/composables/usePayment'
import { createPayment } from '@/api/payment'
import type { PaymentScene } from '@/types/api/payment'
import { previewCheckout } from '@/api/order'
import type { CheckoutPreview } from '@/types/api/order'
import { addressView, etaLabel, orderLineView } from '@/utils/display'
import { useSessionStore } from '@/stores/session'
import { useShopStore } from '@/stores/shop'
import { formatPrice } from '@/utils/money'
import { openTab, showPreview } from '@/utils/navigation'

const shop = useShopStore()
const session = useSessionStore()
const note = computed({ get: () => shop.checkoutNote, set: value => { shop.checkoutNote = value } })
const submitting = ref(false)
const loading = ref(false)
const failed = ref(false)
const quote = ref<CheckoutPreview | null>(null)
const selectedScene = ref<PaymentScene | null>(null)
const choosingPayment = ref(false)
const paymentMethods = computed(() => quote.value?.paymentScenes ?? [])
const selectedPaymentLabel = computed(() => selectedScene.value?.startsWith('wechat_') ? '微信支付' : selectedScene.value ? '支付宝支付' : '微信支付')
watch(paymentMethods, scenes => {
  if (!selectedScene.value || !scenes.includes(selectedScene.value)) {
    selectedScene.value = scenes.find(scene => scene.startsWith('wechat_')) ?? scenes[0] ?? null
  }
})
const paymentFlow = usePayment()
let visible = true
const summary = computed(() => quote.value?.money ?? shop.resumingCheckout?.confirmation.money)
const showDraft = computed(() => !loading.value && !failed.value && !shop.resumingCheckout && shop.checkoutMode !== 'group' && !shop.addressRecord && shop.checkoutLines.length > 0)
const lines = computed(() => quote.value ? quote.value.items.map(orderLineView) : showDraft.value ? shop.checkoutLines : [])
const count = computed(() => lines.value.reduce((n, line) => n + line.quantity, 0))
async function load() {
  loading.value = true; failed.value = false; quote.value = null
  try {
    if (!await session.ensure()) return
    const recovered = await shop.recoverPendingOrder()
    if (recovered) {
      shop.finishCheckout(recovered)
      uni.redirectTo({ url: '/pages/order/detail?id=' + encodeURIComponent(recovered.orderId) })
      return
    }
    if (!shop.resumingCheckout && shop.checkoutMode !== 'group') {
      await shop.loadAddresses()
      if (!shop.addressRecord) return
    }
    quote.value = await previewCheckout(shop.checkoutInput())
  } catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
  finally { loading.value = false }
}
onShow(() => { visible = true; void load() })
onHide(() => { visible = false; choosingPayment.value = false; paymentFlow.cancel() })

function selectPayment(scene: PaymentScene) {
  selectedScene.value = scene
  choosingPayment.value = false
}

async function submit() {
  if ((!quote.value && !shop.resumingCheckout) || (!count.value && !shop.resumingCheckout) || submitting.value || loading.value) return
  submitting.value = true
  failed.value = false
  const customerId = session.user?.id
  try {
    const order = await shop.submitOrder(note.value, quote.value)
    shop.finishCheckout(order)
    if (!visible || customerId !== session.user?.id) return
    // 订单已经创建；支付取消或失败均进入同一订单，不能重新提交购买。
    try {
      if (selectedScene.value && order.lifecycleStatus === 'pending_payment') {
        const payment = await createPayment({ orderId: order.orderId, scene: selectedScene.value })
        if (!visible || customerId !== session.user?.id) return
        await paymentFlow.launch(payment)
        if (payment.launch?.type === 'redirect') return
      }
    } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
    if (visible && customerId === session.user?.id) uni.redirectTo({ url: '/pages/order/detail?id=' + encodeURIComponent(order.orderId) })
  } catch (cause) {
    failed.value = true
    if (!(cause instanceof ApiError)) showError(cause)
    else if (!shop.resumingCheckout && [40901, 40902, 40903, 50302].includes(Number(cause.code))) {
      // 明确拒绝后更新可确认的数据；只读刷新，不自动再次创建订单。
      quote.value = null
      try {
        if (shop.checkoutMode === 'group') {
          const latest = await shop.refreshGroup()
          if (latest?.orderId && latest.allowedActions.includes('view_order')) {
            uni.redirectTo({ url: '/pages/order/detail?id=' + encodeURIComponent(latest.orderId) })
            return
          }
          if (!latest?.allowedActions.includes('checkout')) return
        } else if (cause.code === 40902) {
          await shop.refreshBag()
          return
        }
        if (cause.code === 50302) return
        quote.value = await previewCheckout(shop.checkoutInput(), { loading: false })
        failed.value = false
      } catch (refreshError) { if (!(refreshError instanceof ApiError)) showError(refreshError) }
    }
  }
  finally { submitting.value = false }
}
</script>

<template>
  <PageShell>
    <template #header>
      <AppHeader title="确认订单" back>
        <template v-if="shop.checkoutMode === 'group'" #action><text class="muted label">寝室拼单</text></template>
      </AppHeader>
    </template>

    <view v-if="quote || showDraft" class="content stack checkout-content">
      <AddressCard :address="quote ? addressView(quote.deliveryAddress) : shop.address" :delivery-note="quote ? etaLabel(quote.etaStart, quote.etaEnd) : undefined" :contact="!!quote" @choose="!submitting && !shop.resumingCheckout && shop.checkoutMode !== 'group' && shop.chooseAddress()" />
      <view class="surface panel items-list">
        <view class="split-row"><text class="section-name">{{ shop.storeInfo.name }}</text><text class="muted label">共 {{ count }} 件</text></view>
        <OrderLine v-for="(line, index) in lines" :key="index" :item="line" compact />
      </view>
      <view class="surface options">
        <view class="split-row option"><text>送达时间</text><text class="option-value">{{ quote ? etaLabel(quote.etaStart, quote.etaEnd) : '选择地址后确认' }}</text></view>
        <view class="split-row option">
          <text>支付方式</text>
          <UiButton class="payment-trigger" :aria-label="'选择支付方式，当前' + selectedPaymentLabel" aria-haspopup="dialog" :aria-expanded="choosingPayment" :disabled="submitting || loading || !paymentMethods.length" @click="choosingPayment = true">
            <text>{{ selectedPaymentLabel }}</text><UiIcon name="arrow" :size="14" />
          </UiButton>
        </view>
        <view class="note-option"><text>订单备注</text><UiTextarea v-model="note" appearance="plain" class="note-input" :disabled="submitting || !!shop.resumingCheckout" auto-height :height="18" text-align="right" :font-size="13" :line-height="18" placeholder="口味、配送要求等" placeholder-style="font-size:13px;text-align:right" aria-label="订单备注" maxlength="500" /></view>
      </view>
      <AmountSummary v-if="summary" :subtotal="summary.itemsAmountCents" :shipping="summary.deliveryFeeCents" :saving="summary.discountCents" />
      <view v-else class="surface panel split-row"><text class="muted">应付金额</text><text class="muted">选择地址后确认</text></view>
      <UiButton class="text-button muted terms" @click="showPreview('配送服务', '报价不占库存，下单会重新核验金额与可售状态，最终金额见订单详情。拼单使用创建时的地址快照，统一由发起人付款。')">提交订单前请阅读配送说明</UiButton>
    </view>
    <EmptyState v-else-if="!loading && session.user" class="content" :title="failed ? '暂无结算信息' : '还没有选购商品'" description="暂时没有可展示的结算清单">
      <UiButton class="text-button" @click="openTab('category')">去挑零食 →</UiButton>
    </EmptyState>
    <template v-if="(count && (quote || showDraft)) || shop.resumingCheckout" #footer>
      <ActionBar>
        <view v-if="summary"><text class="muted label">应付 </text><text class="total-price">{{ formatPrice(summary.totalCents) }}</text><text class="muted fee">含配送费 {{ formatPrice(summary.deliveryFeeCents) }}</text></view>
        <text v-else class="muted label">选择地址后确认金额</text>
        <UiButton class="primary-button submit" :disabled="(!quote && !shop.resumingCheckout) || submitting || loading" @click="submit">{{ submitting ? '提交中…' : '提交订单' }}</UiButton>
      </ActionBar>
    </template>
    <PaymentMethodSheet :open="choosingPayment" :scenes="paymentMethods" :selected="selectedScene" :amount-cents="summary?.totalCents" :merchant-name="shop.storeInfo.name" @select="selectPayment" @close="choosingPayment = false" />
    <PaymentPasswordDialog :payment="paymentFlow.payment.value" :confirming="paymentFlow.confirming.value" :merchant-name="shop.storeInfo.name" @confirm="paymentFlow.confirm" @cancel="paymentFlow.cancel" />
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.checkout-content { padding-bottom: 13px; }
.section-name { font-weight: 700; }
.options { padding: 0 14px; font-size: 13px; }
.option { min-height: 46px; border-bottom: 1px solid theme.$color-surface-muted; }
.option-value { color: theme.$color-primary; text-align: right; }
.payment-trigger { display: inline-flex; align-items: center; justify-content: flex-end; gap: 4px; min-height: 44px; color: theme.$color-primary; font-size: 12px; }
.note-option { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; padding-block: 14px; }
.note-option > text { flex: none; }
.note-input { flex: 1; min-width: 0; width: 0; }
.terms { align-self: center; }
.fee { display: block; font-size: 10px; }
.submit { min-width: min(42vw, 158px); }
</style>
