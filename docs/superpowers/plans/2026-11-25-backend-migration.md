# 寝口袋后端接口迁移与模块划分计划

> **已归档/停止执行（2026-11-25）**：用户要求从App用例独立设计表、App接口和交互，不以原表/接口为输入。当前依据为[当前业务设计](../../design/app-backend/README.md)，表名无项目缩写前缀，经营端接口暂缓。下文仅保存历史讨论，不是新设计输入或待执行任务。

> 执行说明：后续使用 superpowers:executing-plans 按任务实施；本次只完成目录改名和计划，不执行下面的 Java、SQL 或接口迁移。

**Goal:** 将 `backend` 已实现的业务能力迁入 `admin-backend`，由一个 Java 应用服务用户端和运营端，并保留模板 AI 能力。

**Architecture:** Java 内按 `system / ai / dorm` 划分业务域，域内按业务模块组织，再分 Controller、Service、Mapper、DTO。App 与运营端共用寝口袋领域服务，分别适配认证和响应契约；Python `ai-chat` 继续独立运行。

**Tech Stack:** uni-app / Vue 3 / TypeScript、Vue 3 / Element Plus、Java 21、Spring Boot、Spring Security、MyBatis-Plus、MySQL 8.4 LTS、Flyway、Redis；AI 服务保留 FastAPI 与其 PostgreSQL 等依赖。

**Spec:** [工程规范](../../../spec.md)、[需求规格说明书](../../../寝口袋_需求规格说明书.md)、[数据库表设计](../../../寝口袋_数据库表设计.md)、[模板 Java 规范](../../../admin-backend/docs/java-backend-spec.md)。

## 1. 全局约束和当前事实

- 用户端目录为 `app/`，替代原 `frontend/`；运营端前端为 `admin/`。
- 目标为 `admin-backend/` 一个 Maven 工程、一个业务 Java 服务；`backend/` 在迁移验收结束前保留为源工程，不同时对正式业务库处理写请求。
- 原始 `D:/myselfProject/adminTemplate` 不修改。`ai-chat` 不并入 Java，也不承担商品、库存、订单事务。
- Java 21；MySQL 8.4 LTS、InnoDB、utf8mb4；业务时间按 UTC 存储；金额使用整数分，业务 bigint ID 在 JSON 中使用字符串。
- 用户端保持 Argon2id 密码哈希、数据库会话、H5 Cookie、App 安全存储令牌；不重新引入 CSRF 接口或改变现有登录恢复逻辑。
- 不回写已应用的 Flyway 迁移，不连接生产数据库，不在此计划任务中提前实现支付、退款、配送。
- 模块目录为目标结构，按迁移任务逐步建立；不一次生成空类或增加微服务、Maven 子模块。

### 已核对的实现范围

**2026-11-25 状态更新：backend 已移除经营端的 4 个 Controller 和 20 条 HTTP 路由，当前仅有 30 条用户端路由。经营端的 Service、Mapper、DTO 和数据库暂留，不会自动迁入 admin-backend。** 附录中的 50 条清单是移除前基线：30 条继续迁移，20 条是后台后续重新接入的设计清单，不能从当前 OpenAPI 导出。

| 现有模块 | 当前用户端接口 | 已移除经营端接口 | 保留业务能力 |
|---|---:|---:|---|
| auth | 6 | 0 | 注册、登录、退出、本人资料、改密 |
| user | 4 | 0 | 本人地址 CRUD |
| store | 2 | 5 | 营业配置、服务地点 |
| catalog | 3 | 9 | 分类、商品、SKU |
| inventory | 0 | 3 | 库存查询、人工调整、流水 |
| groupbuy | 9 | 0 | 发起/查看拼单、邀请、加入/退出、成员购物袋、取消 |
| order | 6 | 3 | 报价、未支付下单、列表/详情、幂等查询、取消 |

当前 `paymentScenes` 为空；没有完成支付、退款、配送、经营者接单或业务统计接口。迁移不能使这些接口凭空成为已实现功能。

## 2. 工程和模块怎么划分

```text
dorm-pocket/
  app/                           # 原 frontend，uni-app 用户端
  admin/                         # 运营端 Web
  admin-backend/                 # 迁移目标：一个 Spring Boot 工程
    src/main/java/com/admin/template/
      AdminTemplateApplication.java
      config/                    # SecurityFilterChain、MyBatis、CORS、OpenAPI
      common/                    # 跨域公共设施，不放商品/订单业务
      modules/
        system/                  # 模板系统能力
          auth/                  # 后台 JWT 登录及 GitHub OAuth
          user/                  # 后台账号；不管理学生地址/会话
          role/                  # RBAC 角色
          menu/                  # 菜单与按钮权限
          file/                  # 通用上传、文件管理
          security/              # JWT、AuthenticatedUser、PermissionService 等
        ai/                      # Java AI 网关
          controller/            # RAG、评测、页面 Agent
          service/               # AI 调用编排
          client/                # AiServiceClient，内部认证/超时/SSE 转发
          dto/                   # AI 请求响应
        dorm/                    # 寝口袋业务
          auth/                  # App 账号、会话、本人资料、改密
          user/                  # 学生地址
          store/                 # 店铺营业及服务范围
          catalog/               # 分类、商品、SKU
          inventory/             # 库存及调整流水
          groupbuy/              # 拼单与成员选购
          order/                 # 报价、下单、订单状态、到期处理
    src/main/resources/db/migration/
    src/test/java/com/admin/template/
      modules/{system,ai,dorm}/
  ai-chat/                       # 保留 Python 模型/RAG/评测实际实现
  backend/                       # 当前业务源工程，完成切换后再退役
```

不在这一轮把基础包改成另一个新名称，避免再增加一次全工程路径迁移。`system`、`ai` 的包归位单独验收后再接入业务；保留原 HTTP 路径，Java 包名不等于 URL。

### 模块内部放什么

以商品模块为例，路径相对于 `admin-backend/src/main/java/com/admin/template/modules/dorm/catalog/`：

| 目录 | 文件和职责 |
|---|---|
| `controller/app/` | `CatalogController.java`：用户端查询和 `ApiResponse` 适配 |
| `controller/admin/` | `AdminCatalogController.java`：后台权限、管理动作和 `Result` 适配 |
| `service/` | `CatalogService.java`、`AdminCatalogService.java`：分别承接读取/维护用例，共享领域规则 |
| `mapper/` | `CatalogMapper.java`、`AdminCatalogMapper.java`：参数化 SQL，不复制另一份商品表 |
| `dto/` | `CatalogDtos.java`、`AdminCatalogDtos.java`：字段名、约束、中文字段说明 |
| `entity/` | 仅在确有持久化实体时建立；不直接作为响应返回 |

原则是“业务模块内区分入口”，不按 `app-service`、`admin-service` 各写一套库存和订单。资料目前由 auth 模块维护，迁移阶段沿用，避免为目录整洁再改变事务边界。

### 原代码归位表

| 来源（Java 基础包内的相对路径） | 目标 | 说明 |
|---|---|---|
| 模板 `controller/auth`、`service/auth`、`dto/auth` | `modules/system/auth/` 下相应分层 | 继续后台登录与 GitHub 登录 |
| 模板 `controller/user,role,menu,file` 及相应 service/dto | `modules/system/<对应模块>/` | 相应 entity/mapper 逐文件一起移动并更新 SQL |
| 模板 `security/` | `modules/system/security/` | 权限属于后台身份域；全局过滤器链仍放 config |
| 模板 `controller/ai`、`service/ai`、`dto/ai` | `modules/ai/` 相应分层 | `AiServiceClient` 单独归 client，其他 Service 归 service |
| `backend` 的 `modules/<业务模块>/` | `modules/dorm/<业务模块>/` | 现有用户 Controller 归 app；经营 Controller 已删除，后续按清单在 admin 入口新增 |
| `backend/common/web/` | `modules/dorm/common/web/` | 保留用户端包络/错误语义，避免污染模板 Result |
| 两套 `config/SecurityConfig.java` | 目标 `config/SecurityConfig.java` | 合并过滤器链配置，不同时装载两个全局配置 |
| 模板 `common/`、`config/`、根 Controller | 保留或按责任收敛 | 追踪、异常、序列化等按接口域限定生效范围 |

同名 Spring Bean 需显式处理：用户端 `AuthService` 改名 `DormAuthService`，`AuthController` 改名 `DormAuthController`，用户端 `GlobalExceptionHandler` 改名 `DormGlobalExceptionHandler` 并限定作用域。禁止用 `allow-bean-definition-overriding=true` 掩盖冲突。更新 MapperScan、XML namespace、测试包及构造器引用，不能只移动 Controller。模板 `dto/security` 随 system/security 归位，纯字段验证的 `dto/validation` 按实际共用情况留在公共验证包，不创建新的业务域。

## 3. 接口入口、认证、响应契约

| 调用方/领域 | 路由 | 身份 | JSON 响应 | 迁移动作 |
|---|---|---|---|---|
| App/H5 | `/api/v1/**` | 寝口袋数据库会话 | `{code,message,data,requestId}`，成功 `code="OK"` | 30 个用户端接口原方法、路径、字段、状态不变 |
| 后台系统 | `/v1/auth/**`、`/v1/users/**`、`/v1/roles/**`、`/v1/menus/**`、`/v1/me/**`、`/v1/files/**` | 后台 JWT + 现有 RBAC | 模板 `Result<T>`，数字 code、success、traceId 等 | 保持模板契约与现有 admin 调用 |
| 后台 AI | `/v1/ai/**` | 后台 JWT + 对应权限 | 模板 Result；SSE 为 `text/event-stream` | 保持现有 AI 能力，Python 只接受内部调用 |
| 后台寝口袋业务 | **`/v1/dorm/**`** | 后台 JWT + 业务权限 | 模板 Result；业务 DTO 保留字符串 ID、整数分 | 原 20 个经营接口已移除，后续在此接入保留的业务能力 |

明确区分：`/v1/users` 管理后台账号；学生账号不是这个接口的同一资源。此轮不增加学生管理接口或把学生迁入后台角色菜单表。

当前 App 错误使用真实 400/401/403/409 等状态；模板业务错误/鉴权错误使用 HTTP 200 + `success=false`，删除存在 204 空体。迁移阶段保留各自契约，禁止全局自动包裹把 App 变为数字 code 或把 SSE 变为 JSON。寝口袋后台使用模板 Result 适配领域错误：维护明确的错误码映射，业务错误保留原稳定字符串在 `details.businessCode`；新增数字业务码集中登记，不借用 HTTP 数字。分页的业务 `data` 保留 `items/page/pageSize/total`，由运营端寝口袋 API 层适配表格。

### 过滤器和异常处理的实施边界

1. 按顺序建立 App 链（`/api/v1/**`）和后台链（`/v1/**`），最后建立明确的公共资源规则与兜底拒绝链。用户会话和后台 JWT 不互认；后台域不得注册 SessionFilter，App 域不得运行 JwtAuthenticationFilter。
2. App 链保留当前公开 GET 目录/店铺接口、注册/登录/退出规则；邀请读取当前仍需登录，不能误放开全部 GET。目标中 `/api/v1/admin/**` 明确拒绝且不注册旧经营 Controller，避免旧 operator 角色绕开后台权限。
3. 模板 JWT 过滤器禁用 Servlet 容器自动注册，仅在后台链运行；同样检查新 SessionFilter 的注册方式。SSE 的 ASYNC 放行只属于相应已鉴权链，不全站放开异步请求。
4. App 的异常处理器限定 `modules.dorm` 下 app Controller；后台异常处理器覆盖 system、ai、dorm/admin，并把共享领域错误转换为 Result。过滤器层失败分别输出对应包络。
5. CORS 按配置列举 App H5 和后台来源；保留 H5 同源代理。请求 ID/Trace ID 由入口统一建立上下文，分别写入各自响应头和字段，不引入两份互相覆盖的追踪 ID。
6. OpenAPI 按 `app`、`system`、`dorm-admin`、`ai` 分组；用户端认证与后台 bearer JWT 分开说明。每个请求/响应 DTO 字段保留中文 `@Schema` 名称、类型、必填、可空及金额单位。

## 4. 数据库不能直接拼接

### 4.1 两套账号和表名

业务库统一为 `dorm_pocket`，开发/测试/生产仍以实例、地址、凭证区分。AI 的 PostgreSQL 不改成 MySQL。

| 数据 | 目标表名 | 处理 |
|---|---|---|
| 寝口袋学生及历史经营者 | `users`、`user_sessions` | 保留现有 ID、密码哈希、会话及所有业务外键 |
| 后台账号 | `sys_users` | 从模板 users 独立迁移，保留后台 ID |
| 后台角色/菜单 | `sys_roles`、`sys_menus` | 保留角色代码、菜单代码、权限含义 |
| 后台关联表 | `sys_user_roles`、`sys_role_menus`、`sys_user_oauth_accounts` | 同步 entity、Mapper 原生 SQL、外键、初始化及测试数据 |
| 其他模板持久化表 | 按实际 DDL 单独核对 | 不凭类名猜表；文件存储与 Python AI 数据不混进业务 users |

同名账号不自动合并。原 operator 需要通过明确的后台账号开通/授权流程获得权限，不能因角色字符串或数值 ID 相同自动成为管理员。AI 内部用户标识继续来自后台认证主体，保留后台 ID 时避免 Python 知识库/会话归属变化。

模板当前登录代码直接比较 `user.password` 明文。接入真实业务前将后台密码改成 `password_hash` 并使用 Argon2id 校验，用户创建/修改/种子账号一起修改；GitHub-only 账号允许哈希为空。已有数据用受控离线转换或重置流程处理，完成后删除明文列，不保留在线明文回退。不把学生密码复制到后台账号。

### 4.2 操作人和幂等不能混用 ID

| 现有字段 | 目标增加/调整 | 原因 |
|---|---|---|
| `inventory_movements.actor_user_id → users` | 增加可空 `actor_admin_id → sys_users` | 后台库存调整需要记录真实管理员 |
| `orders.cancelled_by_user_id → users` | 增加可空 `cancelled_by_admin_id → sys_users` | 保留用户取消、管理员取消的身份来源 |
| `group_buys.closed_by_user_id → users` | 增加可空 `closed_by_admin_id → sys_users` | 后台取消拼单订单会影响关联拼单关闭记录 |

保留旧外键及历史记录。人工库存调整要求 user/admin 操作人恰有一个；取消/关闭记录最多一个操作人，系统超时允许两者都为空。同步调整现有 CHECK、SQL 投影、DTO 操作人展示及流水审计。不能删除外键或伪造一条学生账号承载管理员身份。

库存幂等继续保留 `(actor_user_id, sku_id, idempotency_key)`，增加 `(actor_admin_id, sku_id, idempotency_key)` 独立唯一索引；两域的请求摘要包含身份域，历史记录按旧域识别，不批量重算已有摘要。计划新增明确的 `adjustByAdmin(long skuId, long adminId, String key, AdjustmentInput input)` 和 `cancelByAdmin(...)` 服务入口，禁止把 AuthenticatedUser.id 直接传进旧的 userId 参数。

### 4.3 Flyway 和升级路径

- `backend/src/main/resources/db/migration/V1`～`V6` 原样迁入目标，校验和不变；目标只有一个 Flyway 历史与版本序列。
- 当前模板共享建表脚本在原项目 `deploy/mysql/init/01-init.sql` 等根级资源，本仓库未复制它们。执行迁移前只读盘点该目录及模板测试 DDL，把必要表整理成可审查的 `V7__system_tables.sql`，不能直接执行原始 users 建表。
- `V8__admin_business_actors.sql` 承载上节审计字段和约束；`V9__dorm_permissions.sql` 初始化实际使用的菜单/按钮权限。不写真实密码或可用凭证。若执行前已有新版本，按当时最大版本顺延并同步计划。
- 首次建库：从空 MySQL 8.4 执行 V1 至最新。旧业务升级：在保留 `flyway_schema_history` 的 V6 数据副本上追加迁移。已有模板数据：按 sys 表映射导入，校验重复 ID、OAuth 绑定和权限，再校验关联数量。
- 不用 `baselineOnMigrate`、`repair` 或清库掩盖冲突；不修改已经应用的 V1～V6。脚本先通过两个隔离库路径验证再进入切换流程。

## 5. 分批执行计划

以下均为后续任务；一批完成并通过对应验收后再进入下一批。预计约 8～12 个独立开发工作日，真实历史数据和 AI 环境缺失会影响耗时。

### 任务 1：冻结契约与建立迁移回归（约 0.5～1 天）

**文件：** 新建 `docs/api/backend-app.openapi.json`、`docs/api/admin-template.openapi.json`；目标新增 `src/test/java/com/admin/template/MigrationContractTest.java`；读取附录 Controller 和两侧 DTO。

- [ ] 在隔离开发环境启动两套现有后端，分别保存 `/v3/api-docs`，记录端口、commit/工作区版本、当前 30 条用户路由和字段必填/可空性；已移除的 20 条经营端字段从保留 DTO、本文历史清单与 spec 6.10 核对；保留模板 SSE 和 204 特例。
- [ ] 为迁移目标建立失败的契约测试：用户 `/api/v1/products` 返回字符串业务 ID、整数分及 `code="OK"`；后台 `/v1/me` 返回模板 Result；错误/空数据不被跨域包裹。
- [ ] 将 backend 现有测试与测试数据列为迁移清单，不用 H2 证明 MySQL 事务正确。支付等未实现接口不纳入通过标准。

**验收：** 两个契约快照可追溯；测试能发现路径、金额、ID、包络和错误状态的变化。

### 任务 2：目标基础设施和模板包归位（约 1 天）

**文件：** `admin-backend/pom.xml`、`config/PersistenceConfig.java`、`config/SecurityConfig.java`、`application*.yml`；第 2 节模板来源/目标目录；新建 `src/test/java/com/admin/template/ModuleWiringTest.java`。

- [ ] 先记录模板现有测试结果，包归位后运行同一批测试，修正 import、MapperScan、XML namespace 和权限拦截器引用；不更改既有 `/v1` 路由。
- [ ] 在目标补齐 Flyway/MySQL、Argon2 与业务实际需要的依赖；统一一个 Boot BOM。当前源 Boot 3.5.14、MP 3.5.14、springdoc 2.8.17；模板为 Boot 3.5.6、MP 3.5.12、springdoc 2.8.13。建议以业务侧版本为整合基线并运行模板回归，不混放两套版本；更新副本模块规范中的版本说明。
- [ ] 目标配置 dev/test/prod，库名均为 dorm_pocket，移除模板 admin_template 默认数据库指向，连接时区改 UTC；凭证仍由本机或环境变量注入。
- [ ] 编写上下文测试确保只有一个应用入口、无重复 Bean、Mapper 均能装载。API 按分组生成文档，不引入全局 Result 自动包装。

**验收：** 目标可编译，现有系统和 AI 网关测试通过；业务接口尚未暴露，Python 模型服务不要求在此步骤真实启动。

### 任务 3：数据库兼容与后台账号哈希（约 1～2 天）

**文件：** 目标 `resources/db/migration/V1`～`V9`（按第 4 节）、`modules/system/{auth,user}/`、`modules/system/security/`；新建 `src/test/java/com/admin/template/DatabaseMigrationTest.java`、`modules/system/auth/AdminPasswordMigrationTest.java`。

- [ ] 在 MySQL 8.4 空库和旧业务 V6 副本建立升级测试，先断言 sys 表不存在、actor_admin 字段无法写入，再逐项实现第 4 节迁移。
- [ ] 更新系统 Entity/TableName 和所有原生 SQL；后台账号密码创建、修改、登录一起切换 Argon2id，覆盖密码错误、OAuth-only、重复用户名与导入后可登录。
- [ ] 验证用户 ID 与后台 ID 相同也不串权限/外键；验证库存调整两套唯一键、恰有一个人工操作人及系统取消空操作人约束。

**验收：** V1～V6 校验和不变，两条升级路径通过；sys 与业务账号分离，模板密码不再明文存储。

### 任务 4：迁移 App 认证、资料与地址（约 1 天）

**文件：** 源 `modules/auth`、`modules/user`、`common/web`、`config/SessionFilter.java`；目标 `modules/dorm/{auth,user,common/web}`、`config/SecurityConfig.java`；迁移源认证/地址测试到 `src/test/java/com/admin/template/modules/dorm/`。

- [ ] 先迁移 AuthIntegrationTest、AuthCookieEnvironmentTest、WebCookieLoginTest、AuthPolicyTest、AddressPatchTest，保留失败分支；调整测试应用入口和包名，不弱化断言。
- [ ] 迁移服务、Mapper、DTO 与 Controller，用户端 AuthService 命名为 DormAuthService；实现路由范围独立的会话过滤器、异常处理和原始响应语义。
- [ ] 新建 `DualIdentityBoundaryTest.java`：App 会话不能访问 `/v1/dorm/**`，JWT 不能作为 App 会话访问私人地址；同名账号不互认，匿名仍可访问公开商品。该测试必须使用真实安全链，不能启用模板现有放行全部请求的 `unit-test` 安全配置。
- [ ] 验证 H5 HTTP dev Cookie、生产 Secure Cookie、App opaque bearer、改密/退出撤销、禁用、越权、限流；不新增 CSRF 请求和自动 `/me` 探测。

**验收：** 10 个认证/地址接口契约不变；前端仅切换后端连接配置即可登录和管理地址。

### 任务 5：迁移店铺、商品和库存（约 1～1.5 天）

**文件：** 源 `modules/{store,catalog,inventory}/` → 目标 `modules/dorm/` 同名模块；后台 Controller 后续新建于 `/v1/dorm`；迁移 CatalogIntegrationTest、InventoryIntegrationTest、StoreHoursTest；新增 `DormPermissionTest.java`。

- [ ] 用户端 5 个读取接口保持路径与 defaultSku、分类 iconUrl、分页和金额字段；保留目录查询参数和排序规则。
- [ ] 后续在目标新建后台 17 个接口并按附录映射；权限用 `dorm:catalog:read/write`、`dorm:store:read/write`、`dorm:inventory:read/adjust`，逐方法注解并初始化菜单权限。
- [ ] 库存调整使用真实后台操作人和独立幂等查询；验证同键同内容只生成一条流水、同键不同内容拒绝、调整不能侵占占用库存。
- [ ] 使用 MySQL 并发测试校验人工调整与下单库存占用不会互相覆盖；没有权限的后台账号不能靠隐藏菜单以外的方式直接调用写接口。

**验收：** 用户端读取和后台维护可读写同一批业务数据，分类图标/首个规格等现有字段无回退。

### 任务 6：迁移拼单和未支付订单（约 1.5～2 天）

**文件：** 源 `modules/{groupbuy,order}/` → 目标 `modules/dorm/`；源 GroupIntegrationTest、OrderIntegrationTest；新增 `AdminOrderActorTest.java`。

- [ ] 先迁移现有拼单/订单测试，然后迁移 9 个拼单接口、6 个用户订单接口，并在目标新建 3 个后台订单接口；保留 Idempotency-Key、订单快照和 request_hash 规则。
- [ ] 后台订单按 `dorm:order:read/cancel` 授权；新增显式管理员取消入口，并正确记录关联拼单关闭的后台操作人。
- [ ] 测试最后一件库存并发下单、同键重复与不同内容、成员改动与锁定、非本人/非发起人访问、重复取消只释放一次库存、过期任务与手工取消竞争。
- [ ] 盘点 OrderExpiry 的调度触发方式；切换后只有目标进程执行到期任务，避免旧服务仍在后台释放库存。当前只允许未支付订单取消，不扩大为退款功能。

**验收：** 18 个接口保持既有业务规则，库存与取消审计一致，定时任务无双跑。

### 任务 7：运营端接入与 AI 回归（约 1～2 天）

**文件：** `admin/src/api/dorm/{catalog,store,inventory,order}.ts`、`admin/src/types/dorm/`、`admin/src/views/dorm/`；目标业务权限迁移；`app/.env*.local` 仅本机调整、不提交；同步两端 README 和根 spec。

- [ ] 按现有 admin 请求封装添加寝口袋业务 API/类型：不调用旧 `/api/v1/admin`，不新增第二套后台登录；分页与整数分展示在 API/页面边界转换。
- [ ] 先完成商品、分类、库存、店铺和未支付订单所需管理界面，再通过菜单配置接入。没有后端能力的接单、退款、配送按钮不作为本批上线功能。
- [ ] App/H5 代理和 App 绝对 API 地址指向目标，原用户端路径仍为 `/api/v1`。地址变化会改变既有本地会话缓存键，需要重新登录；不为此改缓存逻辑。
- [ ] 回归原系统用户/角色/菜单/文件和 GitHub 配置；AI 覆盖知识库、文档上传/索引、对话、评测、页面 Agent、SSE 中断/错误，确认认证用户 ID 由服务端传递。
- [ ] 核对复制模板的本地路径：`ai-chat/app/page_generation/documentation.py` 当前按 `frontend/docs` 读取模板资料，应改为本项目 `admin/docs` 并同步 `tests/test_template_documentation.py`；不把运营端生成资料路径误指向 uni-app 的 app。页面 Agent 工作区及可写路径只允许本项目对应目录，不能继续指向原 adminTemplate。
- [ ] Python 真实依赖不齐时执行现有网关模拟测试，并列出未完成的真实 AI 验证；不能用网关 Mock 成功声称 RAG 全链路通过。

**验收：** App 与后台使用目标 Java 服务完成一条商品上架→用户下单→后台查看/取消链路；原系统/AI 功能未被业务迁移破坏。

### 任务 8：切换、回滚演练与源工程退役（约 0.5～1 天）

**文件：** 部署配置在部署任务时建立；更新 `admin-backend/README.md`、`backend/README.md`、`spec.md` 和本计划状态。

- [ ] 在测试环境完成升级备份和恢复演练，记录业务表行数、历史订单金额、占用库存、账号关联、Flyway 版本与 AI 归属校验结果。
- [ ] 切换时停止旧服务 HTTP 写入口和调度，执行已验证的扩展迁移，启动目标，再切换反代和 App 配置；一次只允许一个交易写入方。
- [ ] 检查错误率、认证失败、库存不变量、订单幂等、AI SSE 和文件访问。目标不提供旧 `/api/v1/admin/**`，旧经营调用方必须在切换前完成迁移。
- [ ] 回滚保留新 sys 表和业务审计字段，不执行破坏性降级 SQL。由于新管理员流水与旧程序的操作人假设不兼容，不能盲目把旧 JAR 接回已产生新业务写入的库；先停写并选择验证过的兼容回滚版本，或按演练恢复快照并处理切换后的增量。
- [ ] 稳定期结束后再移除或归档 `backend/`；当前任务不删除源工程。清理已失效配置和文档，确保只有目标应用运行业务到期任务。

**验收：** 完成一次有记录的测试切换/回滚；业务数据不丢失，不出现两个后端同时写库。

## 6. 验证命令与实施完成标准

以下是执行迁移时的检查入口，不表示本次已经执行迁移测试。

```powershell
# 在 admin-backend/：先确认 Maven 使用 JDK 21
$env:JAVA_HOME = 'D:\software\Environment\ms-21.0.11'
mvn.cmd -version
mvn.cmd -ntp test
mvn.cmd -ntp verify

# 在 app/：目录改名及后续联调均执行
npm.cmd test
npm.cmd run typecheck
npm.cmd run build:h5
npm.cmd run build:app
```

`admin-backend` 当前没有 Maven Wrapper，暂用已安装 Maven；不要编造 `./mvnw` 可用。MySQL 交易/迁移测试必须显式记录使用的 8.4 实例或 Testcontainers，不能以模板原 H2 测试代替。运营端在 `admin/` 运行现有 `npm.cmd run build`；其 `npm test` 实际是启动测试环境 Vite，不是自动化测试，不能算作测试通过。

H5 页面自动化可在 `app/` 设置 `$env:PLAYWRIGHT_CHANNEL='msedge'` 后运行 `npm.cmd run test:e2e`；真实接口测试需要相应独立后端和测试数据。App CLI 构建不等于 iOS/Android 真机、安全存储、签名或支付验证通过。

完成标准：50 个接口映射全部验收；用户端 30 条契约兼容；后台 20 条受 RBAC 管理；系统和 AI 原有接口兼容；真实 MySQL 并发与失败测试通过；没有明文后台密码、混用操作人 ID、重复 Flyway 历史和双写进程；完成测试环境切换演练。

## 7. 计划自检

- 依据实际 Controller 清单；拼单邀请获取是 **GET**，不是新增 POST；地址无独立详情接口，不额外编造迁移项。
- 明确区分复制完成、目录改名、计划、后续实现及发布；本文不声称 Java 已整合。
- 身份/包络/表名/操作人冲突分别由任务 2～6 处理，运营前端与 AI 回归由任务 7 处理，退役与回滚由任务 8 处理。
- 原经营者角色不自动映射管理员；待定经营参数仍以需规为准。支付/退款/配送另立实施规格，不借迁移任务擅自确认规则。

## 8. 目录改名任务的交付与验证记录（2026-11-25，接口移除前）

- 已完成 frontend → app；同步根 spec、AGENTS、技术选型、用户端 README、品牌资源 README 及后端 README 中的现行路径。npm 包名保留原标识，不影响目录或构建。
- 在 `app/` 实际执行：`npm.cmd test`（22/22 通过）、`npm.cmd run typecheck`、`npm.cmd run build:h5`、`npm.cmd run build:app`，均退出成功。
- 50 条路由已与源 Controller 的方法/路径逐项核对；本次编辑文档的本地链接、UTF-8 无 BOM/LF 及 git diff 空白检查通过。
- 对照改名前哈希，backend 除 README 路径说明外未变化；admin、admin-backend、ai-chat 副本文件未变化。未执行 Java/SQL 迁移、后端启动、真实 AI 联调或 App 真机验证。
- 前端开发/测试进程曾占用旧目录，为改名停止了引用旧路径的编译/测试进程；后续 HBuilderX 导入 `app/`。旧目录仅剩的空文件夹已归档至本机临时目录，仓库内不再保留 frontend 路径。

## 9. 本次接口移除与验证（2026-11-25）

- 已删除 AdminCatalogController、AdminStoreController、InventoryController、AdminOrderController 和 SecurityConfig 中的 operator 路由规则；未修改 admin-backend、App、SQL 或保留的业务服务。
- 注册清单回归验证仅剩 30 条用户端接口；Cookie 回归验证已登录 student/operator 访问旧经营路径均为 404。库存幂等/并发与经营取消服务测试改为直接调用保留服务，不再调用已移除接口。
- JDK 21 下 `mvn.cmd -o -ntp clean verify` 成功：12 项通过、15 项数据库集成测试跳过；本轮未提供隔离测试库，不声称 MySQL 并发测试已执行。
- 后续执行本计划时，以本节状态更新优先；已移除 HTTP 接口需要在目标中重新实现适配，不能直接复制已不存在的 Controller。

## 附录：移除前 50 个接口的映射基线

下表记录移除前方法；其中 30 个用户端接口仍然存在、路径不变，20 个 `/api/v1/admin` 接口已删除且不能调用。经营端后续新建目标 Controller 并切换到后台 JWT/RBAC 和模板 Result。请求与业务数据字段以源 DTO 和任务 1 快照为准，后台审计操作人采用第 4 节身份模型。

| # | 方法 | 当前 backend 路径 | 目标 admin-backend 路径 | 目标模块/入口 |
|---|---|---|---|---|
| 1 | POST | `/api/v1/auth/register` | `/api/v1/auth/register` | dorm/auth/app |
| 2 | POST | `/api/v1/auth/login` | `/api/v1/auth/login` | dorm/auth/app |
| 3 | POST | `/api/v1/auth/logout` | `/api/v1/auth/logout` | dorm/auth/app |
| 4 | GET | `/api/v1/me` | `/api/v1/me` | dorm/auth/app |
| 5 | PATCH | `/api/v1/me` | `/api/v1/me` | dorm/auth/app |
| 6 | PUT | `/api/v1/me/password` | `/api/v1/me/password` | dorm/auth/app |
| 7 | GET | `/api/v1/admin/products` | `/v1/dorm/products` | dorm/catalog/admin |
| 8 | GET | `/api/v1/admin/products/{productId}` | `/v1/dorm/products/{productId}` | dorm/catalog/admin |
| 9 | POST | `/api/v1/admin/products` | `/v1/dorm/products` | dorm/catalog/admin |
| 10 | PATCH | `/api/v1/admin/products/{productId}` | `/v1/dorm/products/{productId}` | dorm/catalog/admin |
| 11 | POST | `/api/v1/admin/products/{productId}/skus` | `/v1/dorm/products/{productId}/skus` | dorm/catalog/admin |
| 12 | PATCH | `/api/v1/admin/skus/{skuId}` | `/v1/dorm/skus/{skuId}` | dorm/catalog/admin |
| 13 | GET | `/api/v1/admin/categories` | `/v1/dorm/categories` | dorm/catalog/admin |
| 14 | POST | `/api/v1/admin/categories` | `/v1/dorm/categories` | dorm/catalog/admin |
| 15 | PATCH | `/api/v1/admin/categories/{categoryId}` | `/v1/dorm/categories/{categoryId}` | dorm/catalog/admin |
| 16 | GET | `/api/v1/categories` | `/api/v1/categories` | dorm/catalog/app |
| 17 | GET | `/api/v1/products` | `/api/v1/products` | dorm/catalog/app |
| 18 | GET | `/api/v1/products/{productId}` | `/api/v1/products/{productId}` | dorm/catalog/app |
| 19 | POST | `/api/v1/group-buys` | `/api/v1/group-buys` | dorm/groupbuy/app |
| 20 | GET | `/api/v1/group-buys/{groupBuyId}` | `/api/v1/group-buys/{groupBuyId}` | dorm/groupbuy/app |
| 21 | GET | `/api/v1/group-buys/{groupBuyId}/invite` | `/api/v1/group-buys/{groupBuyId}/invite` | dorm/groupbuy/app |
| 22 | GET | `/api/v1/group-invites/{inviteCode}` | `/api/v1/group-invites/{inviteCode}` | dorm/groupbuy/app |
| 23 | PUT | `/api/v1/group-invites/{inviteCode}/membership` | `/api/v1/group-invites/{inviteCode}/membership` | dorm/groupbuy/app |
| 24 | DELETE | `/api/v1/group-buys/{groupBuyId}/members/me` | `/api/v1/group-buys/{groupBuyId}/members/me` | dorm/groupbuy/app |
| 25 | PUT | `/api/v1/group-buys/{groupBuyId}/items/{skuId}` | `/api/v1/group-buys/{groupBuyId}/items/{skuId}` | dorm/groupbuy/app |
| 26 | DELETE | `/api/v1/group-buys/{groupBuyId}/items/{skuId}` | `/api/v1/group-buys/{groupBuyId}/items/{skuId}` | dorm/groupbuy/app |
| 27 | POST | `/api/v1/group-buys/{groupBuyId}/cancel` | `/api/v1/group-buys/{groupBuyId}/cancel` | dorm/groupbuy/app |
| 28 | GET | `/api/v1/admin/inventory` | `/v1/dorm/inventory` | dorm/inventory/admin |
| 29 | POST | `/api/v1/admin/skus/{skuId}/inventory-adjustments` | `/v1/dorm/skus/{skuId}/inventory-adjustments` | dorm/inventory/admin |
| 30 | GET | `/api/v1/admin/skus/{skuId}/inventory-movements` | `/v1/dorm/skus/{skuId}/inventory-movements` | dorm/inventory/admin |
| 31 | GET | `/api/v1/admin/orders` | `/v1/dorm/orders` | dorm/order/admin |
| 32 | GET | `/api/v1/admin/orders/{orderId}` | `/v1/dorm/orders/{orderId}` | dorm/order/admin |
| 33 | POST | `/api/v1/admin/orders/{orderId}/cancel` | `/v1/dorm/orders/{orderId}/cancel` | dorm/order/admin |
| 34 | POST | `/api/v1/checkout/previews` | `/api/v1/checkout/previews` | dorm/order/app |
| 35 | POST | `/api/v1/orders` | `/api/v1/orders` | dorm/order/app |
| 36 | GET | `/api/v1/orders` | `/api/v1/orders` | dorm/order/app |
| 37 | GET | `/api/v1/orders/by-idempotency-key/{key}` | `/api/v1/orders/by-idempotency-key/{key}` | dorm/order/app |
| 38 | GET | `/api/v1/orders/{orderId}` | `/api/v1/orders/{orderId}` | dorm/order/app |
| 39 | POST | `/api/v1/orders/{orderId}/cancel` | `/api/v1/orders/{orderId}/cancel` | dorm/order/app |
| 40 | GET | `/api/v1/admin/store-settings` | `/v1/dorm/store-settings` | dorm/store/admin |
| 41 | PATCH | `/api/v1/admin/store-settings` | `/v1/dorm/store-settings` | dorm/store/admin |
| 42 | GET | `/api/v1/admin/service-locations` | `/v1/dorm/service-locations` | dorm/store/admin |
| 43 | POST | `/api/v1/admin/service-locations` | `/v1/dorm/service-locations` | dorm/store/admin |
| 44 | PATCH | `/api/v1/admin/service-locations/{locationId}` | `/v1/dorm/service-locations/{locationId}` | dorm/store/admin |
| 45 | GET | `/api/v1/store` | `/api/v1/store` | dorm/store/app |
| 46 | GET | `/api/v1/service-locations` | `/api/v1/service-locations` | dorm/store/app |
| 47 | GET | `/api/v1/me/addresses` | `/api/v1/me/addresses` | dorm/user/app |
| 48 | POST | `/api/v1/me/addresses` | `/api/v1/me/addresses` | dorm/user/app |
| 49 | PATCH | `/api/v1/me/addresses/{addressId}` | `/api/v1/me/addresses/{addressId}` | dorm/user/app |
| 50 | DELETE | `/api/v1/me/addresses/{addressId}` | `/api/v1/me/addresses/{addressId}` | dorm/user/app |
