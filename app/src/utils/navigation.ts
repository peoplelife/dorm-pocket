export function openPage(path: string) {
  uni.navigateTo({ url: `/pages/${path}` })
}

export function openTab(tab: 'home' | 'category' | 'cart' | 'profile', query = '') {
  uni.reLaunch({ url: `/pages/${tab}/index${query}` })
}

export function goBack() {
  if (getCurrentPages().length > 1) uni.navigateBack()
  else openTab('home')
}

export function showPreview(title: string, content: string) {
  uni.showModal({ title, content, showCancel: false })
}
