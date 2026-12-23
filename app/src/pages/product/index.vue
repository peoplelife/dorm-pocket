<script setup lang="ts">
import { ApiError, showError } from '@/api/request'
import UiButton from '@/components/UiButton.vue'
import { computed, ref, watch } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import ActionBar from '@/components/ActionBar.vue'
import AppHeader from '@/components/AppHeader.vue'
import PageShell from '@/components/PageShell.vue'
import UiIcon from '@/components/UiIcon.vue'
import EmptyState from '@/components/EmptyState.vue'
import QuantityStepper from '@/components/QuantityStepper.vue'
import { useShopStore } from '@/stores/shop'
import { formatPrice } from '@/utils/money'
import { openTab, showPreview } from '@/utils/navigation'

const shop = useShopStore()
const productId = ref('')
const product = computed(() => shop.products[productId.value])
const loading = ref(false)
const failed = ref(false)
async function load() {
  loading.value = true; failed.value = false
  try {
    if (!productId.value) throw new Error('缺少商品 ID')
    await Promise.all([shop.loadProduct(productId.value), shop.loadStore()])
  } catch (cause) { failed.value = true; if (!(cause instanceof ApiError)) showError(cause) }
  finally { loading.value = false }
}
const activeVariantId = ref('')
const variant = computed(() => product.value?.variants.find(item => item.id === activeVariantId.value) ?? product.value?.variants.find(item => item.id === product.value?.defaultVariantId) ?? product.value?.variants[0])
const quantityLimit = 10
const quantity = ref(1)
const maxQuantity = computed(() => variant.value?.availability === 'available' ? Math.min(quantityLimit, variant.value.availableQuantity) : 0)
watch(maxQuantity, max => { quantity.value = Math.max(1, Math.min(quantity.value, max)) })
onLoad(params => { if (params?.id) productId.value = params.id })
onShow(load)
function share() {
  if (product.value) uni.setClipboardData({ data: product.value.name, success: () => uni.showToast({ title: '已复制商品名称', icon: 'none' }) })
}
</script>

<template>
  <PageShell header-background="#ECE7D7">
    <template #header>
      <AppHeader class="product-header" title="商品详情" back>
        <template #action><UiButton class="icon-button" aria-label="分享商品" @click="share"><UiIcon name="share" :size="20" /></UiButton></template>
      </AppHeader>
    </template>

    <view v-if="product && !failed" class="gallery">
      <image class="cover" :src="product.coverImageUrl" mode="aspectFill" />
      <text class="photo-count">1 / 1</text>
    </view>
    <template v-if="product && variant && !failed">
      <view class="surface intro">
        <view class="price-row">
          <view class="total-price"><text class="currency">¥</text><text>{{ formatPrice(variant.priceCents).slice(1) }}</text></view>
          <UiButton v-if="variant.groupPriceCents != null" class="group-pill" @click="showPreview('宿舍拼单价', '加入宿舍拼单后，符合条件的规格会按拼单价结算。')">宿舍拼单 {{ formatPrice(variant.groupPriceCents) }}</UiButton>
        </view>
        <view class="intro-body">
          <view class="split-row">
            <text class="name">{{ product.name }}</text>
          </view>
          <text class="description">{{ product.description }}</text>
          <view class="product-meta">
            <text class="spec">{{ variant.name }}</text>
            <text class="stock">{{ variant.availability === 'available' ? '可购买' : '暂时售罄' }}</text>
          </view>
        </view>
      </view>
      <view class="content stack details">
        <view class="info">
          <view v-for="info in [shop.storeInfo.deliveryNote, shop.storeInfo.freeDeliveryThresholdCents === null ? '配送费以结算为准' : '满 ' + formatPrice(shop.storeInfo.freeDeliveryThresholdCents) + ' 免配送', '校园客服']" :key="info">
            <UiIcon name="tick" :size="13" /><text>{{ info }}</text>
          </view>
        </view>
        <view class="surface flavor-panel">
          <text class="section-title">选个喜欢的口味</text>
          <view class="choices">
            <UiButton v-for="item in product.variants" :key="item.id" class="soft-button" :class="{ selected: variant.id === item.id }" :disabled="item.availability !== 'available'" :aria-pressed="variant.id === item.id" @click="activeVariantId = item.id">
              {{ item.name }}
            </UiButton>
          </view>
          <view class="quantity-row">
            <view class="quantity-copy"><text class="quantity-title">购买数量</text><text class="quantity-note">单次限购 {{ quantityLimit }} 件</text></view>
            <QuantityStepper :quantity="quantity" label="数量" :min="1" :max="maxQuantity" :disabled="loading || maxQuantity < 1" appearance="pill" @change="quantity = $event">
              <template #minus><image class="quantity-icon" src="/static/icons/product-quantity-minus.svg" mode="aspectFit" aria-hidden="true" /></template>
              <template #plus><image class="quantity-icon" src="/static/icons/product-quantity-plus.svg" mode="aspectFit" aria-hidden="true" /></template>
            </QuantityStepper>
          </view>
        </view>
        <UiButton v-if="shop.group?.allowedActions.includes('edit_own_items')" class="soft-button" :disabled="shop.groupBusy || loading || maxQuantity < 1" @click="shop.addToGroup(variant.id, quantity)">加入我的拼单清单</UiButton>
      </view>
    </template>
    <EmptyState v-else-if="!loading" title="商品暂不可用" description="暂时没有可展示的商品信息" />

    <template v-if="variant && !failed" #footer>
      <ActionBar class="purchase-bar">
        <UiButton class="bag" @click="openTab('cart')"><UiIcon name="bagGreen" :size="23" /><text class="muted">购物袋</text></UiButton>
        <UiButton class="accent-button product-action" :disabled="maxQuantity < 1 || loading || shop.cartBusy" @click="shop.add(variant.id, quantity)">加入购物袋</UiButton>
        <UiButton class="primary-button product-action" :disabled="maxQuantity < 1 || loading" @click="shop.beginCheckout('direct', variant.id, quantity)">立即购买</UiButton>
      </ActionBar>
    </template>
  </PageShell>
</template>

<style scoped lang="scss">
@use "../../styles/tokens" as theme;
.product-header { min-height: 51px; padding: 7px 20px 8px; }
.product-header :deep(.title) { font-size: 15px; font-weight: 500; }
.product-header :deep(.icon-button) { width: 36px; min-height: 36px; margin: 0; border-radius: 50%; background: theme.$color-surface; }
.gallery { position: relative; background: #ece7d7; }
.cover { display: block; width: 100%; height: auto; aspect-ratio: 390 / 233; }
.photo-count { position: absolute; right: 20px; bottom: 24px; padding: 4px 12px; border-radius: 12px; background: theme.$color-surface; color: #344f3d; font-size: 11px; }
.intro { margin: -18px 12px 0; position: relative; overflow: hidden; border-radius: 20px; box-shadow: 0 4px 16px rgba(31, 51, 33, .06); }
.price-row { min-height: 65px; padding: 7px 16px 5px; display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; background: #fff4e9; }
.price-row .total-price { display: flex; align-items: baseline; gap: 4px; font-size: 38px; }
.currency { font-size: 17px; }
.group-pill { min-width: 118px; background: theme.$color-accent; color: theme.$color-primary; font-size: 12px; font-weight: 700; border-radius: 9px; padding: 6px 11px; }
.intro-body { padding: 8px 16px 15px; }
.intro-body .split-row { min-height: 36px; }
.intro-body .icon-button { width: 28px; min-height: 36px; }
.name { font-size: 23px; font-weight: 700; min-width: 0; overflow-wrap: anywhere; }
.favorite { background: theme.$color-accent; border-radius: 50%; }
.description { display: block; margin-top: 3px; color: #697466; font-size: 12px; }
.product-meta { display: flex; justify-content: space-between; align-items: center; gap: 10px; margin-top: 17px; padding-top: 9px; border-top: 1px solid #ebeee5; font-size: 11px; }
.spec { padding: 6px 9px; background: #f2f4ed; border-radius: 7px; color: #53614f; }
.stock { flex: none; color: #697466; }
.details { padding: 12px 12px 22px; gap: 12px; }
.info { display: flex; align-items: center; min-height: 46px; padding: 10px 0; border-radius: 13px; background: #edf2e4; color: theme.$color-primary; font-size: 10px; }
.info view { flex: 1; display: flex; justify-content: center; align-items: center; gap: 4px; padding: 0 5px; }
.info view + view { border-left: 1px solid #d4ddc8; }
.flavor-panel { padding: 15px 16px 19px; border-radius: 16px; }
.flavor-panel .section-title { font-size: 15px; }
.choices { display: flex; flex-wrap: wrap; gap: 9px; margin-top: 13px; }
.choices button { flex: 1 1 75px; min-height: 40px; padding: 9px 5px; border: 1px solid #e6eadb; border-radius: 11px; font-size: 12px; font-weight: 400; background: theme.$color-background; color: #63715c; }
.choices button.selected { background: theme.$color-primary; color: white; }
.quantity-row { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-top: 16px; padding-top: 20px; border-top: 1px solid #F5F5F5; }
.quantity-copy { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.quantity-title { color: #171717; font-size: 15px; line-height: 22.5px; }
.quantity-note { color: #A3A3A3; font-size: 12px; line-height: 16px; }
.quantity-icon { display: block; width: 14px; height: 14px; }
.purchase-bar { padding: 9px 16px calc(10px + env(safe-area-inset-bottom, 0px)); gap: 10px; flex-wrap: nowrap; align-items: flex-start; box-shadow: 0 -3px 12px rgba(38, 64, 41, .06); }
.bag { font-size: 10px; min-height: 44px; min-width: 42px; display: flex; flex-direction: column; gap: 4px; align-items: center; justify-content: center; }
.product-action { flex: 1; min-width: 0; font-size: 13px; padding-inline: 6px; border-radius: 13px; }
</style>
