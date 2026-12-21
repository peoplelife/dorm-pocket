# B3 退款与支付经营接口

日期：2026-12-15。前缀`/v1/admin`，后台JWT/RBAC；客户App会话不能访问。路径/查询参数显式命名。ID均为十进制正整数字符串，1～9223372036854775807；金额为JSON整数分，时间为UTC ISO-8601。来源持久结构见[资金数据设计](finance-data.md)。

## 1. 公共协议与交易边界

响应统一`Result<T>`：`code`为数字（成功0）、`data`为下文模型（失败null）、`message`为人员可读文本、`success`布尔、`traceId`请求标识、`timestamp`UTC响应时间、`details`可空安全校验详情。每字段均必填；成功details=null，失败按受控详情返回，不含密码/令牌/渠道原文。查询和操作成功HTTP200；业务/校验/鉴权失败HTTP200且success=false；协议错误HTTP400、系统或外部故障保留真实状态。

| 数字码 | 用途 |
|---|---|
| 100001 | 字段、枚举、类型或未知JSON字段校验失败 |
| 110004 | 缺少实时后台权限 |
| 110005 | 缺少后台认证 |
| 180001 | 原业务记录不存在 |
| 180002 | 订单/履约状态不允许操作，例如批准前须明确停配 |
| 180004 | 付款结果未决，不可提前改写为成功/关闭 |
| 180006 | 退款额度或原申请状态不允许操作 |
| 180007 | 当前渠道能力未接入，例如占位渠道不可退款 |
| 180101 | 渠道依赖暂不可用，保持原号核验，HTTP503 |
| 500000 | 内部或审计故障，相关事务整体回滚，HTTP500 |

JWT无效、账号禁用等沿既有后台认证码。客户端不依据中文message分支。所有写请求拒绝未定义字段；字符串/布尔使用严格JSON类型，不接受客户端操作人、金额、流水号或成功声明。

分页响应`AdminPage<T>`完整结构：`list:T[]`必填非空（空结果[]）；`pagination:object`必填非空，含`page:integer`必填正整数、`pageSize:integer`必填1～50、`total:integer(int64)`必填非负总数、`totalPages:integer`必填非负页数（空结果0）。默认page1、pageSize20。列表按createdAt、ID降序；日期筛选包含两端，createdFrom不得晚于createdTo。

人工渠道调用不在数据库事务内。操作入口传入事务内审计回调；准备原渠道单、未知结果标记、核验结果应用每阶段与审计同事务，审计失败则本阶段回滚。原商户号在调用渠道前已持久化，未知结果保留原号，后续查同一单。成功审核并非到账，人工执行不是二次出款审批；自动任务也可处理approved/processing。

## 2. 完整响应模型

### 2.1 PaymentSummary

| 字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| id | string | 必填非空 | 原支付ID |
| orderId | string | 必填非空 | 关联订单ID |
| payerCustomerId | string | 必填非空 | 原付款客户ID |
| merchantPaymentNo | string | 必填非空 | 原商户支付号，最多64字符 |
| provider | string | 必填非空 | wechat/alipay |
| scene | string | 必填非空 | wechat_h5/wechat_app/alipay_wap/alipay_app |
| status | string | 必填非空 | created/processing/succeeded/closed |
| requestedAmountCents | integer | 必填非空 | 请求金额，1～2147483647分 |
| receivedAmountCents | integer | 必填可空 | 渠道核验实收，非负整数分；成功时存在 |
| accepted | boolean | 必填非空 | 是否被订单认领为履约付款 |
| refundedAmountCents | integer | 必填非空 | 原支付所有渠道成功退款累计，非负整数分 |
| inFlightRefundAmountCents | integer | 必填非空 | 原支付created/processing渠道退款金额合计，非负整数分；不等同尚未建渠道单的审核申请金额 |
| fundingSource | string | 必填非空 | simulated/real/unverified，来自持久列；旧行默认unverified |
| providerTransactionNo | string | 必填可空 | 核验渠道流水，最多100字符，无授权可重放参数 |
| expiresAt | string(date-time) | 必填非空 | UTC原支付截止时间 |
| succeededAt | string(date-time) | 必填可空 | UTC渠道核验成功时间 |
| closedAt | string(date-time) | 必填可空 | UTC渠道关闭时间 |
| createdAt | string(date-time) | 必填非空 | UTC原支付建立时间 |
| updatedAt | string(date-time) | 必填非空 | UTC记录更新时间 |

simulated明确模拟；unverified无法确认可信来源，均不计真实经营收入。不根据LOCAL_/MOCK_等单号前缀、当前profile或客户端文案分类。不提供真实收款样例，当前无真实支付渠道。

### 2.2 PaymentDetail

| 字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| payment | PaymentSummary | 必填非空 | §2.1全部支付事实字段 |
| refundRequests | object[] | 必填非空 | 最新最多100条关联退款摘要，空结果[] |
| refundRequests[].id | string | 必填非空 | 原退款申请ID |
| refundRequests[].source | string | 必填非空 | customer/system |
| refundRequests[].status | string | 必填非空 | pending_review/approved/processing/succeeded/rejected/failed |
| refundRequests[].amountCents | integer | 必填非空 | 原申请金额，只读正整数分 |
| refundRequests[].createdAt | string(date-time) | 必填非空 | UTC申请时间 |
| safetyNote | string | 必填可空 | 服务端受控来源/未认领异常说明，不含外部通知或异常原文 |
| allowedActions | string[] | 必填非空 | 状态且实时权限允许时含reconcile，否则[]；执行时再校验 |

### 2.3 RefundSummary

| 字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| id | string | 必填非空 | 原退款申请ID |
| orderId | string | 必填非空 | 原订单ID |
| paymentId | string | 必填非空 | 原支付ID |
| customerId | string | 必填非空 | 原付款客户ID，用于经营筛选 |
| requestedByCustomerId | string | 必填可空 | 实际申请客户ID，system申请可空 |
| source | string | 必填非空 | customer/system |
| reason | string | 必填非空 | 原申请原因，最多500字符 |
| amountCents | integer | 必填非空 | 原申请金额，只读正整数分，不允许审核改额 |
| refundedAmountCents | integer | 必填非空 | 本申请渠道核验成功累计，非负整数分 |
| status | string | 必填非空 | pending_review/approved/processing/succeeded/rejected/failed |
| reviewNote | string | 必填可空 | 原审核备注，最多500字符 |
| handledBy | string | 必填可空 | 原审核处理人，如admin:ID/system；不由客户端传入 |
| reviewedAt | string(date-time) | 必填可空 | UTC原审核时间 |
| createdAt | string(date-time) | 必填非空 | UTC申请时间 |
| updatedAt | string(date-time) | 必填非空 | UTC更新时间 |

### 2.4 RefundDetail

| 字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| request | RefundSummary | 必填非空 | §2.3全部申请与审核字段 |
| payment | PaymentSummary | 必填非空 | §2.1完整原支付，不返回渠道授权或通知原文 |
| orderLifecycleStatus | string | 必填非空 | 独立订单状态pending_payment/processing/completed/closed |
| delivery | object | 必填可空 | 当前履约事实，无配送记录null |
| delivery.status | string | 对象存在时必填非空 | preparing/delivering/delivered/stopped |
| delivery.startedAt | string(date-time) | 对象存在时必填可空 | UTC开始配送时间 |
| delivery.deliveredAt | string(date-time) | 对象存在时必填可空 | UTC实际送达时间，后续退款不抹除 |
| delivery.stoppedAt | string(date-time) | 对象存在时必填可空 | UTC中止配送时间 |
| transactions | object[] | 必填非空 | 原渠道退款白名单流水，按ID升序，最多1000条 |
| transactions[].id | string | 必填非空 | 渠道退款记录ID |
| transactions[].merchantRefundNo | string | 必填非空 | 原商户退款号，未知结果必须继续原号 |
| transactions[].providerRefundNo | string | 必填可空 | 渠道退款流水，最多100字符 |
| transactions[].provider | string | 必填非空 | 原路渠道wechat/alipay |
| transactions[].initiatedBy | string | 必填非空 | 首次准备原单的来源admin:ID/system:refund-reconciliation；旧行为system:legacy |
| transactions[].amountCents | integer | 必填非空 | 本渠道请求金额，正整数分 |
| transactions[].status | string | 必填非空 | created/processing/succeeded/failed |
| transactions[].failureCode | string | 必填可空 | 最多80字符且仅[A-Za-z0-9_.-]的安全失败分类，非法外部值返回null |
| transactions[].createdAt | string(date-time) | 必填非空 | UTC原渠道单准备时间 |
| transactions[].updatedAt | string(date-time) | 必填非空 | UTC阶段更新时间 |
| transactions[].succeededAt | string(date-time) | 必填可空 | UTC渠道核验成功时间 |
| allowedActions | string[] | 必填非空 | pending_review/failed且实时有review权限提供approve/reject；approved/processing且实时有execute权限提供execute；其余[] |

## 3. R01 GET /refund-requests

权限`finance:refund:read`，无请求体，响应AdminPage<RefundSummary>（§2.3全部字段）。只读无变更审计。

| 查询字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| id | string | 可省略 | 精确退款申请ID |
| orderId | string | 可省略 | 原订单ID |
| customerId | string | 可省略 | 原付款客户ID |
| source | string | 可省略 | customer/system |
| status | string | 可省略 | pending_review/approved/processing/succeeded/rejected/failed，单一真实状态，无聚合别名 |
| createdFrom | string(date-time) | 可省略 | UTC申请时间下界 |
| createdTo | string(date-time) | 可省略 | UTC申请时间上界 |
| page | integer | 可省略 | 默认1，正整数 |
| pageSize | integer | 可省略 | 默认20，1～50 |

## 4. R02 GET /refund-requests/{id}

权限`finance:refund:read`；路径id必填非空正整数字符串，表示退款申请ID。无请求体，响应RefundDetail（§2.4全部字段）。只读无变更审计；动作按实时权限裁剪，看到详情不授予审核/执行能力。

## 5. R03 POST /refund-requests/{id}/review

权限同时要求`finance:refund:read`与`finance:refund:review`，避免仅有写权读取详情。路径id必填正整数字符串，表示原申请；响应RefundDetail完整§2.4，反映实际审核与履约事实。成功审计finance.refund.review、对象refund_request，处理人固定admin:<actorId>。

| JSON字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| decision | string | 必填非空 | approve/reject |
| note | string | 可省略/可空 | 最多500字符；reject时必须非空白原因 |
| stopFulfilment | boolean | 必填非空 | 批准正在履约的原认领收款退款时必须true；拒绝或已送达不会伪造停配 |

pending_review/failed按共享规则审核；失败重新审核独立记录。相同已记录决定重复提交安全返回实际原事实，不覆盖原审核人、时间或备注；已approved/processing/succeeded的approve以及rejected的reject为重放，相反决定拒绝。待审核不自动停配；批准、必要停配和本次成功审计同事务。已送达保留历史，退款不补库存。

## 6. R04 POST /refund-requests/{id}/execute

权限同时要求`finance:refund:read`与`finance:refund:execute`。路径id必填正整数字符串，表示原申请。JSON正文必须为`{}`，无其他字段；拒绝金额、渠道号、状态或操作者。响应RefundDetail完整§2.4；占位能力不可退款时返回实际180007，不伪造到账。

approved/processing使用现有executeApproved；succeeded重复安全返回，无新退款渠道记录。已有在途记录仅查询原商户退款号；网络未知保持processing，后续原号查询，不另建单超退。只有明确失败并按现领域规则重新审核后才允许新尝试。人工首次准备来源admin:<id>固化，自动路径system:refund-reconciliation；复用记录不改原initiatedBy。每个持久阶段成功审计finance.refund.execute、对象refund_request；网络未知阶段也记录受控stage，HTTP最终失败另有失败审计，不能把成功阶段摘要当到账证明。

## 7. F01 GET /payments

权限`finance:payment:read`，无请求体，响应AdminPage<PaymentSummary>（§2.1全部字段）。只读无变更审计。

| 查询字段 | 类型 | 必填/可空 | 中文用途/约束 |
|---|---|---|---|
| orderId | string | 可省略 | 原订单ID |
| merchantPaymentNo | string | 可省略 | 原商户支付号精确匹配，最多64字符 |
| provider | string | 可省略 | wechat/alipay |
| status | string | 可省略 | created/processing/succeeded/closed，单一状态 |
| fundingSource | string | 可省略 | simulated/real/unverified |
| createdFrom | string(date-time) | 可省略 | UTC支付创建时间下界 |
| createdTo | string(date-time) | 可省略 | UTC支付创建时间上界 |
| page | integer | 可省略 | 默认1，正整数 |
| pageSize | integer | 可省略 | 默认20，1～50 |

## 8. F02 GET /payments/{id}

权限`finance:payment:read`；路径id必填正整数字符串，表示原支付ID。无请求体；响应PaymentDetail完整§2.2，动作按实时额外权限裁剪。只读不触发渠道网络或修改状态，不展示授权/证书/通知原文。

## 9. F03 POST /payments/{id}/reconcile

权限同时要求`finance:payment:read`与`finance:payment:reconcile`；路径id必填正整数字符串。JSON正文必须`{}`，没有金额/成功/渠道流水或来源字段。响应PaymentDetail完整§2.2。

服务端读取原支付号查询渠道，网络在事务外，状态应用、库存实扣、订单认领、配送准备、拼单完成及人工成功审计在既有事务内。迟到核验不得覆盖并发已成功事实，重复核验不重复扣库存或建配送。网络未知对未决支付保持processing；不得由人员直接宣告成功或创建另一笔付款。审计finance.payment.reconcile，对象payment，各阶段受控摘要；审计失败回滚该阶段的收款、认领及履约副作用。

## 10. 验证边界

FinanceManagementMySqlTest覆盖原审核重放保留处理人/备注、旧来源待核实与新占位来源持久化、退款准备/未知/核验阶段审计失败回滚与原号复用、付款核验审计失败回滚认领及配送；网络替身断言无数据库事务。AdminFinanceControllerTest覆盖显式参数绑定、可信人员身份、全体写操作越权、read+write组合及拒绝客户端交易结果。FinanceAccessTest覆盖实时授权撤销后的动作裁剪。真实渠道、短信与资金均未接入，本批不产生真实扣款或退款。
