# 寝口袋 App 后端运行说明

实现依据：[业务设计2.8](../../docs/design/app-backend/README.md)。当前代码已按[模块规范](module-architecture.md)迁入 `com.dorm.modules.app` HTTP入口及 `com.dorm.business` 共享领域，与 modules/admin、modules/ai 分开，仍为模板内单个 Maven 工程。原根层包及 modules/dorm 生产代码已迁移；当前数据库使用两份手工SQL初始化，渠道接入边界保持。

## 实现范围

| 模块 | 接口 | 代码目录 |
|---|---|---|
| 账号与会话 | AC01—AC10，10个 | `modules/app/controller/account`、`modules/app/service/account`；`business/account` |
| 店铺 | SH01，1个 | `modules/app/controller/shop`、`modules/app/service/shop`；`business/shop` |
| 本人收货地址 | AD02—AD05，4个 | `modules/app/controller/address`、`modules/app/service/address`；`business/address` |
| 分类与商品 | CT01—CT04，4个 | `modules/app/controller/catalog`、`modules/app/service/catalog`；`business/catalog` |
| 本人购物袋 | CA01—CA05，5个 | `modules/app/controller/cart`、`modules/app/service/cart`；`business/cart` |
| 拼单 | GR01—GR08，8个 | `modules/app/controller/group`、`modules/app/service/group`；`business/group` |
| 报价与订单 | CK01、OR01—OR05，6个 | `modules/app/controller/order`、`modules/app/service/order`；`business/order`、`business/inventory` |
| 支付与退款 | PY01—PY03、RF01—RF02，5个 | `modules/app/controller/payment`、`modules/app/controller/refund` 及对应入口service；`business/payment`、`business/refund`、`business/delivery` |

| AI 导购与事件 | AIG01～AIG05、OBS01，6个 | `modules/app/controller/assistant`、`modules/app/service/assistant`；`business/assistant` |

表内Java目录相对 `src/main/java/com/dorm`。

共46个 App HTTP 入口，前缀 `/v1/app`。每个接口的字段、条件必填和可空性见[接口设计](../../docs/design/app-backend/接口设计.md)。ID/版本为字符串、金额为整数分、时间为UTC。成功及失败显式使用模板 `Result<T>`；App 使用真实 HTTP 错误状态，退出和删除也返回包装，模板原有 `/v1` 响应规则保持原状。

账号设置新增AC09 `PATCH /account/phone`和AC10 `POST /auth/password-reset`。换绑须登录，验证当前密码或原号短信，并验证新号短信；重置仅用于已有绑定号码及账号密码的客户，不自动注册或登录。两者成功同事务撤销全部会话，Redis短信挑战绑定用途、号码、客户及凭据快照，发码后凭据变化则失效。首次绑号与首次设置密码继续使用AC08/AC05，真实短信渠道未接入时仍返回50302，不提供固定验证码。

购物袋通过CA01～CA05按客户保存在customer_carts和cart_items，前者提供本人购物袋头记录及写锁，后者保存规格、数量和勾选；查询与所有写操作返回完整快照；读取关联当前商品价格与可售量，失效条目保留可删除。新增/改量不占库存，每规格最多99件、每客户最多100种，批量加购全部成功或全部回滚。退出和换账号只清App缓存；个人购物袋下单clearCart=true，仅新单事务扣减本次购买数量，原单重放不再扣减，立即购买与拼单不扣个人购物袋。

H5、iOS、Android均使用 `Authorization: Bearer <sessionToken>`。令牌为数据库可撤销的随机会话，数据库仅存摘要；不使用后台JWT、不读写认证Cookie、不提供CSRF或自动身份探测接口。用户端 `app/` 已直接访问本工程新接口：H5默认/api/v1/app经代理移除/api，原生完整地址以/v1/app结尾。请求、字段类型和页面不兼容旧backend；运行方式见[App说明](../../app/README.md)。

## 环境与启动

需要JDK21、Maven和MySQL8.4，使用短信功能时另需Redis。按用户约定直接编辑`src/main/resources/application-dev.yml`、`application-test.yml`、`application-prod.yml`，填写各环境数据库、Redis与AI配置，不要求IDE或系统环境变量。

公共配置在`application.yml`，默认`spring.profiles.default=dev`。三个环境库名统一为`dorm_pocket`，通过MySQL/Redis实例及凭据区分；test/prod文件内的本机地址只是待填写的示例。原`dorm`配置已合并，不再叠加`prod,dorm`。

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

`dorm.payment.reconciliation-enabled`只控制后台对账任务。App调用PY02查询本人created/processing支付时，会在事务外主动查渠道，再按既有交易事务应用核验结果，不需要开启后台任务；已成功/关闭记录仅读取。当前密码渠道未确认时为created，旧processing记录也可由主动查单纠正；真实渠道结果未决仍保持processing，不用修改数据库状态或直接标记付款成功。

订单超时任务已在三个运行环境开启。后端重启后扫描到期的待付款订单，核实并关闭未决支付后，将未付款订单关闭、记录“支付超时”并释放占用库存；支付结果未决时等待核验，不直接释放库存。已到期的历史待付款单也在扫描范围内，前端倒计时不直接修改订单状态。

`spring.datasource.password`已显式留出填写位置，不猜测实际密码；空字符串只适用于数据库本身没有密码的情况。仅填写dev不会改变test/prod；改完后重新启动。Spring Boot仍遵循标准配置优先级，已有IDE环境变量或命令行同名参数会覆盖YAML，使用文件值时移除旧覆盖。

`mvn -ntp spring-boot:run`默认开发环境；切换环境仅指定profile：

```powershell
cd admin-backend
mvn -ntp spring-boot:run
# 测试环境：
mvn -ntp spring-boot:run '-Dspring-boot.run.profiles=test'
# 打包后的生产环境：
java -jar target/dorm-backend-0.1.0-SNAPSHOT.jar --spring.profiles.active=prod
```

IDEA直接运行DormApplication默认dev；Active profiles填test或prod即可切换，无需在Environment variables中填写连接配置。启动时不会因为未设置AI_RAG_SERVICE_TOKEN而失败；真正调用AI前仍需在选中YAML填写有效服务凭证。prod中的后台JWT配置继续使用现有校验。开启任务前先完成数据库结构核对与初始化；开关关闭时不会自动清理超时订单或推进支付/退款。

认证配置类为 `business/account/config/AuthProperties.java`，参数仍位于 `dorm.app.auth.*`：会话默认30天，短信5分钟、最多5次错误、重发冷却60秒，手机号每小时10次、来源每小时20次、全局每小时1000次，验证码登录的手机号/来源每分钟20次。通过Spring Boot配置覆盖，无需修改业务代码。App账号密码注册和登录不执行Redis限流，客户和会话使用MySQL，Redis不可用不阻断这两个接口；短信发送和验证码登录仍依赖Redis。密码使用Argon2id；本地弱密码拒绝列表不是外部泄露密码数据库。

配置及任务入口的实际路径如下，dev/test/prod只区分运行环境，不改变模块边界：

| 职责 | 源文件 |
|---|---|
| 学生Bearer与CORS | [AppSecurityConfiguration](../src/main/java/com/dorm/modules/app/config/AppSecurityConfiguration.java) |
| App序列化与独立文档 | [AppJsonConfiguration](../src/main/java/com/dorm/modules/app/config/AppJsonConfiguration.java)、[AppOpenApiConfiguration](../src/main/java/com/dorm/modules/app/config/AppOpenApiConfiguration.java) |
| 认证参数 | [AuthProperties](../src/main/java/com/dorm/business/account/config/AuthProperties.java) |
| 订单超时 | [OrderExpiryJob](../src/main/java/com/dorm/business/order/job/OrderExpiryJob.java)；原仅承载Mapper扫描的订单配置已移除 |
| 缺省支付网关与对账 | [PaymentConfiguration](../src/main/java/com/dorm/business/payment/config/PaymentConfiguration.java)、[PaymentReconciliationJobs](../src/main/java/com/dorm/business/payment/job/PaymentReconciliationJobs.java) |

## 首次建表与已有库升级

新库使用两份完整初始化SQL；已有库使用仓库 [deploy/updates/](../../deploy/updates/) 中的增量脚本，执行条件与命令见[数据库初始化说明](../sql/README.md)：

1. 在明确的目标MySQL实例执行 [schema.sql](../sql/schema.sql)，创建 `dorm_pocket` 及26张完整表：后管6表、[App19表](../../docs/design/app-backend/数据库设计.md)、经营审计1表。支付和退款表直接含 `funding_source`、`initiated_by`，字段、索引、外键和CHECK约束在同一建表源中维护。
2. 执行 [seed.sql](../sql/seed.sql)，导入默认管理员哈希、角色、菜单、按钮权限、角色授权及App联调示例数据。种子重跑仅补缺失数据，保留已有密码、授权、商品资料、实存/占用与历史流水，不自动分配现有人员的经营角色或恢复已撤权项。
3. 填写所选环境YAML并核对结构后启动。当前工程不使用Flyway；应用启动和流水线不自动执行SQL，不由本次开发修改现有业务库。

已有库发布前上传 `deploy/updates/`，按日期、序号手工执行其中尚未执行的脚本；增量脚本仅在此目录维护，对应命令文档放在 `deploy/commands/`。本次购物袋新增两表的执行命令见[购物袋上线执行命令](../../deploy/commands/2026-12-23-01-add-cart.md)。完整执行最新 `schema.sql` 初始化的新库不再执行其中已包含的增量变更；已有库不重跑完整建表脚本。

`seed.sql` 提供联调用店铺参数、5分类、2商品/4规格及同事务首次入库流水，图片来自App随包静态资源，不创建客户或交易数据。示例配送费、拼单参数、价格和库存不代表正式经营规则，上线前须核实替换并填写有效协议/隐私政策。没有店铺配置时仍拒绝；基础配置有效时，默认微信、可选支付宝，报价、创建待付款订单与付款沿用统一渠道流程。当前占位渠道返回password授权参数，六位数字通过PY03确认，不发生真实扣款；后续替换PaymentGateway接入官方渠道。经营配置与库存维护入口见[经营后台说明](../../docs/design/admin-backend/README.md)，仍按共享领域规则处理。

## Apifox与接口文档

服务启动后，App独立导入地址为：

`http://localhost:3000/v3/api-docs/app`

Swagger UI：`http://localhost:3000/docs`，选择 `app` 分组。App分组说明opaque Bearer、中文字段及真实错误响应。模板总文档 `/v3/api-docs` 保持其原有认证声明规则；App建议使用独立分组导入，避免混入系统和AI接口。

## 短信、支付与经营侧依赖

当前没有开通的短信/支付供应商、商户凭据或真实回调地址，工程不会伪造成功：

- 短信：实现并注册 `business/account/client` 中的 [SmsSender](../src/main/java/com/dorm/business/account/client/SmsSender.java) 后发送；默认不注册，发送接口返回50302。验证码保存在Redis，绑定用途、手机号和客户上下文，并原子消费。
- 支付：默认`PlaceholderPaymentGateway`承接微信/支付宝渠道占位，H5为wechat_h5/alipay_wap，iOS/Android为wechat_app/alipay_app。订单创建、支付创建/复用、授权、确认及履约使用同一流程；当前launch.type=password，PY03 POST /v1/app/payments/{paymentId}/confirm提交password，六位数字格式验证后由占位渠道返回确认结果，不调用真实渠道、不扣钱、不保存或记录密码。单号LOCAL_P、流水LOCAL_区分本地开发记录，不修改表结构；历史开发记录可继续按原ID付款或关单。PaymentService只依赖PaymentGateway的授权、确认及关单能力；切换方式只有在原渠道明确允许本地关单时才能关闭原未决单。接入真实[PaymentGateway](../src/main/java/com/dorm/business/payment/gateway/PaymentGateway.java)后返回官方SDK或redirect参数，站内password确认默认不可用；必须完成签约、验签、金额/商户核验、查单与退款，不以客户端SDK回调宣称付款成功。
- 回调：没有把客户端“已支付”当作收款依据，也没有添加未设计的公开渠道通知路由。真实渠道接入时必须补充签名核验后的通知入口，调用内部查单核验流程，处理包括已关渠道单在内的迟到收款；当前后台轮询只查未决支付，不足以替代通知。
- 退款：App只提交人工审核申请；`business/refund/service` 中的 [RefundService.review](../src/main/java/com/dorm/business/refund/service/RefundService.java)、`business/delivery/service` 中的 [DeliveryService](../src/main/java/com/dorm/business/delivery/service/DeliveryService.java) 配送开始/送达等为共享领域入口，经营HTTP入口已由 `/v1/admin` 接入。已送达事实不会因退款清空，退款不自动回补库存；真实渠道仍需另行验收。

内部交易协作已按领域写入职责收拢：PaymentService 通过 GroupLifecycleService、OrderLifecycleService、SystemRefundService 及 DeliveryService.prepare 推进团、订单、异常收款退款和配送；RefundService 通过 DeliveryService.statusForRefund/stopForRefund 与 OrderLifecycleService.closeAfterRefund 协作，配送送达也经 OrderLifecycleService.completeDelivery 更新订单。这些生命周期操作以 MANDATORY 加入原调用方事务，保留既有锁序和 SQL 条件；不增加 App/经营端 HTTP 入口或渠道能力。完整职责与库存状态字段边界见[模块规范](module-architecture.md)。

完成供应商接入及实际经营流程验收前，不能把代码交付视为已具备真实交易上线条件。测试中的渠道替身只存在于 `src/test`。

## 验证

以下为验证入口及此前实际记录；2026-12-15两份SQL简化的独立验证结果见[交付记录](../../docs/design/admin-backend/delivery-report.md)，不沿用历史通过数量作为本次结果。

```powershell
mvn -ntp test
mvn -ntp package
```

Maven/JUnit使用仅在test classpath加载的 `src/test/resources/application-test.yml`，以H2隔离模板契约测试；该文件不打入发布JAR，部署test环境仍使用主资源中的MySQL配置。AI客户端创建不依赖外部环境变量，也不自动连接Python。真实MySQL/Redis测试继续使用独立临时实例，未配置下面的测试专用变量时明确跳过；这些变量仅服务测试框架，不是启动应用的配置要求，H2结果不能证明交易锁或Redis脚本通过。

使用自己单独启动的临时MySQL和Redis时，设置 `DORM_TEST_JDBC_URL=jdbc:mysql://127.0.0.1:33308/`、`DORM_TEST_DB_USER`、`DORM_TEST_DB_PASSWORD` 及 `DORM_TEST_REDIS_PORT=33379`，然后运行同一测试命令。MySQL测试要求本地带端口且不带库名的URL，逐次新建随机 `dorm_test_*` 库，结束删除自身库；不要指向承载业务数据的实例。Redis测试使用隔离键，并清理自身状态。

三环境YAML调整验证（2026-11-26）：无系统环境变量的4项配置加载检查通过；JDK21执行 `mvn -ntp clean package` 成功，275项通过、0失败/错误，39项真实MySQL/Redis测试因本轮未提供隔离依赖而跳过。发布JAR只包含主资源中的dev/test/prod YAML，未包含自动化测试的H2覆盖。本轮未验证实际数据库账号密码或重新启动正在运行的业务服务。

此前覆盖重点：38条方法/路径及OpenAPI、真实HTTP注册/登录/地址/报价/下单/取消/支付/退款/退出、三端Bearer、越权及隐私、验证码重放与并发消费、默认地址与入团并发、同键仅一单、最后库存竞争、价格变化回滚、支付回放与迟到实收、退款额度及未知结果恢复。原实现的验证记录保留在实现计划中；本次重构已通过 JDK21 全量测试与 JAR 打包，隔离 MySQL/Redis 回归及验证范围见[验收记录](module-architecture.md#6-编码与测试)。

### 购物袋交付验证（2026-12-23）

- Java 21下购物袋MySQL测试6项、原订单MySQL测试9项、HTTP契约16项、模块架构2项通过，合计33项，0失败、0错误、0跳过。覆盖CA01～CA05方法/路径与Bearer归属、完整快照、批量原子性、数量/种类/库存约束、并发加购，以及OR01新单扣袋、重复提交不再扣袋和立即购买/拼单不扣普通袋。
- 数据库使用独立临时MySQL 8.0.28实例与随机测试库；购物袋增量脚本在旧24表结构上执行后成功新增customer_carts、cart_items，共26表。项目目标仍为MySQL 8.4，本次没有验证该版本。
- 真实Spring HTTP与H5联调通过：购物袋恢复、改量后刷新、勾选、另一登录浏览器恢复、购物袋结算扣量、订单重放保留后来加购商品、页面移除均与服务端一致。
- 未连接或升级现有业务库，未部署服务器，未进行Android/iOS真机验证。以上为购物袋开发时的实际结果；本次文档同步未重复执行代码测试。

## App AI 导购配置与联调（2026-12-24）

原 AIG01 POST /assistant/messages、AIG02 DELETE /assistant/conversations/{conversationId}、OBS01 POST /assistant/events 保留；新增 AIG03 POST /assistant/messages/stream、AIG04 GET /assistant/conversations、AIG05 GET /assistant/conversations/{conversationId}/messages，共49个App接口。Java验证App数据库会话并代理可信身份，Python保存PostgreSQL聊天和Redis缓存；Java无聊天表。私有只读工具仍匹配 /internal/ai/assistant/tools/**。完整字段与SSE事件见[技术设计5.7](../../寝口袋_AI导购助手技术设计文档.md#assistant-history-stream)。

dev/test/prod 的 app.assistant.enabled 默认 true，可显式 false 关闭；app.ai-rag.base-url 指向 Python，service-token 与 Python RAG_SERVICE_TOKEN 一致；Python ASSISTANT_BUSINESS_BASE_URL 指向 Java 私有地址。Python新增运行依赖为 DATABASE_URL 的PostgreSQL会话库，先按[数据库命令](../../deploy/commands/2026-12-30-01-enable-ai.md)手工迁移。未配置依赖返回受控503，不触发App401登出。现有deploy仍不包含AI服务，本轮未部署生产。

跨进程 HTTP 验证使用独立测试进程、真实 Java/Python/Agent/工具协议、内存 Redis 和模型/商品事实替身。测试显式执行，不进入普通 Java 单测：

```powershell
cd admin-backend
# 使用 JDK21；路径填本机 Python 虚拟环境，需已安装 ai-chat 依赖。
mvn -ntp '-Dtest=AppShoppingAssistantFlowIT' '-Dassistant.python=D:/myselfProject/dorm-pocket/ai-chat/.venv/Scripts/python.exe' test
```

验证覆盖提问→查询工具→Java核算→推荐→CA01/CT04→用户CA02→继续对话→清空与失效。此为隔离契约联调；未调用真实模型、未连接业务 MySQL/Redis、未执行原生真机或生产部署。必要测试结果见实施计划记录。

验证结果：Java相关集合66项、私有认证另3项、跨进程HTTP流程1项通过；Python38项及长描述修复定向验证通过；App18项Node、19个浏览器用例、类型检查及H5构建通过。模型与数据使用替身，未验证真实供应商效果/性能或Android/iOS真机。
