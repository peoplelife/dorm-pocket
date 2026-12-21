export type EnvironmentMode = 'development' | 'test' | 'production'
export interface EnvironmentValues {
  VITE_API_BASE_URL?: string
  VITE_APP_API_BASE_URL?: string
}

/** 构建配置与运行时共用解析，环境只按 Vite mode 选择。 */
export function resolveEnvironment(mode: string, platform: string, env: EnvironmentValues) {
  if (!['development', 'test', 'production'].includes(mode)) throw new Error('不支持的构建环境：' + mode)
  const isWeb = platform === 'h5'
  let apiBaseUrl = (isWeb ? env.VITE_API_BASE_URL || '/api/v1/app' : env.VITE_APP_API_BASE_URL || '').trim().replace(/\/+$/, '')
  if (isWeb) {
    if (!/^\/(?!\/)[^?#\\\s]*$/.test(apiBaseUrl)) throw new Error('H5 API 必须使用同源路径，例如 /api/v1/app')
  } else {
    if (!apiBaseUrl) throw new Error(`请在 .env.${mode}.local 配置 VITE_APP_API_BASE_URL 完整接口地址，再构建 App`)
    let url: URL
    try { url = new URL(apiBaseUrl) }
    catch { throw new Error('VITE_APP_API_BASE_URL 必须是完整 HTTP(S) 接口地址') }
    if (!['http:', 'https:'].includes(url.protocol) || !url.hostname || url.username || url.password || url.search || url.hash) {
      throw new Error('VITE_APP_API_BASE_URL 必须是无凭证、查询参数或片段的 HTTP(S) 地址')
    }
    apiBaseUrl = url.href.replace(/\/+$/, '')
  }
  return Object.freeze({ mode: mode as EnvironmentMode, platform, isWeb, apiBaseUrl })
}
