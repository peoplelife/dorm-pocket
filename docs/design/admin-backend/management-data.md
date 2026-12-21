# 后台经营审计数据设计

版本：1.0，2026-12-14。数据库 MySQL 8.4 LTS / InnoDB / utf8mb4，持久时间使用 UTC。现有商品、库存和店铺表继续复用，不另设库存余额表、库存事件键、营业时间表或第二套 RBAC。

## operation_logs：只追加的经营操作审计

用途：保存后台人员的关键经营成功变更与失败尝试，供排障和只读追溯。成功记录与业务写入同事务，失败记录在业务事务结束后另起事务；库存流水、付款与退款账本仍是各自业务事实来源。

| 字段 | MySQL类型 | 可空/默认 | 中文含义与约束 |
|---|---|---|---|
| id | BIGINT | 非空/自增 | 审计主键；正整数；API按十进制字符串返回 |
| actor_ref | VARCHAR(100) | 非空/无默认 | 服务端操作主体；当前后台API写admin:ID，系统任务可以使用system:任务名，不能信任客户端传值 |
| actor_name | VARCHAR(100) | 非空/无默认 | 操作时后台账号名快照；当前来自可信AuthenticatedUser.username，不追随之后改名 |
| action | VARCHAR(100) | 非空/无默认 | 服务端动作标识，例如shop.update、inventory.adjust；仅受控字母、数字、下划线、点、冒号或短横线 |
| object_type | VARCHAR(50) | 非空/无默认 | 对象类型，例如shop、variant、product；同受控标识约束 |
| object_id | VARCHAR(64) | 可空/NULL | 可安全确定的业务对象ID；一般为十进制字符串；失败发生在对象解析前可为空 |
| summary | VARCHAR(2000) | 非空/无默认 | 业务字段白名单生成的摘要；库存含前后实存、占用、流水ID和原因，店铺含实际变更项目及数值；不是完整请求 |
| result | VARCHAR(20) | 非空/无默认 | success或failed；受CHECK约束 |
| failure_category | VARCHAR(64) | 可空/NULL | success必须为空；failed必须非空；仅受控短类别，如result.180003、http.500，不存异常堆栈或SQL |
| trace_id | VARCHAR(128) | 可空/NULL | 当前请求的X-Trace-Id；系统操作或无HTTP上下文可为空；仅安全追踪字符 |
| created_at | DATETIME(6) | 非空/无默认 | 应用写入UTC发生时间，微秒精度；不依赖数据库会话本地时区默认值 |

表默认排序：`created_at DESC, id DESC`。无更新时间、软删除标记或编辑接口，防止将审计误当可修改业务资料。

索引和约束：

| 名称 | 类型/字段 | 用途 |
|---|---|---|
| PRIMARY | 主键(id) | 单条只读详情 |
| idx_operation_logs_created | 普通(created_at,id) | 按时间范围和最近发生分页 |
| idx_operation_logs_actor | 普通(actor_ref,created_at,id) | 操作人追溯 |
| idx_operation_logs_object | 普通(object_type,object_id,created_at,id) | 原业务对象追溯 |
| idx_operation_logs_trace | 普通(trace_id) | 按请求追踪ID核查 |
| chk_operation_logs_result | CHECK result IN ('success','failed') | 拒绝其他结果 |
| chk_operation_logs_failure | CHECK成功分类为空、失败分类非空 | 保证结果与分类一致 |

不建立动作/人员外键：审计需要保留账号删除或资料改变前的主体快照，不让历史追溯因账号生命周期中断。当前规则通过服务层限制可信引用和长度，数据库负责主键、非空及结果分类一致性。

完整结构源为 [schema.sql](../../../admin-backend/sql/schema.sql)，上述审计表与其他23表一并维护；后台菜单与角色授权统一在 [seed.sql](../../../admin-backend/sql/seed.sql)。种子重跑保留现有密码和工作人员授权，不恢复已撤权项；应用启动不建表或迁移，不再维护分段结构SQL或版本迁移目录。执行条件见[SQL说明](../../../admin-backend/sql/README.md)。

保密边界：禁止密码、Argon2id哈希、短信验证码、JWT、App会话令牌、渠道密钥、可重放授权数据、完整请求体和无用途的完整个人资料。失败分类必须从服务端可控码生成，不直接保存外部渠道错误原文。客服/政策入口变更只记录已更新项目，避免把长链接或联系内容全部复制到审计。

留存/归档周期上线前由经营者与维护人员明确；当前不臆定保存天数或实现删除任务。日志数据只读权限为 `system:operation-log:read`，页面/接口均无编辑和删除能力。
