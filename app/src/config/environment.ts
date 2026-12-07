import { resolveEnvironment } from './resolve.ts'

// Vite 按 mode 校验后注入配置，原生 JS 不依赖浏览器 URL 等全局对象。
// 未经 Vite 的 Node 单元测试使用 H5 默认配置。
export const config = Object.freeze(typeof __DORM_CONFIG__ === 'undefined'
  ? resolveEnvironment('development', 'h5', {})
  : __DORM_CONFIG__)
