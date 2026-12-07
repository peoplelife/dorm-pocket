# App 接入新后端与基础数据执行计划

**Goal:** App 请求、类型、状态和交互直接使用新 `/v1/app` 契约，同时提供可导入的 App 示例基础数据。

**Architecture:** 以 `admin-backend/modules/app` 实际 Controller/DTO 和设计2.5为唯一接口来源。API类型逐字段说明，页面沿用既有视觉组件；只在界面展示模型中转换名称。App三端统一数据库会话Bearer。

**Tech Stack:** uni-app / Vue 3 / TypeScript / Pinia；Spring Boot / MySQL 8.4；Node test / Playwright / JUnit。

**Spec:** 根 `spec.md` 第6章、`docs/design/app-backend/接口设计.md`、`页面交互接口对照.md` 及实际新后端DTO。

## 约束

- 用户已明确授权本次直接接入新后端，不增加旧后端兼容层，不修改旧 backend。
- 保留现有未提交工作；编辑前记录编码、换行与文件快照，不提交或推送。
- ID及版本字符串、金额整数分、时间UTC；H5/iOS/Android统一Bearer，无Cookie或CSRF。
- 本地恢复登录，不自动读取/me；错误Toast，默认加载遮罩，首页骨架屏，无LoadState或通用重试入口。
- 默认首个启用规格售罄仍保留，不切换其他规格；自由填写地址，无配送位置/营业时段。
- 仅订单使用submissionKey，恢复不确定结果需查原订单；不伪造短信或支付渠道。
- SQL不修改已发布V1，不生成交易/客户假数据；初始库存同时入流水，重复导入不重置运营修改。

## 任务与验收

### 1. 请求、类型与身份（独立接口任务）

- [x] 核对34条Controller与DTO，替换 `app/src/types/api/*` 与 `api/*`，逐字段中文说明。
- [x] 请求按数字Result解包；三端Bearer、401版本保护、Toast和加载计数；移除旧字段与header。
- [x] 集中配置、H5代理及三环境打包统一指向新接口前缀，保留HBuilderX自定义发行。
- [x] 认证本地持久化新customer/token，更新登录/短信/绑定/设置密码交互。
- [x] 先编写并运行新Result、Bearer、持久化与订单恢复失败测试，再实现并通过测试。

### 2. 状态与业务页面（主任务）

- [x] `stores/shop.ts` 改用variants、批量查库存、新地址/团/报价及提交confirmation。
- [x] 公共展示函数、商品卡、首页/分类/详情/购物袋/地址/拼单/结算/订单与个人页读取新字段。
- [x] 团操作后获取新detail，使用allowedActions；不可计算金额不展示为0元报价。
- [x] 结算先报价并提交确认内容，订单恢复复用原清单与提交键。
- [x] 支付按后端返回真实场景拉起并服务端核验；退款按申请和真实状态展示。
- [x] 有价值测试覆盖默认规格、空地址、团成员权限、报价确认、支付回跳/状态。

### 3. App 初始化数据（独立SQL任务）

- [x] 添加 `03_app_seed.sql`，插入示例店铺、5分类、2商品、4规格和初始入库流水。
- [x] 更新SQL生成器、完整init.sql、检查脚本与导入说明，保留默认后管账号与授权。
- [x] 真实隔离MySQL验证初次与重复导入，以及运营修改和库存变更不被覆盖。

### 4. 联合验证与规范同步

- [x] 更新Playwright契约夹具，验证新Result/Bearer和页面行为，无旧路由/字段。
- [x] 执行 `npm run typecheck`、`npm test`、H5构建、Playwright；后端相关SQL测试及全量测试。
- [x] 更新根spec与指引及运行说明，检查编码/EOL、差异及生成SQL一致性。
- [x] 明确真实短信/支付供应商与原生真机条件，报告实际验证范围。

## 实际验收（2026-11-26）

| 检查 | 结果与范围 |
|---|---|
| 前端单元测试 | `node --experimental-strip-types --test tests/*.test.mjs`：26通过，0失败/跳过；含34接口契约、Bearer、持久化、401回跳、环境/用户隔离、报价确认及支付参数 |
| 类型检查 | `node node_modules/vue-tsc/bin/vue-tsc.js --noEmit` 退出0；Node 22独立复核亦通过 |
| H5构建 | `npm.cmd run build:h5:dev` 与 `build:h5:prod` 通过 |
| 原生资源构建 | `npm.cmd run build:app:dev` 通过；仅进程注入临时本机地址验证编译，未写入环境文件，不等于设备网络或真机验收 |
| Edge浏览器 | `LIVE_API=1`、`PLAYWRIGHT_CHANNEL=msedge`、代理到隔离新后端；最终单轮57通过，0跳过；结果在忽略目录 `app/test-results/.last-run.json` |
| 真实后端冒烟 | 新Result、分类/商品、注册与Bearer登录退出、自由地址CRUD、团清单及支付未开通拒绝通过；只使用随机隔离数据库 |
| SQL与后端 | JDK21全量312通过，0失败/错误/跳过；含首次/重复/并发导入、库存流水失败回滚与管理员登录；`node sql/build-init.mjs --check` 通过 |
| 文件规范 | 快照检查编码/EOL及文档相对链接，`git diff --check`通过；保留原有未提交修改，未提交/推送 |
| 审查 | 独立复核未发现未解决的重要问题；已补齐新后端退款/配送状态中文标签 |

收尾时工作区并行新增了Android启动图UTS模块，补齐其`prepareSplashFit`类型声明后重新执行类型检查；未修改该模块运行逻辑。

验收后已停止本次临时后端，删除明确命名的隔离联调库并关闭临时MySQL/Redis，未导入或修改实际业务库。短信/支付供应商仍未接入；当前真实店铺canOrder=false，报价/支付按服务端提示不可用，客户端不绕过。iOS/Android签名包、安全存储及真实渠道需后续真机验证。
