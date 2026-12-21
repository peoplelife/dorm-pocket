/// <reference types="vite/client" />
declare const __UNI_PLATFORM__: 'h5' | 'app' | 'app-plus' | 'app-android' | 'app-ios'
declare const __DORM_CONFIG__: ReturnType<typeof import('./config/resolve').resolveEnvironment>

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string
  readonly VITE_APP_API_BASE_URL?: string
}
