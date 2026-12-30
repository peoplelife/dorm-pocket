import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { getAssistantConversations, getAssistantMessages, sendAssistantEvent, streamAssistantMessage } from '../api/assistant.ts'
import { batchQueryVariants } from '../api/catalog.ts'
import { ApiError, showError } from '../api/request.ts'
import { useSessionStore } from './session.ts'
import { useShopStore } from './shop.ts'
import type { AssistantConversation, AssistantEvent, AssistantEventName, AssistantRecommendation } from '@/types/api/assistant'
import type { CartSnapshot } from '@/types/api/cart'
import type { VariantStatus } from '@/types/api/catalog'

type RecommendationState = 'streaming' | 'ready' | 'adding' | 'stale' | 'consumed'
interface ChatMessage {
  messageId: string
  role: 'user' | 'assistant'
  text: string
  recommendation: AssistantRecommendation | null
  state: RecommendationState
}

// 不依赖浏览器 crypto，原生与非安全上下文 H5 也能生成事件关联 UUID。
function uuid() {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, character => {
    const value = Math.floor(Math.random() * 16)
    return (character === 'x' ? value : (value & 3) | 8).toString(16)
  })
}

function baseUnchanged(recommendation: AssistantRecommendation, cart: CartSnapshot) {
  if (recommendation.mode !== 'top_up') return true
  if (cart.items.length !== recommendation.baseCartItems.length) return false
  const baseline = new Map(recommendation.baseCartItems.map(item => [item.variantId, item]))
  let amount = 0
  for (const item of cart.items) {
    const previous = baseline.get(item.variantId)
    if (!previous || previous.quantity !== item.quantity || previous.selected !== item.selected) return false
    if (item.selected) {
      if (item.availability !== 'available' || item.priceCents === null || item.availableQuantity < item.quantity) return false
      amount += item.priceCents * item.quantity
    }
  }
  return amount === recommendation.baseItemsAmountCents
}

function variantsUnchanged(recommendation: AssistantRecommendation, cart: CartSnapshot, variants: VariantStatus[]) {
  return recommendation.items.every(item => {
    const current = variants.find(variant => variant.variantId === item.variantId)
    const existing = cart.items.find(row => row.variantId === item.variantId)?.quantity ?? 0
    return current?.availability === 'available' && current.productId === item.productId &&
      current.priceCents === item.unitPriceCents && current.availableQuantity >= existing + item.quantity
  })
}

export const useAssistantChatStore = defineStore('assistant-chat', () => {
  const session = useSessionStore()
  const shop = useShopStore()
  const conversationId = ref<string | null>(null)
  const expiresAt = ref<string | null>(null)
  const messages = ref<ChatMessage[]>([])
  const draft = ref('')
  const sending = ref(false)
  const adding = ref(false)
  const statusText = ref('')
  const conversations = ref<AssistantConversation[]>([])
  const loadingConversations = ref(false)
  const loadingHistory = ref(false)
  const conversationsTotal = ref(0)
  const messagesTotal = ref(0)
  const hasEarlierMessages = computed(() => messages.value.length < messagesTotal.value)
  const hasMoreConversations = computed(() => conversations.value.length < conversationsTotal.value)
  let initialized = false
  let conversationsPage = 0
  let messagesPage = 0
  let abortStream: (() => void) | undefined
  let generation = 0

  function clearCurrent() {
    ++generation
    abortStream?.(); abortStream = undefined
    conversationId.value = null; expiresAt.value = null
    messages.value = []; draft.value = ''; sending.value = false; adding.value = false
    statusText.value = ''; messagesTotal.value = 0; messagesPage = 0
    loadingHistory.value = false; loadingConversations.value = false
  }
  function reset() {
    clearCurrent()
    initialized = false; conversationsPage = 0
    conversations.value = []; conversationsTotal.value = 0
  }
  watch(() => session.user?.id, reset, { flush: 'sync' })
  const current = (customerId: string, version: number) => session.user?.id === customerId && generation === version

  async function ensureCurrent() {
    const customerId = session.user?.id, version = generation
    if (!await session.ensure() || !customerId || !current(customerId, version)) return
    return { customerId, version }
  }

  async function track(eventName: AssistantEventName, context: Partial<Pick<AssistantEvent, 'messageId' | 'source' | 'productId' | 'variantId'>> = {}) {
    const customerId = session.user?.id, version = generation, id = conversationId.value
    if (!customerId) return
    // restore 只同步检查本地截止时间；先完成检查再取凭证发送，避免重置后补发旧事件。
    void session.restore()
    if (!current(customerId, version)) return
    try {
      await sendAssistantEvent({ eventId: uuid(), eventName, occurredAt: new Date().toISOString(), conversationId: id,
        messageId: context.messageId ?? null, source: context.source ?? null, productId: context.productId ?? null, variantId: context.variantId ?? null })
    } catch { /* 事件失败不重发，不阻断用户操作。 */ }
  }

  async function send() {
    const text = draft.value.trim()
    if (sending.value || loadingHistory.value || loadingConversations.value || adding.value || !text) return
    if (text.length > 500) { showError(new Error('问题最多输入500字')); return }
    const identity = await ensureCurrent()
    if (!identity) return
    if (sending.value || loadingHistory.value || loadingConversations.value || adding.value) return
    const { customerId, version } = identity
    sending.value = true
    initialized = true
    statusText.value = '正在为你挑选零食…'
    const questionId = uuid()
    let replyId: string | undefined
    let completed = false
    messages.value.push({ messageId: questionId, role: 'user', text, recommendation: null, state: 'ready' })
    void track('assistant_message_submit')
    try {
      const task = streamAssistantMessage({ conversationId: conversationId.value, text }, event => {
        if (!current(customerId, version)) return
        if (event.event === 'start') {
          replyId = event.data.messageId
          messages.value.push({ messageId: replyId, role: 'assistant', text: '', recommendation: null, state: 'streaming' })
        } else if (event.event === 'status') statusText.value = event.data.text
        else if (event.event === 'delta') {
          const message = messages.value.find(item => item.messageId === replyId)
          if (message) message.text += event.data.text
          statusText.value = ''
        } else if (event.event === 'done') {
          const response = event.data
          const message = messages.value.find(item => item.messageId === replyId)
          if (message) Object.assign(message, { messageId: response.messageId, text: response.text, recommendation: response.recommendation, state: 'ready' })
          conversationId.value = response.conversationId; expiresAt.value = response.expiresAt
          messagesTotal.value += 2
          const previous = conversations.value.find(item => item.conversationId === response.conversationId)
          const now = new Date().toISOString()
          conversations.value = [{ conversationId: response.conversationId, title: previous?.title ?? text.slice(0, 40), createdAt: previous?.createdAt ?? now, updatedAt: now }, ...conversations.value.filter(item => item.conversationId !== response.conversationId)]
          if (!previous) ++conversationsTotal.value
          if (draft.value.trim() === text) draft.value = ''
          completed = true; statusText.value = ''
        }
      })
      abortStream = task.abort
      await task.promise
    } catch (error) {
      if (current(customerId, version)) {
        if (error instanceof ApiError && error.code === 40401 && conversationId.value) {
          const question = draft.value
          clearCurrent(); draft.value = question
          return
        }
        // 失败不保留未完成轮次；草稿由用户再次确认发送。
        if (!completed) messages.value = messages.value.filter(message => message.messageId !== questionId && message.messageId !== replyId)
        if (!(error instanceof ApiError)) showError(error)
      }
    } finally { if (current(customerId, version)) { sending.value = false; statusText.value = ''; abortStream = undefined } }
  }

  function newConversation() {
    if (sending.value || loadingHistory.value || adding.value) return
    void track('assistant_conversation_clear')
    clearCurrent()
    initialized = true
  }

  async function loadConversations(refresh = false) {
    if (!session.user || loadingConversations.value) return false
    const customerId = session.user.id, version = generation
    loadingConversations.value = true
    try {
      const result = await getAssistantConversations({ page: refresh ? 1 : conversationsPage + 1, pageSize: 20 })
      if (!current(customerId, version)) return false
      conversations.value = refresh ? result.items : [...conversations.value, ...result.items.filter(item => !conversations.value.some(existing => existing.conversationId === item.conversationId))]
      conversationsPage = result.page; conversationsTotal.value = result.total
      return true
    } catch (error) { if (current(customerId, version) && !(error instanceof ApiError)) showError(error); return false }
    finally { if (current(customerId, version)) loadingConversations.value = false }
  }

  async function loadConversation(id: string) {
    if (!session.user || sending.value || loadingHistory.value || adding.value) return
    const customerId = session.user.id, version = generation
    loadingHistory.value = true
    try {
      const result = await getAssistantMessages(id, { page: 1, pageSize: 30 })
      if (!current(customerId, version)) return
      conversationId.value = result.conversationId; expiresAt.value = null
      messages.value = result.items.map(item => ({ ...item, state: 'ready' }))
      messagesPage = result.page; messagesTotal.value = result.total
      initialized = true
    } catch (error) { if (current(customerId, version) && !(error instanceof ApiError)) showError(error) }
    finally { if (current(customerId, version)) loadingHistory.value = false }
  }

  async function restoreLatest() {
    if (initialized || !session.user) return
    initialized = true
    if (!await loadConversations(true)) { initialized = false; return }
    const latest = conversations.value[0]
    if (latest) await loadConversation(latest.conversationId)
  }

  async function loadEarlierMessages() {
    if (!session.user || !conversationId.value || loadingHistory.value || sending.value || !hasEarlierMessages.value) return
    const customerId = session.user.id, version = generation
    loadingHistory.value = true
    try {
      const result = await getAssistantMessages(conversationId.value, { page: messagesPage + 1, pageSize: 30 })
      if (!current(customerId, version)) return
      messages.value = [...result.items.filter(item => !messages.value.some(existing => existing.messageId === item.messageId)).map(item => ({ ...item, state: 'ready' as const })), ...messages.value]
      messagesPage = result.page; messagesTotal.value = result.total
    } catch (error) { if (current(customerId, version) && !(error instanceof ApiError)) showError(error) }
    finally { if (current(customerId, version)) loadingHistory.value = false }
  }

  async function addRecommendation(messageId: string, variantId?: string) {
    const message = messages.value.find(item => item.role === 'assistant' && item.messageId === messageId)
    const recommendation = message?.recommendation
    if (!message || !recommendation || message.state !== 'ready' || sending.value || loadingHistory.value || adding.value) return false
    const items = recommendation.items.filter(item => !variantId || item.variantId === variantId).map(item => ({ variantId: item.variantId, quantity: item.quantity }))
    if (!items.length) return false
    const identity = await ensureCurrent()
    if (!identity) return false
    if (sending.value || loadingHistory.value || adding.value || message.state !== 'ready') return false
    const { customerId, version } = identity
    const id = conversationId.value
    if (!id) return false
    adding.value = true; message.state = 'adding'
    try {
      const cart = await shop.refreshBag()
      if (!current(customerId, version) || !cart) return false
      let valid = baseUnchanged(recommendation, cart)
      if (valid) {
        const variants = await batchQueryVariants({ variantIds: recommendation.items.map(item => item.variantId) })
        if (!current(customerId, version)) return false
        valid = variantsUnchanged(recommendation, cart, variants)
      }
      if (!valid) {
        message.state = 'stale'
        showError(new Error('商品或购物袋已变化，请重新提问获取推荐'))
        return false
      }
      const success = await shop.addItems(items, { 'X-Assistant-Conversation-Id': id, 'X-Assistant-Message-Id': messageId, 'X-Assistant-Action': variantId ? 'single' : 'group' })
      if (!current(customerId, version)) return false
      if (success) message.state = recommendation.mode === 'top_up' ? 'consumed' : 'ready'
      return success
    } catch (error) { if (current(customerId, version) && !(error instanceof ApiError)) showError(error); return false }
    finally {
      if (current(customerId, version)) {
        adding.value = false
        if (message.state === 'adding') message.state = 'ready'
      }
    }
  }

  return { conversationId, expiresAt, messages, draft, sending, adding, statusText, conversations, loadingConversations, loadingHistory,
    hasEarlierMessages, hasMoreConversations, send, newConversation, restoreLatest, loadConversations, loadConversation, loadEarlierMessages, addRecommendation, track }
})
