# 寝口袋后端工程

> 寝口袋App共43个接口（含CA01～CA05购物袋接口），HTTP入口位于 modules/app，共享规则位于 business；后台和AI分别位于 modules/admin、modules/ai，独立导入 /v3/api-docs/app。启动、完整SQL初始化、已有库增量更新、Redis和真实渠道边界见[App后端运行说明](docs/app-api.md)。下文保留模板系统/AI说明；当前工程不使用Flyway，应用启动和流水线不自动建表或改表。

基于 Java 21、Spring Boot 3.5.6、Maven 和 MyBatis-Plus 的管理后台。沿用 `backend` 的非 AI 接口和前端 JSON 契约，使用 MySQL 基础表与 OAuth 关联表，并通过 Python AI 服务提供非流式聊天和基于会话的 SSE 对话接口。

Java 根包为 `com.dorm`，启动类为 `DormApplication`。Maven 坐标 `com.dorm:dorm-backend`，Spring 应用名 `dorm-backend`，构建产物为 `target/dorm-backend-0.1.0-SNAPSHOT.jar`。IDE 已导入过该工程时重新加载 Maven 项目，运行 `com.dorm.DormApplication`。

## 项目结构（当前实现）

当前代码已按 modules/admin、modules/app、modules/ai 区分入口，交易规则与数据访问统一放 business；完整职责和实际路径见[后端模块与工程规范](docs/module-architecture.md)。App已直接访问新后端`/v1/app`，旧 `backend/` 工程已删除。经营后台P0入口为`/v1/admin`，字段契约及页面见[经营后台实现说明](../docs/design/admin-backend/README.md)。

```text
admin-backend/
├── pom.xml
├── src/main/java/com/dorm/
│   ├── DormApplication.java
│   ├── modules/
│   │   ├── admin/               # 后台 controller/service/dto、专属 entity/mapper 与 JWT/RBAC
│   │   ├── app/                 # App controller/service/dto/converter、Bearer、错误及端侧配置
│   │   └── ai/                  # rag/evaluation/pageagent 入口及 Python HTTP/SSE client
│   ├── business/                # account/shop/address/catalog/cart/group/order/inventory/payment/refund/delivery
│   ├── common/                  # Result、兼容异常、追踪、公共身份/权限契约
│   └── config/                  # 全局 Mapper 扫描、MVC、Jackson、上传限制与 OpenAPI 汇总
├── src/main/resources/
│   ├── application.yml          # 公共配置，默认dev
│   ├── application-dev.yml      # 开发环境MySQL/Redis/AI配置
│   ├── application-test.yml     # 部署测试环境MySQL/Redis/AI配置
│   └── application-prod.yml     # 生产环境MySQL/Redis/AI配置
├── sql/
│   ├── schema.sql              # 建库及26张完整表
│   └── seed.sql                # 全部种子，重跑保留现有数据
└── src/test/                    # 镜像入口模块与共享领域的契约/业务测试
```

调用方向为 `Controller → Service → Mapper → MySQL`。Controller 不直接访问数据库，Entity 不作为接口请求模型。当前业务规模下 Service 使用具体类并通过构造器注入。

本人购物袋由 `business/cart` 管理，CA01～CA05查询及变更返回完整快照，价格和可售量读取现有商品目录；数据保存在 `customer_carts`、`cart_items`。App的Pinia仅缓存接口结果，退出不删除服务端购物袋；购物袋结算通过OR01的 `clearCart=true` 在新订单事务中扣除本次购买数量，立即购买、拼单和原单重放不扣袋。完整字段见[App接口设计](../docs/design/app-backend/接口设计.md)。

## 数据库初始化

新库依次执行 [sql/schema.sql](sql/schema.sql)、[sql/seed.sql](sql/seed.sql)。前者创建 dorm_pocket 及后管6表、App19表、经营审计1表，支付/退款表直接含 funding_source、initiated_by；后者提供默认管理员哈希、角色、菜单、按钮权限、角色授权及App联调示例目录（1店铺、5分类、2商品、4规格及首次入库流水）。种子重跑只补缺失数据，保留现有密码、授权、商品资料、实存/占用与历史流水，不自动为现有人员分配经营角色或恢复已撤权项。初始登录信息及执行条件见 [SQL说明](sql/README.md)。已有库按 [deploy/updates/](../deploy/updates/) 执行尚未应用的增量脚本，对应执行说明放在 [deploy/commands/](../deploy/commands/)；购物袋两表使用 [2026-12-23-01-add-cart.sql](../deploy/updates/2026-12-23-01-add-cart.sql)。完整建表脚本不承担已有库升级；当前不使用Flyway，应用启动和流水线不自动执行SQL。示例参数不是正式经营规则，图片使用App随包静态资源，真实短信/支付仍须接入。

## 启动

安装JDK21和Maven3.9+。数据库、Redis、AI及后台配置直接填写在对应YAML中，不要求配置IDE/系统环境变量：

| 文件 | 用途 |
|---|---|
| [application.yml](src/main/resources/application.yml) | 公共配置，默认环境dev；启动不建表或改表 |
| [application-dev.yml](src/main/resources/application-dev.yml) | 开发环境的MySQL、Redis、AI、JWT及H5配置 |
| [application-test.yml](src/main/resources/application-test.yml) | 部署测试环境，使用MySQL，库名dorm_pocket |
| [application-prod.yml](src/main/resources/application-prod.yml) | 生产环境，使用MySQL，库名dorm_pocket |

| YAML配置项 | 填写内容 |
|---|---|
| `spring.datasource.url` | 本环境MySQL实例地址；库名统一dorm_pocket，保留UTC连接参数 |
| `spring.datasource.username` / `spring.datasource.password` | 本环境数据库用户名、密码 |
| `spring.data.redis.host` / `port` / `password` | 本环境Redis主机、端口、密码 |
| `app.ai-rag.base-url` / `service-token` | Python AI地址及服务凭证；使用AI时与Python的RAG_SERVICE_TOKEN一致，暂不使用AI可留空 |
| `app.jwt.secret` | 后台JWT签名配置；prod需填写至少32个UTF-8字节，与App数据库会话无关 |
| `app.auth.github.*` | GitHub登录开关及应用/回调配置；默认关闭 |
| `dorm.app.allowed-origins` / `public-url` | 实际H5跨域来源及公开分享地址；同源代理无需配置跨域来源 |
| `dorm.jobs.enabled` | dev/test/prod均为true，启用订单超时关单，每轮完成后间隔30秒扫描 |
| `dorm.payment.reconciliation-enabled` | 默认false；真实渠道接入后按需开启后台对账 |
| `server.port` | 默认3000 |

数据库密码在各文件`spring.datasource.password`处填写；预留空值不代表实际数据库免密。三个环境的实例地址须按实际部署修改。未使用AI时service-token可留空，使用时与Python服务保持一致。prod的后台JWT签名配置需填写实际值，保留现有长度校验。

```powershell
cd admin-backend
# 默认开发环境；也可在IDEA直接运行DormApplication。
mvn -ntp spring-boot:run
# 测试环境：
mvn -ntp spring-boot:run '-Dspring-boot.run.profiles=test'
# 生产环境：
mvn -ntp package
java -jar target/dorm-backend-0.1.0-SNAPSHOT.jar --spring.profiles.active=prod
```

IDEA的Active profiles留空默认dev，填test或prod切换；原dorm profile已合并，不再使用prod,dorm。Spring Boot仍按标准优先级处理外部覆盖，若IDEA中已有同名环境变量/启动参数，移除旧配置后才会使用YAML中的值。文件随classpath加载，修改后重启；Java不会读取前端.env。

后管6表、App19表和经营审计表按[SQL说明](sql/README.md)用两份SQL初始化；启动前核对目标库结构。Maven/JUnit自动化测试使用`src/test/resources/application-test.yml`中的H2隔离配置，不打入发布JAR；部署test仍连接主资源YAML中填写的MySQL。真实交易的MySQL/Redis回归使用独立临时实例，见[App运行说明](docs/app-api.md)。

## Apifox 接口文档

启动 Java 服务后，在 Apifox 项目中选择「导入数据 → OpenAPI / Swagger → URL 导入」，填入：

[http://localhost:3000/v3/api-docs](http://localhost:3000/v3/api-docs)

文档包含中文接口分组和名称、请求及响应字段说明、示例和必填约束。代码中的 OpenAPI 文档不再自动声明 Apifox Auth；受保护接口运行时仍要求 `Authorization: Bearer <token>`。导入已有接口时选择更新/覆盖已有接口，检查预览后确认，避免保留旧 Auth 配置。若修改了 `SERVER_PORT`，导入地址也使用对应端口。

[http://localhost:3000/docs](http://localhost:3000/docs) 是浏览器查看文档的 Swagger UI 页面；Apifox 导入使用上面的 OpenAPI JSON 地址。修改代码后需重启 Java 服务，再重新导入，已导入的 Apifox 文档不会自动更新。

## 接口

| 模块 | 路由 |
| --- | --- |
| 根路径 | `GET /` |
| 认证 | `POST /v1/auth/login`、`POST /v1/auth/logout` |
| GitHub 登录 | `GET /v1/auth/github/config`、`POST /v1/auth/github/authorize`、`GET /v1/auth/github/callback`、`POST /v1/auth/github/complete` |
| GitHub 绑定 | `GET/DELETE /v1/me/github`、`POST /v1/me/github/authorize`、`POST /v1/me/github/complete` |
| 当前用户 | `GET /v1/me`、`GET /v1/me/menus` |
| 用户 | `GET/POST /v1/users`、`GET/PATCH/DELETE /v1/users/{id}`、`GET /v1/users/export` |
| 角色 | `GET/POST /v1/roles`、`GET/PATCH/DELETE /v1/roles/{id}` |
| 菜单 | `GET/POST /v1/menus`、`PATCH/DELETE /v1/menus/{id}` |
| 文件 | `POST/DELETE /v1/files`、`POST /v1/files/batch` |
| AI 会话 | `GET/POST /v1/ai/conversations`、`GET/PATCH/DELETE /v1/ai/conversations/{conversationId}`、`GET /v1/ai/conversations/{conversationId}/messages`、`POST /v1/ai/conversations/{conversationId}/messages/stream`（SSE） |
| AI 页面生成 | `GET /v1/ai/page-agent/workspace`、`POST /v1/ai/page-agent/reset`、`POST /v1/ai/page-agent/messages/stream`（SSE） |
| AI 知识库 | `GET/POST /v1/ai/knowledge-bases`、`GET /v1/ai/knowledge-bases/{knowledgeBaseId}`、`POST /v1/ai/knowledge-bases/{knowledgeBaseId}/retrieval-preview` |
| AI 评测集 | `GET/POST /v1/ai/evaluation-datasets`、`PUT/DELETE /v1/ai/evaluation-datasets/{datasetId}` |
| AI 评测样本 | `GET/POST /v1/ai/evaluation-datasets/{datasetId}/cases`、`PUT/DELETE /v1/ai/evaluation-datasets/{datasetId}/cases/{caseId}` |
| AI 评测报告 | `GET/POST /v1/ai/evaluation-datasets/{datasetId}/runs`、`GET /v1/ai/evaluation-datasets/{datasetId}/runs/{runId}` |
| AI 文档 | `POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`（multipart，同步完成索引）、`GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents`、`GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}`、`GET /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/content`、`POST /v1/ai/knowledge-bases/{knowledgeBaseId}/documents/{documentId}/reindex`（同步重建） |

`/v1` JSON 接口由 Controller 显式返回统一 `Result<T>`：成功和错误都包含 `code`、`data`、`message`、`success`、`traceId`、`timestamp`、`details`。成功时 `code=0`；业务异常、鉴权和参数校验失败使用 HTTP 200，并返回独立数字业务码，例如密码错误 `110001`、Token 无效 `110002`、账号禁用 `110003`、用户名已存在 `120002`、参数校验失败 `100001`。错误时 `success=false`、`data=null`，字段校验详情使用 `path`、`message`、`type`。完整码表见 [项目规范](docs/java-backend-spec.md)。HTTP 协议错误和服务器/外部服务故障保留真实 HTTP 状态码。保留 `X-Trace-Id`、204 空响应和 Excel 原始附件响应。除密码登录和四个公开 GitHub 登录路径外，管理接口使用 `Authorization: Bearer <token>`，业务权限沿用现有菜单权限代码。

上传返回的 `/public/uploads/...` 等相对 URL 可公开访问。每文件不超过 10 MiB，每批最多 10 个，沿用图片、PDF、Word、Excel MIME 白名单。通用上传和删除是管理操作，三个写入接口均要求 `system:file:manage` 权限；普通注册用户不获此权限，超级管理员或管理员明确分配该权限的角色可写入。该权限在系统用户管理下的“公开文件管理”按钮菜单配置。文件操作限定在公开文件根目录内。静态文件统一使用 `/public/**`，旧的根路径文件链接需要补上 `/public` 前缀，磁盘文件无需移动。

认证默认开启：仅根页、密码登录、上表四个精确 GitHub 登录路径、`/docs/**`、`/swagger-ui/**`、`/v3/api-docs/**` 和 `/public/**` 公开；其他路径必须携带有效 Bearer Token，包括新增业务路由。公开白名单由 `JwtAuthenticationFilter.PUBLIC_ENDPOINTS` 定义，安全链与 JWT 过滤器共用。未登录仍沿用 HTTP 200、业务码 110005 的接口约定；已登录访问不存在的路由返回 404。SSE 异步派发沿用初次请求的认证结果。


新 AI 会话接口使用 `knowledgeBaseId` 区分普通对话和知识库对话；发送消息时传入 `clientRequestId` 和 `content`。会话流额外返回 `sources` 引用事件，`done` 表示回答已保存；刷新页面可通过消息历史接口读取消息和来源快照。接口需要业务 JWT，服务间凭证由 Java 配置并且不由客户端提交。

会话流开始前的业务失败返回 HTTP 200 的 `Result` JSON，例如生成冲突 `160123`、幂等内容冲突 `160125`；开始后通过 SSE `error` 事件返回失败。Python 每约 15 秒发送 `: ping` 注释心跳，单次生成上限为 180 秒；中断/超时保留已生成的部分回答。真正调用AI时，在选中环境YAML的 `app.ai-rag.service-token` 填写与Python `RAG_SERVICE_TOKEN` 一致的值；仅启动App不要求外部AI环境变量。内部请求使用 HTTP/1.1，以兼容 Uvicorn 并支持 PATCH。

`/v1/knowledge-bases/**` 未迁移。此 Java 工程不直接依赖 PostgreSQL、pgvector、Ollama 或 LangChain。

页面生成工作区按当前登录用户隔离，恢复和重置接口返回 `messages / pageSpec / preview`；发送消息仅接受 `content`（非空、最多 4000 字符），使用公共默认模型。流返回 `status / message / clarification / page_spec / preview / done / error` 事件及心跳，Java 透传服务端身份和 trace ID。页面预览数据为合成数据；工作区由 Python Redis 保存。沿用 `AI_RAG_*` 配置和 SSE 错误约定。

在线评测沿用 JWT、服务凭证和追踪头，所有者取自已认证身份。创建返回 201、删除返回 204，分页使用 `page / pageSize`。一次同步评测 1～50 道题，可开启答案生成及评审；前端评测请求和 Java RAG 读取默认均为 60 秒，超时后应先刷新运行历史确认是否保存。前端入口为“AI → 知识库检索评测”（`/#/ai/rag-evaluation`），菜单组件路径为 `/ai/ragEvaluation/index`。菜单及其初始授权已包含在 [sql/seed.sql](sql/seed.sql)，不再另执行菜单补丁；使用前需重启三端并升级 Python Alembic 迁移。

## 测试

```powershell
mvn -ntp clean test
mvn -ntp package
```

购物袋相关33项后端检查及真实HTTP/H5联调的实际结果见[购物袋验证记录](docs/app-api.md#购物袋交付验证2026-12-23)，历史重构验收不代替本次结果。

模板测试按各测试的 `@ActiveProfiles` 激活 `test` 及必要的 `unit-test` 安全链，H2 仅覆盖模板映射与契约。App 真实 MySQL/Redis 测试按[运行说明](docs/app-api.md)使用隔离实例与测试环境变量；缺少外部依赖时明确跳过，不能据 H2 结果认定交易锁或Redis脚本通过。本次重构已通过 JDK21 全量测试与 JAR 打包，隔离 MySQL/Redis 回归及验证范围见[验收记录](docs/module-architecture.md#6-编码与测试)。

后台用户密码统一Argon2id存储与校验，账号密码登录不接受明文数据库值。默认管理员及哈希由初始化SQL直接写入，账号密码见[SQL说明](sql/README.md)，无需额外密码工具。登录限流仍为每进程、每IP每分钟10次。

JWT 验证签名后，每次请求查询当前账户：已禁用返回 110003，账户不存在、已删除或签发时间不晚于 `last_logout` 返回 110002，均沿用 HTTP 200 业务错误契约。退出登录更新 UTC 退出截止时间，使该账户所有旧 Token 失效；重新登录签发截止时间之后的 Token，并处理 JWT 秒精度下的同秒退出/重登。无需数据库变更。已有请求及 SSE 不会被中途终止，账户禁用检查在下一次请求生效。数据库故障保留系统错误，不转换成 Token 无效。

知识库、文档和会话列表使用页码分页：请求 `page`（默认 1）、`pageSize`（默认 20，最大 100），响应 `items / total / page / pageSize`。Java 转发给 Python 时使用 `page / page_size`。消息历史继续使用 `beforeSeq / limit`。
