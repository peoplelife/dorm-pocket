<script setup lang="ts">
import UiButton from '@/components/UiButton.vue'
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import ActionBar from '@/components/ActionBar.vue'
import AddressCard from '@/components/AddressCard.vue'
import AppHeader from '@/components/AppHeader.vue'
import DeliveryProgress from '@/components/DeliveryProgress.vue'
import OrderLine from '@/components/OrderLine.vue'
import PageShell from '@/components/PageShell.vue'
import QuantityStepper from '@/components/QuantityStepper.vue'
import UiCheckbox from '@/components/UiCheckbox.vue'
import CartEmpty from './components/CartEmpty.vue'
import { useShopStore } from '@/stores/shop'
import { calculatePreview, formatPrice } from '@/utils/money'
import { openPage, openTab } from '@/utils/navigation'

const shop = useShopStore()
const loading = ref(true)
const failed = ref(false)
const storeInfo = computed(() => shop.storeInfo)
async function load() {
  loading.value = true; failed.value = false
  try { await Promise.all([shop.loadStore(), shop.loadAddresses(), shop.refreshBag()]) }
  catch { failed.value = true }
  finally { loading.value = false }
}
onShow(load)
const managing = ref(false)
const summary = computed(() => calculatePreview(shop.selectedLines, storeInfo.value))
const hasSelectableLines = computed(() => shop.bagLines.some(line => line.availability === 'available'))
const allSelected = computed(() => shop.selectedLines.length > 0 && shop.selectedLines.length === shop.bagLines.filter(line => line.availability === 'available').length)
const selectedCount = computed(() => shop.selectedLines.reduce((total, line) => total + line.quantity, 0))
const hasCurrentGroup = computed(() => !!shop.group && !['cancelled', 'expired', 'completed'].includes(shop.group.status))
async function change(id: string, quantity: number) {
  await shop.changeQuantity(id, quantity)
  if (!shop.bagLines.length) managing.value = false
}
</script>

<template>
  <PageShell tab="cart" :class="{ 'cart-is-empty': !shop.bagLines.length }">
    <template #header>
      <AppHeader brand title="购物袋" :subtitle="'共 ' + shop.bagCount + ' 件快乐'">
        <template #action><UiButton v-if="shop.bagLines.length" class="text-button" @click="managing = !managing">{{ managing ? '完成' : '管理' }}</UiButton></template>
      </AppHeader>
    </template>
    <view class="content stack cart-content" :class="{ 'cart-content--empty': !shop.bagLines.length }">

      <AddressCard v-if="shop.bagLines.length" :address="shop.address" :delivery-note="storeInfo.deliveryNote" @choose="shop.chooseAddress()" />
      <view v-if="shop.bagLines.length || hasCurrentGroup" class="group-card split-row">
        <view><text class="section-title">宿舍拼单</text><text class="label">{{ hasCurrentGroup ? shop.group!.memberCount + ' 位室友已加入' : '和室友一起选购，由发起人付款' }}</text></view>
        <UiButton class="accent-button" @click="openPage(hasCurrentGroup ? 'group/detail?id=' + shop.group!.id : 'group/create')">{{ hasCurrentGroup ? '查看拼单' : '发起拼单' }}</UiButton>
      </view>
      <DeliveryProgress v-if="shop.bagCount" :subtotal="summary.itemsAmountCents" :threshold="storeInfo.freeDeliveryThresholdCents" @browse="openTab('category')" />
      <view v-if="shop.bagLines.length" class="surface panel items-list">
        <view class="split-row"><text class="section-title">我的零食</text><text class="muted label">{{ shop.bagCount }} 件</text></view>
        <OrderLine v-for="item in shop.bagLines" :key="item.id" :item="item" price-inline>
          <template #leading>
            <UiCheckbox class="selection" :name="item.id" :checked="shop.selectedLines.some(line => line.id === item.id)" :disabled="shop.cartBusy || item.availability !== 'available'" shape="circle" :size="18" :icon-size="14" active-color="#275c40" inactive-color="#7b8179" :aria-label="'选择' + item.name" @change="shop.toggleSelection(item.id)" />
          </template>
          <template #end>
            <UiButton v-if="managing" class="text-button" :disabled="shop.cartBusy" @click="change(item.id, 0)">移除</UiButton>
            <QuantityStepper v-else :disabled="shop.cartBusy || item.availability !== 'available'" :quantity="item.quantity" :label="item.name" @change="quantity => change(item.id, quantity)" />
            <text v-if="item.availability !== 'available'" class="muted label unavailable-note">商品暂不可售，可移除后重新选购</text>
          </template>
        </OrderLine>
      </view>
      <CartEmpty v-else-if="!loading" :adding-products="shop.addingProducts" :busy="shop.cartBusy" @browse="openTab('category')" @open="id => openPage('product/index?id=' + id)" @add="shop.addProduct" />
      <view v-if="shop.bagLines.length" class="surface panel split-row"><text>优惠券</text><text class="muted label">暂无可用优惠券</text></view>
      <text v-if="shop.bagLines.length" class="muted label cart-note">好吃不浪费，选刚刚好的快乐</text>
    </view>
    <template v-if="shop.bagLines.length" #footer>
      <ActionBar above-tab>
        <UiCheckbox class="selection select-all" name="all" :checked="allSelected" :disabled="shop.cartBusy || !hasSelectableLines" shape="circle" label="全选" :size="18" :icon-size="14" :label-size="11" active-color="#275c40" inactive-color="#7b8179" label-color="#606c5b" aria-label="全选" @change="shop.toggleAll" />
        <view class="total"><text class="muted label">合计 </text><text class="total-price">{{ formatPrice(summary.totalCents) }}</text><text class="muted fee">含配送费 {{ formatPrice(summary.deliveryFeeCents) }}</text></view>
        <UiButton class="primary-button checkout" :disabled="!selectedCount || loading || !!failed || shop.cartBusy" @click="shop.beginCheckout('bag')">去结算（{{ selectedCount }}）</UiButton>
      </ActionBar>
    </template>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.cart-content { padding-bottom: 12px; }
.cart-is-empty { background: #F9FAF6; }
.cart-content--empty { padding: 12px 16px 24px; gap: 16px; }
.group-card { padding: 13px 15px; color: white; background: theme.$color-primary; border-radius: 18px; min-height: 78px; }
.group-card view { display: flex; flex-direction: column; gap: 6px; min-width: 0; }
.group-card button { flex: none; min-height: 38px; font-size: 11px; }
.group-card .label { color: #E4ECD9; font-size: 11px; }
.selection { display: flex; align-items: center; justify-content: center; min-width: 27px; min-height: 44px; margin: 0; }
.selection :deep(.u-checkbox__icon-wrap) { margin-right: 0; }
.cart-note { text-align: center; }
.select-all :deep(.u-checkbox__icon-wrap) { margin-right: 5px; }
.total { flex: 1; }
.fee { display: block; font-size: 10px; }
.checkout { font-size: 13px; }
.unavailable-note { max-width: 90px; overflow-wrap: anywhere; text-align: right; }
@media (max-width: 355px) { .items-list { padding-inline: 8px; } .checkout { padding-inline: 7px; } .total-price { font-size: 20px; } }
</style>
