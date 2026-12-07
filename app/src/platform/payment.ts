import type { ClientType } from '@/types/api/common'
import type { PaymentLaunch } from '@/types/api/payment'

/** 仅拉起渠道；SDK回调不代表收款，调用方随后读取后端支付状态。 */
export async function launchPayment(launch: PaymentLaunch, client: ClientType): Promise<void> {
  if (launch.type === 'password') throw new Error('请在支付密码窗口确认付款')
  if (launch.type === 'redirect') {
    if (client !== 'h5' || typeof window === 'undefined') throw new Error('当前端不支持网页支付')
    let url: URL
    try { url = new URL(launch.redirectUrl) } catch { throw new Error('支付地址无效') }
    if (!['https:', 'http:'].includes(url.protocol) || url.username || url.password) throw new Error('支付地址无效')
    window.location.assign(url.href)
    return
  }
  if (client === 'h5') throw new Error('当前端不支持原生支付')
  const provider = launch.type === 'wechat_app' ? 'wxpay' : 'alipay'
  const orderInfo = launch.type === 'alipay_app' ? launch.orderString : {
    appid: launch.appId, partnerid: launch.partnerId, prepayid: launch.prepayId,
    package: launch.packageValue, noncestr: launch.nonceStr, timestamp: launch.timeStamp, sign: launch.sign,
  }
  await new Promise<void>((resolve, reject) => {
    uni.requestPayment({
      provider, orderInfo,
      success: () => resolve(),
      fail: error => reject(new Error(/cancel/i.test(error.errMsg) ? '已取消支付' : '支付未完成，请查看订单状态')),
    })
  })
}
