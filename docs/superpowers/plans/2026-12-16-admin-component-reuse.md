# 后台经营页面复用项目组件实施计划

> **For agentic workers:** 使用 superpowers:subagent-driven-development 按任务执行，在当前工作目录保留已有未提交改动，不自动提交。

**Goal:** 新增经营页直接复用项目原有 BaseTable、Form、Card 和 UpLoad，移除另一套列表/分页实现。

**Architecture:** BaseTable 增加受控数据与分页入口，继续由已有页面和 useManagementList 管理请求、权限、路由以及竞态。Form 补齐外部模型同步、日期/开关/自定义字段；经营筛选用 schema，复杂业务表单通过 Form 的布局插槽复用表单容器。系统页面的原 fetch/schema 用法保持兼容。

**Tech Stack:** Vue 3、TypeScript、TSX、Element Plus、Playwright。

**Spec:** 根 spec.md、寝口袋_后台管理需求规格说明书.md、admin/docs/management.md 及本次用户要求。

## 约束

- 本轮只修改后台前端及相关文档，不改接口、数据库、认证、角色矩阵或真实环境配置。
- 保留字符串 ID、整数分金额、UTC 接口时间、撤权后只读、草稿保留、库存/配送/退款防重复写入和统一 ElMessage 提示。
- 不重新添加页面接口报错占位、traceId 提示或通用重试按钮。
- 修改现有文件前检查并保留 UTF-8、BOM 与换行；不批量格式化。
- 详情事实、状态、资金来源、成交快照属于业务组件；模板没有独立通用弹窗，继续使用 Element Plus 的业务弹窗。

## Task 1: 现有模板组件适配

**Files:** admin/src/components/base/BaseTable/index.tsx、Form/index.tsx、Select/index.tsx、config.ts；admin/tests/browser/base-components.spec.mjs。

**Interfaces:** BaseTable 新增 controlled:boolean、loading:boolean、allowed:boolean、paginationState?:{page:number,pageSize:number,total:number}、searchModel:object、embedded:boolean；emit search/reset/page/size/update:searchModel。默认 slot 提供列，actions slot 提供列表工具。旧系统页面无需调整。Form 新增默认布局 slot，保留原 schema，并响应外部 modelValue。自定义字段使用 field.render(model)；date/switch 注册实际组件。

- [x] 增加浏览器组件验证，先证明外部 Form 模型更新、异步选项/禁用与受控分页现有缺口。
- [x] 以最小补充实现上述公共接口，受控模式不自行发请求或进行本地分页。
- [x] 运行组件浏览器测试，并回归系统人员/角色/菜单页面。

## Task 2: 经营列表迁移

**Files:** admin/src/views/catalog/categories/index.tsx、catalog/products/index.tsx、inventory/variants/index.tsx、inventory/movements/index.tsx、orders/index.tsx、delivery/tasks.tsx、payments/index.tsx、refunds/index.tsx、customers/index.tsx、groups/index.tsx、operationLogs/index.tsx。

**Interfaces:** 直接使用 Task 1 的 BaseTable controlled + searchSchema/searchModel + paginationState；保留 list.load 和订单/配送页面 load(reset) 路由函数。

- [x] 筛选由 searchSchema 定义，查询/重置走 BaseTable 原有按钮区，文案保留“查询”。
- [x] 列表与分页都交给 BaseTable 渲染，原列 slot 和权限控制保留。
- [x] 分类与库存弹窗内部改用 Form，保留所有确认和结果核对逻辑。
- [x] 运行 management、fulfilment、backoffice 现有浏览器验证；筛选重置、翻页、撤权和接口失败行为一致。

## Task 3: 编辑和详情展示收口

**Files:** admin/src/views/catalog/products/edit.tsx、shop/settings/index.tsx、orders/fulfilment.tsx、refunds/detail.tsx 及详情嵌套表格；admin/src/components/management/index.tsx、management.scss；admin/docs/management.md。

- [x] 商品、店铺和业务弹窗复用 Form，异步读取和关闭重开后不会残留旧值。
- [x] 详情内列表使用 BaseTable embedded，不出现嵌套筛选、分页或新增按钮。
- [x] 删除 ManagementTable/Pager，保留经营页标题、状态与事实组件；移除经营页覆盖模板卡片/表格主题的样式。
- [x] 文档注明公共组件入口和受控模式边界。

## 验收

- [x] pnpm run test:unit
- [x] pnpm run test:e2e（组件与所有经营/系统/请求错误场景）
- [x] pnpm run typecheck
- [x] pnpm run build --outDir 系统临时目录
- [x] 审查修改与编码/换行；不提交本地配置、构建产物和未请求的 Git 提交。

## 验证记录（2026-12-16）

- 单元测试 71 项通过；Chromium 浏览器完整回归 48 项通过，包含 4 项新增公共组件验证。
- 最后补充退款确认 Form 容器后，退款专项 2 项再次通过，类型检查与生产构建通过。
- 构建输出位于系统临时目录；现有 Element Plus、vendor 与 ECharts 分包仍有超过 500 kB 的体积提示。
- 已核对公共组件兼容性、经营页组件引用以及文件编码和换行；未操作业务数据库，未进行 Git 提交。
