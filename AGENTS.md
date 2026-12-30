# 寝口袋：项目工作指引

本文件是仓库级指令入口，适用于本目录及其子目录。执行任务前先阅读这里引用的文档，不凭对话记忆猜测工程规则。

## 开始任务前

1. 先阅读根目录 [spec.md](./spec.md)，按其中的目录、技术栈、配置和验收约定开展工作。
2. 根据任务阅读相关设计文档：
   - App 页面、功能和业务规则：[需求规格说明书](./寝口袋_需求规格说明书.md)。
   - AI 导购：[AI需规](./寝口袋_AI导购助手需求规格说明书.md)、[技术设计](./寝口袋_AI导购助手技术设计文档.md)；App导购独立于原页面Agent业务，复用公共调用。AIG01～AIG05/OBS01与六只读工具，默认开启；Python PostgreSQL长期保存成功聊天，Redis仅缓存必要上下文/锁；流式输出、新对话保留历史。迁移及真实模型/设备启用边界见运行说明。
   - 后台经营页面、角色权限、交易操作和验收：[后台管理需求规格说明书](./寝口袋_后台管理需求规格说明书.md)；后台开发顺序见[后台开发总计划](./docs/superpowers/plans/2026-12-14-admin-management-plan.md)。
   - 字段、索引、迁移、库存和交易：[数据库表设计](./寝口袋_数据库表设计.md)。
   - 依赖、跨端能力、构建和部署：[技术选型方案](./寝口袋_技术选型方案.md)。
   - 在模板后端重建业务：[业务重建设计2.8](./docs/design/app-backend/README.md)，以及数据库、接口和页面交互对照；从App用例重新设计，不以原表、原接口或旧迁移计划为依据。spec第6章维护统一通信规范。
   - 模板后端工程结构：[后端模块与工程规范](./admin-backend/docs/module-architecture.md)；入口模块固定 admin/app/ai，共享领域放 business，当前代码已按此结构迁移。
   - 经营后台：[后台需规](./寝口袋_后台管理需求规格说明书.md)、[经营接口与页面说明](./docs/design/admin-backend/README.md)；经营API为`/v1/admin`，沿用JWT/RBAC，P0实现按B0～B3验收，P1分析与真实渠道接入另行开发。
3. 检查实际目录、已有实现、构建配置及用户未提交的修改；文档中的目标目录不等于已经存在的工程。
4. 用户当前明确的要求优先于文档中的旧决定或暂定建议；相关约定变化时同步文档，不擅自确认仍待定的经营规则。

## 已确定的工程约定

- 用户端目录固定为 `app/`：uni-app、Vue 3、TypeScript，目标为 H5、iOS 和 Android。
- 用户端已直接访问 `admin-backend/` 的 `/v1/app`；请求、字段类型与页面以新Controller/DTO为准，不建立旧backend适配层。新后端按 `modules/admin`、`modules/app`、`modules/ai` 与共享 `business` 组织，根包为 `com.dorm`；旧 `backend/` 工程已删除。Java 21、Spring Boot、Spring Security、MyBatis-Plus；当前后端不使用Flyway。
- Java业务数据库为 MySQL 8.4 LTS、InnoDB、utf8mb4；金额/商品/订单继续按MySQL设计。App导购聊天按用户2026-12-29决定使用Python已有PostgreSQL连接，独立assistant_conversations/assistant_messages，不复用RAG会话表、不修改Java MySQL表数；AI迁移沿用ai-chat/migrations的Alembic，操作说明放deploy/commands，不能把MySQL完整schema当作AI迁移。
- 当前后端数据库完整初始化维护 `admin-backend/sql/schema.sql`（建库及26张完整表，含审计和交易来源字段）、`seed.sql`（全部种子）；已有库新增表或调整结构时，同时更新完整 `schema.sql`，并仅在 `deploy/updates/` 保存按日期和序号命名的增量脚本，后端 `sql/` 不另设增量目录，执行顺序与条件见[SQL说明](./admin-backend/sql/README.md)。不增加组合SQL、生成器或Flyway，应用启动和流水线不自动建表或改表。每份增量脚本须在 `deploy/commands/` 配套同日期、序号和用途的 `.md` 执行说明，写明本次命令及执行顺序。
- 后端使用一个 Maven 工程，按业务模块组织；不主动拆微服务或建立额外工程。
- 后端默认dev，数据库/Redis/AI等直接在admin-backend/src/main/resources/application-dev.yml、application-test.yml、application-prod.yml填写，通过profile切换，无需环境变量；三环境MySQL库名均为dorm_pocket。自动化测试的H2配置仅放src/test/resources，不打入发布JAR。
- 入口模块内部按“模块/层/功能”，共享业务按“business/领域/层”组织；business 不依赖入口 DTO/Controller，交易规则不复制到 admin/app；common 只放技术共享能力。后续修改遵循现有模块边界，不因普通需求擅自扩大重构范围。
- 用户端密码使用 Argon2id 哈希；会话使用数据库记录，退出和改密按需撤销。后台保留 JWT/RBAC，新增用户保存Argon2id，登录仅验证哈希；默认管理员和预生成密码哈希直接包含在基础数据中，导入即可登录，不提供额外密码迁移流程或明文登录兼容。数据库初始化与后管基础数据见admin-backend/sql/README.md；不向仓库写入实际密码。
- 新App契约中H5、iOS、Android统一使用`Authorization: Bearer <sessionToken>`，两种登录均返回非空令牌；不签发或读取认证Cookie。三端通过uni.getStorageSync/setStorageSync/removeStorageSync统一读写普通本地缓存，持久化资料、到期时间和令牌，H5底层为浏览器localStorage；刷新本地恢复，不自动探测/me。Bearer承载数据库随机会话令牌，不切换为后台JWT。
- 保留账号密码登录，增加手机号验证码登录；未绑定新号码验证成功后自动注册并登录。customers.phone为可空且非空唯一的已验证号码；短信自动注册可暂不设置username/password_hash，不生成默认密码。验证码为Redis短期数据，手机号与收货电话独立；首次绑定/设置密码按接口设计验证，不自动合并账号。
- 已绑定手机号可通过AC09验证当前密码或旧号码验证码，并验证新号码后换绑；AC10通过已绑定号码短信重置已有密码。两者成功撤销全部旧会话，不改变客户ID或合并账号。设置中的支付密码、微信绑定、通知和清缓存当前仅静态展示，真实渠道仍待接入。
- 金额使用整数分，API 中 bigint ID 使用字符串，时间按 UTC 存储。
- 表使用有业务含义的英文复数和 snake_case，不添加项目缩写前缀。App 契约按业务设计维护；每个接口逐项列出请求和响应字段的类型、中文用途、必填/可空和约束，经营端接口另行设计。
- 数据库设计须在每张表内完整展示自身全部字段及含义，主键和时间列也逐项列出，不以“通用字段”说明省略。
- 店铺全天开放，不建营业时段表或营业开关。楼栋、房间等信息由用户直接填写并保存在地址中，不建配送位置表或预设楼栋白名单；团/单保留收货文字快照。
- 实际库存和已占用库存合入product_variants，库存流水stock_movements独立保留；库存更新锁规格行并同事务写流水，资料编辑不得覆盖库存字段。
- 仅订单保留submission_key及超时查询，重复同键返回首次成功原单；不保存请求摘要。开团/支付/退款不另设请求键，库存不设事件键；支付/退款业务单号、渠道流水、状态和必要业务唯一约束保留，不能因精简字段重复扣款或扣库存。
- 拼单暂按发起人合并付款、订单明细记录选购成员；其余待确认规则以需规标记为准。
- 个人购物袋通过customer_carts头记录与cart_items按客户持久保存，App通过CA01～CA05读取/变更，Pinia仅缓存接口快照；退出/换账号不删除服务端购物袋。普通袋结算通过OR01的clearCart在新订单事务扣减本次数量，立即购买、拼单及原单幂等重放不重复扣袋。

## 工作边界

- 按本次任务范围交付。只要求规范或目录时，不自行实现业务、生成建表 SQL、连接生产数据库或部署。
- 后续明确要求搭建工程或实现功能时，按该次授权推进；不要将文档中历史的“本轮仅写文档”理解为永久禁止开发。
- 区分“目录已创建”“配置可解析”“构建成功”和“服务已启动”，仅报告实际验证的结果。
- 优先使用现有组件和工具，最小化变更；不批量生成无用空类、占位接口或伪造数据。
- 工程目录为 `app/`、`admin/`、`admin-backend/`、`ai-chat/`；49个App接口与19张业务表已在admin-backend实现，app已接线。新增导购两表单独在Python PostgreSQL，不增加MySQL表数。经营后台P0的37接口与18页已按B0～B3实现，验证与启用边界见[开发交付记录](./docs/design/admin-backend/delivery-report.md)；完整初始化另含后管6表、审计表与交易来源列。初始化示例店铺、5分类、2商品、4规格及首次库存流水只作联调，重导只补缺失记录；真实短信/支付、P1分析及现有经营库结构核对另行处理。原复制迁移计划已由 [业务重建设计](./docs/design/app-backend/README.md) 取代。原根层包与 dorm 包已按[模块规范](./admin-backend/docs/module-architecture.md)迁入三端入口与共享业务；目录迁移不等于数据库启用或渠道上线。修改副本继续遵循对应目录 AGENTS.md，新学生会话接口按根 spec 的明确例外执行。

## 文件与验证

- 新文件使用 UTF-8 无 BOM、LF；修改已有文件先检查并保留其编码、换行和无关修改。
- `seed.sql` 重跑保留现有密码、角色/菜单授权、商品资料、实存/占用与历史流水，不自动给现有人员分配经营角色、不恢复已撤权项。`schema.sql` 维护完整结构，不能把重复执行建表当作已有库自动升级；本次开发不连接业务库。
- 不提交密码、令牌、支付密钥、真实本地配置或依赖/构建产物。
- 检查命令以实际存在的 package.json、Maven Wrapper 和 README 为准，不编造尚未建立的脚本。
- 文档变更检查链接和一致性；代码变更执行与任务相关的构建、类型检查和有业务价值的测试。
- 涉及库存、支付、退款、认证和越权时，覆盖相关并发、幂等及失败场景。
- 曾检测到本机默认 Java 为 17，目标为 Java 21；运行后端前重新检查当前 JDK，不静默降低版本。
- 交付说明变更、验证结果、未执行项及实际限制；缺少平台条件时不声称三端真机验证通过。
