import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import { setupUi } from './config/ui'

export function createApp() {
  const app = createSSRApp(App)
  app.use(createPinia())
  setupUi(app)
  return { app }
}
