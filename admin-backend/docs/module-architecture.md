# 寝口袋后端模块与工程规范

| 项目 | 约定 |
|---|---|
| 版本 | 1.2 |
| 日期 | 2026-11-26 |
| 适用工程 | `admin-backend/` |
| 架构 | 单 Maven 工程、单 Spring Boot 应用，按 Java 包划分模块 |
| 工程命名 | Java根包 `com.dorm`、启动类 `DormApplication`、Maven `com.dorm:dorm-backend`、应用名 `dorm-backend` |
| 技术基线 | Java 21、Spring Boot 3.5.6、MyBatis-Plus 3.5.12、MySQL 8.4、Redis |
| 本次交付 | 已将生产代码迁入 admin/app/ai 与共享 business，拆分模型并同步装配；保留接口与运行配置；App已接入新契约，SQL补充示例店铺与商品库存 |

本文件维护后端的包结构、文件职责与模块依赖规则。[根 spec](../../spec.md) 维护全仓库及通信约定，[Java 后端规范](java-backend-spec.md) 维护分层、编码、安全与接口细则。目录规则以本文件为准；已发布接口保持既有契约，App 的明确例外按根 spec 执行。

## 1. 模块划分

后端入口按 `admin / app / ai` 分开。模块是工程内部的代码边界，共用一次构建和同一个应用进程，不为三个入口建立三个后端工程。

| 目录（相对 `com.dorm`） | 放什么 | 不放什么 |
|---|---|---|
| `modules/admin/` | 管理员登录、用户/角色/菜单管理、文件管理，以及未来经营端商品、订单、库存操作的 HTTP 入口与编排 | App 登录会话、重复实现的交易规则、AI 请求转发 |
| `modules/app/` | 学生登录与会话接入、资料、地址、商品浏览、购物袋、拼单、订单、支付与退款的 App 入口及端侧编排 | 后管用户/角色/菜单、第二套库存扣减、AI 实现 |
| `modules/ai/` | AI 会话、知识库、评测、页面生成的入口与编排，调用 Python 服务的客户端 | 管理用户 CRUD、商品与订单持久化、模型推理实现 |
| `business/` | 客户、店铺、地址、商品、购物袋、拼单、订单、库存、支付、退款、配送的业务规则、事务、数据访问与业务模型 | Controller、App/Admin 请求响应 DTO、Servlet、某一端的响应状态和界面规则 |
| `common/` | 已有统一 Result、分页基础结构、异常处理基础设施、追踪、少量无状态工具与必要的身份/权限契约 | 商品、订单、库存等业务，以及只有某一模块使用的工具 |
| `config/` | 全局 MVC、Jackson、MyBatis、数据源、OpenAPI 汇总等应用装配 | 登录业务、SQL、领域状态转换、短信或支付的具体调用 |

`business` 不是第四个客户端模块。用户下单和后管处理订单面对相同的价格、库存及订单状态，因此两端共用一份业务实现。即使经营端入口尚未开发，也不将这些规则绑定到 App HTTP 模型。

管理后台的 `users / roles / menus` 是后台专属数据，Entity/Mapper 留在 `modules/admin`；学生 `customers` 和客户会话由 `business/account` 持有，App 的 Bearer 解析和身份接入留在 `modules/app/security`。两类账户不合表、不互认令牌。

## 2. 当前目录与迁移状态

原根 controller/service/dto/entity/mapper/security 与 modules/dorm 生产代码已迁入以下结构。下图只列实际存在的职责目录，不表示每个领域都具有全部层。App已直接接入新后端/v1/app，旧 `backend/` 工程已删除；本轮未连接业务数据库、启用迁移或接入真实供应商。本次重构已通过 JDK21 全量测试与 JAR 打包，隔离 MySQL/Redis 回归及验证范围见[验收记录](#6-编码与测试)。

```text
admin-backend/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/dorm/
    │   │   ├── DormApplication.java
    │   │   ├── config/                    # PersistenceConfig、MVC、Jackson、OpenAPI、全局上传限制
    │   │   ├── common/
    │   │   │   ├── response/
    │   │   │   ├── exception/             # 模板兼容异常与通用处理
    │   │   │   ├── web/
    │   │   │   └── security/              # AuthenticatedUser、Permission、PermissionChecker
    │   │   ├── modules/
    │   │   │   ├── admin/
    │   │   │   │   ├── controller/        # auth/user/role/menu/file/status
    │   │   │   │   ├── service/           # auth/user/role/menu/file
    │   │   │   │   ├── dto/               # 同功能 DTO 与 validation/SchemaInput
    │   │   │   │   ├── entity/
    │   │   │   │   ├── mapper/
    │   │   │   │   ├── model/security/    # ActiveRole、MenuPermission 查询投影
    │   │   │   │   ├── security/          # JWT、AdminPermissionService、限流与拦截器
    │   │   │   │   └── config/            # AdminSecurityConfiguration、GitHub、UploadProperties
    │   │   │   ├── app/
    │   │   │   │   ├── controller/        # account/shop/address/catalog/cart/group/order/payment/refund
    │   │   │   │   ├── service/           # 相同功能的薄入口编排
    │   │   │   │   ├── dto/
    │   │   │   │   ├── converter/         # order/payment/refund
    │   │   │   │   ├── security/          # AppBearerFilter、AppPrincipal、AppIdentity
    │   │   │   │   ├── config/            # AppSecurity/Json/OpenApiConfiguration
    │   │   │   │   ├── error/             # AppError、AppExceptionAdvice
    │   │   │   │   └── web/               # AppInput、AppWeb
    │   │   │   └── ai/
    │   │   │       ├── controller/        # rag/evaluation/pageagent；会话仍在 rag
    │   │   │       ├── service/           # rag/evaluation/pageagent
    │   │   │       ├── dto/               # rag/evaluation/pageagent
    │   │   │       └── client/            # AiServiceClient；原有地址/超时通过配置注入
    │   │   └── business/
    │   │       ├── account/               # client/config/entity/mapper/model/security/service
    │   │       ├── shop/                  # entity/mapper/model/service
    │   │       ├── address/               # entity/mapper/model/service
    │   │       ├── catalog/               # mapper/model/service
    │   │       ├── group/                 # entity/mapper/model/service
    │   │       ├── cart/                  # entity/mapper/model/service：本人购物袋与订单消费
    │   │       ├── order/                 # entity/job/mapper/model/service
    │   │       ├── inventory/             # mapper/model/service
    │   │       ├── payment/               # config/entity/gateway/job/mapper/model/service
    │   │       ├── refund/                # entity/mapper/model/service
    │   │       ├── delivery/              # mapper/service
    │   │       ├── error/                 # BusinessException、BusinessFailure
    │   │       └── shared/                # BusinessIds
    │   └── resources/
    │       ├── application.yml
    │       ├── application-dev.yml
    │       ├── application-test.yml
    │       └── application-prod.yml
    └── test/                              # modules/business 镜像及架构、配置、协议测试
```

当前 Mapper 使用注解 SQL，没有为迁移创建 Mapper XML 目录；后续确需 XML 时按模块/领域归属组织并同步 namespace。后台/AI 沿用 common/exception 的兼容处理，未创建无实现的 admin/error、ai/error。

完整数据库结构与基础数据统一维护在工程根 `sql/schema.sql` 和 `sql/seed.sql`，分别负责建库及26张完整表、全部种子。已有库增量脚本统一维护在仓库 [deploy/updates/](../../deploy/updates/)，按日期、序号命名；执行条件见[SQL说明](../sql/README.md)。应用资源中不保留自动迁移脚本，启动不建表或改表。

**模块内统一采用 `模块 / 层 / 功能`：** 如 `modules/app/controller/order`、`modules/app/service/order`、`modules/app/dto/order`。不再混用 `modules/app/order/controller`。共享业务统一采用 `business / 领域 / 层`，如 `business/order/service`；这是共享领域和入口模块的职责区别。

`converter`、`enums`、`config`、`client` 等包仅在需要时建立。AI 当前不保存本地业务表，不预建空的 Entity/Mapper。模块专属工具放本模块 `util`，两个以上模块确实需要且无业务归属时才考虑提升到 `common`。

## 3. 文件职责与命名

| 类型 | 命名示例 | 规则 |
|---|---|---|
| Controller | `AppOrderController`、`AdminOrderController`、`AiRagController` | 路由、绑定、校验、可信身份获取、调用本模块 Service、显式返回 Result；不注入 Mapper |
| 入口 Service | `AppOrderService`、`AdminOrderService` | 本端用例编排、对象归属/角色授权、DTO 转换；调用共享业务，不复制价格/库存/状态规则 |
| 业务 Service | `business.order.service.OrderService` | 业务不变量、状态转换及完整事务；不依赖 Controller、端侧 DTO、HTTP 或 SecurityContext |
| 持久化 Entity | `OrderEntity`、`CustomerEntity` | 实际表的持久化映射；不直接输出接口，不携带另一份库存余额 |
| Mapper | `OrderMapper`、`UserMapper` | MyBatis-Plus CRUD、参数化 SQL、投影与条件更新；不包含业务规则，不接收 HTTP DTO |
| 请求 DTO | `CreateOrderRequest`、`OrderPageRequest` | 位于所属模块 `dto/<功能>`；声明校验与中文 OpenAPI 字段用途、单位、可空及条件必填 |
| 响应 DTO | `OrderDetailResponse` | 稳定的客户端契约；不输出密码哈希、会话摘要或内部渠道凭据 |
| 领域模型 | `CreateOrderCommand`、`OrderDetail` | 位于 `business/<领域>/model`；供端入口、定时任务与业务服务协作，不含 Web 校验/序列化注解 |
| 查询投影 | `OrderSummaryRow` | 位于所属业务 `model` 或后台专属 `model`；只承载明确查询字段，不在 Mapper 内声明持久化 record |
| 转换器 | `AppOrderConverter` | 复杂映射放所属模块 `converter/<功能>`；简单映射可留在入口 Service，不命名为 MyBatis 的 Mapper |
| 配置属性 | `AiProperties`、`PaymentProperties` | `@ConfigurationProperties`，放所属模块/领域 `config`；密钥由环境注入 |
| 外部适配 | `AiServiceClient`、`PaymentGateway` | AI 客户端在 AI 模块；支付在 `business/payment/gateway`；短信在 `business/account/client` |
| 定时任务 | `OrderExpiryJob` | 放业务领域 `job`；仅触发 Service，不在调度类重写交易 SQL |

入口类使用 `Admin / App / Ai` 前缀，防止 Spring 默认 Bean 名冲突，也便于检索调用者。领域类以业务含义命名，不继续增加 `Dorm` 等项目缩写前缀。既有类在迁移时逐个处理，不单独发起全仓库重命名。

Service 默认使用具体类和构造器注入；只有确有多实现或对外适配边界时才增加接口，例如短信供应商、支付网关。不为每个 CRUD 强制生成 `IService + ServiceImpl`。

Java record 可用于请求、响应、命令和投影。同一小功能内关联紧密的请求/响应可放在 `XxxDtos` 内作为具名 record；跨功能复用或文件难以阅读时再拆分。禁止把客户 Entity、插入参数、整个业务查询模型都嵌进 Mapper，或用 `Map<String,Object>` 替代稳定字段模型。

## 4. 依赖方向与共享业务

```text
modules/admin/controller -> modules/admin/service ─┐
                                                  ├-> business/<领域>/service -> 自己的 Mapper
modules/app/controller   -> modules/app/service ───┘                    |
                                                                       └-> 必要的其他领域 Service
modules/admin/service -> admin/mapper       （只访问后台专属表）
modules/ai/controller -> ai/service -> ai/client -> Python ai-chat

modules、business -> common
config 负责应用装配；common 不反向依赖 modules、business
```

- `admin`、`app`、`ai` 不相互调用 Controller，不直接 import 对方内部的 Service、Mapper、Entity 或请求响应 DTO，也不通过本机 HTTP 调用自己。
- 共享领域不依赖任何入口模块。端专属 DTO 在入口 Service 转为命令/查询条件，领域结果再转为响应 DTO；不能让 `OrderMapper.insertItem` 依赖 App 的报价响应对象。
- 跨领域通过明确的 Service 操作协作，不任意注入别的领域 Mapper。需要联合投影的查询由明确归属的查询 Mapper 完成，保持只读，不借查询接口写别域数据。
- 不强制一张表只能出现于一个 SQL：订单可联查规格形成投影；规格资料由 catalog 维护，库存数量及流水统一由 inventory 的业务操作修改。catalog 编辑资料不能整行覆盖库存。`orders.inventory_status` 同样属于库存占用/实扣/释放生命周期，由 InventoryService 统一维护，因此 InventoryMapper 保留对该字段的锁定读取与条件更新；其他订单状态仍由订单领域维护。
- 通用订单规则只有一份。App 取消订单和未来后管关闭订单调用同一领域操作；两端的授权策略分别显式校验，领域仍验证资源关系、合法状态和库存约束。不能用客户端传来的角色标志取得管理员权限。
- 单个用例只有一个明确的事务所有者。需要多领域原子操作时由业务 Service 编排，参与方加入同一事务；不要在 App 与 Admin 的入口 Service 中各写一套扣库存流程。
- 领域调用不得循环。支付、退款与订单的相互通知先梳理用例归属和事务边界，不通过互相注入、`@Lazy` 或允许循环引用掩盖问题。
- AI 当前沿用后台身份与 RBAC。JWT 的签发/解析及后台权限查询由 admin 实现；AI 消费经过校验的主体与公共权限契约，不能依赖 admin 内部 Mapper，也不能信任前端传入的用户身份。`common/security` 只放必要契约，不承载两套登录实现。
- 新功能先确定数据和规则的所有者。共享不等于开放所有服务：学生身份只能操作本人资源，后台能力单独授权，AI 不能因位于独立包而绕过原权限。

当前交易协作按写入事实归属提供以下入口，Service 只持有本领域 Mapper；跨域状态变更通过明确操作协作：

| 实际入口（相对 business） | 数据归属与协作职责 |
|---|---|
| `cart/service/CartService` | 通过CartMapper维护customer_carts和cart_items，查询当前目录状态；OrderService在购物袋新单创建前调用lock、同事务调用consume，仅扣除本次购买数量，原单重放不再扣减 |
| `group/service/GroupLifecycleService` | 仅注入 GroupMapper；OrderService 建单时调用 lockForOrder、关闭时调用 end，PaymentService 收款后调用 complete |
| `order/service/OrderLifecycleService` | 仅注入 OrderMapper；提供 acceptPayment、completeDelivery、closeAfterRefund，分别由支付、配送、退款流程调用 |
| `refund/service/SystemRefundService` | 仅注入 RefundMapper；PaymentService 对异常收款调用 ensureCreated，复用原支付关联与状态约束准入系统退款 |
| `delivery/service/DeliveryService` | 通过 DeliveryMapper 维护配送；支付调用 prepare，退款调用 statusForRefund/stopForRefund，送达后调用 OrderLifecycleService.completeDelivery 更新订单 |

PaymentService 编排上述领域入口及库存实扣；RefundService 继续通过 PaymentAccountingService 读取/锁定支付事实，再调用配送与订单领域操作。依赖指向窄的生命周期操作，不引入 Service 循环。

## 5. 配置、数据访问和错误处理

### 5.1 配置归属

- 全局 `config/PersistenceConfig` 统一列出实际 Mapper 包扫描范围。当前显式枚举 `modules.admin.mapper` 和十一个共享领域的 Mapper 包，并按 `@Mapper` 注解筛选；新增实际本地持久化模块时再增加。不要在认证、商品或支付配置中顺手扫描无关领域。
- 不能直接 `@MapperScan("com.dorm")`，避免把 Service/网关等接口误注册成 Mapper。XML 的 namespace、Mapper 包、别名、测试装配随类迁移同步检查。
- App 安全链配置放 `modules/app/config`，后台安全链放 `modules/admin/config`；全局配置只负责必要的公共装配。App 链先匹配 `/v1/app/**`，其余原受保护路由保持后台规则，匹配范围与顺序不能被包迁移改变。
- AI 地址/超时当前由 `modules/ai/client/AiServiceClient` 接收原有配置注入；短信/客户会话参数在 `business/account/config/AuthProperties`，支付默认网关在 `business/payment/config/PaymentConfiguration`。订单超时在 `business/order/job/OrderExpiryJob`，原仅承担Mapper扫描的领域配置已移除；不为目录完整创建空配置类。
- 环境配置按dev/test/prod管理，默认dev；数据库、Redis、AI等直接写在对应application-*.yml，不要求环境变量，库名统一dorm_pocket。原dorm配置已合并；环境profile与admin/app/ai代码模块相互独立。迁移和任务开关默认关闭，运行方式见App说明。

### 5.2 SQL、实体和事务

- 简单 CRUD 使用既有 MyBatis-Plus；库存、交易及复杂查询可用显式 SQL。短 SQL 注解与复杂 XML 均可，不为目录整齐强制迁移全部 SQL。
- 稳定持久化对象移到 Entity；查询投影与业务命令移到 model。Mapper 入参为标量、实体或持久化/业务模型，不能出现 `modules.app.dto` 或 `modules.admin.dto` 类型。
- 每个字段的语义以数据库/接口设计为准，金额整数分、API ID/版本字符串、时间 UTC；不因规范而添加“通用字段”或改表名。
- 保持现有交易锁序：先锁有关拼单，再订单，再支付/退款，最后规格；无关步骤可跳过，多规格按 ID 升序。个人购物袋写入锁定本人的customer_carts头记录；OR01仅在clearCart=true时先取同一购物袋锁，再锁规格，并在原订单事务内扣减购物袋。不能改为排他锁customers行，避免与原下单客户外键的锁序相反。写事务的隔离级别、条件更新、唯一约束与库存流水必须保持。
- 数据库原子更新与库存流水在同一事务；渠道网络调用移出长事务，后续根据可靠查询/通知推进状态。仅订单保留既定 submission_key，不借重构重新增加请求摘要或通用幂等键。
- GroupLifecycleService、OrderLifecycleService、SystemRefundService 及 DeliveryService 的 prepare/statusForRefund/stopForRefund 操作使用 `Propagation.MANDATORY`，加入调用方已开启的同一事务。调用方先按原顺序持有相关团、订单、支付/退款锁，再调用对应生命周期操作；原 SQL、条件更新和锁顺序保持，不另起事务或重排锁。
- InventoryMapper 对 `orders.inventory_status` 的更新与规格余额、stock_movements 同属库存事务；这是按字段职责保留的跨表更新，与 catalog/inventory 共同使用 product_variants 的边界一致，不按表名机械搬到其他领域。
- 数据库完整初始化维护 `sql/schema.sql` 和 `sql/seed.sql`；结构变更同步完整建表源及仓库 `deploy/updates/` 增量脚本，已有库发布前按顺序手工执行尚未执行的脚本。不使用Flyway或SQL组合生成器，应用启动和流水线不自动升级数据库。种子重跑保留已有密码、授权、商品资料、库存与流水，不在代码调整时顺带操作业务库。

### 5.3 异常与接口契约

- 共用 `Result<T>` 的七个字段：`code / data / message / success / traceId / timestamp / details`。Controller 显式返回包装，不增加自动响应包裹器。
- 通用异常基础能力在 common；端侧错误码、异常到响应的映射在各模块 `error`，共享业务以领域失败原因表达错误，不携带某一端的 HTTP 状态。由端侧映射为既有数字码和状态，不另编号、不在 Service 到处手写数字。
- 遗留的公共错误枚举先保留兼容，按实际归属逐项迁移；模块异常处理须限定适用范围，并覆盖过滤器与 MVC 路径，避免全局处理器把 App 错误改成后台 HTTP 200。
- 包迁移不重命名路由：App `/v1/app/**`，AI `/v1/ai/**`，其余模板接口继续原 `/v1/**`。不强制给模板加 `/admin` 前缀。
- 后台及 AI 保留模板 JWT/RBAC、业务错误 HTTP 200 及既有 204 空响应；App 保留数据库 opaque Bearer、真实 HTTP 错误状态、删除/退出也包装。学生会话不切换 JWT，不使用认证 Cookie/CSRF。
- AI 的 SSE、附件和支付渠道通知依实际协议返回，不能为统一 JSON 改掉流、下载和渠道回执。App 的独立 OpenAPI 入口 `/v3/api-docs/app` 保持可用。

## 6. 编码与测试

- Java 4 空格；一个语句一行，不压缩多个字段、条件或方法到一行。局部修改保持现有编码与换行，新文件 UTF-8 无 BOM、LF。
- 构造器注入；方法按业务命名，布尔条件、状态与错误原因具名化。只为真正复用的逻辑抽工具，不建立 `BaseService`、通用订单框架等无用抽象。
- 测试与生产包镜像；Controller 测试验证契约和授权，入口 Service 测试验证编排/转换，领域测试验证状态、价格和事务，Mapper 测试验证 SQL/映射。
- 代码迁移后使用 JDK 21 执行现有 Maven 测试与构建。按运行说明启用独立 MySQL/Redis 测试，不能用 H2 通过代替真实 MySQL 锁与并发验证。
- 涉及接口或模块装配变更时，回归范围按当前43个App接口、后台登录/RBAC、AI HTTP/SSE转发、OpenAPI与安全链的实际受影响部分确定；库存最后一件并发、同键建单、重复回调、超时释放、迟到支付和并发退款限额应保持。
- 本轮构建与回归结果记录如下；部署、真实供应商和三端真机分别验收。

本轮验收（2026-11-26）：使用 JDK 21.0.11 执行 `mvn -ntp clean package`，**304 项测试通过，失败0、错误0、跳过0**，生成可执行 JAR。MySQL 8.4.0 与 Redis 5.0.14.1 使用本机独立临时实例，逐次创建并清理随机测试库；没有连接业务库。回归覆盖34个App路由与OpenAPI、后台JWT/RBAC、AI HTTP/SSE/附件、登录和Redis验证码并发、地址/入团并发、库存竞争及回滚、重复下单、支付回放/迟到实收、退款额度及恢复；HTTP完整流程新增支付/退款的跨领域Spring事务、null拉起参数及嵌套退款记录验证。

结构验收检查通过：入口/领域/Mapper依赖与写入归属、包路径和扫描、UTF-8与原换行、文档链接；136条原业务SQL注解内容、11个构建/运行资源逐字节保持。独立源码复审通过。实际短信/支付供应商与三端真机不在本轮验证范围，未启动常驻业务服务或部署。

原登录/邀请限流器在来源条目超过1000时的清理存在并发访问可变队列的遗留风险，本轮保留原算法；当时的后台遗留密码问题按Java后端规范记录；后续已按用户要求改为仅Argon2id校验，默认管理员及哈希随[初始化数据](../sql/README.md)直接写入，尚未操作实际业务库。本次结构验收不代表这些债务或真实渠道接入已经完成。

命名迁移验收：Java根包改为 com.dorm 后，重新以 JDK21 执行 mvn -ntp clean package，304项测试全部通过（0失败、0错误、0跳过），生成 dorm-backend-0.1.0-SNAPSHOT.jar。制品启动入口为 com.dorm.DormApplication，JAR不含旧根包类；252份Java文件及配置的修改与精确命名替换一致，源码编码/换行、迁移SQL和文档链接检查通过。

购物袋后续交付（2026-12-23）：新增business/cart及CA01～CA05入口，Mapper扫描已包含cart。相关33项后端检查、真实HTTP/H5联调及MySQL版本限制见[购物袋验证记录](app-api.md#购物袋交付验证2026-12-23)；上述2026-11-26历史验收数字保留，不作为购物袋验证结果。

## 7. 已执行迁移的对应

| 迁移前路径 | 当前归属 | 保留的边界 |
|---|---|---|
| 根 `controller/{auth,user,role,menu,file}` 及对应 service/dto | `modules/admin/<层>/<功能>` | 模板路由、权限和响应保持 |
| 根 entity/mapper 的用户、角色、菜单数据 | `modules/admin/entity`、`modules/admin/mapper` | 后台专属表，不能搬入学生账户域 |
| 根 security、后台 SecurityConfig 等 | `modules/admin/security`、`modules/admin/config/AdminSecurityConfiguration` | 身份、权限注解与 PermissionChecker 已提取到 common/security |
| 根 `controller/ai`、`service/ai`、`dto/ai` | `modules/ai/<层>/<功能>` | AI HTTP 客户端归 ai/client，推理留 Python |
| `modules/dorm/*` 的 Controller、HTTP DTO | `modules/app/controller/<功能>`、`modules/app/dto/<功能>` | 增加薄入口编排，不复制原领域规则 |
| `modules/dorm/*` 的业务 Service、Mapper、持久化对象 | `business/<领域>/<层>` | 先消除 HTTP DTO 依赖，拆出 Entity/投影，再按归属移动 |
| `modules/dorm/auth` 的过滤器、主体与 App 配置 | `modules/app/security`、`modules/app/config` | 客户/会话持久化和验证规则归 business/account |
| `modules/dorm/common` | 按职责归 common、app/config、app/error 或 business | 不整包复制；纯技术共享、端差异、领域规则分别归属 |
| 根 config 的通用 MyBatis/MVC/Jackson | 根 `config` | 确有全局用途才保留；App 特有序列化规则归 App |
| 订单/支付定时任务、渠道适配 | `business/<领域>/job`、gateway/client | 调度和回调继续走同一业务事务入口 |

已先拆分 Web DTO 与持久化/业务模型，再迁共享业务与 App 入口；后台与 AI 同步迁移包名和类名，并更新 import、扫描、测试引用及异常适用范围。SQL 继续使用注解；迁移不改脚本、表结构或生产开关。

迁移验收以“构建成功、相关回归通过、路由/认证/数据/事务语义未变、无遗留反向依赖”为准。本次重构已通过 JDK21 全量测试与 JAR 打包，隔离 MySQL/Redis 回归及验证范围见[验收记录](#6-编码与测试)。

实际协作入口包括 `business/payment/service/PaymentAccountingService`（退款读取/按原序锁定支付事实）与各领域 Service；`PaymentReconciliationJobs` 和 `OrderExpiryJob` 只调用服务触发任务，不直接注入 Mapper。

## 8. 版本记录

| 版本 | 日期 | 说明 |
|---|---|---|
| 1.0 | 2026-11-26 | 制定 admin/app/ai 与共享 business 目标规范；当时仅文档，未迁移代码 |
| 1.1 | 2026-11-26 | 同步已执行的代码迁移、实际目录、公共权限/领域错误及精确扫描；运行与渠道边界保持，重构已通过全量测试、打包与隔离依赖回归 |
| 1.2 | 2026-11-26 | 根包与源码目录统一为com.dorm，启动类DormApplication、制品dorm-backend；同步扫描、工程标识、Docker与文档引用 |
| 1.3 | 2026-11-26 | 默认dev，dev/test/prod YAML直接配置连接与AI；合并旧dorm配置，隔离自动化测试classpath，模块边界不变 |
