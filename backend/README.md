# 寝口袋后端

本目录是当前仍在运行的后端，使用Java 21、Spring Boot、MyBatis-Plus和MySQL，接口基址为`/api/v1`；当前实际字段以本服务生成的OpenAPI为准。根[spec.md](../spec.md)第6章和[App业务设计](../docs/design/app-backend/README.md)描述后续新契约，尚未切换，不能直接套用到本服务。

## 运行环境

使用 `SPRING_PROFILES_ACTIVE` 选择一个环境。IDEA 中可在 **Run → Edit Configurations → Active profiles** 填写对应名称。

| Profile | 默认数据库地址 | Swagger |
|---|---|---|
| `dev` | `jdbc:mysql://127.0.0.1:3306/dorm_pocket` | 开启，可用 `DORM_API_DOCS=false` 关闭 |
| `test` | `jdbc:mysql://127.0.0.1:3306/dorm_pocket` | 关闭 |
| `prod` | 由部署环境提供 `DORM_DB_URL`，以 `/dorm_pocket` 指定库名 | 关闭 |

默认地址可以用 `DORM_DB_URL` 覆盖。各环境通过 `DORM_DB_USER`、`DORM_DB_PASSWORD` 提供数据库凭证。未选择 Profile 时只加载公共配置，数据库地址也须显式提供。

`dorm-pocket.auth.cookie-secure` 控制 H5 会话 Cookie。dev/test 默认 false，使用 `dorm-session`，支持 `http://10.92.132.2:5173` 等局域网 HTTP 联调。prod 与公共配置默认 true，使用 Secure 的 `__Host-dorm-session`，生产 H5 采用 HTTPS。两种策略均保留 HttpOnly、SameSite=Lax、Path=/。不能给非 Secure Cookie 使用 `__Host-` 前缀。配置变更后重启后端、刷新前端重新登录。

## 本地启动

准备 JDK 21 和一个空的 MySQL 数据库，使用 `utf8mb4`。启动时 Flyway 自动执行 `src/main/resources/db/migration` 下的迁移，应用账号需要执行迁移所需的权限。以下是 PowerShell 示例：

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = 'dev'
$env:DORM_DB_USER = 'dorm_pocket'
$env:DORM_DB_PASSWORD = Read-Host '请输入本地数据库密码'
.\mvnw.cmd spring-boot:run
```

- 开发环境的 [Swagger UI](http://localhost:8080/swagger-ui/index.html) 和 [OpenAPI JSON](http://localhost:8080/v3/api-docs) 默认开放。
- `DORMPOCKET_CATALOG_IMAGE_HOSTS` 为逗号分隔的商品图片 HTTPS 域名白名单；`DORMPOCKET_GROUP_SHARE_BASE` 为拼单分享的 H5 部署根地址。未配置时分享路径是相对路径。
- `DORMPOCKET_STORE_SUPPORT_CONTACT`、`DORMPOCKET_STORE_PRIVACY_POLICY_URL`、`DORMPOCKET_STORE_ACCOUNT_CLOSURE_GUIDE_URL` 提供联系与政策入口。注册、改密要访问泄露密码查询服务，仅发送哈希前缀；服务不可达时返回 503。
- 新库默认停业、无营业时段、无商品。backend 已移除经营端 HTTP 接口，当前通过下方基础 SQL 准备商品和营业设置。公开注册仅创建 `student`，不提供经营端账号授权入口。

没有经营页面时，可在完成 Flyway 迁移后手动导入 [基础商品 SQL](./sql/seed_basic_catalog.sql)，生成 5 个分类、10 个商品、14 个规格及首次入库流水。重复导入跳过已有规格，不覆盖价格或补回库存。执行方法、图片说明，以及可选的服务楼栋和营业设置见 [sql/README.md](./sql/README.md)。脚本不会由服务自动执行。

## 已实现接口

当前仅注册 30 个用户端接口；已删除经营端 4 个 Controller（共 20 个接口）及 operator 路由授权规则，不再在 Swagger/OpenAPI 中发布经营接口。经营专用 Service、Mapper、DTO 暂留作后续迁移依据，未接入 admin-backend，数据库不变。

表内路径均省略 `/api/v1` 前缀。具体 HTTP 方法、请求参数、响应字段及其中文含义以 Swagger 为准。

| 模块 | 路径与能力 |
|---|---|
| 认证与个人资料 | `/auth/register`、`/auth/login`、`/auth/logout`；`/me` 查询和修改、`/me/password` 改密 |
| 地址 | `/me/addresses` 列表、新增；`/me/addresses/{addressId}` 更新、删除 |
| 店铺与目录 | `/store`、`/service-locations`、`/categories`（含可选 `iconUrl`）、`/products`、`/products/{productId}` |
| 拼单 | `/group-buys` 创建，`/group-buys/{groupBuyId}` 详情，以及 `/invite`、`/members/me`、`/items/{skuId}`、`/cancel`；`/group-invites/{inviteCode}` 预览及 `/membership` 加入 |
| 结算与订单 | `/checkout/previews` 报价；`/orders` 提交、分页，`/orders/{orderId}` 详情、`/cancel`，`/orders/by-idempotency-key/{key}` 恢复提交结果 |

JSON 属性使用英文 `camelCase`。Swagger 的字段标题和说明分别写明中文名称及含义，例如 `quantity`（选购数量）、`totalCents`（应付总额，整数分）、`paymentExpiresAt`（支付截止时间，UTC）。金额 1290 表示 12.90 元；业务 ID 始终是字符串。成功响应包括 `code: "OK"`、`message`、`data`、`requestId`。

结算预览仅展示当前估算；下单提交商品、数量、地址或拼单 ID，服务端在事务内读取最新价格、配送规则和库存后创建订单。用户最终应付金额以订单响应为准。

公开分类响应保留可空 `iconUrl`。当前没有分类维护 HTTP 接口，可通过基础 SQL 填写 categories.icon_url。V6 迁移为已有分类补上可空的 icon_url 列；后续经营端管理在 admin-backend 接入。

App 登录传 `clientType: "app"`，后续用 `Authorization: Bearer <sessionToken>`。H5 走同源地址（生产 HTTPS，dev/test 可用 HTTP），直接以 `clientType: "web"` 登录，后续请求携带服务端会话 Cookie。CSRF 接口、专用 Cookie 及请求头校验已移除，无需预先获取校验令牌。浏览器不能用 Swagger 模拟原生 App 登录。下单需要 UUID 格式的 `Idempotency-Key`。

当前未接入支付与退款渠道，也未实现支付通知、履约配送或经营者接单。报价的 `paymentScenes` 返回空数组；当前订单只能处于待支付或取消，不能完成真实交易。用户端已接入现有账户、目录、地址、拼单和订单接口，启动代理与验证范围见 [app/README.md](../app/README.md)。

## 检查

`mvnw.cmd verify` 执行测试和打包。数据库集成测试会写入并清理数据，应使用单独的本地 MySQL 实例，库名仍为 `dorm_pocket`。设置 `SPRING_PROFILES_ACTIVE=test`，将 `DORM_DB_URL` 显式指向该实例，例如 `jdbc:mysql://127.0.0.1:3307/dorm_pocket`，并提供该实例的账号和密码。未同时设置 `SPRING_PROFILES_ACTIVE=test` 和测试数据库地址时，数据库集成测试会跳过。

本次使用 Java 21 和隔离的 MySQL 8.0.28 执行 `mvn -o verify`，24 项测试全部通过且未跳过，Flyway 从 V5 升级至 V6。目标版本 MySQL 8.4 LTS 尚未实测。

2026-11-25 移除经营接口后，使用 JDK 21 执行 `mvn.cmd -o -ntp clean verify` 成功：12 项测试通过，15 项数据库集成测试因未指定隔离测试库跳过。接口注册测试确认只剩 30 条用户端路由，Cookie 回归确认 student/operator 登录后访问旧经营路径均返回 404。本轮未执行数据库迁移或真实数据库集成验证。
