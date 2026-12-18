# 经营后台 B0～B3

使用现有 TSX、Vue 3、Element Plus、动态菜单和后台 JWT。系统和经营 API 均通过 `pnpm build:api`，从当前后端 `/v3/api-docs` 自动生成请求函数及请求、响应类型，统一从 `@/api` 引用。禁止手写重复的接口定义或修改生成产物；页面和 schema 直接引用生成类型，列表元素等局部类型在使用处通过字段索引、Pick、Omit 派生，表单独有状态仍留在页面 schema。生成地址与命令见 [README](../README.md)。

经营列表与系统管理统一使用 `components/base/BaseTable` 的配置方式：查询字段放在 `search-schema`，列表 API、列和分页放在 `table-schema` 的 `fetch`、`columns`、`pagination` 中。`fetch.api` 直接引用生成的接口函数；BaseTable 自动收集同名非空字段和分页参数，不再逐项复制参数或转换分页字符串。日期范围等与接口字段不同的值，通过搜索字段的 `transform(value, model)` 映射为请求字段，原表单字段不发送；路由同步及已有业务校验放在 `fetch.beforeFetch`，返回 `false` 停止请求，返回对象替换本次参数，未返回则沿用参数。列表默认读取响应的 `list`，仅菜单树等实际不同的数据结构配置 `converter`。BaseTable 统一维护筛选、请求、加载、页码和数据，页面不再使用独立列表请求 hook。`fetch.enabled` 接收实时查询权限；查询权限关闭时清空数据，恢复时重新查询。保存成功后通过表格实例的 `refresh()` 刷新已应用的筛选和当前页，返回是否成功；查询与重置回到起始页，重置清空筛选。初始路由条件通过查询字段 `defaultValue` 和 `pagination.currentPage/pageSize` 恢复。详情子表使用 `embedded` 和 `data`，只显示已读取的数组，不重复创建筛选、卡片、分页和编辑抽屉。

公共组件只维护通用能力：`showSearch`、`showPagination`、`searchText` 控制显示，空态文案通过 `tableConfig.attrs.emptyText` 配置。业务页面自行判断权限、传入可显示的数据及业务文案；BaseTable 不导入经营 API、角色、状态或页面逻辑。字段按模板拆分为 `search-schema.tsx`（筛选）、`table-schema.tsx`（表格列）、`edit-schema.tsx`（表单）；详情字段、分区及子表列放在所属页面的 `detail-schema.tsx`。详情复杂字段通过显式 `field.detailRender(model)` 展示标签、图片和只读子表；普通 `field.render` 仍只用于可编辑模式。schema 函数只接收数据、权限和业务回调，不维护响应式状态、不请求 API、不创建关联编辑器。

系统背景沿用模板主题，不添加 body、主内容区、侧栏或顶栏背景覆盖。经营页不额外渲染页面大标题及说明小字，只保留原有筛选/列表卡片、操作按钮与抽屉标题。普通经营列表及编辑抽屉不重复提供侧栏已有菜单的跳转按钮，如“查看库存流水”“库存管理”；关联记录继续在当前页打开详情抽屉，工作台待办保留带筛选条件的入口。标准表单控件通过公共层薄封装 Element Plus，schema 只声明类型与属性；时间筛选使用日期组件，不使用 datetime-local 输入框代替。

界面文案面向经营用户，不添加只读快照、UTC 转换、接口返回及内部处理原理等说明小字。字段和分区使用业务名称；辅助提示只保留影响填写或操作决策的内容，优先放在对应输入框或确认操作中。

详情按完整宽度纵向分区，使用 Element Plus 分隔线展示模块标题，下面逐项显示字段名与值；各详情显式配置单列，不改公共组件的默认列数。收货人、联系电话、楼栋、房间、备注分别展示，订单时间与配送时间按所属模块标明。支付记录编号等内部编号放在有名称的字段中，不拼成“付款6”一类标题；支付方式和支付类型显示中文，金额及收款确认分别列出。避免使用“履约”“认领”“在途保留”等内部术语，不以内部编号冒充订单号或支付单号。

列表只展示识别记录、判断当前状态和执行日常操作所需的主要信息，每列含义明确，不把关联 ID、内部状态及辅助说明堆在同一单元格。订单列表保留订单号、类型、订单状态、配送状态、金额、下单时间和操作；付款客户、关联拼单、库存阶段、支付退款记录等在详情查看。客户 ID、商品 ID、拼单发起人 ID、支付关联订单及认领、退款来源、审计追踪 ID 等留在对应详情，筛选仍可使用原字段。配送保留备货商品、规格数量、必要收货资料和备注；库存流水保留增减、余额、原因、操作人与关联订单等实际追溯信息。

新增、编辑、详情及复杂业务表单使用右侧抽屉，客户启停使用居中输入确认框，保留当前列表的筛选和分页。主列表通过 BaseTable 的 `openAdd/openEdit/openView` 打开内置抽屉；新增、编辑、详情字段分别使用 `addSchema/editSchema/detailSchema`，未单独配置时兼容已有 `editViewSchema`。保存通过 `onAdd/onEdit`，详情默认只显示关闭按钮。页面直接配置 schema、模型及生命周期，不再用单独的 `useXDetail/useXEditor` 返回整套 `bindings/slots` 包装，也不重复编写 Drawer、Form 和底部。需要外部维护表单状态时使用 `editModel`。生命周期回调 `beforeOpen({ mode, row })` 支持异步读取，完成后才显示抽屉，返回 `false` 或抛出错误则不打开；等待期间复用表格 loading。`open` 表示已显示，`opened` 表示入场动画完成，`beforeClose` 用于未保存确认，`close` 表示开始关闭，`closed` 在退场动画完成后清理页面状态，事件均带 `{ mode, row }`。保存成功调用 `close()` 也触发 `close/closed`，不再执行放弃修改确认。`drawerProps` 传入关闭禁用及标题，原 `drawerProps.beforeClose` 仍兼容，顶层 `beforeClose` 优先；`drawerWidth` 支持数字和 CSS 尺寸。`editorBefore` 和 `editAfter` 插槽分别放在表单或模式内容前后；商品规格子表通过 `editAfter` 放在标准表单之后。关联记录、交易命令和单记录店铺编辑复用从 BaseTable 提取的同一个 `TableEditor`，无需额外创建表格；状态、读取和提交留在页面 setup，通过生命周期直接接线。仅权限和脏表单等公共交互使用已有 hooks；详情读取状态及保存直接写在页面 setup；订单关闭、开始配送和确认送达的业务状态、提交及 TableEditor 配置直接放在各自页面，不再通过业务 Hook 返回整套操作界面。旧详情地址由路由入口转到所属列表，不再注册独立详情页面。

分类、商品、规格、库存和店铺表单使用原 `Form`，常规字段以 schema 声明；日期、数字和开关复用已注册组件，自定义上传与业务说明通过 `field.render(model)`，复杂业务弹窗可使用布局插槽。外部异步读取、重置和重新打开编辑会同步模型，选择组件支持动态选项与权限禁用。继续复用 `Card`、`UpLoad`；不维护单独的经营表格/分页组件，不覆盖模板卡片及表格主题。经营状态、资金来源和详情字段直接在对应 schema 配置 Element Plus 组件，不另设经营页面外壳、业务状态标签或记录读取封装。

编辑表单参考系统管理，使用顶部标签，每个抽屉的 schema 明确配置普通字段两列（`col.span: 12` 或 `col: { xs: 24, sm: 12 }`），图片和长文本通过 `col.span: 24` 占整行；不为公共 Form 或 BaseTable 设置默认列数，也不改变查询表单布局。分类、商品和规格通过 `BaseTable.tableActions` 配置新增入口并调用内置 `openAdd`，行编辑调用 `openEdit`；权限、表单初始化及保存接口留在页面，抽屉和表单由 BaseTable 渲染。

详情与编辑采用独立入口和明确模式：点击详情打开的抽屉仅展示字段及关联记录，不出现保存或业务写操作按钮。客户启用/禁用放在列表操作列，复用 Element Plus 居中输入确认框填写原因；取消或失败保持原状态，无状态维护权限时不显示启停按钮。订单履约、退款审核及支付核验也由各自主列表操作列发起。各详情不额外提供“刷新事实”按钮，需要最新数据时关闭后重新查看。编辑抽屉保留表单、保存及对应维护能力。抽屉内直接排列表单、字段和子表，不嵌套卡片或页面外壳；关闭和保存放在抽屉底部。需要保留标题及配置式操作的子表使用 `showCard={false}`，该配置只控制通用表格卡片外观。

商品上下架通过 `edit-schema` 的“上架 / 下架”单选框配置，点击保存后生效；底部只保留关闭和保存，不另设重新读取或上下架按钮。沿用资料与状态接口，状态请求使用本次资料保存返回的版本；未上架的草稿保持草稿，新商品保存后添加规格再设置上架。

订单履约页面按 `views/fulfilment/orders/` 与 `views/fulfilment/delivery/` 分目录，各自维护入口、schema、操作逻辑和样式。筛选选项放在 `search-schema`，列表字段及专属渲染放在 `table-schema`，详情字段及专属展示放在 `detail-schema`，不另建 `presentation` 展示辅助文件。现有菜单的旧组件路径由动态路由解析到新目录，无需修改已有库。

页面组件及菜单路径：

| 页面               | 路由                   | 组件                                         |
| ------------------ | ---------------------- | -------------------------------------------- |
| 店铺配置           | `/shop/settings`       | `/shop/settings/index`                       |
| 分类管理           | `/catalog/categories`  | `/catalog/categories/index`                  |
| 商品列表           | `/catalog/products`    | `/catalog/products/index`                    |
| 商品新增、编辑抽屉 | `/catalog/products`    | 列表 BaseTable；`edit-schema.tsx` 配置字段   |
| 库存余额           | `/inventory/variants`  | `/inventory/variants/index`                  |
| 库存流水           | `/inventory/movements` | `/inventory/movements/index`                 |
| 工作台             | `/home`                | `/home/index`                                |
| 订单列表           | `/orders`              | `/fulfilment/orders/index`                              |
| 订单详情抽屉       | `/orders`              | 列表 BaseTable；`detail-schema.tsx` 配置内容 |
| 配送工作台         | `/delivery/tasks`      | `/fulfilment/delivery/index`                |
| 退款申请           | `/refunds`             | `/refunds/index`                             |
| 退款详情抽屉       | `/refunds`             | 列表 BaseTable；`detail-schema.tsx` 配置内容 |
| 支付记录及详情抽屉 | `/payments`            | `/payments/index`                            |
| 客户列表           | `/customers`           | `/customers/index`                           |
| 客户详情抽屉       | `/customers`           | 列表 BaseTable；`detail-schema.tsx` 配置内容 |
| 拼单列表           | `/groups`              | `/groups/index`                              |
| 拼单详情抽屉       | `/groups`              | 列表 BaseTable；`detail-schema.tsx` 配置内容 |
| 操作日志           | `/operation-logs`      | `/operationLogs/index`                       |

按钮通过 `usePermission` 消费服务端按钮权限及 `/v1/me` 的 `roleCodes`，仅实际 `super_admin` 角色得到前端超级管理员判断。接口拒绝权限后清除旧授权并合并刷新资料与菜单，同时替换动态路由；账号失效、退出或换账号时移除旧动态路由，保留静态路由。服务端仍逐次鉴权。生成配置通过 `extraInfo.recoverAuthorization` 为经营及系统用户、角色、菜单请求统一启用公共授权恢复，页面直接调用生成接口，不再使用 `systemRequest` 包装；失败写入不自动重发，恢复流程中的 `/v1/me`、`/v1/me/menus` 不重复进入恢复流程。

原系统账号、角色、菜单页面的新增和编辑，以及账号导出也按各自权限显示；已打开的抽屉在撤权后保留草稿并转为只读，不能再次提交。账号表单只在具备角色查询和账号维护权限时读取角色选项，不因缺少选项清除已有角色。导出返回业务错误 JSON 时显示错误并恢复授权，不下载为表格文件。

接口失败统一由请求响应拦截器使用 ElMessage 提示，相同文案合并；页面不渲染接口报错、traceId、错误占位或通用重试按钮。列表使用原有查询，详情关闭后重新查看以读取最新数据；表单校验使用表单或即时提示。写入失败保留输入及结果核对、防重复提交限制。404、服务异常和断网使用可读文案，开发控制台仅记录方法、去除查询串的路径、状态、业务码和 traceId，不输出请求正文、认证头或原始服务错误；生产构建移除控制台诊断。

后管开发代理与公开配置说明见 [README](../README.md)；缺少配置会阻止开发服务启动，避免登录 POST 落入前端静态服务返回 404、GET 被当作页面 HTML。

商品、分类、店铺和规格保存原样带回 `expectedUpdatedAt`。资料保存不携带库存；元输入以文本精确转换为整数分。库存写入仅提交预期实存与目标实存，失败后查询真实余额及流水，未完成核对时禁止再次调整；余额相同不能证明旧请求已成功。规格写入成功后若详情刷新失败，只允许重读，不重发旧新增。

工作台按权限读取服务端待办 `items`；没有 `dashboard:todos:read` 时只展示欢迎与已授权页面入口。订单与配送沿用相同的成交事实及配送字段 schema，各页面直接配置公共 TableEditor 执行业务操作，独立筛选订单、配送、付款与退款状态；详情按成员展示商品、价格、优惠、配送费和时间事实。联系资料按服务端 `contactVisible` 展示完整或脱敏事实；资金明细字段省略时不显示对应记录区。列表的筛选与页码保存在路由查询中，详情返回保留来源上下文。

关单须填写原因并确认影响；配送开始须录入联系人与电话，送达须二次确认。写入期间禁止重复操作，失败保留输入，必须读取原对象核对后才能重新发起；确认成功后关闭旧命令并独立读取，不因读取失败恢复旧写入。页面与接口设计见[订单配送页面说明](../../docs/design/admin-backend/fulfilment-pages.md)和[接口契约](../../docs/design/admin-backend/fulfilment-api.md)。

验证命令（在 `admin/`）：

```powershell
pnpm install --frozen-lockfile --ignore-scripts
pnpm run typecheck
pnpm run test:unit
pnpm run test:e2e
pnpm run test:e2e:edge
pnpm run build -- --outDir "$env:TEMP/dorm-admin-build"
```

`test` 仍为模板的 Vite test 模式。自动化测试使用独立的 `test:unit` 和 `test:e2e`，不会将启动开发服务器当作测试。

浏览器测试复用 `app/node_modules/@playwright/test`，需先安装 App 现有依赖及其 Chromium 浏览器；Edge 命令需要本机 Edge。测试仅拦截 HTTP 边界，界面和权限逻辑保持真实运行，不写业务数据库。浏览器产物与桌面宽度截图位于系统临时目录。单元测试与浏览器测试顺序执行，避免模板自动导入插件并发生成声明文件。

浏览器场景涵盖授权刷新、空态与失败态、字符串大 ID、金额精度、库存断网及流水查询失败、上传进行中禁止保存、权限撤销与禁用账号、未保存离开、规格成功后刷新失败和筛选请求竞态。订单配送场景另覆盖历史脱敏、财务字段省略、独立状态筛选及返回、迟到查询不抢回导航、未决支付关单、配送防重、成功后读取失败、仅配送权限的送达与脱敏，以及首页无权限不读取待办。前端测试不能代替隔离 MySQL 并发验证或 App 真机验证。
