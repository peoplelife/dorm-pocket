# 寝口袋经营后台

Vue 3、TypeScript、Element Plus，使用 `admin-backend/` 的后台 JWT/RBAC 和 `/v1/admin` 经营接口。

在本目录安装依赖后运行 `pnpm dev`，以终端输出的地址打开后管。App 的 H5 开发服务也可能使用 5173 端口，请核对页面标题为“寝口袋 · 经营后台”；同机并行时可运行 `pnpm dev --port 5174`。

仓库中的 `.env` 只保存公开的 API 前缀 `/api`，`.env.development` 将开发请求代理到当前 Java 后端 `http://127.0.0.1:3000`：浏览器请求 `/api/v1/...`，代理移除 `/api` 后转发为 `/v1/...`。配置按后管目录加载，缺少必需配置时直接提示，不让接口请求误入前端静态服务。

本机地址不同可在忽略提交的 `.env.development.local` 中覆盖 `VITE_BASE_URL`，修改后重启开发服务。所有 `VITE_` 配置都可能暴露给浏览器，不能填写密码、令牌或渠道密钥。

`pnpm build` 生成生产静态文件；生产 Web 服务器须把 `/api/` 反向代理到 Java 后端并移除 `/api`。Vite 开发代理不会打包进生产文件。`pnpm preview` 仅用于预览静态产物，需要接口时应另行配置代理目标。

接口与请求、响应类型统一执行 `pnpm build:api` 生成，配置见 [ytt.config.ts](./ytt.config.ts)。默认读取当前后端 `http://127.0.0.1:3000/v3/api-docs`；后端契约变更后先重启后端，再运行生成命令。文档地址不同时，可在 PowerShell 中先设置 `$env:OPENAPI_URL='http://后端地址/v3/api-docs'`。生成范围为系统、经营与 AI 接口，不生成 App 接口；产物位于 `src/api/modules/` 并从 `src/api/index.ts` 导出，禁止手改生成文件或另写重复的 API 请求、DTO。页面直接引用生成函数；页面和 schema 直接引用生成类型；列表元素、表单等局部类型在使用处通过字段索引、Pick 或 Omit 派生。

验证命令：`pnpm test:unit`、`pnpm typecheck`、`pnpm build`、`pnpm test:e2e`。`pnpm test` 和 `pnpm prod` 分别是测试、生产模式的开发服务，需要在对应 `.env.<mode>.local` 中指定 `VITE_BASE_URL`，不是自动化测试或生产部署。真实 Vite 代理回归使用隔离的临时 HTTP 服务；页面自动化使用接口替身，不操作业务数据库。页面与权限说明见 [经营后台前端说明](./docs/management.md)。

代码提交前使用 ESLint 和 Prettier：`pnpm lint:eslint`、`pnpm lint:prettier`。格式选项统一维护在 `.prettierrc.cjs`，供项目 Prettier 与 API 生成器共同读取；生成的 `src/api/` 不再经过手工格式化。检查指定文件时使用 `pnpm exec eslint <文件>` 和 `pnpm exec prettier --check <文件>`。
