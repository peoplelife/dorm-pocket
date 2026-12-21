import { onBeforeUnmount, ref, watch } from 'vue'
import { ApiError, getClientType, showError } from '@/api/request'
import { confirmPayment } from '@/api/payment'
import { useSessionStore } from '@/stores/session'
import type { CreatePaymentResponse } from '@/types/api/payment'
import { launchPayment } from '@/platform/payment'

/** 两个购买入口共用渠道拉起与密码交互，付款结果以服务端为准。 */
export function usePayment() {
  const payment = ref<CreatePaymentResponse | null>(null)
  const confirming = ref(false)
  const session = useSessionStore()
  let settle: ((paid: boolean) => void) | undefined

  function finish(paid: boolean) {
    const resolve = settle
    settle = undefined
    payment.value = null
    resolve?.(paid)
  }
  function cancel() { finish(false) }
  function request(value: CreatePaymentResponse): Promise<boolean> {
    finish(false)
    payment.value = value
    return new Promise(resolve => { settle = resolve })
  }
  async function launch(value: CreatePaymentResponse) {
    if (value.launch?.type === 'password') await request(value)
    else if (value.launch) await launchPayment(value.launch, getClientType())
  }
  async function confirm(password: string) {
    if (!payment.value || confirming.value || !/^[0-9]{6}$/.test(password)) return
    const current = payment.value
    confirming.value = true
    try {
      const result = await confirmPayment({ paymentId: current.paymentId, password })
      if (current !== payment.value) return
      if (result.status !== 'succeeded' || !result.isAcceptedForOrder) throw new Error('支付未完成，请查看订单状态')
      uni.showToast({ title: '支付成功', icon: 'success' })
      finish(true)
    } catch (cause) { if (!(cause instanceof ApiError)) showError(cause) }
    finally { confirming.value = false }
  }
  watch(() => session.user?.id, () => finish(false), { flush: 'sync' })
  onBeforeUnmount(() => finish(false))
  return { payment, confirming, launch, confirm, cancel }
}
