<script setup lang="ts">
import { computed, getCurrentInstance, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useAssistantChatStore } from '@/stores/assistant-chat'
import { formatMoney } from '@/utils/money'
import { openPage, openTab } from '@/utils/navigation'
import type { AssistantRecommendationItem } from '@/types/api/assistant'
import BottomSheet from './BottomSheet.vue'
import UiButton from './UiButton.vue'
import UiInput from './UiInput.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()
const chat = useAssistantChatStore()
const questions = ['夜宵吃什么', '二十元以内咸口零食', '帮我凑免配送']
const busy = computed(() => chat.sending || chat.loadingHistory || chat.loadingConversations || chat.adding)
const instance = getCurrentInstance()
const historyOpen = ref(false)
const scrollTarget = ref('')
const endRevision = ref(0)
const followBottom = ref(true)
let chatHeight = 0
let lastScrollTop = 0
let loadingEarlier = false

function measureChat() {
  void nextTick(() => {
    if (!instance?.proxy || !props.open) return
    uni.createSelectorQuery().in(instance.proxy).select('.assistant-chat').boundingClientRect(result => {
      const box = Array.isArray(result) ? result[0] : result
      chatHeight = box?.height ?? 0
    }).exec()
  })
}
function onScroll(event: { detail: { scrollTop: number; scrollHeight: number } }) {
  const { scrollTop, scrollHeight } = event.detail
  if (scrollHeight - scrollTop - chatHeight <= 64) followBottom.value = true
  else if (scrollTop < lastScrollTop - 2) followBottom.value = false
  lastScrollTop = scrollTop
}
async function scrollToBottom() {
  if (!props.open || historyOpen.value || !followBottom.value || loadingEarlier) return
  ++endRevision.value
  await nextTick()
  scrollTarget.value = 'assistant-chat-end-' + endRevision.value
}
watch(() => [chat.messages.length, chat.messages.at(-1)?.text, chat.messages.at(-1)?.recommendation, chat.statusText], () => { void scrollToBottom() }, { flush: 'post' })
watch(() => chat.sending, sending => { if (sending) { followBottom.value = true; historyOpen.value = false; void scrollToBottom() } })
watch(() => chat.conversationId, () => { followBottom.value = true; void scrollToBottom() })
async function toggleHistory() {
  historyOpen.value = !historyOpen.value
  if (historyOpen.value) await chat.loadConversations(true)
  else { measureChat(); void scrollToBottom() }
}
async function selectConversation(id: string) {
  await chat.loadConversation(id)
  if (chat.conversationId !== id) return
  historyOpen.value = false; followBottom.value = true
  measureChat(); void scrollToBottom()
}
function newConversation() {
  chat.newConversation()
  historyOpen.value = false; followBottom.value = true
  measureChat()
}
async function loadEarlier() {
  const firstId = chat.messages[0]?.messageId
  loadingEarlier = true; followBottom.value = false
  scrollTarget.value = ''
  await chat.loadEarlierMessages()
  await nextTick()
  if (firstId) scrollTarget.value = 'assistant-message-' + firstId
  loadingEarlier = false
}
const budgetLabels = { items: '商品预算', additional_items: '新增商品预算', estimated_total: '含配送预算' }
function openProduct(item: AssistantRecommendationItem, messageId: string) {
  void chat.track('assistant_product_open', { messageId, productId: item.productId, variantId: item.variantId })
  emit('close')
  openPage('product/index?id=' + encodeURIComponent(item.productId))
}
function openCart(messageId: string) {
  void chat.track('assistant_cart_open', { messageId })
  emit('close')
  openTab('cart')
}
// H5 使用可见视口，软键盘出现时输入栏仍留在键盘上方。
const viewportStyle = ref<Record<string, string>>({})
// #ifdef H5
let previousFocus: HTMLElement | null = null
// #endif
function measureViewport() {
  measureChat()
  // #ifdef H5
  const viewport = window.visualViewport
  viewportStyle.value = { top: `${viewport?.offsetTop ?? 0}px`, height: `${viewport?.height ?? window.innerHeight}px`, bottom: 'auto' }
  // #endif
}
function stopViewport() {
  // #ifdef H5
  window.removeEventListener('resize', measureViewport)
  window.visualViewport?.removeEventListener('resize', measureViewport)
  window.visualViewport?.removeEventListener('scroll', measureViewport)
  // #endif
}
watch(() => props.open, open => {
  stopViewport()
  if (!open) {
    // #ifdef H5
    const target = previousFocus
    previousFocus = null
    void nextTick(() => { if (target?.isConnected && target.getClientRects().length) target.focus({ preventScroll: true }) })
    // #endif
    return
  }
  measureViewport()
  void chat.restoreLatest().then(() => { measureChat(); void scrollToBottom() })
  // #ifdef H5
  previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null
  void nextTick(() => {
    if (!props.open) return
    // 初始焦点放在面板，避免关闭按钮因自动聚焦而常亮；Tab 仍从首个按钮开始。
    const panel = document.querySelector<HTMLElement>('.assistant-sheet .bottom-sheet-panel')
    if (panel) {
      panel.tabIndex = -1
      panel.focus({ preventScroll: true })
    }
  })
  window.addEventListener('resize', measureViewport)
  window.visualViewport?.addEventListener('resize', measureViewport)
  window.visualViewport?.addEventListener('scroll', measureViewport)
  // #endif
}, { immediate: true })
onBeforeUnmount(stopViewport)
</script>

<template>
  <BottomSheet class="assistant-sheet" :open="open" title="寝口袋 · 零食搭子 AI" :style="viewportStyle" @close="emit('close')">
    <template #header>
      <view class="assistant-sheet-header">
        <view class="assistant-identity">
          <view class="assistant-avatar"><image src="/static/assistant/avatar.png" mode="aspectFit" aria-hidden="true" /></view>
          <view class="assistant-heading">
            <text class="assistant-title">寝口袋 · 零食搭子 AI</text>
            <view class="assistant-subtitle"><view class="assistant-status" aria-hidden="true" /><text>随时为你挑零食</text></view>
          </view>
        </view>
        <UiButton class="assistant-sheet-close" aria-label="关闭零食搭子" @click="emit('close')">
          <view class="assistant-close-base"><image src="/static/assistant/chevron-down.svg" mode="aspectFit" aria-hidden="true" /></view>
        </UiButton>
      </view>
    </template>
    <view class="assistant-toolbar"><UiButton :disabled="busy" aria-label="历史对话" @click="toggleHistory">{{ historyOpen ? '返回对话' : '历史对话' }}</UiButton><UiButton :disabled="busy" aria-label="新对话" @click="newConversation">新对话</UiButton></view>
    <scroll-view v-if="historyOpen" class="assistant-chat" scroll-y :show-scrollbar="false">
      <view class="assistant-history">
        <text v-if="!chat.conversations.length && !chat.loadingConversations" class="assistant-sending">还没有历史对话</text>
        <UiButton v-for="conversation in chat.conversations" :key="conversation.conversationId" class="assistant-history-item" :class="{ 'assistant-history-current': conversation.conversationId === chat.conversationId }" :disabled="chat.loadingHistory" @click="selectConversation(conversation.conversationId)">{{ conversation.title }}</UiButton>
        <UiButton v-if="chat.hasMoreConversations" :disabled="chat.loadingConversations" @click="chat.loadConversations()">加载更多</UiButton>
        <text v-if="chat.loadingConversations || chat.loadingHistory" class="assistant-sending">加载中…</text>
      </view>
    </scroll-view>
    <scroll-view v-else class="assistant-chat" scroll-y :show-scrollbar="false" :scroll-into-view="scrollTarget" @scroll="onScroll">
      <view class="assistant-messages" aria-live="polite">
        <UiButton v-if="chat.hasEarlierMessages" class="assistant-earlier" :disabled="busy" @click="loadEarlier">{{ chat.loadingHistory ? '加载中…' : '查看更早消息' }}</UiButton>
        <view v-if="!chat.messages.length && !chat.loadingHistory && !chat.loadingConversations" class="assistant-message assistant-welcome"><text>告诉我你的预算、口味或场景，我会查询当前商品，为你搭配零食。也可以帮你给购物袋凑免配送。</text></view>
        <text v-if="chat.loadingHistory || chat.loadingConversations" class="assistant-sending">加载中…</text>
        <view v-for="message in chat.messages" :id="'assistant-message-' + message.messageId" :key="message.messageId" :class="message.role === 'user' ? 'assistant-user-row' : 'assistant-reply-row'">
          <view v-if="message.text || message.recommendation" class="assistant-message" :class="message.role === 'user' ? 'assistant-user-message' : 'assistant-recommendation'">
            <text class="assistant-reply-copy">{{ message.text }}</text>
            <template v-if="message.recommendation">
              <view class="assistant-snacks">
                <view v-for="item in message.recommendation.items" :key="item.variantId" class="assistant-snack">
                  <UiButton class="assistant-snack-details" :aria-label="'查看' + item.productName" @click="openProduct(item, message.messageId)">
                    <image :src="item.coverImageUrl" class="assistant-snack-image" mode="aspectFill" aria-hidden="true" />
                    <view class="assistant-snack-info"><text class="assistant-snack-name">{{ item.productName }}</text><text class="assistant-snack-variant">{{ item.variantName }}</text><text class="assistant-snack-price">{{ formatMoney(item.unitPriceCents) }} × {{ item.quantity }}</text><text class="assistant-snack-variant">小计 {{ formatMoney(item.lineAmountCents) }}</text><text class="assistant-snack-reason">{{ item.reason }}</text></view>
                  </UiButton>
                  <UiButton class="assistant-snack-add" :disabled="busy || message.state !== 'ready'" :aria-label="'加购' + item.productName" @click="chat.addRecommendation(message.messageId, item.variantId)">+ 加购</UiButton>
                </view>
              </view>
              <view class="assistant-summary">
                <text v-if="message.recommendation.budgetCents !== null && message.recommendation.budgetBasis">{{ budgetLabels[message.recommendation.budgetBasis] }} {{ formatMoney(message.recommendation.budgetCents) }}</text>
                <text v-if="message.recommendation.mode === 'top_up'">原勾选商品 {{ formatMoney(message.recommendation.baseItemsAmountCents) }}</text>
                <text>本次新增 {{ formatMoney(message.recommendation.addedItemsAmountCents) }}</text>
                <text>预计商品金额 {{ formatMoney(message.recommendation.estimatedItemsAmountCents) }}</text>
                <text>预计配送费 {{ formatMoney(message.recommendation.estimatedDeliveryFeeCents) }}</text>
                <text class="assistant-total">预计合计 {{ formatMoney(message.recommendation.estimatedTotalCents) }}</text>
                <text v-if="message.recommendation.freeDeliveryThresholdCents === null">当前未启用免配送</text>
                <text v-else-if="message.recommendation.remainingForFreeDeliveryCents === 0">按当前规则已达免配送门槛</text>
                <text v-else>距免配送还差 {{ formatMoney(message.recommendation.remainingForFreeDeliveryCents ?? 0) }}</text>
                <text class="assistant-estimate">金额为查询时估算，结算时确认。</text>
              </view>
              <text v-if="message.state === 'stale'" class="assistant-combo-state">推荐已变化，请重新提问</text>
              <text v-if="message.state === 'consumed'" class="assistant-combo-state">购物袋已更新，可继续提问调整</text>
              <UiButton class="assistant-add-all" :disabled="busy || message.state !== 'ready'" @click="chat.addRecommendation(message.messageId)"><image src="/static/assistant/bag.svg" mode="aspectFit" aria-hidden="true" /><text>一键加入购物袋</text></UiButton>
              <UiButton class="assistant-cart-link" @click="openCart(message.messageId)">去购物袋</UiButton>
            </template>
          </view>
        </view>
        <view v-if="chat.sending && chat.statusText" class="assistant-message assistant-sending" role="status"><text>{{ chat.statusText }}</text></view>
        <view :id="'assistant-chat-end-' + endRevision" class="assistant-chat-end" />
      </view>
    </scroll-view>
    <scroll-view class="assistant-questions-scroll" scroll-x :show-scrollbar="false">
      <view class="assistant-questions"><UiButton v-for="question in questions" :key="question" class="assistant-question" @click="chat.draft = question">{{ question }}</UiButton></view>
    </scroll-view>
    <view class="assistant-composer">
      <UiInput v-model="chat.draft" class="assistant-input-bar" aria-label="输入你想吃的零食或口味" placeholder="输入你想吃的零食或口味..." :adjust-position="true" :maxlength="500" confirm-type="send" @confirm="chat.send">
        <template #suffix>
          <UiButton class="assistant-send" aria-label="发送" :disabled="busy || !chat.draft.trim()" @click="chat.send"><image src="/static/assistant/send.svg" mode="aspectFit" aria-hidden="true" /></UiButton>
        </template>
      </UiInput>
    </view>
  </BottomSheet>
</template>

<style scoped lang="scss">
.assistant-sheet :deep(.sheet-backdrop) { background: rgba(26, 28, 26, .4); backdrop-filter: blur(2px); }
.assistant-sheet :deep(.bottom-sheet-panel:focus) { outline: none; }
.assistant-sheet :deep(.bottom-sheet-panel) { display: flex; flex-direction: column; height: 82%; max-height: 100%; overflow: hidden; border-top: 0; border-radius: 24px 24px 0 0; background: #f9faf6; color: #1a1c1a; }
.assistant-sheet-header { display: flex; align-items: center; justify-content: space-between; flex: none; gap: 8px; padding: 14px 12px 14px 16px; background: white; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); z-index: 1; }
.assistant-identity { display: flex; align-items: center; gap: 12px; min-width: 0; }
.assistant-avatar { display: flex; flex: none; align-items: center; justify-content: center; width: 44px; height: 44px; padding: 4px; border-radius: 50%; background: #bfeecb; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); }
.assistant-avatar image { width: 36px; height: 36px; }
.assistant-heading { min-width: 0; }
.assistant-title { display: block; color: #09361f; font-size: 18px; line-height: 22.5px; font-weight: 700; overflow-wrap: anywhere; }
.assistant-subtitle { display: flex; align-items: center; gap: 6px; padding-top: 2px; color: #414942; font-size: 12px; line-height: 16px; }
.assistant-status { flex: none; width: 8px; height: 8px; border-radius: 50%; background: #536500; }
.assistant-sheet-close { display: flex; align-items: center; justify-content: center; flex: none; width: 44px; height: 44px; }
.assistant-close-base { display: flex; align-items: center; justify-content: center; width: 36px; height: 36px; border-radius: 50%; background: #f3f4f0; }
.assistant-close-base image { width: 20px; height: 20px; }
.assistant-chat { flex: 1; height: 0; min-height: 0; width: 100%; }
.assistant-messages { display: flex; flex-direction: column; align-items: flex-start; gap: 16px; padding: 16px; }
.assistant-message { white-space: pre-wrap; flex: none; max-width: 100%; padding: 12px 16px; border-radius: 2px 16px 16px 16px; background: white; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); font-size: 14px; line-height: 22.75px; overflow-wrap: anywhere; }
.assistant-welcome { width: 100%; }
.assistant-user-row { display: flex; justify-content: flex-end; width: 100%; }
.assistant-user-message { width: auto; max-width: 90%; border-radius: 16px 2px 16px 16px; background: #234d34; color: white; }
.assistant-recommendation { display: flex; flex-direction: column; gap: 12px; width: 100%; padding: 16px; }
.assistant-reply-copy { display: block; }
.assistant-combo { color: #09361f; font-weight: 600; }
.assistant-price { color: #7d2800; font-weight: 600; }
.assistant-snacks { display: flex; flex-direction: column; gap: 10px; width: 100%; }
.assistant-snack { display: flex; align-items: center; gap: 12px; padding: 10px; min-width: 0; width: 100%; border-radius: 12px; background: #f3f4f0; }
.assistant-snack-image { flex: none; width: 56px; height: 56px; border-radius: 8px; background: white; }
.assistant-snack-info { display: flex; flex: 1; min-width: 0; flex-direction: column; gap: 2px; }
.assistant-snack-name { font-size: 14px; font-weight: 600; line-height: 18px; overflow-wrap: anywhere; }
.assistant-snack-variant { color: #414942; font-size: 12px; line-height: 16px; }
.assistant-snack-price { padding-top: 2px; color: #7d2800; font-size: 14px; line-height: 18px; font-weight: 700; }
.assistant-snack-add { flex: none; padding: 6px 12px; border-radius: 999px; background: #d4ed79; color: #171e00; font-size: 12px; font-weight: 600; line-height: 16px; }
.assistant-add-all { display: flex; align-items: center; justify-content: center; gap: 6px; width: 100%; min-height: 44px; border-radius: 999px; background: #234d34; color: white; font-size: 14px; line-height: 18px; font-weight: 600; }
.assistant-add-all image { flex: none; width: 18px; height: 18px; }
.assistant-questions-scroll { flex: none; width: 100%; }
.assistant-questions { display: flex; align-items: center; gap: 8px; width: max-content; padding: 8px 16px; }
.assistant-question { flex: none; padding: 7px 13px; border: 1px solid #a3d1b0; border-radius: 999px; background: white; color: #09361f; font-size: 12px; line-height: 16px; font-weight: 600; white-space: nowrap; }
.assistant-composer { flex: none; padding: 4px 16px max(24px, env(safe-area-inset-bottom, 0px)); }
.assistant-input-bar { min-height: 48px; gap: 8px; padding: 5px 16px 5px 28px; border-radius: 999px; border-color: transparent; background: white; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); }
.assistant-send { display: flex; align-items: center; justify-content: center; flex: none; border-radius: 50%; }
.assistant-send { width: 36px; height: 36px; background: #234d34; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); }
.assistant-send image { width: 18px; height: 18px; }
.assistant-toolbar { display: flex; flex: none; align-items: center; justify-content: space-between; gap: 8px; padding: 8px 16px; color: #414942; font-size: 11px; }
.assistant-toolbar .ui-button { flex: none; padding: 4px 8px; color: #09361f; font-size: 12px; }
.assistant-history { display: flex; flex-direction: column; gap: 8px; padding: 16px; }
.assistant-history-item { justify-content: flex-start; width: 100%; padding: 14px; border-radius: 12px; background: white; color: #09361f; text-align: left; overflow-wrap: anywhere; }
.assistant-history-current { background: #e9efd8; }
.assistant-earlier { align-self: center; color: #414942; font-size: 12px; }
.assistant-reply-row { width: 100%; }
.assistant-snack-details { display: flex; flex: 1; min-width: 0; align-items: center; gap: 10px; text-align: left; }
.assistant-snack-reason { color: #536500; font-size: 11px; line-height: 16px; }
.assistant-summary { display: flex; flex-direction: column; gap: 2px; font-size: 12px; line-height: 18px; color: #414942; }
.assistant-total { color: #7d2800; font-size: 15px; font-weight: 700; }
.assistant-estimate { font-size: 11px; }
.assistant-combo-state { color: #414942; font-size: 12px; }
.assistant-cart-link { align-self: center; color: #09361f; font-size: 13px; text-decoration: underline; }
.assistant-sending { color: #414942; font-size: 12px; }
.assistant-chat-end { height: 1px; width: 100%; }
@media (max-width: 350px) { .assistant-title { font-size: 16px; } .assistant-snack { gap: 8px; } .assistant-snack-add { padding-inline: 8px; } .assistant-input-bar { gap: 4px; padding-left: 14px; padding-right: 10px; } }
</style>
