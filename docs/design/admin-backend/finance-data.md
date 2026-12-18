# B3 可信资金来源与交易审计数据

日期：2026-12-15。完整结构源为 [schema.sql](../../../admin-backend/sql/schema.sql)，支付和退款表直接包含 `payments.funding_source` 与 `refund_transactions.initiated_by`；全部基础数据统一在 [seed.sql](../../../admin-backend/sql/seed.sql)，执行条件见[SQL说明](../../../admin-backend/sql/README.md)。不再维护来源字段的分段升级SQL或版本迁移；不新增支付/退款请求键，不改变App支付公开模型。

## payments 完整字段

| 字段 | MySQL类型 | 可空/默认 | 用途与约束 |
|---|---|---|---|
| id | BIGINT AUTO_INCREMENT | 非空 | 支付主键；API十进制字符串 |
| order_id | BIGINT | 非空 | 关联订单，外键orders.id |
| payer_customer_id | BIGINT | 非空 | 发起支付客户，外键customers.id |
| merchant_payment_no | VARCHAR(64) ascii/bin | 非空 | 原商户支付号，全局唯一，不凭前缀判断资金来源 |
| scene | VARCHAR(24) | 非空 | wechat_app/wechat_h5/alipay_app/alipay_wap，须匹配渠道 |
| status | VARCHAR(16) | 非空/created | created/processing/succeeded/closed |
| requested_amount_cents | INT | 非空 | 请求金额，正整数分 |
| received_amount_cents | INT | 可空 | 渠道核验实收；非负整数分，成功必填 |
| provider_transaction_no | VARCHAR(100) ascii/bin | 可空 | 渠道核验流水；成功必填，与provider联合唯一 |
| provider | VARCHAR(16) | 非空 | wechat/alipay |
| funding_source | VARCHAR(16) | 非空/unverified | simulated/real/unverified，可信来源固化列，本批新增 |
| expires_at | DATETIME(6) | 非空 | UTC原支付到期时间 |
| succeeded_at | DATETIME(6) | 可空 | UTC渠道成功时间，成功必填 |
| closed_at | DATETIME(6) | 可空 | UTC渠道关闭时间 |
| unresolved_order_id | BIGINT GENERATED STORED | 可空 | created/processing时等于order_id，其他null；保证每订单最多一条未决支付 |
| created_at | DATETIME(6) | 非空 | UTC支付创建时间 |
| updated_at | DATETIME(6) | 非空 | UTC最新更新时间 |

保留全部既有索引：主键id；唯一merchant_payment_no、(provider,provider_transaction_no)、unresolved_order_id；普通(order_id,id)、(status,expires_at)。保留状态/渠道/场景/金额/成功字段CHECK与外键。新增CHECK仅允许三种funding_source，不按推测建立额外查询索引。

## refund_transactions 完整字段

| 字段 | MySQL类型 | 可空/默认 | 用途与约束 |
|---|---|---|---|
| id | BIGINT AUTO_INCREMENT | 非空 | 渠道退款主键，API字符串 |
| refund_request_id | BIGINT | 非空 | 退款申请ID，外键refund_requests.id |
| merchant_refund_no | VARCHAR(64) ascii/bin | 非空 | 原商户退款号，全局唯一；未知结果继续原号 |
| provider_refund_no | VARCHAR(100) ascii/bin | 可空 | 渠道退款流水，成功必填，与provider联合唯一 |
| provider | VARCHAR(16) | 非空 | 原路渠道wechat/alipay |
| initiated_by | VARCHAR(80) | 非空/system:legacy | 首次准备原渠道退款号的可信来源，本批新增；新人工admin:ID、自动system:refund-reconciliation；旧行不推测来源 |
| amount_cents | INT | 非空 | 本渠道请求正整数分 |
| status | VARCHAR(16) | 非空/created | created/processing/succeeded/failed |
| succeeded_at | DATETIME(6) | 可空 | UTC渠道成功时间，成功必填 |
| failure_code | VARCHAR(80) | 可空 | 仅[A-Za-z0-9_.-]白名单失败分类，不保存外部响应原文 |
| active_request_id | BIGINT GENERATED STORED | 可空 | created/processing时等于refund_request_id，其他null；每申请最多一笔渠道在途 |
| created_at | DATETIME(6) | 非空 | UTC渠道原单准备时间 |
| updated_at | DATETIME(6) | 非空 | UTC最新阶段时间 |

保留主键、唯一merchant_refund_no、(provider,provider_refund_no)、active_request_id，普通(refund_request_id,id)、(status,updated_at)，及既有状态/渠道/金额/成功字段CHECK和外键。initiated_by不由HTTP请求体提供，领域仅接受服务端明确来源；重复执行不覆盖原来源，每次人工触发另有operation_logs追溯。

## 来源决策

`funding_source` 默认值为 `unverified`；历史来源无法核实时保留待核实，不通过种子更新旧交易。已有库若缺少字段须单独核对处理，本次不自动升级。不读取运行profile，不凭LOCAL_/MOCK_或客户端声明推测来源，不把旧演示行升级为真实收入。新支付在首次插入事务中从 `PaymentGateway.fundingSource()` 固化：默认/未知适配器unverified，Placeholder明确simulated；只有真实对接并完成验签/核验的适配器才能声明real。当前未接真实渠道，不建立真实支付样例。

读取经营列表及详情始终使用持久列，不根据当前网关配置重新分类。App既有PaymentEntity构造与响应字段不变，新增支付入库模型显式写该列。退款归属于原支付来源，不另造一套来源推导；未来统计必须排除simulated和unverified，App既有销量规则不在本批更改。

## 审计与事务

复用operation_logs，不另建资金日志表。人工审核、执行和付款核验传入无端依赖的事务内回调，由admin入口在回调中写可信人员审计；business不依赖admin DTO或审计Service。

退款审核决定、停配事实与成功审计同事务。退款执行分阶段：准备/复用原渠道退款记录、网络未知后的在途标记、渠道结果应用；每个持久阶段与对应操作审计同事务。网络调用在各事务之外，审计失败使该阶段回滚；已准备的原商户单号仍保留，后续查询原号，不能因网络失败换号重试。重复成功或已记录同决策保留原事实，不覆盖原审核人和备注。

人工回调使用finance.refund.review、finance.refund.execute、finance.payment.reconcile；自动任务使用领域既有无人工回调方法，不伪造admin操作人。人工触发人通过审计追溯，审核人仍是refund_requests.handled_by=`admin:<id>`；原渠道单号首次触发者由initiated_by持久区分。执行按钮仅是触发/补偿，不构成第二次人工出款审批。
