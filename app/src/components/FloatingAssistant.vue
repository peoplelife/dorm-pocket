<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { onHide, onShow } from '@dcloudio/uni-app'
import AssistantSheet from './AssistantSheet.vue'
import { useAssistantStore } from '@/stores/assistant'
import { useAssistantChatStore } from '@/stores/assistant-chat'
import { assistantBounds, dockPoint, updateGesture } from '@/utils/floating-assistant'
import type { AssistantViewport, Point } from '@/utils/floating-assistant'

const props = defineProps<{ footerHeight: number }>()
const emit = defineEmits<{ viewportChange: [] }>()
const assistant = useAssistantStore()
const chat = useAssistantChatStore()
const viewport = ref<AssistantViewport>({ width: 390, height: 844, top: 0, bottom: 0, keyboard: 0, footer: 0 })
const ready = ref(false)
const visible = ref(true)
const dragging = ref(false)
const moving = ref<Point | null>(null)
const waving = ref(false)
const thinking = ref(false)
const panelOpen = ref(false)
const bounds = computed(() => assistantBounds({ ...viewport.value, footer: props.footerHeight }, 64))
const position = computed(() => moving.value ?? {
  x: assistant.preference.edge === 'left' ? bounds.value.left : bounds.value.right,
  y: bounds.value.top + assistant.preference.ratio * (bounds.value.bottom - bounds.value.top),
})
const style = computed(() => ({ left: `${position.value.x}px`, top: `${position.value.y}px` }))
const canPrompt = computed(() => !panelOpen.value && viewport.value.keyboard === 0 && position.value.y - bounds.value.top >= 86)
let gesture: { origin: Point; finger: Point; dragged: boolean } | null = null
let suppressClickUntil = 0
let waveTimer: ReturnType<typeof setTimeout> | undefined
let promptTimer: ReturnType<typeof setTimeout> | undefined
let promptEndTimer: ReturnType<typeof setTimeout> | undefined
let active = false
let mouseButton = 0

function clearThought() {
  clearTimeout(promptTimer)
  clearTimeout(promptEndTimer)
  thinking.value = false
}
function scheduleThought(delay = 1200) {
  clearTimeout(promptTimer)
  if (!active) return
  promptTimer = setTimeout(() => {
    if (!active || gesture || !canPrompt.value) { scheduleThought(5000); return }
    if (Date.now() < assistant.nextPromptAt) { scheduleThought(); return }
    assistant.postponePrompt()
    thinking.value = true
    promptEndTimer = setTimeout(() => { thinking.value = false; scheduleThought() }, 4000)
  }, Math.max(delay, assistant.nextPromptAt - Date.now()))
}
function dismissThought() {
  clearThought()
  assistant.postponePrompt()
  scheduleThought()
}

function measure() {
  const info = uni.getSystemInfoSync()
  let width = info.windowWidth
  let height = info.windowHeight
  let keyboard = viewport.value.keyboard
  let top = Math.max(info.statusBarHeight || 0, info.safeAreaInsets?.top || 0)
  // 原生 adjustResize 可能已经缩短 windowHeight，避免再减一次键盘高度。
  // #ifdef APP-PLUS
  if (keyboard > 0) height = Math.max(height, viewport.value.height)
  // #endif
  // #ifdef H5
  width = window.innerWidth
  height = window.innerHeight
  const visualTop = window.visualViewport?.offsetTop ?? 0
  top = Math.max(top, visualTop)
  keyboard = Math.max(0, height - (window.visualViewport?.height ?? height) - visualTop)
  // #endif
  viewport.value = { width, height, top,
    bottom: info.safeAreaInsets?.bottom || 0, footer: props.footerHeight, keyboard }
  ready.value = true
}

function begin(finger: Point) {
  if (gesture) return
  dismissThought()
  gesture = { origin: { ...position.value }, finger, dragged: false }
  moving.value = { ...position.value }
}
function move(finger: Point) {
  if (!gesture) return
  const result = updateGesture(gesture.origin,
    { x: finger.x - gesture.finger.x, y: finger.y - gesture.finger.y }, gesture.dragged, bounds.value)
  gesture.dragged = result.dragged
  dragging.value = result.dragged
  moving.value = result.point
}
function finish(cancelled = false) {
  if (!gesture) return
  const previous = gesture
  gesture = null
  if (previous.dragged) assistant.save(dockPoint(position.value, bounds.value))
  moving.value = null
  dragging.value = false
  // 触摸由 touchend.prevent 阻止补发 click 落到新遮罩；这里同时屏蔽鼠标的重复点击。
  suppressClickUntil = Date.now() + 500
  if (!previous.dragged && !cancelled) activate()
}
function activate(source: 'avatar' | 'bubble' = 'avatar') {
  if (!panelOpen.value) void chat.track('assistant_open', { source })
  dismissThought()
  panelOpen.value = true
  waving.value = false
  void nextTick(() => {
    waving.value = true
    clearTimeout(waveTimer)
    waveTimer = setTimeout(() => { waving.value = false }, 500)
  })
}
function closePanel() {
  panelOpen.value = false
  dismissThought()
}
function click() {
  if (Date.now() < suppressClickUntil) { suppressClickUntil = 0; return }
  activate()
}
function touchStart(event: TouchEvent) {
  if (event.touches.length !== 1) { finish(true); return }
  const touch = event.touches[0]!
  begin({ x: touch.clientX, y: touch.clientY })
}
function touchMove(event: TouchEvent) {
  if (event.touches.length !== 1) { finish(true); return }
  const touch = event.touches[0]!
  move({ x: touch.clientX, y: touch.clientY })
}
function mouseStart(event: MouseEvent) {
  // #ifdef H5
  // uni-app 包装后的鼠标事件不含 button，使用捕获阶段记录的原生按键。
  if ((event.button ?? mouseButton) === 0 && Date.now() >= suppressClickUntil) begin({ x: event.clientX, y: event.clientY })
  // #endif
}
function captureMouseButton(event: MouseEvent) { mouseButton = event.button }
function mouseMove(event: MouseEvent) { move({ x: event.clientX, y: event.clientY }) }
function mouseEnd() { finish() }
function keyboardChange(event: { height: number }) {
  finish(true)
  viewport.value = { ...viewport.value, keyboard: Math.max(0, event.height) }
  measure()
}
function resize() { finish(true); measure(); emit('viewportChange') }
function cancelGesture() { finish(true) }
function show() {
  visible.value = true
  measure()
  if (active) return
  active = true
  scheduleThought()
  uni.onWindowResize(resize)
  // #ifdef APP-PLUS
  uni.onKeyboardHeightChange(keyboardChange)
  // #endif
  // #ifdef H5
  window.addEventListener('mousedown', captureMouseButton, true)
  window.addEventListener('mousemove', mouseMove)
  window.addEventListener('mouseup', mouseEnd)
  window.addEventListener('blur', cancelGesture)
  window.visualViewport?.addEventListener('resize', resize)
  window.visualViewport?.addEventListener('scroll', resize)
  // #endif
}
function hide() {
  visible.value = false
  panelOpen.value = false
  active = false
  clearThought()
  finish(true)
  waving.value = false
  clearTimeout(waveTimer)
  viewport.value = { ...viewport.value, keyboard: 0 }
  uni.offWindowResize(resize)
  // #ifdef APP-PLUS
  uni.offKeyboardHeightChange(keyboardChange)
  // #endif
  // #ifdef H5
  window.removeEventListener('mousedown', captureMouseButton, true)
  window.removeEventListener('mousemove', mouseMove)
  window.removeEventListener('mouseup', mouseEnd)
  window.removeEventListener('blur', cancelGesture)
  window.visualViewport?.removeEventListener('resize', resize)
  window.visualViewport?.removeEventListener('scroll', resize)
  // #endif
}
watch(() => props.footerHeight, () => { finish(true) })
watch(canPrompt, allowed => { if (!allowed) dismissThought() })
onMounted(show)
onShow(show)
onHide(hide)
onBeforeUnmount(hide)
</script>

<template>
  <view v-if="ready" v-show="visible && !panelOpen" class="floating-assistant" :class="{ 'is-left': assistant.preference.edge === 'left', 'is-dragging': dragging }" :style="style">
    <view v-if="thinking" class="assistant-thought">
      <button class="thought-bubble" hover-class="none" role="button" tabindex="0" aria-label="问问小袋助手"
        @keydown.enter.prevent="activate('bubble')" @keydown.space.prevent="activate('bubble')"
        @touchstart.stop @touchmove.stop.prevent @mousedown.stop @click.stop="activate('bubble')">
        <image src="/static/brand/assistant-thought.png" mode="aspectFit" class="thought-art" :draggable="false" aria-hidden="true" />
        <text class="thought-copy">问问我</text>
      </button>
      <image src="/static/brand/assistant-thought-dot-large.png" mode="aspectFit" class="thought-dot thought-dot-large" :draggable="false" aria-hidden="true" />
      <image src="/static/brand/assistant-thought-dot-small.png" mode="aspectFit" class="thought-dot thought-dot-small" :draggable="false" aria-hidden="true" />
    </view>
    <button class="assistant-mascot" :class="{ 'is-waving': waving, 'is-thinking': thinking }" hover-class="none" role="button" tabindex="0"
      @keydown.enter.prevent="activate()" @keydown.space.prevent="activate()"
      aria-label="小袋助手，可拖动"
      @touchstart.stop="touchStart($event)" @touchmove.stop.prevent="touchMove" @touchend.stop.prevent="finish()" @touchcancel.stop="finish(true)"
      @mousedown.stop.prevent="mouseStart($event)" @click.stop="click()">
      <image src="/static/brand/assistant.png" mode="aspectFit" class="assistant-image" :draggable="false" aria-hidden="true" />
    </button>
  </view>
  <AssistantSheet :open="visible && panelOpen" @close="closePanel" />
</template>

<style scoped lang="scss">
@use "../styles/tokens" as theme;
.floating-assistant { position: fixed; z-index: 40; display: flex; align-items: center; height: 64px; width: 64px; user-select: none; touch-action: none; transition: left .2s ease, top .2s ease; }
.floating-assistant.is-dragging { transition: none; }
.assistant-mascot { flex: none; width: 64px; height: 64px; display: flex; align-items: center; justify-content: center; cursor: grab; touch-action: none; }
.assistant-image { width: 64px; height: 64px; pointer-events: none; }
.assistant-thought { position: absolute; left: -51px; top: -80px; width: 90px; height: 86px; pointer-events: none; }
.thought-bubble { position: absolute; left: 0; top: 0; width: 80px; height: 60px; pointer-events: auto; transform-origin: 90% 100%; animation: thought-pop 4s both; }
.thought-art { position: absolute; inset: 0; width: 80px; height: 60px; pointer-events: none; }
.thought-copy { position: absolute; left: 10px; right: 10px; top: 19px; color: theme.$color-primary; font-size: 13px; line-height: 22px; font-weight: 700; text-align: center; letter-spacing: 1px; pointer-events: none; }
.thought-dot { position: absolute; pointer-events: none; animation: thought-dot 4s both; }
.thought-dot-large { left: 65px; top: 63px; width: 14px; height: 12px; animation-name: thought-dot-large; }
.thought-dot-small { left: 79px; top: 76px; width: 8px; height: 7px; }
.is-left .assistant-thought { left: 22px; }
.is-left .thought-bubble { left: 10px; transform-origin: 10% 100%; }
.is-left .thought-art { transform: scaleX(-1); }
.is-left .thought-dot-large { left: 10px; transform: scaleX(-1); }
.is-left .thought-dot-small { left: 2px; transform: scaleX(-1); }
.is-thinking { animation: assistant-think 4s both; }
.is-dragging .assistant-mascot { cursor: grabbing; }
.is-waving { animation: assistant-wave .45s ease; }
@keyframes assistant-wave { 0%, 100% { transform: rotate(0); } 30% { transform: rotate(-9deg) translateY(-3px); } 65% { transform: rotate(7deg); } }
@keyframes thought-pop { 0%, 5% { opacity: 0; transform: translateY(8px) scale(.35); } 13% { opacity: 1; transform: translateY(-2px) scale(1.06); } 19%, 87% { opacity: 1; transform: translateY(0) scale(1); } 100% { opacity: 0; transform: translateY(-8px) scale(.96); } }
@keyframes thought-dot { 0% { opacity: 0; } 4%, 87% { opacity: 1; } 100% { opacity: 0; } }
@keyframes thought-dot-large { 0%, 3% { opacity: 0; } 7%, 87% { opacity: 1; } 100% { opacity: 0; } }
@keyframes assistant-think { 0%, 6%, 24%, 100% { transform: translateY(0); } 14% { transform: translateY(-3px); } }
@media (prefers-reduced-motion: reduce) { .floating-assistant { transition: none; } .is-waving, .is-thinking, .thought-bubble, .thought-dot { animation: none; } }
</style>
