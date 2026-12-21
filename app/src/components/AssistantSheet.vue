<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import BottomSheet from './BottomSheet.vue'
import UiButton from './UiButton.vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()
const draft = ref('')
const questions = ['夜宵吃什么', '室友拼单推荐', '低卡零食']
// 仅还原设计稿中的静态示例，不代表店铺报价或真实推荐。
const snacks = [
  { name: '咔滋原切薯片', variant: '海盐味 · 65g', price: '6.9', image: '/static/assistant/chips.png' },
  { name: '浓醇可可曲奇', variant: '巧克力味 · 100g', price: '8.9', image: '/static/assistant/cookies.png' },
]

function unavailable() {
  uni.showToast({ title: '功能暂未开放', icon: 'none', duration: 2000 })
}
// H5 使用可见视口，软键盘出现时输入栏仍留在键盘上方。
const viewportStyle = ref<Record<string, string>>({})
// #ifdef H5
let previousFocus: HTMLElement | null = null
// #endif
function measureViewport() {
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
  draft.value = ''
  measureViewport()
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
    <scroll-view class="assistant-chat" scroll-y :show-scrollbar="false">
      <view class="assistant-messages">
        <view class="assistant-message assistant-welcome"><text>嗨，阿眠同学！今晚追剧想吃点什么？告诉我你的预算或口味，我来帮你搭配~</text></view>
        <view class="assistant-user-row"><view class="assistant-message assistant-user-message"><text>帮我凑单到 19 元免配送费，想要咸口薯片和甜口曲奇。</text></view></view>
        <view class="assistant-message assistant-recommendation">
          <text class="assistant-reply-copy">已为你挑好<text class="assistant-combo">「追剧咸甜双拼」</text>组合，刚好满 <text class="assistant-price">¥19</text>免配送费！</text>
          <view class="assistant-snacks">
            <view v-for="snack in snacks" :key="snack.name" class="assistant-snack">
              <image :src="snack.image" class="assistant-snack-image" mode="aspectFill" aria-hidden="true" />
              <view class="assistant-snack-info"><text class="assistant-snack-name">{{ snack.name }}</text><text class="assistant-snack-variant">{{ snack.variant }}</text><text class="assistant-snack-price">¥ {{ snack.price }}</text></view>
              <UiButton class="assistant-snack-add" :aria-label="'加购' + snack.name" @click="unavailable">+ 加购</UiButton>
            </view>
          </view>
          <UiButton class="assistant-add-all" @click="unavailable"><image src="/static/assistant/bag.svg" mode="aspectFit" aria-hidden="true" /><text>一键加入购物袋</text></UiButton>
        </view>
      </view>
    </scroll-view>
    <scroll-view class="assistant-questions-scroll" scroll-x :show-scrollbar="false">
      <view class="assistant-questions"><UiButton v-for="question in questions" :key="question" class="assistant-question" @click="draft = question">{{ question }}</UiButton></view>
    </scroll-view>
    <view class="assistant-composer">
      <view class="assistant-input-bar">
        <input v-model="draft" class="assistant-input" aria-label="输入你想吃的零食或口味" placeholder="输入你想吃的零食或口味..." placeholder-class="assistant-input-placeholder" :adjust-position="true" :maxlength="500" confirm-type="send" @confirm="unavailable" />
        <UiButton class="assistant-voice" aria-label="语音输入" @click="unavailable"><image src="/static/assistant/microphone.svg" mode="aspectFit" aria-hidden="true" /></UiButton>
        <UiButton class="assistant-send" aria-label="发送" @click="unavailable"><image src="/static/assistant/send.svg" mode="aspectFit" aria-hidden="true" /></UiButton>
      </view>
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
.assistant-message { flex: none; max-width: 100%; padding: 12px 16px; border-radius: 2px 16px 16px 16px; background: white; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); font-size: 14px; line-height: 22.75px; overflow-wrap: anywhere; }
.assistant-welcome { width: 315.03px; }
.assistant-user-row { display: flex; justify-content: flex-end; width: 100%; }
.assistant-user-message { width: 293.56px; border-radius: 16px 2px 16px 16px; background: #234d34; color: white; }
.assistant-recommendation { display: flex; flex-direction: column; gap: 12px; width: 336.52px; padding: 16px; }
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
.assistant-input-bar { display: flex; align-items: center; gap: 8px; padding: 6px 16px; border-radius: 999px; background: white; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); }
.assistant-input { flex: 1; min-width: 0; width: 0; height: 36px; padding: 6px 12px; color: #1a1c1a; font-size: 14px; line-height: 24px; }
.assistant-input :deep(.assistant-input-placeholder) { color: #717972; }
.assistant-voice, .assistant-send { display: flex; align-items: center; justify-content: center; flex: none; border-radius: 50%; }
.assistant-voice { width: 32px; height: 32px; }
.assistant-voice image { width: 20px; height: 20px; }
.assistant-send { width: 36px; height: 36px; background: #234d34; box-shadow: 0 1px 2px rgba(0, 0, 0, .05); }
.assistant-send image { width: 18px; height: 18px; }
@media (max-width: 350px) { .assistant-title { font-size: 16px; } .assistant-snack { gap: 8px; } .assistant-snack-add { padding-inline: 8px; } .assistant-input-bar { gap: 4px; padding-inline: 10px; } .assistant-input { padding-inline: 4px; } }
</style>
