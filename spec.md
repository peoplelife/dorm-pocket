# 寝口袋工程规范（spec.md）

| 项目 | 约定 |
|---|---|
| 版本 | 0.4 |
| 日期 | 2026-11-19 |
| 当前阶段 | 已创建前后端目录骨架；未生成代码、构建配置或安装依赖 |
| 仓库名称 | dorm-pocket |
| 前端目录 | frontend |
| 后端目录 | backend |
| 目标终端 | H5、iOS App、Android App |

## 1. 文档职责与范围

本文件约定工程组织、技术边界、编码方式、接口规则、配置方式及交付标准，作为后续搭建和开发依据。

根目录 [AGENTS.md](./AGENTS.md) 是项目工作指引入口，要求后续任务先阅读本文件，并按任务读取相关设计文档；具体工程规则统一维护在本文件。

参考文档：

- [需求规格说明书](./寝口袋_需求规格说明书.md)：产品范围、页面需求、业务流程与验收标准。
- [数据库表设计](./寝口袋_数据库表设计.md)：表、字段、约束、索引与交易事务。
- [技术选型方案](./寝口袋_技术选型方案.md)：跨端方案、技术栈、部署与平台限制。

用户后续明确的决定优先于文档中的暂定建议。发现文档冲突时，应指出具体冲突并同步相关说明，不能在代码中悄悄选择一套不同的业务规则。

本规范确定目录名称为 frontend、backend，取代旧技术方案目录示意中的 client、server。当前不创建经营后台工程；经营后台仍属于产品范围，开始后台任务时再单独定义目录和骨架。

业务参数仍以需规中的“暂定”标记为准，本文件不擅自确认拼单人数、支付期限、配送费或免配送门槛。

## 2. 已确定的技术栈

| 层 | 选型 | 说明 |
|---|---|---|
| 用户端 | uni-app + Vue 3 + TypeScript | 复用 H5、iOS、Android 的页面和业务逻辑 |
| 状态管理 | Pinia | 保存页面共享状态，不作为价格和库存的可信来源 |
| UI 与样式 | uni-app 基础组件、按需 uni-ui、SCSS | 还原参考图的暖白、深绿和青柠绿视觉 |
| 后端 | Java 21 LTS + Spring Boot | 单个 Maven 工程、单体服务 |
| Web | Spring Web MVC + Jakarta Validation | REST 接口、请求参数校验 |
| 认证 | Spring Security + 数据库会话 | 不并行建立另一套 JWT 认证体系 |
| 数据访问 | MyBatis-Plus + MySQL Connector/J | 显式 SQL 处理交易锁与复杂查询 |
| 数据库 | MySQL 8.4 LTS + InnoDB + utf8mb4 | 沿用表设计 0.3 |
| 迁移 | Flyway + MySQL 支持模块 | 版本化 SQL，不依赖启动时自动改表 |
| 限流 | Redis | 认证计数及短期控制，不保存唯一交易事实 |
| 接口文档 | springdoc-openapi | 依后端契约生成 |
| 构建工具 | npm、Maven Wrapper | 提交锁文件，固定工具版本 |
| 测试 | 前端类型检查、按需组件测试、Playwright；后端 JUnit、Spring Boot Test、Testcontainers | 重点覆盖认证、交易和真实数据库行为 |

Spring Boot、MyBatis-Plus starter、springdoc、Flyway 等具体版本，在工程初始化时核对兼容后锁定；不使用浮动 latest 版本。uni-app 各 DCloud 依赖采用官方模板支持的匹配版本，不随意独立升级。

Java 目标版本为 21。此前检测到本机默认 Java 为 17，后续构建前须确认 JAVA_HOME 和 Maven 实际使用的 JDK；不因本地环境不同而静默降低工程目标版本。

## 3. 计划中的目录结构

以下包含目标目录与文件职责。前后端基础目录已创建，空目录使用 `.gitkeep` 保留；图示中的代码、构建配置、Wrapper 脚本和依赖锁文件尚未生成。后续按任务范围逐步补齐。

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
├── frontend/                     # uni-app 用户端
└── backend/                      # Spring Boot 服务端
~~~

不在根目录引入额外 Java 聚合模块、前端 monorepo 管理器或通用脚手架平台。部署文件、CI 和经营后台目录在对应任务开始时再增加。

### 3.2 frontend

~~~text
frontend/
├── package.json                  # scripts、依赖、项目元数据
├── package-lock.json             # npm 锁文件
├── vite.config.ts                # uni-app 模板构建配置
├── tsconfig.json                 # TypeScript 检查范围、类型与路径配置
├── index.html                    # H5 构建入口，按官方模板设置
├── .env.example                  # 公开配置示例，不含密钥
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
    │   ├── address/              # 地址
    │   └── settings/             # 账户设置、改密及必要政策入口
    ├── components/               # 已有复用需求的界面组件
    ├── composables/              # 跨页面复用且依赖 Vue 状态或生命周期的逻辑，按需建立
    ├── api/                      # 按业务组织接口调用
    ├── stores/                   # Pinia
    ├── types/                    # 跨页面共享的类型
    ├── utils/                    # 少量通用函数
    ├── platform/                 # 支付、凭证存储、分享的平台差异
    ├── styles/                   # 设计变量与必要全局样式
    └── static/                   # 随包静态资源
~~~

页面目录只预留位置，不要求每个目录先创建空页面。路由只注册实际存在的页面，tabBar 只引用实际存在的资源。遵循 uni-app 生命周期与构建约定，不以 Vue Router 替代 pages.json。

API、状态及页面按当前功能增加文件，不提前创建空请求函数、全局万能工具类或多层请求封装。

下表所有路径相对于 `frontend/`，文件名是后续实现时的放置示例。

| 路径 | 职责 | 示例 |
|---|---|---|
| `src/pages/<页面>/` | 页面入口、页面独有组件和逻辑。入口统一使用 `index.vue`，同模块有多个页面时使用有含义的名称 | `pages/home/index.vue`、`pages/order/detail.vue`、`pages/checkout/components/DeliverySummary.vue` |
| `src/components/` | 多个页面共用的 UI。组件通过 props 接收数据、通过事件报告操作，由页面决定如何执行业务动作 | `components/EmptyState.vue`、`components/QuantityStepper.vue`、`components/ProductCard.vue` |
| `src/composables/` | 多个页面复用的 Vue 逻辑，包含响应式状态或生命周期清理 | `composables/usePolling.ts`，在页面离开时清除轮询 |
| `src/api/` | 按功能定义远程调用。`request.ts` 统一处理 API 地址、认证传递、超时和 HTTP 错误，业务文件定义具体请求 | `api/request.ts`、`api/auth.ts`、`api/order.ts` |
| `src/stores/` | Pinia 跨页面状态和操作。页面独有的表单、弹窗和加载状态放在页面或页面组件中 | `stores/session.ts`、`stores/cart.ts` |
| `src/types/` | 跨模块共享的 TS 类型。接口独用的传输类型跟对应 API 文件放置 | `types/pagination.ts`；订单响应类型先放在 `api/order.ts` |
| `src/utils/` | 不依赖 Vue、Pinia、网络或平台 API 的通用函数 | `utils/money.ts` 格式化整数分，`utils/date.ts` 格式化显示时间 |
| `src/platform/` | 封装 H5、iOS、Android 的支付、分享和安全存储差异。按能力建文件 | `platform/payment.ts`、`platform/share.ts`、`platform/session-storage.ts` |
| `src/styles/` 与 `src/uni.scss` | `styles/` 保存品牌颜色、间距、圆角等共享样式，`uni.scss` 接入 uni-app 所需的 SCSS 变量。页面样式就近放在相应 `.vue` 文件中 | `styles/tokens.scss` |
| `src/static/` | 随包发布的品牌图、占位图和 tabBar 图标。商品图 URL 由接口返回 | `static/brand/logo.png`、`static/tabbar/home.png` |
| `tests/` | 测试相关文件，按实际工具和测试类型建立 | `tests/e2e/` 存放 H5 的 Playwright 流程测试 |

调用关系为页面 → API 或 Store，Store 可调用 API。请求层通过平台层获取 App 凭证，依照接口契约返回数据或错误，由调用方处理页面反馈。通用组件通过事件交回控制权，避免依赖请求层或页面。先将仅一处使用的逻辑留在所属页面，出现多处复用时再移入对应公共目录。

### 3.3 backend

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

## 4. 下一次“只搭骨架”的交付边界

| 可以创建 | 不在骨架任务内 |
|---|---|
| frontend、backend 和约定的基础目录 | 登录、商品、拼单、订单等业务实现 |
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

### 5.2 后端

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

## 6. 接口契约范式

### 6.1 基础约定

- 接口前缀为 /api/v1；经营接口位于 /api/v1/admin 并单独鉴权。
- 资源采用复数路径；业务动作根据具体语义定义，例如订单取消，不能开放任意修改状态的通用接口。
- 请求和响应使用 JSON；错误采用适当 HTTP 状态码，不能把所有失败都返回 HTTP 200。
- 成功响应直接返回资源或分页结果，不为所有接口再包一层通用 data；错误使用统一结构。
- 错误字段：code（稳定机器码）、message（安全的用户说明）、requestId；字段校验失败时可增加 fieldErrors。
- 认证错误返回 401，权限不足 403，状态冲突 409，请求过频 429；其他错误按语义映射。
- 时间输出 ISO 8601 并带时区；bigint ID 输出字符串；金额用整数分，服务端检查数量和金额上限及运算溢出。
- 列表默认 page=1、pageSize=20，pageSize 最大 100；分页结果包含 items、page、pageSize、total。
- 创建订单和退款采用幂等键；同键重试不得生成新交易，同键不同请求内容须拒绝。
- OpenAPI 是接口字段的统一来源；不在前端、Mock 和后端维护相互矛盾的契约。

### 6.2 单接口规格模板

~~~text
需求编号：
接口用途：
HTTP 方法与路径：
访问角色及资源归属校验：
请求字段（类型、必填、范围、示例）：
响应字段（类型、含义、敏感字段限制）：
HTTP 状态与业务错误码：
幂等要求：
事务与并发要求：
验收场景：
~~~

支付渠道通知可能要求固定响应格式，应按渠道协议处理，不套用面向客户端的响应格式。

## 7. 数据与交易约定

- 表结构以数据库设计为准，使用 MySQL 类型、外键、索引和实际执行的 CHECK；不使用其他数据库专属语法。
- MySQL datetime(6) 不含时区，写入和读取都按 UTC 解释；显示时转换为用户时区。
- 迁移文件使用 V1__description.sql 等 Flyway 命名；已应用迁移不回写修改，后续变更追加新迁移。
- 数据库所有权、权限和会话撤销由后端校验；自增 ID 不能视为访问凭证。
- SKU 库存、订单、支付和退款保存在 MySQL；Redis 不作为它们唯一的数据来源。
- 商品数量、单价、订单快照、优惠和配送费需能逐项核对；拼单价已计入单价时，不能在订单级重复扣同一优惠。
- 占库存、支付认领、释放库存和配送任务创建必须幂等；多 SKU 按固定顺序加锁。
- 所有真实成功收款均记录；一个订单只认领一笔履约付款，额外或迟到的收款走异常退款流程。
- 退款累计限额要同时考虑已成功及在途退款，在锁定付款记录后检查，防止并发超退。
- 拼单付款方案暂按发起人合并付款；成员退出、锁定截止、取消及退款权限在对应功能实现前补齐具体规格。

## 8. 认证与安全

- 账号密码规范、Argon2id 哈希和限流沿用需规 6.6；注册不能自行指定经营者或配送人员角色。
- 以数据库 user_sessions 管理有效期和撤销；H5 使用安全 Cookie 并防范 CSRF，App 使用安全存储和请求头令牌。
- 登录后签发新会话，退出撤销当前会话，改密撤销全部旧会话；用户禁用立即影响后续认证。
- 不记录密码、密码哈希、完整登录令牌、支付密钥及不必要的个人信息。
- 所有敏感接口检查角色和资源归属，不能仅凭地址、拼单或订单 ID 放行。
- CORS 只允许实际前端来源；不将任意来源与携带凭证同时放行。
- 支付通知验签、核对金额和订单；前端支付回跳不代表付款成功。
- 未确定身份验证渠道前，不提供无验证的密码重置。

## 9. 配置、环境与依赖

- frontend 配置只放可公开项，例如 API 地址和公开 App 标识；VITE_ 变量会被打包，不能用于藏密钥。
- backend 默认配置放非敏感项；数据库、Redis、支付和对象存储凭证由环境变量或部署机密注入。
- 本地真实配置不提交；提供不含可用密钥的示例文件和必填项说明。
- 不假设 Spring Boot 会自动读取根目录 .env；README 写明实际注入方法。
- 本地使用独立开发库，测试使用独立测试库；测试和迁移不得默认连接生产库。
- Maven Wrapper、Maven 依赖和 npm lock 文件纳入版本控制；忽略 node_modules、dist、unpackage、target、日志和本地敏感配置。
- 后续部署采用 Docker Compose；生产连接与备份策略在部署任务中定义，本轮不生成服务。
- Redis 限流失败应进入受控拒绝或保守限制策略，不能静默绕开认证保护。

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
- 交易检查包括并发最后一件库存、拼单锁定、重复提交、支付重放、迟到支付、超时释放及并发退款上限。
- 认证检查包括大小写账号冲突、改密和会话签发并发、退出、禁用账户、越权和限流。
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

1. 当前：已完成工程约定，并创建 frontend、backend 的目录骨架，包含页面、公共能力、业务分层、资源和测试目录。
2. 下一步：按用户要求补充构建配置和必要入口；是否建立可运行工程，以该次任务范围为准。
3. 之后：按需规逐项实现，先验证登录和三端关键能力，再进入商品、拼单和订单交易。
4. 经营后台、部署和上架按对应阶段另行实施。

当前骨架仅包含目录及空 `.gitkeep`，没有 Java、Vue、TypeScript、SQL 或构建配置文件；未安装依赖、执行构建或数据库迁移，尚不能启动。

## 13. 变更记录

| 版本 | 日期 | 说明 |
|---|---|---|
| 0.1 | 2026-11-18 | 按已确定的 uni-app、Spring Boot、MySQL 方案定义工程骨架和开发范式 |
| 0.2 | 2026-11-18 | 增加 AGENTS.md 工作指引入口及文档读取约定 |
| 0.3 | 2026-11-19 | 细化前端文件放置规则、后端内部包职责及模块调用关系 |
| 0.4 | 2026-11-19 | 创建 frontend、backend 目录骨架及空目录占位文件，同步实际交付状态 |

