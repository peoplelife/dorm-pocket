import assert from 'node:assert/strict'
import test from 'node:test'
import { register } from 'node:module'
import { createPinia, setActivePinia } from 'pinia'

register(new URL('./fixtures/source-loader.mjs', import.meta.url))

const conversationId = '11111111-1111-4111-8111-111111111111'
const messageId = '22222222-2222-4222-8222-222222222222'
const envelope = data => ({ code: 0, success: true, message: '操作成功', data, traceId: 'trace-assistant', timestamp: new Date().toISOString(), details: null })
const line = (variantId, quantity = 1, selected = true, priceCents = 500) => ({ variantId, quantity, selected, productId: '101', productName: '测试商品', variantName: variantId, coverImageUrl: '', priceCents, groupPriceCents: null, availableQuantity: 20, availability: 'available' })
const recommendation = (mode = 'recommend') => ({ mode, budgetCents: null, budgetBasis: null, items: [
  { productId: '101', variantId: '1001', productName: '真实薯片', variantName: '海盐味', coverImageUrl: '', quantity: 2, unitPriceCents: 500, lineAmountCents: 1000, availableQuantity: 20, reason: '咸口' },
  { productId: '102', variantId: '1002', productName: '真实曲奇', variantName: '可可味', coverImageUrl: '', quantity: 1, unitPriceCents: 500, lineAmountCents: 500, availableQuantity: 20, reason: '甜口' },
], baseCartItems: mode === 'top_up' ? [{ variantId: '1003', quantity: 1, selected: true }, { variantId: '1004', quantity: 1, selected: false }] : [], baseItemsAmountCents: mode === 'top_up' ? 500 : 0, addedItemsAmountCents: 1500, estimatedItemsAmountCents: mode === 'top_up' ? 2000 : 1500, estimatedDeliveryFeeCents: 0, estimatedTotalCents: mode === 'top_up' ? 2000 : 1500, freeDeliveryThresholdCents: 1900, remainingForFreeDeliveryCents: 0 })
const reply = rec => ({ conversationId, messageId, expiresAt: new Date(Date.now() + 1800000).toISOString(), replyType: rec ? 'recommendation' : 'information', text: '已为你查询当前商品', recommendation: rec ?? null })

async function setup(rec = recommendation()) {
  const calls = [], toasts = [], pending = []
  let deferMessages = false, failAdd = false, failEvents = false, expiredConversation = false, streamFailure = false
  let emit, aborted = 0
  let conversations = [], history = []
  let variantChanges = {}
  let cart = rec.mode === 'top_up' ? [line('1003'), line('1004', 1, false)] : []
  const page = { route: 'pages/category/index' }
  globalThis.getCurrentPages = () => [page]
  globalThis.uni = {
    getStorageSync: () => ({ version: 2, customer: { id: '11', username: 'test', nickname: '测试同学', phone: null, hasPassword: true, createdAt: new Date().toISOString() }, expiresAt: new Date(Date.now() + 86400000).toISOString(), sessionToken: 'test-token' }),
    removeStorageSync() {}, setStorageSync() {}, showLoading() {}, hideLoading() {}, navigateTo() {}, showToast: options => toasts.push(options.title),
    request(options) {
      const path = options.url.replace('/api/v1/app', '').split('?')[0]
      calls.push({ path, ...options })
      const success = data => options.success({ statusCode: 200, data: envelope(data), header: {} })
      if (path === '/assistant/messages/stream') {
        let headers, chunk
        emit = (event, data) => chunk({ data: new TextEncoder().encode(`event: ${event}\ndata: ${JSON.stringify(data)}\n\n`) })
        const finish = () => {
          if (streamFailure) emit('error', { code: 50301, message: '助手暂时不可用' })
          else emit('done', reply(rec))
          options.success({ statusCode: 200, data: '', header: { 'content-type': 'text/event-stream' } })
        }
        queueMicrotask(() => {
          if (expiredConversation) { options.success({ statusCode: 404, data: { ...envelope(null), success: false, code: 40401, message: '会话不存在' }, header: {} }); return }
          headers({ statusCode: 200 })
          emit('start', { conversationId, messageId })
          emit('delta', { text: '正在查询' })
          if (deferMessages) pending.push(finish); else finish()
        })
        return { onHeadersReceived(callback) { headers = callback }, onChunkReceived(callback) { chunk = callback }, abort() { aborted++; options.fail({ errMsg: 'request:fail abort' }) } }
      }
      if (path === '/assistant/events') { if (failEvents) options.fail({ errMsg: 'request:fail network' }); else success(null); return }
      if (path === '/assistant/conversations') { success({ items: conversations, page: 1, pageSize: 20, total: conversations.length }); return }
      if (path.endsWith('/messages')) {
        const page = Number(new URL(options.url, 'http://localhost').searchParams.get('page') ?? 1)
        success({ conversationId, items: history[page - 1] ?? [], page, pageSize: 30, total: history.flat().length }); return
      }
      if (path.startsWith('/assistant/conversations/')) { success(null); return }
      if (path === '/cart') { success({ items: structuredClone(cart) }); return }
      if (path === '/variants/batch-query') { success(options.data.variantIds.map(id => ({ ...line(id), productId: rec.items.find(item => item.variantId === id)?.productId ?? '101', ...variantChanges[id] }))); return }
      if (path === '/cart/items') {
        if (failAdd) { options.fail({ errMsg: 'request:fail network' }); return }
        for (const item of options.data.items) { const row = cart.find(row => row.variantId === item.variantId); if (row) row.quantity += item.quantity; else cart.push(line(item.variantId, item.quantity)) }
        success({ items: structuredClone(cart) }); return
      }
      throw new Error('Unexpected request: ' + path)
    },
  }
  setActivePinia(createPinia())
  const { useAssistantChatStore } = await import('../src/stores/assistant-chat.ts')
  const { useSessionStore } = await import('../src/stores/session.ts')
  const chat = useAssistantChatStore(), session = useSessionStore()
  return { chat, session, calls, toasts, pending, rec, emit: (...args) => emit(...args), get aborted() { return aborted }, set streamFailure(value) { streamFailure = value }, set history(value) { history = value }, set conversations(value) { conversations = value }, set defer(value) { deferMessages = value }, set failAdd(value) { failAdd = value }, set failEvents(value) { failEvents = value }, set expired(value) { expiredConversation = value }, set variants(value) { variantChanges = value }, set cart(value) { cart = value } }
}

test('late assistant success cannot repopulate chat after account change; failed draft is retained', async () => {
  const state = await setup()
  state.defer = true
  state.chat.draft = '想吃咸口零食'
  const sending = state.chat.send()
  await new Promise(resolve => setImmediate(resolve))
  assert.equal(state.chat.sending, true)
  state.session.user = { ...state.session.user, id: '12' }
  state.pending[0]()
  await sending
  assert.equal(state.chat.messages.length, 0)
  assert.equal(state.chat.conversationId, null)
  assert.equal(state.chat.sending, false)
})

test('group add uses one CA02 request for only new items and accepts success after snapshot application', async () => {
  const state = await setup()
  state.chat.draft = '推荐两种零食'
  await state.chat.send()
  assert.equal(state.calls.find(call => call.path === '/assistant/messages/stream').timeout, 32000)
  const message = state.chat.messages.find(item => item.role === 'assistant')
  await state.chat.addRecommendation(message.messageId)
  const writes = state.calls.filter(call => call.path === '/cart/items')
  assert.equal(writes.length, 1)
  assert.deepEqual(writes[0].data, { items: [{ variantId: '1001', quantity: 2 }, { variantId: '1002', quantity: 1 }] })
  assert.equal(writes[0].header['X-Assistant-Action'], 'group')
  assert.equal(writes[0].header['X-Assistant-Message-Id'], messageId)
  assert.equal(message.state, 'ready')
  const { useShopStore } = await import('../src/stores/shop.ts')
  assert.equal(useShopStore().bag['1001'], 2)
  state.failAdd = true
  await state.chat.addRecommendation(message.messageId)
  assert.equal(message.state, 'ready')
  assert.equal(useShopStore().bag['1001'], 2)
  assert.equal(state.toasts.filter(title => title === '已加入购物袋').length, 1)
  state.failAdd = false
  await state.chat.addRecommendation(message.messageId, '1001')
  assert.equal(useShopStore().bag['1001'], 4)
  assert.equal(message.state, 'ready')
})

test('top up rejects a changed unselected base item and marks the whole group stale', async () => {
  const state = await setup(recommendation('top_up'))
  state.chat.draft = '帮我凑免配送'
  await state.chat.send()
  const message = state.chat.messages.find(item => item.role === 'assistant')
  state.cart = [line('1003'), line('1004', 2, false)]
  await state.chat.addRecommendation(message.messageId, '1001')
  assert.equal(message.state, 'stale')
  assert.equal(state.calls.filter(call => call.path === '/cart/items').length, 0)
})

test('top up single success consumes all actions; event failure is silent and logout emits no old events', async () => {
  const state = await setup(recommendation('top_up'))
  state.chat.draft = '帮我凑免配送'
  await state.chat.send()
  const message = state.chat.messages.find(item => item.role === 'assistant')
  await state.chat.addRecommendation(message.messageId, '1001')
  assert.equal(message.state, 'consumed')
  await state.chat.addRecommendation(message.messageId)
  assert.equal(state.calls.filter(call => call.path === '/cart/items').length, 1)
  state.failEvents = true
  const before = state.toasts.length
  await state.chat.track('assistant_cart_open')
  assert.equal(state.toasts.length, before)
  const events = state.calls.filter(call => call.path === '/assistant/events')
  assert.deepEqual(Object.keys(events.at(-1).data).sort(), ['eventId', 'eventName', 'occurredAt', 'conversationId', 'messageId', 'source', 'productId', 'variantId'].sort())
  state.session.user = null
  await state.chat.track('assistant_cart_open', { messageId })
  assert.equal(state.calls.filter(call => call.path === '/assistant/events').length, events.length)
})

test('expired conversation clears its context and keeps the question for an explicit new send', async () => {
  const state = await setup()
  state.chat.draft = '推荐咸口'
  await state.chat.send()
  state.expired = true
  state.chat.draft = '换个口味'
  await state.chat.send()
  assert.equal(state.chat.conversationId, null)
  assert.equal(state.chat.messages.length, 0)
  assert.equal(state.chat.draft, '换个口味')
  assert.equal(state.chat.sending, false)
})

test('account change while ensure is resolving cannot send the previous customer draft or clear their conversation', async () => {
  const state = await setup()
  state.chat.draft = '旧账号的偏好'
  const sending = state.chat.send()
  state.session.user = { ...state.session.user, id: '12' }
  await sending
  assert.equal(state.calls.filter(call => call.path === '/assistant/messages/stream').length, 0)
  state.chat.draft = '新账号的问题'
  await state.chat.send()
  const clearing = state.chat.newConversation()
  state.session.user = { ...state.session.user, id: '13' }
  await clearing
  assert.equal(state.calls.filter(call => call.method === 'DELETE').length, 0)
})

test('text arrives before done, final content is authoritative and only done enables recommendation actions', async () => {
  const state = await setup()
  state.defer = true; state.chat.draft = '夜宵吃什么'
  const sending = state.chat.send()
  await new Promise(resolve => setImmediate(resolve))
  const message = state.chat.messages.find(item => item.role === 'assistant')
  assert.equal(message.text, '正在查询')
  assert.equal(message.recommendation, null)
  assert.equal(await state.chat.addRecommendation(message.messageId), false)
  state.emit('delta', { text: '零食' })
  assert.equal(message.text, '正在查询零食')
  state.pending[0](); await sending
  assert.equal(message.text, reply().text)
  assert.deepEqual(message.recommendation.items, state.rec.items)
  assert.equal(state.chat.conversationId, conversationId)
})

test('failed stream removes its partial round and the next question can succeed; account change aborts transport', async () => {
  const state = await setup()
  state.streamFailure = true; state.chat.draft = '先失败'
  await state.chat.send()
  assert.equal(state.chat.messages.length, 0)
  assert.equal(state.chat.sending, false)
  assert.equal(state.chat.draft, '先失败')
  state.streamFailure = false; state.chat.draft = '再问一次'
  await state.chat.send()
  assert.equal(state.chat.messages.length, 2)
  state.defer = true; state.chat.draft = '换号前'
  const sending = state.chat.send()
  await new Promise(resolve => setImmediate(resolve))
  const before = state.aborted
  state.session.user = { ...state.session.user, id: '12' }
  await sending
  assert.equal(state.aborted, before + 1)
  assert.equal(state.chat.messages.length, 0)
})

test('first open restores latest history, earlier pages prepend and new conversation keeps the old server history', async () => {
  const state = await setup()
  state.conversations = [{ conversationId, title: '之前的问题', createdAt: '2026-12-29T00:00:00Z', updatedAt: '2026-12-29T01:00:00Z' }]
  const latest = Array.from({ length: 30 }, (_, index) => ({ messageId: 'history-' + index, role: index % 2 ? 'assistant' : 'user', text: '历史' + index, createdAt: '2026-12-29T00:00:00Z', replyType: null, recommendation: null }))
  state.history = [latest, [{ ...latest[0], messageId: 'earliest', text: '更早的问题' }]]
  await state.chat.restoreLatest()
  assert.equal(state.chat.conversationId, conversationId)
  assert.equal(state.chat.messages.length, 30)
  await state.chat.loadEarlierMessages()
  assert.equal(state.chat.messages[0].text, '更早的问题')
  await state.chat.newConversation()
  await state.chat.restoreLatest()
  assert.equal(state.chat.messages.length, 0)
  assert.equal(state.chat.conversationId, null)
  assert.equal(state.calls.filter(call => call.method === 'DELETE').length, 0)
  assert.equal(state.chat.conversations.length, 1)
})

test('changed price or an unavailable sibling invalidates the whole recommendation before a single add', async () => {
  for (const changes of [{ priceCents: 501 }, { availability: 'sold_out', availableQuantity: 0 }]) {
    const state = await setup()
    state.chat.draft = '推荐零食'
    await state.chat.send()
    const message = state.chat.messages.find(item => item.role === 'assistant')
    state.variants = { '1002': changes }
    await state.chat.addRecommendation(message.messageId, '1001')
    assert.equal(message.state, 'stale')
    assert.equal(state.calls.filter(call => call.path === '/cart/items').length, 0)
  }
})
