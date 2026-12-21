import type { GroupBuy } from '@/types/api/group'
import { addressView } from '@/utils/display'

export function copyInvitation(text: string, message = '已复制') {
  if (!text) return
  uni.setClipboardData({ data: text, showToast: false, success: () => uni.showToast({ title: message, icon: 'none' }), fail: () => uni.showToast({ title: '复制失败，请重试', icon: 'none' }) })
}

export function shareInvitation(group: GroupBuy, target: '微信' | 'QQ') {
  const summary = `快来加入${addressView(group.deliveryAddress).label}的零食拼单！\n拼单口令：${group.invitationCode}${group.invitationUrl ? '\n' + group.invitationUrl : ''}`
  // #ifdef APP-PLUS
  uni.shareWithSystem({ type: 'text', summary, href: group.invitationUrl || undefined, fail: () => uni.showToast({ title: '未能打开系统分享', icon: 'none' }) })
  // #endif
  // #ifdef H5
  copyInvitation(summary, `邀请已复制，请发送给${target}好友`)
  // #endif
}

export async function saveInvitationPoster(filePath: string) {
  // #ifdef APP-PLUS
  await new Promise<void>((resolve, reject) => uni.saveImageToPhotosAlbum({ filePath, success: () => resolve(), fail: reject }))
  uni.showToast({ title: '海报已保存到相册', icon: 'none' })
  // #endif
  // #ifdef H5
  const link = document.createElement('a')
  link.href = filePath; link.download = '寝口袋-拼单邀请.png'
  document.body.appendChild(link); link.click(); link.remove()
  // #endif
}
