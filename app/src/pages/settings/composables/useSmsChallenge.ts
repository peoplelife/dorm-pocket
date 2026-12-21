import { computed, onUnmounted, ref, watch } from 'vue'
import { onHide, onShow } from '@dcloudio/uni-app'
import { sendSmsCode } from '@/api/auth'
import { ApiError, showError } from '@/api/request'
import type { SendSmsCodeResponse, SmsPurpose } from '@/types/api/auth'

export function useSmsChallenge(purpose: () => SmsPurpose, phone: () => string) {
  const challenge = ref<SendSmsCodeResponse | null>(null)
  const code = ref('')
  const sending = ref(false)
  const resendAt = ref(0)
  const now = ref(Date.now())
  const cooldown = computed(() => Math.max(0, Math.ceil((resendAt.value - now.value) / 1000)))
  let timer: ReturnType<typeof setInterval> | undefined
  let generation = 0
  function clear() { ++generation; challenge.value = null; code.value = ''; resendAt.value = 0 }
  watch(() => [phone(), purpose()], clear, { flush: 'sync' })
  function stop() { clearInterval(timer); timer = undefined }
  onShow(() => {
    now.value = Date.now()
    if (!timer) timer = setInterval(() => { now.value = Date.now() }, 1000)
  })
  onHide(stop)
  onUnmounted(() => { stop(); ++generation })

  async function send() {
    if (sending.value || cooldown.value > 0) return
    const target = phone().trim()
    if (!/^1[3-9]\d{9}$/.test(target)) { showError(new Error('请输入有效的11位手机号')); return }
    const current = generation
    sending.value = true
    try {
      const result = await sendSmsCode({ phone: target, purpose: purpose() })
      if (current !== generation) return
      challenge.value = result
      resendAt.value = Date.now() + result.resendAfterSeconds * 1000
      now.value = Date.now()
      uni.showToast({ title: '验证码已发送', icon: 'none' })
    } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
    finally { sending.value = false }
  }
  function validId() {
    if (!challenge.value || !(Date.parse(challenge.value.expiresAt) > Date.now()) || !/^\d{6}$/.test(code.value)) {
      throw new Error('请获取并填写有效的6位验证码')
    }
    return challenge.value.challengeId
  }
  return { code, sending, cooldown, send, validId, clear }
}
