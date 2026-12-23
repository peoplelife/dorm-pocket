/// <reference types="vite/client" />
declare module 'uview-plus' {
  import type { Plugin } from 'vue'
  const uviewPlus: Plugin
  export default uviewPlus
  export function setConfig(options: { color?: Record<string, string>; props?: Record<string, Record<string, unknown>> }): void
}

declare const __UNI_PLATFORM__: 'h5' | 'app' | 'app-plus' | 'app-android' | 'app-ios'
declare const __DORM_CONFIG__: ReturnType<typeof import('./config/resolve').resolveEnvironment>

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string
  readonly VITE_APP_API_BASE_URL?: string
}
