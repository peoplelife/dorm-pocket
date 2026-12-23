import { defineConfig, loadEnv } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'
import { resolveEnvironment } from './src/config/resolve'

const createUniPlugin = typeof uni === 'function' ? uni : (uni as { default: typeof uni }).default

export default defineConfig(({ mode, command }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const platform = process.env.UNI_PLATFORM || 'h5'
  const config = resolveEnvironment(mode, platform, env)
  const target = env.API_PROXY_TARGET?.trim()
  if (command === 'serve' && config.isWeb && !target) {
    throw new Error(`请在 .env.${mode}.local 配置 API_PROXY_TARGET 后端代理地址`)
  }
  return {
    plugins: [createUniPlugin()],
    // easycom 与全局主题共用同一份组件库配置，避免预构建生成独立副本。
    optimizeDeps: { exclude: ['uview-plus'] },
    define: { __UNI_PLATFORM__: JSON.stringify(platform), __DORM_CONFIG__: JSON.stringify(config) },
    // 保留浏览器的Host（含端口），让同源反代的Host与Origin一致。
    server: { proxy: target ? { '/api': { target, changeOrigin: false, rewrite: path => path.replace(/^\/api(?=\/)/, '') } } : undefined },
  }
})
