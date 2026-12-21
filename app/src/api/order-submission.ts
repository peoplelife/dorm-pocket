import { createOrder, recoverOrder } from './order.ts'
import { ApiError } from './request.ts'
import { config } from '../config/environment.ts'
import type { CreateOrderBody, OrderCreated } from '../types/api/order'

// 仅确定的业务拒绝允许结束该提交，网络/网关/限流/未决结果继续沿用原键。
const definitiveRejections = new Set([40001, 40301, 40401, 40901, 40902, 40903, 40905, 50302])
function newKey() {
  if (globalThis.crypto?.randomUUID) return globalThis.crypto.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, value => {
    const random = Math.floor(Math.random() * 16)
    return (value === 'x' ? random : (random & 3) | 8).toString(16)
  })
}
interface PendingOrder { version: 2; body: CreateOrderBody; submissionKey: string }

export class OrderSubmission {
  private pending?: PendingOrder
  private completed?: OrderCreated
  private busy = false
  private storageKey?: string

  constructor(customerId?: string) {
    if (!customerId) return
    this.storageKey = `dorm-pocket:pending-order:v2:${config.mode}:${config.apiBaseUrl}:${customerId}`
    const saved = uni.getStorageSync(this.storageKey)
    if (saved?.version === 2 && typeof saved.submissionKey === 'string' &&
      /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(saved.submissionKey) &&
      saved.body?.confirmation && ['individual', 'group'].includes(saved.body.mode)) this.pending = saved
  }

  clear() { this.pending = undefined; this.completed = undefined; this.persist() }
  hasPending() { return !!this.pending && !this.completed }
  /** 仅未知提交需要恢复；已成功建单不能再作为结算草稿。 */
  pendingBody(): CreateOrderBody | undefined { return this.hasPending() ? JSON.parse(JSON.stringify(this.pending!.body)) : undefined }
  async resume() { return this.hasPending() ? this.recover() : undefined }

  private persist() {
    if (!this.storageKey) return
    if (this.hasPending()) uni.setStorageSync(this.storageKey, this.pending)
    else uni.removeStorageSync(this.storageKey)
  }

  async submit(body: CreateOrderBody): Promise<OrderCreated> {
    if (this.completed) return this.completed
    if (this.busy) throw new Error('订单正在提交，请稍候')
    this.busy = true
    try {
      if (this.pending) {
        const found = await this.recover()
        if (found) return found
        if (JSON.stringify(body) !== JSON.stringify(this.pending.body)) throw new Error('上次提交结果待确认，请保持原清单重试，或到订单列表核实')
      } else {
        this.pending = { version: 2, body: JSON.parse(JSON.stringify(body)), submissionKey: newKey() }
        this.persist()
      }
      try {
        this.completed = await createOrder({ body: this.pending.body, submissionKey: this.pending.submissionKey })
        this.persist()
        return this.completed
      } catch (error) {
        if (error instanceof ApiError && typeof error.code === 'number' && definitiveRejections.has(error.code)) {
          this.pending = undefined; this.persist()
        } else {
          const found = await this.recover()
          if (found) return found
        }
        throw error
      }
    } finally { this.busy = false }
  }

  private async recover(): Promise<OrderCreated | undefined> {
    if (!this.pending) return
    const result = await recoverOrder({ submissionKey: this.pending.submissionKey })
    if (result.state === 'not_found') return
    const { orderId, orderNo, lifecycleStatus, totalCents, paymentExpiresAt } = result
    this.completed = { orderId, orderNo, lifecycleStatus, totalCents, paymentExpiresAt }
    this.persist()
    return this.completed
  }
}
