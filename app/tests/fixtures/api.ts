import type { Page, Route } from '@playwright/test'
import type { Profile } from '../../src/types/api/auth'
import type { StoreInfo } from '../../src/types/api/store'
import type { ProductDetail, ProductSummary } from '../../src/types/api/catalog'
import type { Address } from '../../src/types/api/address'
import type { GroupBuy } from '../../src/types/api/group'
import type { CheckoutPreview, CheckoutRequest, Order, OrderSummary } from '../../src/types/api/order'
import type { CreatePaymentResponse } from '../../src/types/api/payment'

export const apiBase = '/api/v1/app'
export const sessionKey = 'dorm-pocket:session:development:/api/v1/app'
export const sessionToken = 'fixture-opaque-session-token-for-customer-11'
export const now = new Date().toISOString()
export const expiresAt = new Date(Date.now() + 86400000).toISOString()
export const paymentExpiresAt = new Date(Date.now() + 900000).toISOString()
const etaEnd = new Date(Date.now() + 1800000).toISOString()
export const user: Profile = { id: '11', username: 'student_1', nickname: '阿眠同学', phone: null, hasPassword: true, createdAt: now }
export const store: StoreInfo = { name: '寝口袋测试店', canOrder: true, unavailableReason: null, deliveryFeeCents: 200, freeDeliveryThresholdCents: 1900, etaMinMinutes: 15, etaMaxMinutes: 30, paymentTimeoutMinutes: 15, groupRules: { minMembers: 2, maxMembers: 4, durationMinutes: 15 }, paymentScenes: ['wechat_h5'], supportContact: '校内客服', userAgreementUrl: 'https://example.com/terms', privacyPolicyUrl: 'https://example.com/privacy', accountClosureUrl: 'https://example.com/close' }
export const products: ProductDetail[] = [
  { id: '101', categoryId: '10', name: '咔滋原切薯片', description: '测试规格商品', coverImageUrl: '/static/home/sea-salt-chips.png', defaultVariantId: '1001', variants: [
    { id: '1001', name: '海盐味 · 65g', priceCents: 690, groupPriceCents: 590, availableQuantity: 20, availability: 'available' },
    { id: '1002', name: '浓郁番茄 · 65g', priceCents: 790, groupPriceCents: null, availableQuantity: 20, availability: 'available' },
    { id: '1003', name: '香辣烧烤 · 65g', priceCents: 790, groupPriceCents: 690, availableQuantity: 0, availability: 'sold_out' },
  ] },
  { id: '102', categoryId: '20', name: '浓醇可可曲奇', description: null, coverImageUrl: '/static/home/cocoa-cookies.png', defaultVariantId: '1004', variants: [{ id: '1004', name: '巧克力味 · 100g', priceCents: 890, groupPriceCents: null, availableQuantity: 20, availability: 'available' }] },
]
export const summaries: ProductSummary[] = products.map(item => ({ id: item.id, categoryId: item.categoryId, name: item.name, coverImageUrl: item.coverImageUrl, defaultVariant: item.variants[0] }))
export const initialAddresses: Address[] = [{ id: '201', buildingName: '南苑 6 栋', room: '302', recipientName: '张同学', recipientPhone: '13800000000', isDefault: true, createdAt: now, updatedAt: now }, { id: '202', buildingName: '北苑 12 栋', room: null, recipientName: '张同学', recipientPhone: '13800000000', isDefault: false, createdAt: now, updatedAt: now }]

export function result(data: unknown, code = 0, message = '操作成功') {
  return { code, success: code === 0, message, data, traceId: 'fixture-trace', timestamp: now, details: null }
}

export function savedSession(customer = user, deadline = expiresAt) {
  return JSON.stringify({ type: 'string', data: JSON.stringify({ version: 2, customer, expiresAt: deadline, sessionToken }) })
}

export function makeGroup(overrides: Partial<GroupBuy> = {}): GroupBuy {
  return { id: '501', status: 'open', version: '1', hostCustomerId: '11', isHost: true, minMembers: 2, maxMembers: 4, memberCount: 1, members: [{ customerId: '11', nickname: user.nickname, isHost: true, joinedAt: now }], items: [], deliveryAddress: { buildingName: '南苑 6 栋', room: '302', recipientName: '张同学', recipientPhone: '13800000000' }, expiresAt: paymentExpiresAt, invitationCode: 'x'.repeat(32), invitationUrl: 'https://example.com/#/pages/group/index?invitationCode=' + 'x'.repeat(32), orderId: null, money: { itemsAmountCents: 0, discountCents: 0, deliveryFeeCents: 200, totalCents: 200 }, allowedActions: ['invite', 'edit_own_items', 'cancel'], ...overrides }
}

export function makeOrder(overrides: Partial<Order> = {}): Order {
  return { id: '301', orderNo: 'ORDER-TEST-301', groupId: null, isPayer: true, lifecycleStatus: 'pending_payment', displayStatus: 'pending_payment', paymentStatus: 'unpaid', deliveryStatus: null, refundStatus: 'none', items: [{ id: '401', selectedByCustomerId: '11', selectedByNickname: '阿眠同学', variantId: '1001', productName: '咔滋原切薯片', variantName: '海盐味 · 65g', coverImageUrl: products[0].coverImageUrl, quantity: 1, unitPriceCents: 690, payableUnitPriceCents: 690, lineAmountCents: 690, lineDiscountCents: 0, linePayableCents: 690 }], money: { itemsAmountCents: 690, discountCents: 0, deliveryFeeCents: 200, totalCents: 890 }, deliveryAddress: { buildingName: '南苑 6 栋', room: '302', recipientName: '张同学', recipientPhone: '13800000000' }, receivedAmountCents: 0, refundedAmountCents: 0, customerNote: null, etaStart: now, etaEnd, paymentExpiresAt, paidAt: null, completedAt: null, closedAt: null, closeReason: null, createdAt: now, delivery: null, refunds: [], latestPaymentId: null, allowedActions: ['pay', 'cancel'], ...overrides }
}

export async function installApi(page: Page, authenticated = true, options: { customer?: Profile; smsAvailable?: boolean } = {}) {
  // 只在标签首次启动时种入会话，退出后的刷新不能重新获得令牌。
  await page.addInitScript(({ authenticated, key, saved }) => {
    if (sessionStorage.getItem('dorm-pocket:fixture-seeded')) return
    sessionStorage.setItem('dorm-pocket:fixture-seeded', '1')
    if (authenticated) localStorage.setItem(key, saved)
  }, { authenticated, key: sessionKey, saved: savedSession(options.customer) })
  type Call = { method: string; path: string; data: unknown; headers: Record<string, string> }
  const state = { authenticated, smsAvailable: options.smsAvailable ?? false, user: { ...(options.customer ?? user) }, shop: structuredClone(store), products: structuredClone(products), addresses: structuredClone(initialAddresses), cart: [] as { variantId: string; quantity: number; selected: boolean }[], orders: [] as Order[], requests: [] as Call[], writes: [] as Call[], submissions: new Map<string, string>(), group: null as GroupBuy | null }
  let challengeSequence = 0
  const payments = new Map<string, CreatePaymentResponse>()
  await page.route('**/api/v1/**', async (route: Route) => {
    const req = route.request()
    const url = new URL(req.url())
    const path = url.pathname.startsWith(apiBase) ? url.pathname.slice(apiBase.length) : url.pathname
    const method = req.method()
    const data = req.postData() ? req.postDataJSON() : null
    const call = { method, path, data, headers: req.headers() }
    state.requests.push(call)
    if (method !== 'GET') state.writes.push(call)
    const reply = (body: unknown, status = 200, code = 0, message = '操作成功') => route.fulfill({ status, contentType: 'application/json', body: JSON.stringify(result(body, code, message)) })
    if (path === '/auth/login') { state.authenticated = true; return reply({ customer: state.user, sessionToken, expiresAt }) }
    if (path === '/auth/register') return reply({ customerId: '13', username: data.username, nickname: data.nickname, phone: null, hasPassword: true, createdAt: now }, 201)
    if (path === '/auth/sms-codes') return state.smsAvailable
      ? reply({ challengeId: '00000000-0000-4000-8000-' + String(++challengeSequence).padStart(12, '0'), expiresAt: new Date(Date.now() + 300000).toISOString(), resendAfterSeconds: 60 })
      : reply(null, 503, 50302, '短信服务尚未开放')
    if (path === '/auth/password-reset' && method === 'POST') { state.authenticated = false; return reply(null) }
    if (path === '/shop') return reply(state.shop)
    if (path === '/categories') return reply([{ id: '10', name: '膨化快乐', iconUrl: '/static/home/sea-salt-chips.png' }, { id: '20', name: '饼干糕点', iconUrl: null }])
    if (path === '/products') {
      const keyword = url.searchParams.get('keyword') || ''
      const category = url.searchParams.get('categoryId')
      const items = state.products.filter(item => (!keyword || item.name.includes(keyword) || item.variants.some(variant => variant.name.includes(keyword))) && (!category || item.categoryId === category)).map(item => ({ id: item.id, categoryId: item.categoryId, name: item.name, coverImageUrl: item.coverImageUrl, defaultVariant: item.variants.find(variant => variant.id === item.defaultVariantId)! }))
      return reply({ items, total: items.length, page: Number(url.searchParams.get('page') || 1), pageSize: Number(url.searchParams.get('pageSize') || 20) })
    }
    if (/^\/products\/\d+$/.test(path)) return reply(state.products.find(item => path.endsWith('/' + item.id)))
    if (path === '/variants/batch-query') return reply(data.variantIds.map((id: string) => {
      const product = state.products.find(item => item.variants.some(variant => variant.id === id))
      const variant = product?.variants.find(item => item.id === id)
      return { variantId: id, productId: product?.id ?? null, productName: product?.name ?? null, variantName: variant?.name ?? null, coverImageUrl: product?.coverImageUrl ?? null, priceCents: variant?.priceCents ?? null, groupPriceCents: variant?.groupPriceCents ?? null, availableQuantity: variant?.availableQuantity ?? 0, availability: variant?.availability ?? 'unavailable' }
    }))
    if (path.startsWith('/group-invitations/') && method === 'GET') return reply({ hostNickname: '室友', buildingName: '南苑 6 栋', memberCount: state.group?.memberCount ?? 1, maxMembers: 4, status: 'open', expiresAt: paymentExpiresAt, canJoin: true })
    if (!state.authenticated || req.headers().authorization !== 'Bearer ' + sessionToken) return reply(null, 401, 40101, '请先登录')
    if (path === '/assistant/events' && method === 'POST') return reply(null)
    if (path === '/assistant/conversations' && method === 'GET') return reply({ items: [], page: 1, pageSize: 20, total: 0 })
    const cart = () => ({ items: state.cart.map(item => {
      const product = state.products.find(product => product.variants.some(variant => variant.id === item.variantId))
      const variant = product?.variants.find(variant => variant.id === item.variantId)
      return { ...item, productId: product?.id ?? null, productName: product?.name ?? null, variantName: variant?.name ?? null, coverImageUrl: product?.coverImageUrl ?? null, priceCents: variant?.priceCents ?? null, groupPriceCents: variant?.groupPriceCents ?? null, availableQuantity: variant?.availableQuantity ?? 0, availability: variant?.availability ?? 'unavailable' }
    }) })
    if (path === '/cart' && method === 'GET') return reply(cart())
    if (path === '/cart/items' && method === 'POST') {
      for (const item of data.items) {
        const current = state.cart.find(row => row.variantId === item.variantId)
        if (current) current.quantity += item.quantity
        else state.cart.push({ ...item, selected: true })
      }
      return reply(cart())
    }
    if (/^\/cart\/items\/\d+$/.test(path) && method === 'PUT') {
      state.cart.find(item => item.variantId === path.split('/').at(-1))!.quantity = data.quantity
      return reply(cart())
    }
    if (path === '/cart/selection' && method === 'PUT') {
      for (const item of state.cart) if (data.variantIds.includes(item.variantId)) item.selected = data.selected
      return reply(cart())
    }
    if (path === '/cart/items' && method === 'DELETE') {
      state.cart = state.cart.filter(item => !data.variantIds.includes(item.variantId))
      return reply(cart())
    }
    if (path === '/auth/logout' || path === '/account/password') { state.authenticated = false; return reply(null) }
    if (path === '/account/phone' && method === 'PUT') { state.user.phone = data.phone; return reply(state.user) }
    if (path === '/account/phone' && method === 'PATCH') { state.user.phone = data.phone; state.authenticated = false; return reply(null) }
    if (path === '/account' && method === 'PATCH') { state.user.nickname = data.nickname; return reply(state.user) }
    if (path === '/account/addresses' && method === 'GET') return reply(state.addresses)
    if (path === '/account/addresses' && method === 'POST') {
      if (data.isDefault) state.addresses.forEach(item => item.isDefault = false)
      const address = { ...data, id: '203', createdAt: now, updatedAt: now } as Address
      state.addresses.push(address)
      return reply(address, 201)
    }
    if (path.startsWith('/account/addresses/')) {
      const id = path.split('/').at(-1)
      if (method === 'DELETE') { state.addresses = state.addresses.filter(item => item.id !== id); return reply(null) }
      const address = state.addresses.find(item => item.id === id)!
      if (data.isDefault) state.addresses.forEach(item => item.isDefault = false)
      Object.assign(address, data)
      return reply(address)
    }
    function quote(body: CheckoutRequest): CheckoutPreview {
      const items = body.mode === 'individual' ? body.items.map(item => ({ ...item, selectedByCustomerId: state.user.id, selectedByNickname: state.user.nickname })) : state.group!.items
      const lines = items.map(item => {
        const product = state.products.find(product => product.variants.some(variant => variant.id === item.variantId))!
        const variant = product.variants.find(variant => variant.id === item.variantId)!
        const payableUnitPriceCents = body.mode === 'group' ? variant.groupPriceCents ?? variant.priceCents : variant.priceCents
        return { selectedByCustomerId: item.selectedByCustomerId, selectedByNickname: item.selectedByNickname, variantId: variant.id, productName: product.name, variantName: variant.name, coverImageUrl: product.coverImageUrl, quantity: item.quantity, unitPriceCents: variant.priceCents, payableUnitPriceCents, lineAmountCents: variant.priceCents * item.quantity, lineDiscountCents: (variant.priceCents - payableUnitPriceCents) * item.quantity, linePayableCents: payableUnitPriceCents * item.quantity }
      })
      const amount = lines.reduce((total, item) => total + item.lineAmountCents, 0)
      const discount = lines.reduce((total, item) => total + item.lineDiscountCents, 0)
      const fee = amount - discount >= 1900 ? 0 : 200
      const address = body.mode === 'individual' ? state.addresses.find(item => item.id === body.addressId)! : state.group!.deliveryAddress
      return { mode: body.mode, groupId: body.mode === 'group' ? body.groupId : null, groupVersion: body.mode === 'group' ? state.group!.version : null, items: lines, deliveryAddress: { buildingName: address.buildingName, room: address.room, recipientName: address.recipientName, recipientPhone: address.recipientPhone }, money: { itemsAmountCents: amount, discountCents: discount, deliveryFeeCents: fee, totalCents: amount - discount + fee }, etaStart: now, etaEnd, paymentScenes: state.shop.paymentScenes }
    }
    const created = (order: Order) => ({ orderId: order.id, orderNo: order.orderNo, lifecycleStatus: order.lifecycleStatus, totalCents: order.money.totalCents, paymentExpiresAt: order.paymentExpiresAt })
    if (path === '/checkout/quote') return reply(quote(data))
    if (path === '/orders' && method === 'POST') {
      const existing = state.orders.find(item => item.id === state.submissions.get(call.headers['idempotency-key']))
      if (existing) return reply(created(existing))
      const priced = quote(data)
      const order: Order = { id: String(301 + state.orders.length), orderNo: 'ORDER-TEST-301', groupId: priced.groupId, isPayer: true, lifecycleStatus: 'pending_payment', displayStatus: 'pending_payment', paymentStatus: 'unpaid', deliveryStatus: null, refundStatus: 'none', items: priced.items.map((item, index) => ({ ...item, id: String(400 + index) })), money: priced.money, deliveryAddress: priced.deliveryAddress, receivedAmountCents: 0, refundedAmountCents: 0, customerNote: data.customerNote ?? null, etaStart: priced.etaStart, etaEnd: priced.etaEnd, paymentExpiresAt, paidAt: null, completedAt: null, closedAt: null, closeReason: null, createdAt: now, delivery: null, refunds: [], latestPaymentId: null, allowedActions: ['pay', 'cancel'] }
      state.orders.push(order)
      state.submissions.set(call.headers['idempotency-key'], order.id)
      if (data.mode === 'individual' && data.clearCart) {
        for (const bought of data.items) {
          const row = state.cart.find(item => item.variantId === bought.variantId)
          if (row) row.quantity = Math.max(0, row.quantity - bought.quantity)
        }
        state.cart = state.cart.filter(item => item.quantity > 0)
      }
      return reply(created(order), 201)
    }
    if (path.startsWith('/orders/submissions/')) {
      const order = state.orders.find(item => item.id === state.submissions.get(path.split('/').at(-1)!))
      return reply(order ? { state: 'found', ...created(order) } : { state: 'not_found', orderId: null, orderNo: null, lifecycleStatus: null, totalCents: null, paymentExpiresAt: null })
    }
    if (path === '/orders') {
      const tab = url.searchParams.get('tab')
      const orders = state.orders.filter(item => !tab || tab === 'all' || tab === 'unpaid' && item.lifecycleStatus === 'pending_payment' || tab === 'delivering' && item.lifecycleStatus === 'processing' || tab === 'completed' && item.lifecycleStatus === 'completed' || tab === 'after_sale' && item.refundStatus !== 'none')
      const items: OrderSummary[] = orders.map(item => ({ id: item.id, orderNo: item.orderNo, groupId: item.groupId, isPayer: item.isPayer, lifecycleStatus: item.lifecycleStatus, displayStatus: item.displayStatus, paymentStatus: item.paymentStatus, deliveryStatus: item.deliveryStatus, refundStatus: item.refundStatus, totalCents: item.money.totalCents, createdAt: item.createdAt, paymentExpiresAt: item.paymentExpiresAt, allowedActions: item.allowedActions, itemCount: item.items.reduce((n, row) => n + row.quantity, 0), itemPreviews: item.items.map(row => ({ productName: row.productName, variantName: row.variantName, quantity: row.quantity, coverImageUrl: row.coverImageUrl })) }))
      return reply({ items, page: 1, pageSize: 20, total: items.length })
    }
    if (/^\/orders\/\d+\/cancel$/.test(path)) { const order = state.orders[0]; order.lifecycleStatus = 'closed'; order.displayStatus = 'closed'; order.closedAt = now; order.closeReason = data.reason; order.allowedActions = []; return reply({ orderId: order.id, lifecycleStatus: 'closed', closedAt: now, closeReason: data.reason }) }
    if (/^\/orders\/\d+\/payments$/.test(path)) {
      const order = state.orders.find(item => item.id === path.split('/')[2])!
      const paymentId = String(701 + payments.size)
      const payment: CreatePaymentResponse = { paymentId, orderId: order.id, scene: data.scene, status: 'created', amountCents: order.money.totalCents, expiresAt: paymentExpiresAt, launch: { type: 'password' } }
      payments.set(paymentId, payment)
      order.latestPaymentId = paymentId
      return reply(payment, 201)
    }
    if (/^\/payments\/\d+(\/confirm)?$/.test(path)) {
      const payment = payments.get(path.split('/')[2])!
      const order = state.orders.find(item => item.id === payment.orderId)!
      if (method === 'POST') {
        if (!/^[0-9]{6}$/.test(data.password)) return reply(null, 400, 40001, '请输入6位支付密码')
        payment.status = 'succeeded'
        Object.assign(order, { lifecycleStatus: 'processing', displayStatus: 'preparing', paymentStatus: 'paid', deliveryStatus: 'preparing', receivedAmountCents: order.money.totalCents, paidAt: now, allowedActions: ['request_refund'] })
      }
      const paid = payment.status === 'succeeded'
      return reply({ id: payment.paymentId, orderId: payment.orderId, scene: payment.scene, status: payment.status, requestedAmountCents: payment.amountCents, receivedAmountCents: paid ? payment.amountCents : null, succeededAt: paid ? now : null, expiresAt: payment.expiresAt, isAcceptedForOrder: paid, canStartNewPayment: false })
    }
    if (/^\/orders\/\d+$/.test(path)) return reply(state.orders.find(item => item.id === path.split('/').at(-1)))
    if (path === '/groups' && method === 'GET') {
      const group = state.group
      const current = group && (group.status === 'open' || group.status === 'locked') && Date.parse(group.expiresAt) > Date.now()
      const matches = group && (url.searchParams.get('scope') === 'history' ? !current : current)
      const items = matches ? [{ id: group.id, status: group.status, isHost: group.isHost, hostNickname: group.members.find(item => item.isHost)?.nickname ?? state.user.nickname, buildingName: group.deliveryAddress.buildingName, room: group.isHost ? group.deliveryAddress.room : null, minMembers: group.minMembers, maxMembers: group.maxMembers, memberCount: group.memberCount, expiresAt: group.expiresAt, createdAt: now, orderId: group.orderId, itemCount: group.items.reduce((n, item) => n + item.quantity, 0), previewImageUrls: [...new Set(group.items.flatMap(item => item.coverImageUrl ? [item.coverImageUrl] : []))].slice(0, 2), money: group.money }] : []
      return reply({ items, page: 1, pageSize: 20, total: items.length })
    }
    if (path === '/groups' && method === 'POST') {
      const address = state.addresses.find(item => item.id === data.addressId)!
      state.group = makeGroup({ id: String(Number(state.group?.id ?? '500') + 1), hostCustomerId: state.user.id, deliveryAddress: { buildingName: address.buildingName, room: address.room, recipientName: address.recipientName, recipientPhone: address.recipientPhone } })
      return reply({ groupId: state.group.id, version: state.group.version, expiresAt: state.group.expiresAt }, 201)
    }
    if (path.endsWith('/join') && path.startsWith('/group-invitations/')) return reply({ groupId: '501', version: state.group!.version, joinedAt: now })
    if (path === '/groups/' + state.group?.id + '/cancel') { state.group!.status = 'cancelled'; state.group!.allowedActions = []; return reply({ groupId: state.group!.id, status: 'cancelled', version: state.group!.version }) }
    if (path === '/groups/' + state.group?.id + '/membership') return reply(null)
    if (/^\/groups\/\d+\/items\//.test(path)) {
      const variantId = path.split('/').at(-1)!
      const product = state.products.find(item => item.variants.some(variant => variant.id === variantId))!
      const variant = product.variants.find(item => item.id === variantId)!
      const group = state.group!
      group.items = group.items.filter(item => item.variantId !== variantId || item.selectedByCustomerId !== state.user.id)
      if (data.quantity) group.items.push({ memberId: '601', variantId, selectedByCustomerId: state.user.id, selectedByNickname: state.user.nickname, productName: product.name, variantName: variant.name, coverImageUrl: product.coverImageUrl, quantity: data.quantity, unitPriceCents: variant.priceCents, payableUnitPriceCents: variant.groupPriceCents ?? variant.priceCents, availableQuantity: variant.availableQuantity, availability: variant.availability })
      const amount = group.items.reduce((n, item) => n + item.unitPriceCents! * item.quantity, 0)
      const payable = group.items.reduce((n, item) => n + item.payableUnitPriceCents! * item.quantity, 0)
      group.money = { itemsAmountCents: amount, discountCents: amount - payable, deliveryFeeCents: 200, totalCents: payable + 200 }
      group.version = String(Number(group.version) + 1)
      return reply({ groupId: group.id, version: group.version, variantId, quantity: data.quantity })
    }
    if (path === '/groups/' + state.group?.id) return reply(state.group)
    return reply(null, 404, 40401, '未知测试接口：' + path)
  })
  return state
}
