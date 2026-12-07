# 后端 admin / app / ai 模块重构实施计划

> **For agentic workers:** 使用 superpowers:subagent-driven-development 执行独立任务，整合者负责公共边界与全量验证。

**Goal:** 将 admin-backend 的完整 Java 工程迁为已确认的入口模块与共享业务结构，保留所有接口和交易行为。

**Architecture:** 单 Maven 工程。modules/admin、modules/app、modules/ai 承担 HTTP/身份接入和编排；business/<领域> 持有规则、事务和持久化。common/config 只承载公共技术能力与装配。

**Tech Stack:** Java 21、Spring Boot 3.5.6、MyBatis-Plus 3.5.12、MySQL 8.4、Redis、JUnit 5。

**Spec:** [模块与工程规范](../../../admin-backend/docs/module-architecture.md)、[根 spec](../../../spec.md)。

## Global Constraints

- 用户已明确授权整个 admin-backend 重构；app/admin 前端、旧 backend 和 ai-chat 不修改。
- 保留一个 Maven 工程，基包 com.admin.template；不引入新框架、数据库迁移、外部真实调用或部署。
- App `/v1/app/**`、数据库 opaque Bearer、真实 HTTP 错误、Result 包装与34接口契约保持；后台/AI 保留原路由、JWT/RBAC、HTTP200业务错误、204、SSE/附件行为。
- Entity/投影移出 Mapper，Mapper 不引用 HTTP DTO；business 不引用 modules、Servlet、SecurityContext 或 HTTP。
- 既有文件保留 UTF-8 和原换行；新文件 UTF-8 无 BOM、LF。保留用户已有修改，不提交或推送。
- 当前新实现大量未跟踪，原地重构并在系统临时目录保存完整编辑前快照；不使用会遗漏未提交实现的新 worktree。

## Task 1: 架构边界回归与共享基础（整合者）

- [x] 增加 ModuleArchitectureTest，检查遗留包、Controller/Mapper、领域/HTTP、持久化/DTO 与跨入口依赖；先执行确认现状失败。
- [x] 创建 business/error/BusinessFailure、BusinessException，以具名领域原因代替HTTP状态；modules/app/error/AppError 负责既有数字码与HTTP状态映射。
- [x] 将 DormIds 改为 business/shared/BusinessIds，DormInput/Identity/Web/JSON/OpenAPI/Advice 归 app 的 web/security/config/error；字段拒绝和响应契约保持。
- [x] 全局 PersistenceConfig 统一 MapperScan；移除业务/认证配置中的扫描。

## Task 2: 后台与 AI 模块（独立实现）

**Files:** 根 controller/service/dto/entity/mapper/security、后台专属 config，相关模板测试；排除 modules/dorm 和整合者维护的 common/config/PersistenceConfig。

- [x] 按层/功能迁入 modules/admin 与 modules/ai；后台 Controller/Service 加 Admin 前缀，AI HTTP client 归 ai/client。
- [x] Permission、AuthenticatedUser 等身份/授权契约归 common/security；后台权限服务通过公共契约提供，不让 AI 引用 admin 内部实现。
- [x] 更新本任务拥有文件 import、测试包、配置与扫描字符串；无新公开路由。
- [x] 自查 Bean 冲突、JWT/RBAC、SSE/附件与原HTTP错误契约；输出路径映射和测试结果。

## Task 3: 客户账户与 App 身份（独立实现）

**Files:** modules/dorm/auth 及所属测试，新 business/account、modules/app/{controller,service,dto}/account、security/config。

- [x] 客户、会话实体移出 Mapper，持久化/密码/短信/限流业务归 business/account。
- [x] AppAccountController、AppAccountService、AppAccountDtos 处理HTTP；领域 AccountModels 无 Jackson/OpenAPI/HTTP 注解，通过显式转换隔离。
- [x] BearerFilter、Principal 归 App security，安全链归 App config；账户认证返回领域身份模型，解析仅留HTTP层。
- [x] 保留所有认证语义、Redis原子脚本、事务和会话撤销；更新所属测试与类型引用。

## Task 4: 店铺、地址、商品与拼单（独立实现）

**Files:** modules/dorm/{shop,address,catalog,group}，对应测试；新 business 同名领域与 App 入口。

- [x] Controller/DTO 归 modules/app/{controller,dto}/<功能>，入口 AppXxxService 承担DTO转换。
- [x] 领域服务返回无Web注解的 XxxModels；Mapper持久化/投影移到entity/model，保留SQL、锁序和字段。
- [x] 跨领域直接Mapper访问改为明确Service操作；对外保留业务方法，输出类型/路径映射供整合。
- [x] 删除重复MapperScan配置；更新所属测试，保留真实MySQL并发用例。

## Task 5: 订单、库存、支付、退款与配送（整合者）

**Files:** modules/dorm/{order,inventory,payment,refund,delivery}、对应测试，App HTTP综合测试。

- [x] 按 business/<领域>/{service,mapper,entity,model,job,gateway,config} 迁移，事务方法和渠道调用位置不变。
- [x] App DTO 与 OrderModels/PaymentModels/RefundModels 分离；App入口Service显式转换，Mapper仅接收领域/持久化模型。
- [x] 提取Mapper内部record/插入对象，不改变SQL与库存条件更新；跨领域写操作通过明确业务Service。
- [x] 消除原dorm包与反向依赖，统一配置扫描、测试与序列化范围。

## Task 6: 整合、验证与交付（整合者）

- [x] 使用 JDK21 执行 `mvn -ntp test` 与 `mvn -ntp package`，读取实际结果。
- [x] 在独立临时 MySQL8.4/Redis 实例运行原有真实数据库/并发回归，不连接业务库。
- [x] 完成规范遵循及代码质量审查，修复发现后重跑相关验证。
- [x] 同步 spec、AGENTS、README、app-api、模块规范与设计入口的实际路径/状态。
- [x] 检查源文件编码换行、残留包、Bean/扫描、文档链接与 diff；报告测试数量和实际限制。

## 执行记录

全部任务完成。以JDK21执行最终 `mvn -ntp clean package`：304 tests，0 failures/errors/skips；隔离MySQL8.4/Redis回归、136条业务SQL与11个配置/构建资源快照比较、编码/换行/链接检查通过。独立源码复审发现跨领域写入边界后已修复并复审通过；App完整HTTP回归覆盖支付/退款与Spring事务协作。未连接业务数据库、接入真实供应商、切换前端、提交或部署。
