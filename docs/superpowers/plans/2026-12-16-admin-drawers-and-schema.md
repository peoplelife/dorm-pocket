# 后台抽屉交互与字段配置实施计划

> **For agentic workers:** 使用 superpowers:subagent-driven-development；在当前工作目录按任务分工，保留已有修改，不自动提交。

**Goal:** 经营后台的新增、编辑和详情在当前列表的右侧抽屉完成，字段配置遵循模板分文件组织，公共组件只承担通用展示与事件契约。

**Architecture:** 复用 BaseTable、Form、Card、UpLoad；将既有抽屉容器提取为公共 Drawer，供 BaseTable 和复杂详情共同使用。业务读取、授权、交易、防重复、草稿和关联记录由页面管理。列表、筛选、编辑字段分别放 table-schema.tsx、search-schema.tsx、edit-schema.tsx；详情字段配置按所属模块拆分。

**Tech Stack:** Vue 3、TypeScript、TSX、Element Plus、Playwright。

**Spec:** 用户本轮明确要求、根 spec.md、后台管理需求规格说明书及 admin/docs/management.md。

## 约束与接口

- 只处理后台交互和配置组织，不改变经营接口、交易规则或授权矩阵，不连接数据库。
- 保留字符串 ID、整数分、UTC、统一响应提示、请求竞态保护、写入未决核对和未保存关闭确认。
- 保留已有未提交修改；不读取或更改真实本地密钥配置；新文件 UTF-8 无 BOM、LF，已有文件保留编码和换行。
- 按用户最新约束，仅迁移已存在的业务处理；不为假想风险新增校验、回退或处理机制，只做本次改动直接需要的验证，通过后停止。
- 公共 Drawer 从 @/components/base 导出，接收 modelValue、title、size、closeDisabled、beforeClose:()=>boolean|Promise<boolean>；发出 update:modelValue、closed；提供 default/footer 插槽，footer 插槽与 expose 提供 requestClose()。关闭按钮、遮罩、Escape 和显式关闭均走同一拦截。
- BaseTable 移除 allowed 和固定无权限文案，新增通用 showSearch/showPagination/searchText 配置；data、tableConfig.attrs.emptyText 与显示配置由业务页面传入。原 fetch/schema 和内置抽屉模式保持兼容。
- 复杂详情组件接收 id:string、modelValue:boolean，发出 update:modelValue 和 changed；自己渲染公共 Drawer，不依赖详情路由。关联订单、退款、拼单在抽屉内打开，不离开所在列表。
- 旧详情地址只兼容跳到所属列表并打开抽屉；新按钮不导航到详情/编辑地址。

## Task 1：公共组件边界（主代理）

- [x] 补充公共显示配置浏览器验证，先验证旧组件不能使用调用方配置的缺口。
- [x] 提取无业务依赖的 Drawer，BaseTable 复用该容器。
- [x] BaseTable 使用通用显示、空态和搜索按钮配置，不内置经营/权限文案。
- [x] 兼容系统管理的原 fetch、schema、新增编辑及导出行为。

## Task 2：商品、分类、库存与店铺（独立代理）

- [x] 分类与库存调整改为右侧抽屉，商品编辑及规格编辑不再打开新路由或输入弹窗。
- [x] 四个列表的筛选与表格列配置独立；商品、规格、分类、库存、店铺表单字段独立。
- [x] 商品创建后继续在同一抽屉管理规格；关闭保留未保存确认、上传和写入保护。
- [x] 更新 management.spec.mjs，覆盖打开/关闭抽屉时路由与筛选保持、关闭取消与规格写入失败保护。

## Task 3：订单、配送、工作台（独立代理）

- [x] 订单详情组件改为 id/modelValue 的抽屉组件，订单列表和配送列表直接打开。
- [x] 输入型履约操作使用右侧抽屉，短确认保留确认框；保留未决核对及成功后只读回查。
- [x] 订单和配送筛选、列与操作表单字段独立；工作台待办导航所属列表并打开详情。
- [x] 更新 fulfilment.spec.mjs，验证列表上下文、迟到响应、配送防重、权限与脱敏。

## Task 4：财务、客户、拼单、日志（独立代理）

- [x] 退款、客户、拼单详情改为抽屉；关联订单和退款也在抽屉内打开。
- [x] 支付、日志复用公共 Drawer；退款审核和客户状态输入使用抽屉。
- [x] 各列表筛选、表格列、详情和编辑字段配置分文件。
- [x] 更新 backoffice.spec.mjs，验证当前列表不跳路由、实时授权、退款未决及客户状态保护。

## Task 5：集成与交付（主代理）

- [x] 清理旧详情导航，兼容已有隐藏菜单地址；同步页面说明和组件规范。
- [x] 请求报错浏览器验证改为从列表抽屉触发，继续只使用响应提示。
- [x] 运行新增导航转换的直接单元用例、受影响的 Chromium 浏览器用例、类型检查和生产构建；不扩展到未改动模块，不并行运行会生成同一声明文件的检查。
- [x] 审查字段分文件、公共层依赖、权限/交易保护与文件编码，记录实际验证和限制。

## 验证记录（2026-12-17）

- 与本次修改直接相关的导航转换单元用例 2 项通过。
- 公共组件 5 项、订单配送 10 项、其余受影响页面及系统管理抽屉 36 项 Chromium 浏览器用例均有通过证据；未扩展未改动模块。
- 类型检查与生产构建通过；构建仍提示现有 Element Plus、vendor、ECharts 分包超过 500 kB。
- 已完成本次字段分文件、公共组件边界及编码核对；没有更改经营接口或数据库，没有进行 Git 提交。
