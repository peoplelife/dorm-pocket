# 寝口袋工程规范（spec.md）

| 项目 | 约定 |
|---|---|
| 版本 | 0.60 |
| 日期 | 2026-12-07 |
| 当前阶段 | App已直接接入设计2.5的新后端35接口；基础商品与库存SQL已补充，真实短信/支付渠道待接入 |
| 仓库名称 | dorm-pocket |
| 用户端目录 | app |
| 运营端目录 | admin |
| 当前业务后端 | admin-backend；按 admin/app/ai 入口与共享 business 组织，旧backend保留但不再由app调用 |
| AI 服务目录 | ai-chat |
| 目标终端 | H5、iOS App、Android App |

## 1. 文档职责与范围

本文件约定工程组织、技术边界、编码方式、接口规则、配置方式及交付标准，作为后续搭建和开发依据。

根目录 [AGENTS.md](./AGENTS.md) 是项目工作指引入口，要求后续任务先阅读本文件，并按任务读取相关设计文档；具体工程规则统一维护在本文件。

参考文档：

- [需求规格说明书](./寝口袋_需求规格说明书.md)：产品范围、页面需求、业务流程与验收标准。
- [数据库表设计](./寝口袋_数据库表设计.md)：表、字段、约束、索引与交易事务。
- [技术选型方案](./寝口袋_技术选型方案.md)：跨端方案、技术栈、部署与平台限制。
- [业务设计2.5](./docs/design/app-backend/README.md)：17张业务表、35个App接口及16页交互（地址列表与表单拆页、拼单创建与邀请拆页），三端统一Bearer；仅订单保留提交键，支付/退款按业务单号和状态处理；规格库存合表，支持手机号验证码登录、全天营业和地址自由填写，完整字段以这些文档为准。
- [数据库初始化与后管基础数据](./admin-backend/sql/README.md)：23表完整SQL、角色/菜单/权限授权，以及预置Argon2id密码哈希的默认管理员。
- [后端模块与工程规范](./admin-backend/docs/module-architecture.md)：admin/app/ai 模块、共享业务、文件职责与依赖方向；当前代码已按该结构迁移。

用户后续明确的决定优先于文档中的暂定建议。发现文档冲突时，应指出具体冲突并同步相关说明，不能在代码中悄悄选择一套不同的业务规则。

用户端目录已由 frontend 改名为 `app/`。运营端模板已复制为 `admin/`、`admin-backend/` 和 `ai-chat/`，App已切换到 `admin-backend/` 的 `/v1/app`，旧 `backend/` 保留但不参与新请求。按现有页面从用例、接口到表重新设计的新业务已在 admin-backend 实现，并已从原 dorm 包与根层包迁入 modules/admin、modules/app、modules/ai 与共享 business。原 [接口迁移计划](./docs/superpowers/plans/2026-11-25-backend-migration.md) 已归档，不再按其复制旧业务或重命名模板表。

**设计与运行边界：** 按用户要求，表、App接口和交互从零设计，不以原表、原接口或字段映射为输入。新接口使用/v1/app和通用数字Result包装，表名按业务含义命名且不带项目缩写前缀。完整定义见[接口设计](./docs/design/app-backend/接口设计.md)、[数据库设计](./docs/design/app-backend/数据库设计.md)、[页面交互对照](./docs/design/app-backend/页面交互接口对照.md)。第6章已同步为新通信规范，不再保留原业务接口清单作为新设计参考。35个App接口与17表Flyway迁移已在admin-backend实现，已接通app请求、类型及页面并对隔离测试库验证，未操作现有业务库；运行与渠道边界见[App后端运行说明](./admin-backend/docs/app-api.md)。旧backend不再作为App接口来源。

新接口继续采用用户端数据库会话：App安全链先匹配 `/v1/app/**`，H5、iOS、Android统一使用opaque Bearer，不签发或读取认证Cookie；模板其余 `/v1/**` 保留JWT/RBAC。此为新App路由对模板“受保护接口默认JWT”的明确例外，不放开模板系统或AI。金额整数分、ID字符串、UTC、Toast、首页骨架屏、空态、无CSRF/自动 `/me` 的既定交互保持有效。

付款统一按“创建订单 → 创建或复用支付 → 渠道授权 → 服务端确认 → 订单详情”执行。当前PlaceholderPaymentGateway提供微信、支付宝渠道占位，H5返回wechat_h5/alipay_wap，iOS/Android返回wechat_app/alipay_app；暂不调用真实渠道、不扣钱。App的usePayment统一处理password、微信/支付宝SDK及网页跳转授权，确认页和详情复用PaymentPasswordDialog，界面不展示mock、模拟支付或开发提示。当前password分支输入六位数字后调用PY03 POST /payments/{paymentId}/confirm，正文password，不保存或记录；后端通过PaymentGateway能力与同一交易事务确认结果、提交库存、推进订单和准备配送，不判断具体网关类型。占位单号LOCAL_P、流水LOCAL_仅在后端区分无真实资金的记录；已有开发支付记录继续按原业务ID处理。接入真实渠道时替换PaymentGateway，返回SDK/redirect授权参数并由官方渠道完成密码验证，默认禁止站内密码确认；保留验签、查单、关单和退款流程。取消或失败保留待付款订单，详情可继续支付；重复确认不重复履约，当前不伪造退款成功。

订单详情按Figma152系列展示待付款、支付结果确认中及商家备货中，继续支持配送、完成、关闭与退款。倒计时根据paymentExpiresAt动态计算，归零隐藏付款入口，最终是否关闭以服务端为准；只有付款人且allowedActions允许时才显示对应操作。待付款只显示一个“去支付”，点击后从公共components/PaymentMethodSheet选择微信或支付宝，再创建/复用原订单的支付；确认页复用该面板，默认微信、选中即关闭，无取消按钮。两处复用PaymentPasswordDialog和usePayment，支付面板右侧关闭、底部安全区适配；订单费用汇总及支付面板金额固定两位小数。密码未确认时支付为created，关闭后保持待付款；processing表示付款结果未决，详情只查询原支付并自动刷新，不提供重复付款或取消入口；服务端认领收款并推进订单后才展示备货。真实渠道的在途支付不回退为created。地址、商品、商户、金额、支付方式及时间均取实际数据，不复制设计稿的画面编号、示例订单、认证宣传或配送承诺。

PY02先验证支付记录归属；本人created/processing支付在数据库事务外调用渠道查单，再通过既有锁单事务应用核验结果，最后返回支付状态。页面主动查单不依赖后台对账开关，旧密码支付尚未授权的processing可根据渠道结果纠正为created；真实渠道仍未决则保持processing。已成功/关闭记录仅读取，密码确认事务也只读取已应用的结果，避免持有锁时请求外部渠道；迟到查询不得覆盖并发成功收款，渠道失败按统一异常返回，不伪造付款或重新建单。

dev、test、prod的`dorm.jobs.enabled`统一为true，启用订单超时处理；`OrderExpiryJob`每轮执行完成后间隔30秒扫描到期的待付款订单。先核实并关闭未决支付，再按既有事务将未付款订单置为closed、记录“支付超时”并释放占用库存；已付款或渠道结果未决的订单按实际状态处理，不能由前端倒计时直接关单。此开关与后台支付对账开关分别配置，配置修改在后端重启后生效。

拼单页只在`status=open`且尚未到截止时间时显示选购倒计时；收到cancelled/expired/locked/completed后立即停止计时，分别显示“拼单已取消”“拼单已过期”“已生成订单”“拼单已完成”，不因原expiresAt仍在未来继续显示剩余时间。发起人取消成功后刷新GR02，室友通过既有约5秒轮询读取取消状态；离开页面或拼单不再open时停止选购轮询。截止时间只决定选购期限，不改变服务端的取消、锁定或完成状态；已有订单继续通过订单页处理付款。

已确认店铺全天开放，用户直接填写楼栋、房间等地址信息；不建营业时段表或配送位置表，不设置营业开关或楼栋白名单。其余业务参数仍以需规中的“暂定”标记为准，本文件不擅自确认拼单人数、支付期限、配送费或免配送门槛。

后端 Java 根包统一为 `com.dorm`，生产/测试目录分别为 `admin-backend/src/main/java/com/dorm`、`admin-backend/src/test/java/com/dorm`，启动类为 `DormApplication`。Maven 坐标为 `com.dorm:dorm-backend`，应用名为 `dorm-backend`，可执行 JAR 为 `dorm-backend-0.1.0-SNAPSHOT.jar`；配置扫描、异常作用域、测试与 Docker 制品路径必须同步使用这些命名。

数据库初始化统一见 [admin-backend/sql/README.md](./admin-backend/sql/README.md)：完整脚本包含后管6表、App17表及3角色/25菜单按钮/角色授权；默认管理员admin及其Argon2id密码哈希直接写入基础数据，初始密码见SQL说明，导入后即可登录。手工完整导入与App Flyway迁移二选一，不能重复执行V1。后台登录仅校验哈希，新增用户也保存哈希；第三方无密码账号保持NULL。无需额外密码生成或旧账号迁移工具，不自动连接业务库。

## 2. 已确定的技术栈

| 层 | 选型 | 说明 |
|---|---|---|
| 用户端 | uni-app + Vue 3 + TypeScript | 复用 H5、iOS、Android 的页面和业务逻辑 |
| 状态管理 | Pinia | 保存页面共享状态，不作为价格和库存的可信来源 |
| UI 与样式 | uni-app 基础组件、按需 uni-ui、SCSS | 还原参考图的暖白、深绿和青柠绿视觉 |
| 后端 | Java 21 LTS + Spring Boot | 单个 Maven 工程、单体服务 |
| Web | Spring Web MVC + Jakarta Validation | REST 接口、请求参数校验 |
| 用户端认证 | Spring Security + 数据库会话 | 账号密码/手机验证码两种登录，三端统一Bearer；新号自动注册，复用同一客户，不切换后台JWT |
| 后台认证 | JWT + RBAC + Argon2id | 与用户端身份隔离；新用户哈希存储，登录仅验证哈希；默认管理员与哈希随初始化数据写入 |
| 数据访问 | MyBatis-Plus + MySQL Connector/J | 显式 SQL 处理交易锁与复杂查询 |
| 数据库 | MySQL 8.4 LTS + InnoDB + utf8mb4 | 设计2.5的17张业务表，库存合入规格，仅订单保留客户端提交键；phone可空且非空唯一，无项目缩写前缀；当前backend物理结构不变 |
| 迁移 | Flyway + MySQL 支持模块 | 版本化 SQL，不依赖启动时自动改表 |
| 短期认证状态 | Redis | 短信发送/验证码登录限流、验证码哈希/用途/归属/消费及TTL；账号密码注册和登录不依赖Redis |
| 短信服务 | 后端供应商适配，渠道待开通 | 仅后端发送验证码，签名/模板/凭据不下发App；适配入口已实现，实际供应商待接入 |
| 接口文档 | springdoc-openapi | 依后端契约生成 |
| 构建工具 | npm、Maven Wrapper | 提交锁文件，固定工具版本 |
| 测试 | 前端类型检查、按需组件测试、Playwright；后端 JUnit、Spring Boot Test、Testcontainers | 重点覆盖认证、交易和真实数据库行为 |

Spring Boot、MyBatis-Plus starter、springdoc、Flyway 等具体版本，在工程初始化时核对兼容后锁定；不使用浮动 latest 版本。uni-app 各 DCloud 依赖采用官方模板支持的匹配版本，不随意独立升级。

Java 目标版本为 21。此前检测到本机默认 Java 为 17，后续构建前须确认 JAVA_HOME 和 Maven 实际使用的 JDK；不因本地环境不同而静默降低工程目标版本。

## 3. 计划中的目录结构

以下列出现有目录和文件职责。app已接入admin-backend新接口；旧backend保留；admin、ai-chat为已复制模板。空目录按需保留，不批量创建占位类。

### 3.1 根目录

~~~text
dorm-pocket/
├── AGENTS.md                     # 项目工作指引与文档读取入口
├── spec.md                       # 工程结构、文件职责及开发约定
├── 寝口袋_需求规格说明书.md       # 产品范围与验收标准
├── 寝口袋_数据库表设计.md         # 数据模型与交易约束
├── 寝口袋_技术选型方案.md         # 技术栈与部署方案
├── README.md                     # 工程创建后补充运行和验证命令
├── .gitignore                    # 忽略构建产物、依赖和本地敏感配置
├── .editorconfig                 # 新文件的基础格式约定
├── app/                          # 原 frontend，uni-app 用户端
├── backend/                      # 旧业务后端，保留但不再供 app 调用
├── admin/                        # 已复制的 Vue 运营端
├── admin-backend/                # 模板后端已实现新 App 接口，模块规范见 3.4
└── ai-chat/                      # 已复制的 Python AI 服务
~~~

不引入额外 Java 聚合工程、前端 monorepo 管理器或通用脚手架平台。admin-backend 已按 `modules/admin`、`modules/app`、`modules/ai` 区分入口，`business/<领域>` 统一客户、商品、订单、库存等业务规则；`common` 只放公共技术能力，根 `config` 负责全局装配。实际目录与约定见 3.4 及独立模块规范。Python AI 继续放 ai-chat。

### 3.2 app

~~~text
app/
├── package.json                  # scripts、依赖、项目元数据
├── package-lock.json             # npm 锁文件
├── vite.config.ts                # uni-app 模板构建配置
├── tsconfig.json                 # TypeScript 检查范围、类型与路径配置
├── index.html                    # H5 构建入口，按官方模板设置
├── .env.example                  # 公开配置示例，不含密钥
├── .env                          # 跨环境公共配置
├── .env.development              # 开发环境公开配置
├── .env.test                     # 测试环境公开配置
├── .env.production               # 生产环境公开配置
└── src/
    ├── App.vue                   # 应用根与生命周期
    ├── main.ts                   # Vue 应用和状态管理注册
    ├── env.d.ts                  # 构建环境与 .vue 类型声明
    ├── manifest.json             # App 身份、权限及各平台配置
    ├── pages.json                # 页面路由与 tabBar
    ├── uni.scss                  # uni-app 样式变量入口
    ├── pages/
    │   ├── home/                 # 首页
    │   ├── category/             # 分类与搜索结果
    │   ├── product/              # 商品详情
    │   ├── cart/                 # 购物袋
    │   ├── group/                # 拼单
    │   ├── checkout/             # 确认订单
    │   ├── order/                # 订单列表与详情
    │   ├── profile/              # 我的
    │   ├── auth/                 # 注册与登录
    │   ├── address/              # index.vue地址列表；edit.vue新增/编辑表单
    │   └── settings/             # 账户设置、改密及必要政策入口
    ├── components/               # 已有复用需求的界面组件
    ├── composables/              # 跨页面复用且依赖 Vue 状态或生命周期的逻辑，按需建立
    ├── api/                      # 按业务组织接口调用
    ├── config/                   # 按 Vite mode 解析的集中环境配置
    ├── stores/                   # Pinia
    ├── types/                    # 跨页面共享的类型
    ├── utils/                    # 少量通用函数
    ├── platform/                 # 支付、凭证存储、分享的平台差异
    ├── styles/                   # 设计变量与必要全局样式
    └── static/                   # 随包静态资源
~~~

页面目录只预留位置，不要求每个目录先创建空页面。路由只注册实际存在的页面，tabBar 只引用实际存在的资源。遵循 uni-app 生命周期与构建约定，不以 Vue Router 替代 pages.json。

API、状态及页面按当前功能增加文件，不提前创建空请求函数、全局万能工具类或多层请求封装。

下表所有路径相对于 `app/`，文件名是后续实现时的放置示例。

| 路径 | 职责 | 示例 |
|---|---|---|
| `src/pages/<页面>/` | 页面入口、页面独有组件和逻辑。入口统一使用 `index.vue`，同模块有多个页面时使用有含义的名称 | `pages/home/index.vue`、`pages/order/detail.vue`、`pages/checkout/components/DeliverySummary.vue` |
| `src/components/` | 多个页面共用的 UI。组件通过 props 接收数据、通过事件报告操作，由页面决定如何执行业务动作 | `components/EmptyState.vue`、`components/QuantityStepper.vue`、`components/ProductCard.vue` |
| `src/composables/` | 多个页面复用的 Vue 逻辑，包含响应式状态或生命周期清理 | `composables/usePolling.ts`，在页面离开时清除轮询 |
| `src/api/` | 按功能定义远程调用。`request.ts` 统一处理 API 地址、认证传递、超时和 HTTP 错误，业务文件定义具体请求 | `api/request.ts`、`api/auth.ts`、`api/order.ts` |
| `src/config/` | 环境配置入口和校验，不依赖业务状态。请求层统一读取其结果 | `config/environment.ts` 导出 `config`，`config/resolve.ts` 由 Vite 校验后注入配置 |
| `src/stores/` | Pinia 跨页面状态和操作。页面独有的表单、弹窗和加载状态放在页面或页面组件中 | `stores/session.ts`、`stores/cart.ts` |
| `src/types/` | 每个用户端接口的请求/响应使用具名类型，按业务集中到独立类型文件；展示模型与 API DTO 分开 | `types/api/common.ts`、`types/api/auth.ts`、`types/api/order.ts`；`types/shop.ts` 只保存界面展示模型 |
| `src/utils/` | 不依赖 Vue、Pinia、网络或平台 API 的通用函数 | `utils/money.ts` 格式化整数分，`utils/date.ts` 格式化显示时间 |
| `src/platform/` | 封装 H5、iOS、Android 的支付、分享和安全存储差异。按能力建文件 | `platform/payment.ts`、`platform/share.ts`、`platform/session-storage.ts` |
| `src/styles/` 与 `src/uni.scss` | `styles/` 保存品牌颜色、间距、圆角等共享样式，`uni.scss` 接入 uni-app 所需的 SCSS 变量。页面样式就近放在相应 `.vue` 文件中 | `styles/tokens.scss` |
| `src/static/` | 随包发布的品牌图、占位图和 tabBar 图标。商品图 URL 由接口返回 | `static/brand/logo.png`、`static/tabbar/home.png` |
| `tests/` | 测试相关文件，按实际工具和测试类型建立 | `tests/e2e/` 存放 H5 的 Playwright 流程测试 |

调用关系为页面 → API 或 Store，Store 可调用 API。请求层通过平台层获取 App 凭证，依照接口契约返回数据或错误，并统一使用 Toast 提示接口失败；调用方只维护业务状态。通用组件通过事件交回控制权，避免依赖请求层或页面。先将仅一处使用的逻辑留在所属页面，出现多处复用时再移入对应公共目录。

公共数据按页面用途独立加载：`shop.loadStore()`只读取店铺配置（`GET /v1/app/shop`），`shop.loadCategories()`只读取分类（`GET /v1/app/categories`），不提供捆绑两者的全局公共加载方法。首页分别请求两者，分类页只请求分类；商品详情、购物袋、拼单、我的、设置、登录/注册和订单详情按配送规则、店名、客服、协议或支付方式的实际用途读取店铺，不附带分类请求。保持页面原有进入刷新时机，不为本次拆分增加缓存或过期机制。

### 3.3 backend（旧工程现状，非新后端目标规范）

本节保留旧业务工程维护参考。admin-backend 的新目录规范统一见 3.4，不将旧包结构继续扩展为新模块。

~~~text
backend/
├── pom.xml                       # Java 版本、依赖和 Maven 构建插件
├── mvnw                          # Linux / macOS Maven Wrapper 入口
├── mvnw.cmd                      # Windows Maven Wrapper 入口
├── .mvn/wrapper/                 # Wrapper 配置及所用分发版本
└── src/
    ├── main/
    │   ├── java/com/dormpocket/
    │   │   ├── DormPocketApplication.java  # Spring Boot 应用入口
    │   │   ├── config/           # 框架配置
    │   │   ├── common/           # 少量跨模块异常、分页等公共约定
    │   │   └── modules/
    │   │       ├── auth/         # 注册、登录、会话和权限
    │   │       ├── user/         # 用户资料、地址与账户设置
    │   │       ├── catalog/      # 分类、商品、SKU
    │   │       ├── inventory/    # 库存占用、扣减和调整
    │   │       ├── groupbuy/     # 拼单、成员及共享购物袋
    │   │       ├── order/        # 单买、合并订单及明细
    │   │       ├── payment/      # 支付、查单和退款
    │   │       ├── delivery/     # 配送任务
    │   │       └── store/        # 营业、服务范围与配送规则
    │   └── resources/
    │       ├── application.yml                 # 应用默认配置
    │       ├── application-local.example.yml   # 无密钥的本地配置示例
    │       ├── db/migration/     # Flyway 迁移
    │       └── mapper/           # 需要 XML 的显式 MyBatis SQL，按模块分目录
    └── test/
        ├── java/com/dormpocket/  # 对应业务模块的测试
        └── resources/           # 测试专用配置和数据
~~~

每个业务模块按需使用 controller、service、mapper、entity、dto 子包；不在骨架阶段批量生成空类。只有确有多实现或其他需要时才拆 Service 接口和实现类，不默认生成每个 Service 的 Impl。

下表 Java 路径相对于 `backend/src/main/java/com/dormpocket/`，以订单模块为例。

| 路径 | 职责 | 示例 |
|---|---|---|
| `config/` | 应用级 Spring 配置，包含 MVC、Spring Security 装配和 MyBatis 配置。实际账号校验和会话逻辑由 `modules/auth/` 管理 | `config/SecurityConfig.java` |
| `common/web/` | 公共 HTTP 错误与分页结构、异常响应映射，供多个模块使用 | `common/web/GlobalExceptionHandler.java`、`common/web/PageResponse.java` |
| `common/util/` | 跨模块复用的无状态工具。Java 标准库优先，只有出现实际复用需求时才建目录 | 通用时间转换。如逻辑只为支付签名服务，则留在 `modules/payment/` |
| `modules/order/controller/` | 接收订单 API 请求、校验输入、将业务结果映射成响应 | `OrderController.java` |
| `modules/order/service/` | 订单业务规则、资源归属校验、状态转换和事务编排 | `OrderService.java` |
| `modules/order/mapper/` | MyBatis Mapper 接口与持久化查询入口 | `OrderMapper.java` |
| `modules/order/entity/` | 订单和明细的数据表映射 | `Order.java`、`OrderItem.java` |
| `modules/order/dto/` | 对外的请求、响应模型，包含接口校验或序列化规则 | `CreateOrderRequest.java`、`OrderResponse.java` |
| `modules/<模块>/` | 模块独有的状态、对接代码或定时任务就近放置，增长后再细分子包 | `modules/order/OrderStatus.java`、`modules/payment/PaymentGatewayClient.java` |

| 路径（相对 `backend/`） | 放置内容 |
|---|---|
| `src/main/resources/mapper/<模块>/` | Mapper 接口对应的复杂 SQL XML，例如 `mapper/order/OrderMapper.xml`。XML namespace 对应 Java Mapper 全限定名 |
| `src/main/resources/db/migration/` | Flyway 版本化数据库迁移。库存查询和订单查询 SQL 跟 Mapper 维护 |
| `src/main/resources/application.yml` | 公共配置和非敏感默认值。环境凭证按第 9 节注入 |
| `src/test/java/com/dormpocket/` | 按生产包结构组织测试，例如 `modules/order/OrderServiceTest.java` |
| `src/test/resources/` | 测试配置和测试用数据 |

调用关系为 Controller → Service → Mapper。跨模块通过对方 Service 提供的业务操作协作，例如订单服务调用库存服务预占库存，库存服务管理自己的 Mapper。订单、库存和支付规则留在所属模块，`common/` 只承载实际共享的基础能力。

worker 调度代码属于后续实现：与 API 共用代码库，按 Spring Profile 隔离启动；不再建立独立 Maven 微服务。

### 3.4 admin-backend 模块结构

代码已迁入 `modules/admin`、`modules/app`、`modules/ai`；共享规则与数据访问归 `business/<领域>`，公共技术能力归 `common`，全局装配归根 `config`。入口模块采用“模块/层/功能”，共享领域采用“business/领域/层”，仍为单 Maven 工程、单 Spring Boot 应用。

完整目录、实际类路径、文件职责、依赖、扫描与迁移对应统一见[后端模块与工程规范](./admin-backend/docs/module-architecture.md)，本节不重复维护另一份目录树。App `/v1/app/**` 继续使用数据库 Bearer；后台其余 `/v1/**` 与 AI `/v1/ai/**` 继续 JWT/RBAC，既有 JSON、204、SSE 与附件契约保持。

App已直接接入新后端 `/v1/app`，旧 `backend/` 保留但不再供App调用；数据库迁移开关、环境配置及真实短信/支付接入边界见[App 后端运行说明](./admin-backend/docs/app-api.md)。结构迁移的验证范围见[验收记录](admin-backend/docs/module-architecture.md#6-编码与测试)，当前前端联调与构建说明见[App说明](./app/README.md)。

## 4. 下一次“只搭骨架”的交付边界

| 可以创建 | 不在骨架任务内 |
|---|---|
| app、backend 和约定的基础目录 | 登录、商品、拼单、订单等业务实现 |
| 真实可解析的构建配置和锁文件 | 占位接口、伪造返回数据、虚构测试成功 |
| .gitignore、.editorconfig、环境配置示例与 README | 含真实密码、令牌、支付密钥的配置 |
| 空目录所需的 .gitkeep | 批量生成无用途的空 Java 类或 .vue 页面 |
| 获明确授权的最小框架入口 | 建表迁移、初始化真实数据库、支付接入及部署 |

“只建目录”与“可启动工程”不同：缺少 App.vue、main.ts、Java 启动类等入口时，不宣称工程可以启动。后续若要求可运行骨架，则只加入启动所必需的入口和空白首页；业务开发仍是独立范围。

骨架不应通过关闭全部安全检查、伪造数据库连接或吞掉配置错误来制造“启动成功”。

## 5. 模块职责与编码约定

### 5.1 前端

- 页面负责展示、交互和调用业务接口；金额结算、库存判断和角色权限在后端最终校验。
- 可复用组件不直接修改他人购物袋或账户数据；公共状态通过明确的 action 更新。
- 支付、分享和安全存储的平台差异集中在 platform；只为实际差异写条件编译。
- H5 专用 DOM/浏览器 API 不直接进入三端共用页面逻辑。
- 前端不硬编码密钥，不用普通本地存储保存 App 登录凭证。
- 页面包含需要的加载、空态、错误、禁用和重复提交控制；完整视觉跟随用户提供的参考图。

基础主题来自 [Figma 设计](https://www.figma.com/design/xOtx2rF8KYQnA6f1Wul5Wy/Untitled?node-id=1-2&m=dev)。[tokens.scss](./app/src/styles/tokens.scss) 统一保存颜色、字号、间距和圆角，[uni.scss](./app/src/uni.scss) 映射 uni-app 变量。页面和组件可通过 Sass `@use` 引入共享变量。

需要顶部吸顶的页面将 `AppHeader` 放入 `PageShell` 的 `#header` 插槽。导航栏和顶部安全区共用底色，默认暖白；页面可用 `header-background` 覆盖，例如商品详情的浅米色。

收货地址按Figma节点107:2、108:98展示：列表默认隐藏编辑/删除，仅点击“管理”后显示，点击“完成”隐藏，管理期间不触发选址返回。新增/编辑使用独立pages/address/edit，底部保存按钮固定；新增只初始化本地表单，不请求接口，点击保存才POST，成功返回列表后由onShow刷新地址。楼栋自由填写、房间选填，只PATCH实际修改字段。设默认与本次选址相互独立，收货电话在列表脱敏、表单完整展示；地址页底部不展示预计送达标语，不为此读取SH01。

商品详情按Figma节点141:193在口味下方添加购买数量，复用QuantityStepper的可选胶囊样式和min/max边界。默认1，详情页单次最多10件且不超过当前规格库存；切换规格或刷新库存时调低超限数量，售罄禁用选购。加减只改变本地状态，加购和加入本人拼单按所选数量累加，立即购买将所选数量带入结算草稿、报价及下单。此为详情页单次选择上限，不修改现有接口1～99的契约或其他页面规则。

购物袋空态按Figma199:31还原中间内容，保留现有AppHeader和BottomNav。无商品时隐藏地址、优惠券、结算栏和无当前团的开团宣传，复用EmptyState插图插槽、ProductCard推荐样式；已有有效团仍可查看。空态挂载时CT02(page=1,pageSize=2)获取推荐，不请求分类，不虚构商品或销量；名称、图片、首个规格、单买价及可售状态使用接口字段。拼单优惠标签仅用于拼单价低于单买价的商品；“寝室必备”为固定推荐文案。去逛逛/更多推荐进入分类，卡片进入详情，“＋”沿用首个规格加购；加购切回正常袋，移除最后商品重新展示空态。推荐为空或失败时隐藏推荐区，保留选购入口，错误统一Toast，不增加重试入口；窄屏文字换行，双列卡片自适应。

拼单按Figma196:30、196:159拆分pages/group/create创建页和pages/group/invite邀请页，pages/group/index继续承担加入、共同选购和结算。购物袋无当前有效团时进入创建页；取消或过期后可发起新团，不重开旧团、不复制旧成员和旧团商品。创建页使用本人地址和购物袋商品，本地独立勾选/调整数量，默认沿用购物袋勾选；不修改个人袋。点击创建才GR01(addressId)，成功后按新groupId逐项GR05写入选中商品，再GR02进入邀请页；已收到ID但商品写入失败时转该团详情，不自动再次开团。人数使用SH01.groupRules，不添加接口不支持的人数设置或手填寝室快照；预估商品拼单价不含配送费，正式金额以结算报价为准。

邀请页从GR02读取实际成员、楼栋、房间可见范围、32位口令及截止时间，沿用约5秒静默轮询和open倒计时规则；团结束后隐藏二维码、禁用分享。二维码由本地qrcode-generator生成，编码服务端invitationUrl，无公开链接时编码真实口令，不使用设计稿示例二维码/短口令；未配置公开链接时禁用“复制链接”。原生加入页支持扫码预览后确认加入；H5可粘贴口令。分享能力集中platform/group-invitation：H5复制邀请内容提示用户发送，原生调系统分享面板选择微信/QQ；未接入微信/QQ专用SDK，不声称已直达好友。保存海报使用动态二维码生成PNG，H5下载、原生申请相册保存；不含联系人及电话。规则不照抄设计中的AA、固定减免或送达承诺。

确认订单的支付方式保持单行，默认微信，点击右侧从底部选择微信/支付宝，无底部取消按钮；选择只改本地状态。密码面板沿用[Figma节点143:305](https://www.figma.com/design/xOtx2rF8KYQnA6f1Wul5Wy/Untitled?node-id=143-305&m=dev)的圆角、遮罩、动态两位小数金额、六位密码格与数字键盘；第六位自动确认，支持删除与关闭。请求期间禁止重复输入和关闭，失败Toast并清空重输。BottomSheet提供公共弹层；不显示未实现的钱包余额、指纹、密码找回或模拟支付文案，不绘制设备状态栏和手势条。确认页只有底部标准“提交订单”按钮，不出现“确认上次订单”或恢复说明；未知提交在内部按原键原体核实，标准提交沿用原单。已创建成功的订单不得继续标记为未知草稿。

主按钮和选中项使用深绿。青柠绿配深绿文字，用于活动、邀请和拼单提示。页面使用暖白背景，卡片使用白底。大号金额保留原稿橙红色，小号金额及说明使用更深的颜色。支付、配送和售后状态同时显示可读文字。状态栏和手势区域由各终端处理。

### 5.2 后端

- 新后端模块和依赖边界按 3.4 与[模块规范](./admin-backend/docs/module-architecture.md)；3.3 仅描述旧 backend。
- Controller：请求解析、输入校验、身份上下文和响应映射，不直接执行交易 SQL。
- Service：业务规则、权限校验、状态转换和事务边界。
- Mapper：数据库查询和写入，不决定支付或业务权限。
- Entity：数据库映射；DTO：对外输入输出，禁止直接把密码哈希等 Entity 字段序列化给客户端。
- 参数化查询；动态排序字段使用服务端白名单，不拼接任意客户端 SQL。
- 数据库事务由 Spring 管理，避免同类自调用使事务注解失效；外部支付请求不置于长事务内。
- 模块之间优先通过业务 Service 协作；不建立另一套复杂领域框架或通用插件体系。

### 5.3 命名与文件格式

| 内容 | 约定 |
|---|---|
| Vue 组件 | PascalCase.vue；页面目录与路由段使用小写 kebab-case |
| TypeScript | 类型名 PascalCase；变量、函数 camelCase |
| Java | 包名小写；类 PascalCase；方法、字段 camelCase |
| 数据库 | 表与列 snake_case；金额列以 _cents 结尾 |
| API JSON | 字段 camelCase；ID 字符串化 |
| 新文件 | UTF-8 无 BOM、LF；前端/配置 2 空格，Java 4 空格 |
| 现有文件 | 编辑前检查并保留编码、换行和无关改动，不顺手全量格式化 |

注释解释必要原因，不复述代码。生产默认配置不放本地路径或开发者机器专属值。

## 6. App接口设计与前后端通信规范

本章约定新业务统一协议，完整逐接口字段以[App接口设计2.5](./docs/design/app-backend/接口设计.md)为唯一来源，页面调用以[页面交互接口对照2.5](./docs/design/app-backend/页面交互接口对照.md)为准。设计从App用户动作独立推导，支持用户确认的三端Bearer、手机号验证码登录及自动注册、全天营业和地址自由填写，不继承原表或原业务接口。

本次定义35个App接口，不设计经营端URL、请求或响应。app的请求、独立字段类型、Pinia和页面已直接使用admin-backend新契约；不提供旧接口兼容层。验证码发送/登录/绑定及首次设密已有前端入口，真实短信渠道仍需接入。短信平台、支付通知、人工审核、配送更新和对账是后端依赖，不能当作App可直接调用的能力。

### 6.1 路径、请求与字段

| 项目 | 约定 |
|---|---|
| 前缀 | 后端/v1/app；H5默认/api/v1/app由代理移除/api；原生完整地址以/v1/app结尾 |
| 方法 | GET只读；POST创建或业务命令，批量规格查询明确为只读POST；PATCH局部修改；PUT设置目标值；DELETE移除 |
| 正文 | application/json，直接发送业务字段；GET无正文，query不包data |
| JSON字段 | camelCase；数据库snake_case通过DTO映射 |
| 当前端 | 请求层统一发送X-Client-Type=h5/ios/android；用于记录登录端及筛选支付场景，不改变Bearer传输方式、不赋予权限 |
| 认证头 | 受保护请求统一`Authorization: Bearer <sessionToken>`；匿名请求不发空头，不从Cookie、query或正文读取会话令牌 |
| ID、版本 | API均为十进制字符串；MySQL有符号BIGINT，前端不转Number |
| 金额 | integer，整数分，0～2147483647；显示为元时两位小数 |
| 时间 | UTC ISO 8601；外层timestamp用于倒计时校准 |
| 时间显示 | App与后管页面统一`YYYY-MM-DD HH:mm:ss`，24小时制、各部分补零，如`2026-11-30 16:20:05`；按设备本地时区显示，由App的`utils/display.ts`、后管的`utils/time.ts`集中格式化。倒计时/耗时继续使用分秒或秒，不套用日期格式；存储与接口传输仍使用UTC |
| 枚举 | 使用接口文档明确列出的稳定值，不把页面中文文案当状态 |
| 空值 | 空数组[]，可空字段null；PATCH省略不改，只有明确允许字段可显式null |
| 分页 | page从1起默认1，pageSize默认20、范围1～50；响应items/page/pageSize/total |
| 校验 | 拒绝未知字段、重复规格、越界数量；身份、价格、库存、角色由后端校验 |

每个接口必须独立列出输入/输出字段表，字段含中文名称与用途、类型、必填/可空、长度/枚举/数量/单位；嵌套对象和数组展开到叶子字段，不能仅写“返回某DTO”或用示例JSON代替字段定义。

后端OpenAPI与前端独立请求/响应类型必须与字段表一致，明确description、example、required/nullable和约束。表字段只保存必要业务事实，展示状态、可售库存、默认规格、人数和按钮权限按其原始数据计算，不能为每个响应字段机械新增列。

### 6.2 统一响应

所有普通App接口使用模板Result包装，包括成功、失败、DELETE、退出和改密；无业务数据返回data=null，不返回裸对象或HTTP204。

| 字段 | 类型 | 含义 |
|---|---|---|
| code | integer | 成功0，失败为接口文档规定的数字码 |
| success | boolean | 与code一致，成功true |
| message | string | 可供Toast提示的用户说明，禁止SQL/堆栈/渠道原始错误 |
| data | 具体对象/数组/null | 本接口业务数据；失败为null |
| traceId | string | 请求追踪ID，与X-Trace-Id一致 |
| timestamp | string(datetime) | 响应生成时间，UTC |
| details | object/null | 成功null；仅明确约定的受控错误细节 |

HTTP成功200、创建201；同一订单提交键返回原单或按业务状态复用已有支付记录时200。失败使用对应400/401/403/404/409/429/503/500并仍返回Result。请求层同时检查HTTP和code/success，成功解包data，失败统一Toast显示message。字段校验details.fields仅含field和message；其他未定义详情的错误返回details=null。

支付Controller的路径变量显式声明`@PathVariable("orderId")`或`@PathVariable("paymentId")`，不依赖编译器保留Java参数名；创建支付、查询支付和付款确认均按此绑定，避免IDE增量编译后合法请求返回40001。

### 6.3 会话、请求层与交互

- H5、iOS、Android统一使用`Authorization: Bearer <sessionToken>`传递随机会话令牌；后端不签发Set-Cookie、不读取认证Cookie，不保留Cookie兼容认证。
- 两种登录的三端响应都包含非空sessionToken、客户展示资料和expiresAt。X-Client-Type为h5/ios/android，仅记录登录端和筛选支付能力，不选择认证传输方式或提供权限。
- H5通过platform/session-storage将令牌保存在uni本地存储（浏览器localStorage）；iOS/Android将令牌保存在Keychain/Keystore。Pinia恢复资料、到期时间和登录状态，请求层从平台存储恢复令牌；原生令牌不复制到普通持久化缓存。
- 刷新或重启时须同时有未过期资料和令牌才恢复登录；缺少令牌、缓存损坏或到期时清理本地会话，不自动调用/me。退出、首次设置/修改密码及对应会话40101时，清除内存和持久化令牌，旧请求不误清新会话。
- H5可继续走开发代理/生产反代转发API和Authorization，不依赖Cookie；跨域直连由CORS允许实际来源及必要请求头，预检OPTIONS不要求会话。请求不启用withCredentials或credentials: include，服务端不启用Cookie跨域凭证。
- 账号密码与验证码登录均返回同一客户结构：id、username（手机号新客户可空）、nickname、phone（未绑定可空）、hasPassword、createdAt。phone是已验证登录号码，不能从收货电话自动绑定。
- AC06发送login/bind_phone/set_password用途短信，AC07验证码登录；已有号码回原客户，新号码自动注册并登录，nickname初始“新同学”，username/password_hash暂空，不设置默认密码。登录页须明确自动注册行为并由用户同意协议。
- AC08提供已有账号首次绑定手机号，验证当前密码和该号码的绑定验证码；不自动合并被不同客户使用的手机号。AC05区分已有密码的修改和无密码客户的首次设置，后者验证已绑定号码的set_password验证码并同时设置唯一username和密码。
- 短信验证码是6位数字字符串，Redis只存带盐哈希和验证上下文/TTL。初始建议5分钟有效、60秒重发和5次错误上限，手机号/IP/全局额度由后端配置执行；验证码一次消费、重发废弃旧码，不能混用手机号/用途/客户。
- 不增加CSRF接口、专用Cookie、校验头或自动重试；不为本地身份恢复新增/me或资料探测接口。未登录不读地址/订单等私有数据。
- Pinia持久化可展示资料和到期时间，本地资料不是授权依据。新契约会话失效使用HTTP401及code=40101，按请求发出时的会话版本清理，避免旧请求清掉新登录。
- 首页读取用骨架屏，每次进入重读商品；其他请求沿用统一loading。错误使用Toast，空数据使用EmptyState，不新增页面错误块、LoadState或通用重试入口。
- 个人购物袋为本地状态，多人拼单清单由服务端保存；CT04批量刷新规格，不为每次本地加减请求服务端CRUD。

### 6.4 报价、幂等与交易

- 个人购买无地址仍可进入确认页，先展示本地清单和备注；选址后CK01报价。拼单直接使用团地址快照，不依赖个人地址列表。
- 店铺全天开放，不按星期或时段判断是否可下单。SH01的canOrder由必要店铺配置和当前端实际支付能力计算，不返回营业时段或营业状态字段。
- 地址使用buildingName、room、recipientName、recipientPhone、isDefault；buildingName由用户直接填写，不发送locationId或查询配送位置。个人报价/下单校验本人地址和必要字段，团单使用团快照；团/单保存收货文字快照，不受常用地址修改或删除影响。
- 报价不持久化、不占库存、不锁团，不增加签名密钥/报价令牌；下单confirmation是用户确认摘要，服务端独立重算并逐项比较，发生变化必须重新确认。
- 仅OR01要求Idempotency-Key UUID，对应orders.submission_key，在付款客户范围内唯一。同键只返回首次成功创建的原订单，原单已关闭也不重新创建；不保存请求摘要、不再返回40906。修改内容须在原结果明确后重新确认并开始新的提交，不能用同键修改原单。
- 下单超时先OR02查原提交结果；not_found不能证明失败，只能原键原体重试。按客户保存未决记录，不跨账号恢复或擅自换键。
- GR01、PY01、RF01不再另收请求键或保存请求摘要。开团每次成功创建一团，提交期间禁用且超时不自动重发；不因简化而限制用户只能发起一个团。
- 同一订单只有一个未决渠道支付，同场景复用原paymentId，不同场景返回40907；商户支付单号和渠道收款流水保留。未知结果查原支付，不新建第二笔收款。客户端SDK回调不决定支付成功。
- 退款按原支付、在途申请与剩余额度处理，系统通知复用已有系统申请；商户退款单号和渠道退款流水保留，不因为通知重复就创建另一笔退款。
- 库存流水以(order_id,variant_id,kind)业务组合唯一，不生成额外事件键。库存占用、实扣/释放、支付认领、配送创建和渠道退款按数据库文档的事务、状态及业务唯一约束执行；退款以渠道确认结果为准。

### 6.5 设计范围与待确认规则

只定义App调用契约；经营端、AI和模板系统现有入口不在本轮设计中。数据库名统一dorm_pocket，新表使用customers、products、orders等业务名称，不添加项目缩写前缀。全天营业和地址自由填写已确认；费用/拼单参数、实际交付方式、付款时点与售后政策见设计总览待确认事项，不能用UI示例代替真实经营数据。

## 7. 数据与交易约定

- 表结构以数据库设计为准，使用 MySQL 类型、外键、索引和实际执行的 CHECK；不使用其他数据库专属语法。
- 分类表统一命名为categories，中文名称为“分类”；商品通过products.category_id关联categories.id。
- 实际库存on_hand_quantity和已占用库存reserved_quantity合入product_variants；可售库存实时相减，不建独立库存余额表。库存操作按规格id升序锁行、同事务写stock_movements；资料编辑仅更新自身字段，不能以旧整行数据覆盖库存。
- 每张表须在自己的字段表中完整列出所有字段，包括实际存在的主键、创建时间和更新时间，并逐项说明类型、必填/默认、中文用途和约束；不使用“含通用字段”等说明代替字段行，字段按各表实际设计列出。
- MySQL datetime(6) 不含时区，写入和读取都按 UTC 解释；显示时转换为用户时区。
- 迁移文件使用 V1__description.sql 等 Flyway 命名；已应用迁移不回写修改，后续变更追加新迁移。
- 数据库所有权、权限和会话撤销由后端校验；自增 ID 不能视为访问凭证。
- SKU 库存、订单、支付和退款保存在 MySQL；Redis 不作为它们唯一的数据来源。
- 商品数量、单价、订单快照、优惠和配送费需能逐项核对；拼单价已计入单价时，不能在订单级重复扣同一优惠。
- 占库存、支付认领、释放库存和配送任务创建必须幂等；多 SKU 按固定顺序加锁。
- 所有真实成功收款均记录；一个订单只认领一笔履约付款，额外或迟到的收款走异常退款流程。
- 退款累计限额要同时考虑已成功及在途退款，在锁定付款记录后检查，防止并发超退。
- 拼单付款方案暂按发起人合并付款；成员退出、锁定、取消和退款按设计2.5的状态、权限与事务约束实施，仍待确认的经营参数在设计总览标记。

## 8. 认证与安全

- App账号密码注册AC01和登录AC02不执行Redis限流；客户和会话存于MySQL，Redis不可用不阻断这两个接口。短信发送及验证码登录仍使用Redis校验与限流。
- 账号密码及手机验证码规范见需规6.6；密码Argon2id哈希，phone非空唯一，仅验证码验证后保存。账号/短信注册不能指定经营者或配送人员角色。
- 新业务以customer_sessions管理会话有效期和撤销，三端统一Bearer；数据库只保存token_hash，不保存令牌明文，不改用后台JWT或增加刷新令牌体系。不签发或读取认证Cookie，不重新引入CSRF。当前backend代码本轮不改。
- 两种登录均签发同一模型的新会话；退出撤销当前会话，首次设置密码/改密撤销全部旧会话，禁用账户不能借验证码登录绕过。
- 本地客户缓存仅用于恢复页面展示，不是权限依据；到期时间取后端expiresAt，不由前端延长。新契约失效会话按HTTP401和Result code=40101处理，并核对请求会话版本；其他登录错误不误清新会话。
- 不记录密码、密码哈希、短信验证码/其哈希、完整登录令牌、支付密钥及完整手机号等不必要的个人信息；本人接口可返回绑定手机号供本地展示，界面默认脱敏。
- 所有敏感接口检查角色和资源归属，不能仅凭地址、拼单或订单 ID 放行。
- CORS只允许实际前端来源，放行Authorization、Content-Type、X-Client-Type、Idempotency-Key等契约所需请求头及对应方法；OPTIONS预检不要求会话，按需暴露X-Trace-Id、Retry-After响应头，不启用Cookie凭证。
- 支付通知验签、核对金额和订单；前端支付回跳不代表付款成功。
- 未确定身份验证渠道前，不提供无验证的密码重置。

## 9. 配置、环境与依赖

- app 配置只放可公开项，例如 API 地址和公开 App 标识；VITE_ 变量会被打包，不能用于藏密钥。
- 前端集中环境入口为 `src/config/environment.ts`，Vite 以 `mode` 选择 `development`、`test`、`production`，不以 `NODE_ENV` 区分业务环境。构建时通过 `config/resolve.ts` 校验地址后注入只读 `__DORM_CONFIG__`；运行时不依赖浏览器 URL 对象解析 App 地址。
- `.env` 保存共用值，`.env.development` / `.env.test` / `.env.production` 保存各环境公开值，本机覆盖写入对应 `.env.<mode>.local`（忽略提交），CI 可用同名进程变量覆盖。各环境地址按实际配置，未提供时保留空值，不虚构域名。App 缺少完整 HTTP/HTTPS 地址、H5 非同源前缀时拒绝构建；H5 开发代理缺少目标时拒绝启动。不额外强制生产 App 使用 HTTPS。
- H5 命令 `build:h5:dev` / `build:h5:test` / `build:h5:prod` 与 App 命令 `build:app:dev` / `build:app:test` / `build:app:prod` 分别显式指定上述 mode；`build:h5` / `build:app` 为生产别名。开发运行使用 `dev:h5` / `dev:app`，测试运行使用 `dev:h5:test` / `dev:app:test`。App 共用 iOS/Android 资源，原生打包仍需 HBuilderX 等平台工具验证。
- admin-backend按用户要求直接在application-dev.yml、application-test.yml、application-prod.yml填写数据库、Redis、AI及后台配置，不要求配置环境变量；实际凭据不提交，外部同名覆盖仍遵循Spring Boot标准优先级。
- 新后端公共配置在application.yml，spring.profiles.default=dev；通过启动参数/IDE Active profiles切换test或prod。原dorm配置已并入三环境文件，无需叠加dorm；三环境使用MySQL且库名统一dorm_pocket，端口默认3000，以实例区分环境。Maven/JUnit独立H2配置只放src/test/resources，不打入发布JAR；真实MySQL/Redis测试继续隔离运行。实际字段见[App后端运行说明](./admin-backend/docs/app-api.md)。
- 新App认证不配置Cookie名称、Secure或SameSite；三端登录与请求统一Bearer，代理须转发Authorization。旧backend的Cookie配置不复制；App缓存升级为v2，新契约要求重新登录，不使用旧Cookie或仅资料缓存恢复身份。
- 本地真实配置不提交；提供不含可用密钥的示例文件和必填项说明。
- 短信签名、模板ID、渠道凭据和发送额度由后端环境配置提供；未配置不假装发送成功，不提供固定生产验证码；文档校验不发送真实短信。
- Spring Boot后端读取对应profile的YAML，不读取前端.env；README写明填写位置与切换命令。
- 开发、测试和生产统一使用数据库名称 `dorm_pocket`。各环境使用独立 MySQL 实例，以主机、端口及凭证区分。
- Maven Wrapper、Maven 依赖和 npm lock 文件纳入版本控制；忽略 node_modules、dist、unpackage、target、日志和本地敏感配置。
- App 安全存储模块包含 UTS 与原生 Kotlin/Swift 混编，使用 HBuilderX 4.25+ 且与当前 uni-app 编译器兼容的版本；CLI 额外锁定匹配版本的 `@dcloudio/uni-uts-v1`。添加或修改原生模块后重新制作自定义调试基座/云打包，普通标准基座不能直接验证该模块。
- 后续部署采用 Docker Compose；生产连接与备份策略在部署任务中定义，本轮不生成服务。
- 短信发送及验证码登录的Redis校验或限流失败时受控拒绝，不影响账号密码注册和登录。

## 10. 验证与交付

| 工作类型 | 必要验证 |
|---|---|
| 仅规范文档 | 路径、文档链接、版本和约定一致；无编码损坏 |
| 仅目录/配置骨架 | 检查目录、JSON/YAML/XML 结构、依赖坐标及必要配置，不声称服务已启动 |
| 可运行骨架 | 实际安装/解析依赖，执行 H5 构建与后端编译，验证最小启动和退出 |
| 新业务或修复 | 运行与变更相关的测试、类型检查/构建；重要安全和交易分支有回归 |
| 三端发布 | H5 构建外，还要验证 App 构建、签名、真机和支付/安全存储差异 |

- 建立工程时再定义 package.json 脚本及准确命令，README 与 CI 使用同一套命令。
- 后端以 Maven Wrapper verify 作为构建检查入口；真实 MySQL 集成测试使用独立库或 Testcontainers，不能用 H2 代替锁和 MySQL 方言测试。
- 交易检查包括并发最后一件库存、拼单锁定、同一订单提交键并发只建一单、同键变更正文仍返回原单、原单关闭后同键不新建、支付回调重放、迟到支付、超时释放及并发退款上限；同订单只保留一个未决支付，重复系统通知不重复创建退款申请，库存实扣/释放只执行一次。
- 认证检查包括大小写账号冲突、改密和会话签发并发、退出、禁用账户、越权和限流；两种登录三端均返回非空sessionToken且无Set-Cookie，只有Cookie没有Bearer不能访问私有接口；校验缺失/无效/过期/撤销令牌、跨域预检和Authorization转发。
- 新短信认证实现须验证同号并发自动注册、已绑定号码复用客户、验证码过期/重放/错误上限/重发失效/用途与归属隔离、Redis失败、手机号绑定冲突、无密码账户首次设置及两种登录的禁用/会话规则。
- 前端认证回归覆盖匿名启动不请求/me、H5刷新后恢复Bearer、原生安全存储恢复、昵称同步、缺少令牌/缓存损坏/过期、退出/改密/401清理、旧请求不误清新会话及未决订单按用户恢复。模拟安全驱动的测试只验证接线与凭证传递；iOS/Android需另外验证杀进程重启、退出后重启、密钥失效与网络失败。
- 如环境、凭证或真机缺失，交付时说明未执行项与原因，不能将静态检查描述为端到端通过。

## 11. 后续功能规格模板

每个功能开始前可直接按以下结构写入对应任务或文档；简单变更使用简版，不要求为小改动批量新增文件。

~~~markdown
# 功能名称

## 目标与需求编号
关联需规中的编号，描述用户能完成什么。

## 范围
本次包含的行为、角色和明确暂缓项。

## 页面与交互
入口、字段、动作、加载/空态/失败态、平台差异。

## 业务规则与状态
前置条件、计算规则、合法状态转换、权限、超时及异常。

## 接口契约
方法、路径、字段、HTTP 状态、错误码与幂等。

## 数据变更
涉及的表、迁移、唯一约束、事务及锁定顺序。

## 验收与验证
列出可观察的正确结果、重要失败路径及实际执行的检查。

## 待确认项
只记录仍影响实现的具体问题，区分既定规则和建议。
~~~

## 12. 交付顺序与当前状态

1. 当前：用户端请求、字段类型、认证、自由地址、商品、拼单、报价确认、订单、支付拉起与退款交互已直接接入admin-backend的/v1/app；三端统一Bearer，无旧契约适配。运行及验证边界见 [app/README.md](./app/README.md)。
2. 当前：backend为保留旧工程，不再由app访问；admin-backend保持35个App入口，与后管JWT和AI模块隔离。
3. 当前：用户端app、运营端与AI模板目录已存在。设计2.5包含17张无项目缩写前缀表、35个App接口及14页交互（地址列表与表单拆页）；三端统一Bearer，仅订单保留提交键，支付/退款按业务单号和状态处理，实存/占用合入规格，店铺全天开放，地址自由填写，支持短信登录自动注册。各表完整列字段，经营端接口暂缓。35个App接口与17表迁移已在模板后端实现，App已使用新服务。
4. 下一步：按[运行说明](./admin-backend/docs/app-api.md)配置、检查并启用迁移；经营参数、真实短信/支付供应商与验签通知及经营侧处理入口另行接入。App已接线，真实渠道未开通时如实提示不可用；未完成实际支付及履约前不宣称可生产交易。
5. 当前实现：admin-backend 已完成 admin/app/ai 入口模块与共享 business 的代码迁移，已同步扫描、模型、异常边界、安全接入、测试引用与工程文档；旧backend保留，数据库迁移启用方式保持；完整SQL额外包含App联调店铺、分类、商品、规格和初始库存流水。本次重构已通过 JDK21 全量测试与 JAR 打包，隔离 MySQL/Redis 回归及验证范围见[验收记录](admin-backend/docs/module-architecture.md#6-编码与测试)。

## 13. 变更记录

| 版本 | 日期 | 说明 |
|---|---|---|
| 0.1 | 2026-11-18 | 按已确定的 uni-app、Spring Boot、MySQL 方案定义工程骨架和开发范式 |
| 0.2 | 2026-11-18 | 增加 AGENTS.md 工作指引入口及文档读取约定 |
| 0.3 | 2026-11-19 | 细化前端文件放置规则、后端内部包职责及模块调用关系 |
| 0.4 | 2026-11-19 | 创建 frontend、backend 目录骨架及空目录占位文件，同步实际交付状态 |
| 0.5 | 2026-11-19 | 定义用户、拼单、订单、支付、退款、经营端及配送接口，统一请求响应、错误、幂等和联调规范 |
| 0.6 | 2026-11-19 | 统一应用 API 的成功与失败响应体，同步前端解包规则及接口示例 |
| 0.7 | 2026-11-19 | 同步表设计 0.4。细化交易幂等、退款和配送字段映射以及回调处理边界 |
| 0.8 | 2026-11-19 | 根据 Figma 定义前端基础主题与 uni-app 变量入口 |
| 0.9 | 2026-11-19 | 加入用户端 Figma 页面、共享组件和本地购物预览 |
| 0.10 | 2026-11-20 | 实现核心后端接口，新增 Swagger 中文字段说明，标记支付与履约边界 |
| 0.11 | 2026-11-20 | 结算预览改为非承诺估算；移除报价签名令牌与密钥，下单按请求实时定价 |
| 0.12 | 2026-11-20 | 分类增加可选图标地址，贯通数据库迁移、公开与经营端接口 |
| 0.13 | 2026-11-20 | 用户端接入现有接口，逐接口请求响应类型独立存放，增加同源代理、会话/CSRF、地址及拼单操作、服务端报价和幂等下单恢复 |
| 0.14 | 2026-11-23 | 前端集中配置，H5/App 按 Vite mode 对应开发、测试、生产命令，分离同源代理与 App 直连地址并在构建前校验 |
| 0.15 | 2026-11-23 | 按用户要求移除生产 App 强制 HTTPS 的构建限制，所有环境接受完整 HTTP/HTTPS 地址 |
| 0.16 | 2026-11-23 | 商品摘要返回首个上架规格 defaultSku；首页与分类卡片展示该规格及价格，点击「＋」直接加购，详情继续支持规格切换 |
| 0.17 | 2026-11-23 | 接口失败统一弹窗提示，移除页面错误文本及通用重试入口，隐藏服务端技术信息并合并并发错误提示 |
| 0.18 | 2026-11-24 | 请求层统一加载弹窗并管理并发计数及异常关闭，移除页面内加载文字 |
| 0.19 | 2026-11-24 | 移除公共加载/错误状态组件和页面错误回调，响应处理层自动弹窗展示后端 message 并去重 |
| 0.20 | 2026-11-24 | 统一错误提示改用 Toast，无图标、3 秒自动关闭，不使用错误确认弹窗 |
| 0.21 | 2026-11-24 | Pinia 登录状态持久化并直接本地恢复，取消自动 /me 探测；App 接入系统安全存储，退出/改密/401 清理，保留按用户恢复的下单幂等记录 |
| 0.22 | 2026-11-24 | 首页每次进入读取改用骨架屏，关闭首页读取的全局加载提示，不保留上次商品；错误继续 Toast，加购及其他页面沿用默认加载提示 |
| 0.23 | 2026-11-24 | 新增纯展示 EmptyState 空数据组件并接入列表及详情空态；正常空结果和接口异常导致的空数据统一展示，错误仍由 Toast 提示 |
| 0.24 | 2026-11-24 | 按后端环境配置 Cookie Secure 及名称，修复局域网 HTTP H5 登录 CSRF Cookie 被浏览器拒绝的问题，保留 CSRF 校验与生产 Secure 策略 |
| 0.25 | 2026-11-24 | 按用户要求移除 CSRF 接口、专用 Cookie、校验、请求头和前端获取/重试，保留登录会话与权限校验，同步接口规范和回归测试 |
| 0.26 | 2026-11-25 | 用户端 frontend 改名为 app，登记运营端及 AI 模板现状，定义 system/ai/dorm 模块、50 个现有接口迁移去向、身份与数据兼容及分批验收计划 |
| 0.27 | 2026-11-25 | 移除 backend 经营端 4 个 Controller、20 条路由及 operator 路由授权；保留用户端和业务服务，同步迁移计划、接口设计状态及回归测试 |
| 0.28 | 2026-11-25 | 改为基于 app 13 页在模板 dorm 域重建：14 张 dp_* 表、32 个 /v1/app 接口、页面动作映射；复用数字 Result，隔离学生会话与后台 JWT，归档旧迁移计划 |
| 0.29 | 2026-11-25 | 修正确认订单页无地址即报错并隐藏清单的问题；无地址正常展示本地清单/备注，选址后报价及提交；拼单不依赖个人地址列表，保留原幂等恢复流程 |
| 0.30 | 2026-11-25 | 修正地址表单楼栋空列表点击无反馈；编辑保留原楼栋名称并仅 PATCH 变更字段，避免未修改的停用交付点阻止联系人编辑；真实配送配置不使用设计示例代填 |
| 0.31 | 2026-11-25 | 从App用例独立重设20张无项目缩写前缀表、32个App接口及13页交互；逐接口展开字段，经营端契约暂缓；替换原设计入口并重写第6章统一通信规范 |
| 0.32 | 2026-11-25 | 数据库20张表逐表展开完整字段，明确各自主键和时间列；移除隐含通用字段说明，保留各表实际字段差异 |
| 0.33 | 2026-11-25 | 增加customers.phone唯一已验证手机号；验证码登录新号自动注册、已有号复用客户，账号密码可暂空；补齐发送/登录/首次绑定3接口及首次设置密码交互，共35个App接口，验证码存Redis短期状态 |
| 0.34 | 2026-11-25 | 按全天营业移除营业时段、时区及营业开关；按自由填写地址移除配送位置表/接口和关联字段，楼栋文字直接入地址并复制团/单快照；同步设计2.2，共18张表、34个App接口 |
| 0.35 | 2026-11-25 | 分类表统一命名为categories（分类），同步表清单、关系图、商品外键、接口字段来源和设计总览 |
| 0.36 | 2026-11-25 | 实际库存和已占用库存合入product_variants，删除独立库存余额表；保留库存流水，明确规格行锁、原子占用/实扣/释放及资料编辑不覆盖库存，同步设计2.3共17张表 |
| 0.37 | 2026-11-26 | 精简请求去重字段，仅保留orders.submission_key及原提交查询；移除开团/支付/退款额外请求键、请求摘要和库存事件键，保留商户/渠道单号及状态、事务和业务唯一约束，同步设计2.4 |
| 0.38 | 2026-11-26 | 新App契约统一H5/iOS/Android Bearer，两种登录均返回非空sessionToken，不签发或读取认证Cookie；补齐H5持久化、三端恢复/清理、CORS及验收规则，同步设计2.5；本轮仅改文档 |
| 0.39 | 2026-11-26 | 在admin-backend实现设计2.5的34个App接口和17表迁移，独立Bearer安全链、交易并发与MySQL/Redis测试；增加App独立OpenAPI和运行配置，前端暂不对接，供应商实际接入待完成 |
| 0.40 | 2026-11-26 | 制定 admin/app/ai 入口模块与共享 business 规范，明确目录、文件职责、依赖、扫描及迁移边界；同步指引与技术文档，仅改规范，未搬代码或改变接口 |
| 0.41 | 2026-11-26 | 执行 admin/app/ai 与共享 business 代码迁移，分离入口 DTO、持久化模型和领域失败原因，收拢扫描与公共权限契约；保持路由、身份、交易及部署配置，前端未切换，重构已通过全量测试、打包与隔离依赖回归 |
| 0.45 | 2026-11-26 | App直接接入新后端34接口，重写请求/类型与三端Bearer持久化，更新商品/地址/拼单/报价/订单/支付退款交互；初始化SQL补充示例店铺、5分类、2商品、4规格及库存流水 |
| 0.44 | 2026-11-26 | 默认管理员与预生成Argon2id密码哈希直接加入初始化数据，导入即可登录，移除额外密码工具及流程 |
| 0.43 | 2026-11-26 | 整理后管与App共23表完整初始化、角色/菜单/权限及授权；后台新增用户与登录统一Argon2id |
| 0.42 | 2026-11-26 | Java根包和代码目录统一为com.dorm，启动类DormApplication，Maven坐标com.dorm:dorm-backend；同步扫描/测试/IDE运行配置、应用名、Docker与工程文档 |
| 0.46 | 2026-11-26 | 后端默认dev，数据库/Redis/AI直接在dev、test、prod YAML填写；统一dorm_pocket，合并旧dorm配置；隔离自动化测试H2配置并同步启动说明 |
| 0.47 | 2026-11-26 | 移除App账号密码注册和登录的Redis限流依赖，保留短信相关校验与限流；同步接口及技术说明 |
| 0.48 | 2026-11-27 | 根据Figma重做地址列表和独立新增/编辑页；管理模式显示编辑/删除，支持设默认、列表电话脱敏与固定底部操作，沿用原地址接口 |
| 0.49 | 2026-11-30 | 微信、支付宝先提供支付占位，放行报价和待付款订单创建；确认页展示两种支付方式，实际付款在写支付记录前返回暂未接入；同步类型、OpenAPI与接口规范 |
| 0.50 | 2026-11-30 | 支付方式改为单选且默认微信；新增PY03与公共模拟密码框，微信/支付宝输入任意6位数字后由后端完成模拟付款及履约，不扣钱；取消保留待付款单、支持详情继续付款，同步35接口契约与验证 |
| 0.51 | 2026-11-30 | 支付方式恢复单行，点击右侧从底部选择；按Figma143:305还原公共支付密码底部面板、六位密码格及数字键盘，第六位自动确认模拟付款，复用BottomSheet，保留动态金额/方式与原支付接口 |
| 0.52 | 2026-11-30 | 支付Controller显式绑定orderId/paymentId，修复未保留编译参数名时PY01返回40001、下单跳过密码框的问题；增加无参数名元数据的三个支付路由回归 |
| 0.53 | 2026-11-30 | 修正已建单仍被标记为未知草稿的问题，删除恢复专用界面；统一付款入口和confirm/password契约，渠道占位实现隔离在PaymentGateway，页面移除模拟支付文案 |
| 0.54 | 2026-11-30 | 按Figma152系列还原订单详情状态和公共支付方式/密码面板；待付款单一付款入口、动态倒计时、未决查单与备货展示；区分created待授权和processing结果未决，保持动态数据与付款人权限 |
| 0.55 | 2026-11-30 | PY02主动核验本人未决支付，修复后台对账关闭时旧密码支付一直停在结果确认中；区分事务外渠道查询和事务内状态读取，保留真实未决、权限与并发收款保护 |
| 0.56 | 2026-11-30 | 店铺和分类拆为独立加载：首页读取两者、分类页只取分类、其余相关页面只取所需店铺；App及后管时间显示统一补零的YYYY-MM-DD HH:mm:ss，保留UTC传输与倒计时格式 |
| 0.57 | 2026-11-30 | dev/test/prod统一开启订单超时任务，恢复到期未付款订单自动关单与库存释放；同步环境配置校验、运行说明及开关职责 |
| 0.58 | 2026-12-03 | 修正拼单取消后仍按原截止时间倒计时；计时仅用于open选购阶段，结束或生成订单后停止计时并显示中文状态，覆盖发起人取消、室友轮询及直接进入结束状态 |
| 0.59 | 2026-12-07 | 按Figma196系列增加拼单创建与邀请页，购物袋本地勾选商品开团后写入本人清单；动态成员、口令、二维码与海报，平台分享及取消后发起新团，保留原拼单详情选购结算 |
| 0.60 | 2026-12-07 | 按Figma199:31还原购物袋中间空态和双列推荐；复用公共空态/商品卡，动态首规格单买价与加购、售罄及空/异常处理，保留现有头尾 |
