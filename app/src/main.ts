import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
// #ifdef APP-PLUS
import { prepareSplashFit } from '@/uni_modules/dorm-splash-fit'
// #endif

export function createApp() {
  // #ifdef APP-PLUS
  prepareSplashFit()
  // #endif
  const app = createSSRApp(App)
  app.use(createPinia())
  return { app }
}
