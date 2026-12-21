import { ref } from 'vue'
import { defineStore } from 'pinia'
import { restorePreference } from '../utils/floating-assistant.ts'
import type { AssistantPreference } from '../utils/floating-assistant'

const key = 'dorm-pocket:assistant-position:v1'

/** 只持久化界面偏好，不包含身份或对话资料。 */
export const useAssistantStore = defineStore('assistant', () => {
  let saved: unknown
  try { saved = uni.getStorageSync(key) } catch { /* 存储不可用时使用默认位置。 */ }
  const preference = ref(restorePreference(saved))
  // 提示间隔只保存在本次运行中，跨页面共享，避免每次切页都弹出。
  const nextPromptAt = ref(0)
  function postponePrompt() { nextPromptAt.value = Date.now() + 60000 }
  function save(next: Partial<AssistantPreference>) {
    preference.value = { ...preference.value, ...next }
    try { uni.setStorageSync(key, { version: 1, ...preference.value }) } catch { /* 当前运行仍保留偏好。 */ }
  }
  return { preference, save, nextPromptAt, postponePrompt }
})
