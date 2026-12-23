# Java Backend AI Rules

本文件是 `admin-backend` 的 AI 工作入口。凡是修改 Java、SQL、接口、配置或测试，先阅读 [Java 后端规范](docs/java-backend-spec.md) 和 [模块与工程规范](docs/module-architecture.md)，并遵循根 [spec.md](../spec.md)。

## 必须遵守

- Java 根包固定 `com.dorm`，启动类 `DormApplication`；代码位于 `src/main/java/com/dorm`，测试镜像位于 `src/test/java/com/dorm`。Maven 坐标 `com.dorm:dorm-backend`，应用名 `dorm-backend`，制品与 Docker 路径保持一致。

- 当前为单 Maven 工程内的 `modules/admin`、`modules/app`、`modules/ai`，共享交易与数据规则放 `business/<领域>`；根 common 只放公共技术能力。代码已迁移，App已直接接入新后端/v1/app，旧 `backend/` 工程已删除。
- 入口模块内部按“模块/层/功能”，共享领域按“business/领域/层”；禁止入口模块相互依赖内部实现，或 business 依赖入口 DTO。详细职责与实际路径以模块规范为准。MapperScan 只在根 config/PersistenceConfig 维护，Mapper 不依赖 HTTP DTO。
- 以下模板响应/认证规则只适用于非 App 路由：`/v1/app/**` 按根 spec 使用独立数据库 opaque Bearer、真实 HTTP 错误状态与 Result 包装（删除/退出也包装）；不使用 JWT/Cookie/CSRF，不改变系统与 AI 路由契约。
- 技术栈固定为 Java 21、Spring Boot 3.5.6、Maven、MyBatis-Plus 3.5.12；不要把 JPA、Kotlin 或其他项目的约定引入本项目。
- 新库先执行 [sql/schema.sql](sql/schema.sql)（建库及26张完整表，含审计和交易来源字段），再执行 [sql/seed.sql](sql/seed.sql)（全部种子）。已有库新增表或调整结构时，同时维护完整 `schema.sql` 与 `../deploy/updates/` 下按日期和序号命名的增量脚本，后者为唯一增量维护目录，后端 `sql/` 仍只保存完整初始化文件，按顺序手工执行，详见[SQL说明](sql/README.md)。当前工程不使用Flyway，不新增组合SQL或生成器；应用启动和流水线不自动建表或改表。
- 种子重跑只补缺失数据，保留现有密码、授权、商品资料、实存/占用和历史流水；不自动分配现有工作人员角色、不恢复已撤权项。已有库结构差异单独核对，本次开发不自动连接业务库。
- 保持 `Controller -> Service -> Mapper -> Database` 分层。Controller 只处理 HTTP 和校验，Service 承担业务与事务，Mapper 只负责数据访问。
- 请求和响应使用 DTO/`record`；不要让 Entity 直接出现在接口响应中，不要在 Controller 里拼复杂 `Map` 或写业务规则。
- `/v1` JSON Controller 必须显式返回 `Result<T>`；不要添加自动包裹响应体的 `ResponseBodyAdvice`。后台/AI 兼容异常使用 `BizException` 和 `BusinessError`，经全局处理器转换为 `Result`；系统故障使用 `AppException` 和 `SystemError`。共享领域使用 `business/error/BusinessException` 与 `BusinessFailure`，由 `modules/app/error` 映射为 App 码和 HTTP 状态，领域不携带端侧状态。
- `Result.code` 是数字结果码，业务成功固定为 `0`；业务异常、鉴权和参数校验失败使用 HTTP `200`，通过 `success=false` 和独立数字业务码表达。业务层不得使用 HTTP 状态码充当业务码。HTTP 协议错误和服务器/外部服务故障保留真实 HTTP 状态码。
- 保持现有 `/v1` 路由、统一响应字段、`X-Trace-Id`、状态码和空响应契约。修改公开接口时同步更新 OpenAPI 和测试。
- 受保护接口使用 `Authorization: Bearer <token>`。新增 `/v1` 接口默认需要认证，并同步检查 `modules/admin/config/AdminSecurityConfiguration`、JWT 过滤器和公共权限注解；App 链在 `modules/app/config/AppSecurityConfiguration`，先匹配 `/v1/app/**`。
- SQL 必须参数化；不得把用户输入拼进 SQL、日志、文件路径或外部请求。密码、JWT、数据库密码和其他密钥不得写入日志或新代码。
- 后管新增用户保存Argon2id哈希，登录只验证哈希；NULL/空密码账号不能密码登录。初始化SQL及角色/菜单/权限数据见sql/README.md；默认管理员和预生成哈希直接随基础数据写入，初始登录信息见该说明，不增加额外密码工具或迁移步骤。
- 不新增明文密码存储、越权、未限制分页、路径穿越、资源未关闭或吞异常代码。现有遗留问题不得扩散；涉及它们时先说明迁移风险。
- 不为了“整洁”大范围重构、改路由或更换依赖；先检查调用方、测试、配置和文档。

## 完成前检查

- 使用 JDK 21 运行至少一个相关测试；正常代码改动完成后运行 `mvn -ntp test`。
- 检查 `git diff` 和 `git diff --check`，确认没有覆盖用户改动、秘密、乱码或无关格式化。
- 最终说明修改的文件、验证命令和未处理的风险；不要把“测试没跑”说成“已完成”。
