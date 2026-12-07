import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
// #ifdef APP-PLUS
import { prepareSplashFit } from '@/uni_modules/dorm-splash-fit'
import { configureSessionStorage } from './platform/session-storage'
import { readSecureSession, writeSecureSession, removeSecureSession } from '@/uni_modules/dorm-secure-session'
// #endif

export function createApp() {
  // #ifdef APP-PLUS
  prepareSplashFit()
  configureSessionStorage({
    get: readSecureSession,
    set: (key, value) => { if (!writeSecureSession(key, value)) throw new Error('登录信息保存失败，请稍后再试') },
    remove: key => { if (!removeSecureSession(key)) throw new Error('本机登录信息清理失败，请稍后再试') },
  })
  // #endif
  const app = createSSRApp(App)
  app.use(createPinia())
  return { app }
}
