import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { batchQueryVariants, getCategories, getProduct } from '@/api/catalog'
import { getStore } from '@/api/store'
import { getAddresses } from '@/api/address'
import * as groupApi from '@/api/group'
import { ApiError, showError } from '@/api/request'
import type { RequestFeedbackOptions } from '@/api/request'
import { OrderSubmission } from '@/api/order-submission'
import { useSessionStore } from './session'
import type { OrderLine } from '@/types/shop'
import type { Category, ProductDetail, VariantStatus } from '@/types/api/catalog'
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
    bag.value = {}; bagDetails.value = {}; excluded.value = []; addresses.value = []; selectedAddressId.value = ''
    group.value = null; directVariantId.value = ''; directQuantity.value = 1; checkoutMode.value = 'bag'
    groupBusy.value = false; ++groupRevision
    checkoutNote.value = ''; submittedInput = null
    submission = new OrderSubmission(session.user?.id)
    resumingCheckout.value = null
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

  async function refreshBag() {
    const ids = Object.keys(bag.value)
    if (!ids.length) return
    const userId = session.user?.id
    try {
      const results = await batchQueryVariants({ variantIds: ids })
      if (session.user?.id !== userId) return
      for (const item of results) variants.value[item.variantId] = item
    } catch (error) {
      // 校验失败时禁止拿旧库存继续结算，条目保留供移除。
      if (session.user?.id === userId) for (const id of ids) delete variants.value[id]
      throw error
    }
  }

  function lineFor(id: string, quantity: number): OrderLine | undefined {
    const item = variants.value[id]
    const previous = bagDetails.value[id]
    if (!item && !previous) return
    const availability = item?.availability === 'available' || item?.availability === 'sold_out' ? item.availability : 'unavailable'
    return {
      id, quantity, name: item?.productName ?? previous?.name ?? '',
      specName: item?.variantName ?? previous?.specName ?? '',
      coverImageUrl: item?.coverImageUrl ?? previous?.coverImageUrl ?? '',
      priceCents: item?.priceCents ?? previous?.priceCents ?? 0,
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

  function changeQuantity(id: string, quantity: number) {
    if (!Number.isInteger(quantity) || quantity > 99) return false
    if (quantity <= 0) {
      delete bag.value[id]; delete bagDetails.value[id]
      excluded.value = excluded.value.filter(key => key !== id)
    } else {
      const variant = variants.value[id]
      if (!variant || variant.availability !== 'available' || quantity > variant.availableQuantity) return false
      if (!bag.value[id] && Object.keys(bag.value).length >= 100) return false
      const line = lineFor(id, quantity)
      if (!line) return false
      bagDetails.value[id] = line
      bag.value[id] = quantity
    }
    return true
  }

  async function add(id: string, quantity = 1) {
    try {
      if (!await session.ensure()) return
      const added = changeQuantity(id, (bag.value[id] ?? 0) + quantity)
      uni.showToast({ title: added ? '已加入购物袋' : '商品不可售或数量超限', icon: 'none' })
    } catch (error) { if (!(error instanceof ApiError)) showError(error) }
  }

  async function addProduct(productId: string, variantId: string) {
    if (addingProducts.value.includes(productId)) return
    addingProducts.value.push(productId)
    try {
      if (!await session.ensure()) return
      const userId = session.user?.id
      const product = await loadProduct(productId)
      if (session.user?.id !== userId) return
      if (!product.variants.some(item => item.id === variantId)) {
        uni.showToast({ title: '商品不可售或数量超限', icon: 'none' }); return
      }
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
    excluded.value = excluded.value.includes(id) ? excluded.value.filter(key => key !== id) : [...excluded.value, id]
  }
  function toggleAll() {
    const eligible = bagLines.value.filter(line => line.availability === 'available')
    excluded.value = selectedLines.value.length === eligible.length ? eligible.map(line => line.id) : []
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
    if (submittedInput?.mode === 'individual' && checkoutMode.value === 'bag') {
      for (const line of submittedInput.items) {
        if (bag.value[line.variantId]) changeQuantity(line.variantId, Math.max(0, bag.value[line.variantId] - line.quantity))
      }
    }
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
    const body = resumingCheckout.value ?? { ...checkoutInput(), customerNote: note.trim() || null, confirmation: checkoutConfirmation(quote!) }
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
    bag, bagLines, bagCount, addingProducts, selectedLines, checkoutMode, checkoutLines, checkoutNote, resumingCheckout,
    loadStore, loadCategories, loadAddresses, loadProduct, refreshBag, refreshGroup, mutateGroup, setGroupQuantity, variantFor,
    add, addProduct, addToGroup, changeQuantity, toggleSelection, toggleAll, chooseAddress, beginCheckout, checkoutInput, finishCheckout, submitOrder, recoverPendingOrder,
  }
})
