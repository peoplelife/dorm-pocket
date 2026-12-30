import { existsSync } from 'node:fs'
import { pathToFileURL, fileURLToPath } from 'node:url'

// Node 22 支持的异步加载钩子，仅供直接运行 Pinia store 的测试解析现有工程别名。
export function resolve(specifier, context, nextResolve) {
  if (specifier.startsWith('@/')) specifier = new URL('../../src/' + specifier.slice(2), import.meta.url).href
  if ((specifier.startsWith('.') || specifier.startsWith('file:')) && context.parentURL) {
    const url = new URL(specifier, context.parentURL)
    if (!/\.[a-z]+$/i.test(url.pathname) && existsSync(fileURLToPath(url) + '.ts')) specifier = pathToFileURL(fileURLToPath(url) + '.ts').href
  }
  return nextResolve(specifier, context)
}
