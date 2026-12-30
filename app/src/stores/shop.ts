import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { getCategories, getProduct } from '@/api/catalog'
import * as cartApi from '@/api/cart'
import { getStore } from '@/api/store'
import { getAddresses } from '@/api/address'
import * as groupApi from '@/api/group'
import { ApiError, showError } from '@/api/request'
import type { RequestFeedbackOptions } from '@/api/request'
import { OrderSubmission } from '@/api/order-submission'
import { useSessionStore } from './session'
import type { OrderLine } from '@/types/shop'
import type { Category, ProductDetail, VariantStatus } from '@/types/api/catalog'
import type { AddCartItemsRequest, CartSnapshot } from '@/types/api/cart'
import type { Address } from '@/types/api/address'
import type { StoreInfo } from '@/types/api/store'
import type { GroupBuy } from '@/types/api/group'
import type { CheckoutRequest, CheckoutPreview, CreateOrderBody, OrderCreated } from '@/types/api/order'
import { addressView } from '@/utils/display'
import { checkoutConfirmation } from '@/utils/checkout'

export const useShopStore = defineStore('shop', () => {
  const session = useSessionStore()
  let submission = new OrderSubmission(session.user?.id)
  let submittedInput: CreateOrderBody | null = null
  const resumingCheckout = ref<CreateOrderBody | null>(null)
  const store = ref<StoreInfo | null>(null)
  const categories = ref<Category[]>([])
  const products = ref<Record<string, ProductDetail>>({})
  const variants = ref<Record<string, VariantStatus>>({})
  const bagDetails = ref<Record<string, OrderLine>>({})
  const addresses = ref<Address[]>([])
  const selectedAddressId = ref('')
  const group = ref<GroupBuy | null>(null)
  const groupBusy = ref(false)
  let groupRevision = 0
  const bag = ref<Record<string, number>>({})
  const cartBusy = ref(false)
  let cartRevision = 0
  let cartLoaded = false
  let cartRead: Promise<CartSnapshot> | undefined
  let cartReadRevision = -1
  const addingProducts = ref<string[]>([])
  const excluded = ref<string[]>([])
  const checkoutMode = ref<'bag' | 'direct' | 'group'>('bag')
  const directVariantId = ref('')
  const directQuantity = ref(1)
  const checkoutNote = ref('')
  const addressRecord = computed(() => addresses.value.find(item => item.id === selectedAddressId.value) ?? addresses.value.find(item => item.isDefault) ?? addresses.value[0])
  const address = computed(() => addressView(addressRecord.value))
  const storeInfo = computed(() => ({
    name: store.value?.name ?? '寝口袋',
    canOrder: store.value?.canOrder ?? false,
    deliveryFeeCents: store.value?.deliveryFeeCents ?? 0,
    freeDeliveryThresholdCents: store.value?.freeDeliveryThresholdCents ?? null,
    deliveryNote: store.value ? '预计 ' + store.value.etaMinMinutes + '–' + store.value.etaMaxMinutes + ' 分钟送达' : '送达时间以结算为准',
  }))

  watch(() => session.user?.id, () => {
    ++cartRevision; cartBusy.value = false; cartLoaded = false; cartRead = undefined
    bag.value = {}; bagDetails.value = {}; excluded.value = []; addresses.value = []; selectedAddressId.value = ''
    group.value = null; directVariantId.value = ''; directQuantity.value = 1; checkoutMode.value = 'bag'
    groupBusy.value = false; ++groupRevision
    checkoutNote.value = ''; submittedInput = null
    submission = new OrderSubmission(session.user?.id)
    resumingCheckout.value = null
    if (session.user) void ensureBag().catch(error => { if (!(error instanceof ApiError)) showError(error) })
  }, { flush: 'sync' })

  async function loadStore(options: RequestFeedbackOptions = {}) {
    store.value = await getStore(options)
  }

  async function loadCategories(options: RequestFeedbackOptions = {}) {
    categories.value = await getCategories(options)
  }

  async function loadAddresses(options: RequestFeedbackOptions = {}) {
    await session.restore()
    if (!session.user) { addresses.value = []; return }
    const userId = session.user.id
    const result = await getAddresses(options)
    if (session.user?.id === userId) addresses.value = result
  }

  async function loadProduct(id: string) {
    const product = await getProduct({ productId: id })
    products.value[id] = product
    for (const variant of product.variants) {
      variants.value[variant.id] = {
        variantId: variant.id, productId: product.id, productName: product.name,
        variantName: variant.name, coverImageUrl: product.coverImageUrl,
        priceCents: variant.priceCents, groupPriceCents: variant.groupPriceCents,
        availableQuantity: variant.availableQuantity, availability: variant.availability,
      }
    }
    return product
  }

  function applyCart(snapshot: CartSnapshot) {
    cartLoaded = true
    bag.value = Object.fromEntries(snapshot.items.map(item => [item.variantId, item.quantity]))
    excluded.value = snapshot.items.filter(item => !item.selected).map(item => item.variantId)
    for (const item of snapshot.items) variants.value[item.variantId] = item
    bagDetails.value = Object.fromEntries(snapshot.items.map(item => [item.variantId, lineFor(item.variantId, item.quantity)!]))
  }

  async function refreshBag(options: RequestFeedbackOptions = {}) {
    await session.restore()
    if (!session.user || cartBusy.value) return
    const userId = session.user?.id
    const revision = cartRevision
    if (!cartRead || cartReadRevision !== revision) { cartReadRevision = revision; cartRead = cartApi.getCart(options) }
    const pending = cartRead
    try {
      const result = await pending
      if (session.user?.id === userId && revision === cartRevision && !cartBusy.value) { applyCart(result); return result }
    } finally { if (pending === cartRead) cartRead = undefined }
  }

  async function ensureBag() {
    if (!cartLoaded) await refreshBag({ loading: false })
  }

  function lineFor(id: string, quantity: number): OrderLine | undefined {
    const item = variants.value[id]
    const previous = bagDetails.value[id]
    if (!item && !previous) return
    const availability = item?.availability === 'available' || item?.availability === 'sold_out' ? item.availability : 'unavailable'
    return {
      id, quantity, name: item?.productName ?? previous?.name ?? '商品已失效',
      specName: item?.variantName ?? previous?.specName ?? '原规格暂不可用',
      coverImageUrl: item?.coverImageUrl ?? previous?.coverImageUrl ?? '',
      priceCents: item?.priceCents ?? previous?.priceCents ?? 0,
      priceUnavailable: item?.priceCents == null,
      availability,
    }
  }

  const bagLines = computed(() => Object.entries(bag.value).flatMap(([id, quantity]) => {
    const line = lineFor(id, quantity)
    return line ? [line] : []
  }))
  const selectedLines = computed(() => bagLines.value.filter(line => line.availability === 'available' && !excluded.value.includes(line.id)))
  const bagCount = computed(() => bagLines.value.reduce((sum, line) => sum + line.quantity, 0))
  function variantFor(id: string) { return variants.value[id] }
  const checkoutLines = computed(() => {
    if (checkoutMode.value === 'group') return (group.value?.items ?? []).map(item => ({
      id: item.memberId + ':' + item.variantId, name: item.productName, specName: item.variantName,
      priceCents: item.payableUnitPriceCents ?? 0, quantity: item.quantity,
      coverImageUrl: item.coverImageUrl ?? '', member: item.selectedByNickname,
    }))
    if (checkoutMode.value === 'direct') {
      const line = lineFor(directVariantId.value, directQuantity.value)
      return line ? [line] : []
    }
    return selectedLines.value
  })

  async function mutateCart(action: () => Promise<CartSnapshot>) {
    try {
      if (!await session.ensure() || cartBusy.value) return false
      const userId = session.user!.id
      const revision = ++cartRevision
      cartBusy.value = true
      try {
        const snapshot = await action()
        if (session.user?.id !== userId || revision !== cartRevision) return false
        applyCart(snapshot)
        return true
      } finally { if (revision === cartRevision) cartBusy.value = false }
    } catch (error) { if (!(error instanceof ApiError)) showError(error); return false }
  }

  function changeQuantity(id: string, quantity: number) {
    return quantity <= 0 ? removeItems([id]) : mutateCart(() => cartApi.setCartQuantity({ variantId: id, quantity }))
  }

  function removeItems(variantIds: string[]) {
    return mutateCart(() => cartApi.removeCartItems({ variantIds }))
  }

  async function addItems(items: AddCartItemsRequest['items'], headers?: Record<string, string>) {
    const success = await mutateCart(() => cartApi.addCartItems({ items }, headers))
    if (success) uni.showToast({ title: '已加入购物袋', icon: 'none' })
    return success
  }

  function add(id: string, quantity = 1) {
    return addItems([{ variantId: id, quantity }])
  }

  async function addProduct(productId: string, variantId: string) {
    if (addingProducts.value.includes(productId)) return
    addingProducts.value.push(productId)
    try {
      await add(variantId)
    } catch (error) { if (!(error instanceof ApiError)) showError(error) }
    finally { addingProducts.value = addingProducts.value.filter(id => id !== productId) }
  }

  async function addToGroup(variantId: string, quantity = 1) {
    try {
      if (!await session.ensure() || !group.value || groupBusy.value) return
      const currentQuantity = group.value.items.find(item => item.variantId === variantId && item.selectedByCustomerId === session.user?.id)?.quantity ?? 0
      if (await setGroupQuantity(variantId, currentQuantity + quantity)) uni.showToast({ title: '已加入本人拼单清单', icon: 'none' })
    } catch (error) { if (!(error instanceof ApiError)) showError(error) }
  }

  async function mutateGroup(action: () => Promise<GroupBuy | null>) {
    if (groupBusy.value) return
    groupBusy.value = true
    const revision = ++groupRevision
    const userId = session.user?.id
    try {
      const result = await action()
      if (revision !== groupRevision || userId !== session.user?.id) return
      group.value = result
      return result
    } finally { if (revision === groupRevision) groupBusy.value = false }
  }

  async function setGroupQuantity(variantId: string, quantity: number) {
    const groupId = group.value?.id
    if (!groupId || !group.value?.allowedActions.includes('edit_own_items')) return
    return mutateGroup(async () => {
      await groupApi.setGroupItem({ groupId, variantId, quantity })
      return groupApi.getGroup({ groupId })
    })
  }

  function toggleSelection(id: string) {
    return mutateCart(() => cartApi.setCartSelection({ variantIds: [id], selected: excluded.value.includes(id) }))
  }
  function toggleAll() {
    const eligible = bagLines.value.filter(line => line.availability === 'available')
    return mutateCart(() => cartApi.setCartSelection({ variantIds: eligible.map(line => line.id), selected: selectedLines.value.length !== eligible.length }))
  }
  async function chooseAddress() {
    try { if (await session.ensure()) uni.navigateTo({ url: '/pages/address/index' }) }
    catch (error) { if (!(error instanceof ApiError)) showError(error) }
  }
  async function beginCheckout(mode: 'bag' | 'direct' | 'group', variantId = '', quantity = 1) {
    try {
      if (!await session.ensure()) return
      if (!submission.hasPending()) {
        checkoutMode.value = mode; directVariantId.value = variantId; directQuantity.value = quantity; checkoutNote.value = ''
        submission.clear(); submittedInput = null
      }
      uni.navigateTo({ url: '/pages/checkout/index' })
    } catch (error) { if (!(error instanceof ApiError)) showError(error) }
  }

  function checkoutInput(): CheckoutRequest {
    const pending = resumingCheckout.value
    if (pending) return pending.mode === 'group' ? { mode: 'group', groupId: pending.groupId } : { mode: 'individual', addressId: pending.addressId, items: pending.items }
    if (checkoutMode.value === 'group') {
      if (!group.value) throw new Error('请先创建或加入拼单')
      return { mode: 'group', groupId: group.value.id }
    }
    if (!addressRecord.value) throw new Error('请先添加并选择收货地址')
    if (!checkoutLines.value.length) throw new Error('请先选购商品')
    return { mode: 'individual', addressId: addressRecord.value.id, items: checkoutLines.value.map(line => ({ variantId: line.id, quantity: line.quantity })) }
  }

  function finishCheckout(_order: OrderCreated) {
    if (submittedInput?.clearCart) void refreshBag({ loading: false }).catch(error => { if (!(error instanceof ApiError)) showError(error) })
    if (submittedInput?.mode === 'group') group.value = null
    directVariantId.value = ''; resumingCheckout.value = null; submittedInput = null
  }

  async function recoverPendingOrder() {
    const current = submission
    resumingCheckout.value = current.pendingBody() ?? null
    submittedInput = resumingCheckout.value
    if (resumingCheckout.value) checkoutNote.value = resumingCheckout.value.customerNote ?? ''
    const order = await current.resume()
    if (current !== submission) throw new Error('账号已切换，请重新打开结算页')
    return order
  }

  async function submitOrder(note: string, quote: CheckoutPreview | null) {
    const current = submission
    if (!resumingCheckout.value && !quote) throw new Error('请先确认订单报价')
    const body = resumingCheckout.value ?? { ...checkoutInput(), ...(checkoutMode.value === 'bag' ? { clearCart: true } : {}), customerNote: note.trim() || null, confirmation: checkoutConfirmation(quote!) }
    submittedInput = body
    try {
      const order = await current.submit(body)
      if (current !== submission) throw new Error('账号已切换，请重新打开结算页')
      return order
    } finally { if (current === submission) resumingCheckout.value = current.pendingBody() ?? null }
  }

  async function refreshGroup(id = group.value?.id) {
    if (!id || groupBusy.value) return
    const revision = ++groupRevision
    const userId = session.user?.id
    const result = await groupApi.getGroup({ groupId: id }, { loading: false })
    if (revision !== groupRevision || groupBusy.value || userId !== session.user?.id) return
    group.value = result
    return result
  }

  return {
    store, storeInfo, categories, products, addresses, selectedAddressId, addressRecord, address, group, groupBusy,
    bag, bagLines, bagCount, cartBusy, addingProducts, selectedLines, checkoutMode, checkoutLines, checkoutNote, resumingCheckout,
    loadStore, loadCategories, loadAddresses, loadProduct, refreshBag, ensureBag, refreshGroup, mutateGroup, setGroupQuantity, variantFor,
    add, addItems, addProduct, addToGroup, changeQuantity, removeItems, toggleSelection, toggleAll, chooseAddress, beginCheckout, checkoutInput, finishCheckout, submitOrder, recoverPendingOrder,
  }
})
