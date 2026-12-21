# 后台订单、配送与履约待办接口

版本：1.1，2026-12-14。范围 A02、O01～O03、D01～D03；依据[后台需规](../../../寝口袋_后台管理需求规格说明书.md)6.1/6.5/6.6。共同协议、Result外层和分页四字段沿用[基础接口](foundation-api.md)第1节；本文件展开全部业务字段。新经营接口不改变App本人订单接口或系统原路由。

## 1. 认证、事实与隐私

所有接口使用 `/v1/admin`、后台JWT、实时数据库RBAC；ID为正整数字符串，金额为整数分，时间为ISO UTC。业务失败HTTP200；100001字段错误、110004无权限、180001不存在、180002状态不允许、180003并发冲突、180004支付未决；系统故障500000/HTTP500。

订单、配送、付款、退款独立表达。`type=single`表示groupId为空，`group`表示拼单；`paymentStatuses`、`refundStatuses`为原记录状态去重数组，空数组表示尚无记录，不将订单processing当作支付processing。

隐私权限 `orders:privacy:read` 可读取完整历史收货快照。无此权限时，只有 `lifecycleStatus=processing` 且配送为preparing/delivering可读取履约必要的完整收货人、电话、房间和备注；其余未付款、已送达、停止等情况联系人/电话脱敏，room与customerNote为空。`contactVisible`明确是否可完整查看，不依赖CSS隐藏。楼栋文字保留供核对；不提供客户地址簿或完整客户档案。

资金详情分别要求 `finance:payment:read` 和 `finance:refund:read`；未授权的 `payments` / `refunds` **整字段从JSON省略**，授权后无记录为[]。应付成交金额属于订单必要事实，不等于渠道收款记录。

## 2. O01：订单列表

`GET /orders`，权限 `orders:read`，固定按创建时间、订单ID倒序；有界分页，不逐条查询关联数据。

| 请求查询字段 | 类型 | 用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| orderNo | string | 订单号搜索 | 否/否 | 字面包含，≤40字符 |
| payerCustomerId | string | 付款客户ID | 否/否 | 正整数ID |
| type | string | 普通或拼单 | 否/否 | single/group |
| lifecycleStatus | string | 订单业务阶段 | 否/否 | pending_payment/processing/completed/closed |
| deliveryStatus | string | 关联配送阶段 | 否/否 | none/preparing/delivering/delivered/stopped；none表示无任务 |
| paymentStatus | string | 存在付款记录状态 | 否/否 | none/created/processing/succeeded/closed；none表示无付款记录 |
| refundStatus | string | 存在退款申请状态 | 否/否 | none/pending_review/approved/processing/succeeded/rejected/failed |
| createdFrom | string | UTC创建起点 | 否/否 | ISO UTC，包含边界 |
| createdTo | string | UTC创建终点 | 否/否 | ISO UTC，≥起点，包含边界 |
| page | integer | 页码 | 否/否 | 默认1，≥1 |
| pageSize | integer | 每页数量 | 否/否 | 默认20，1～50 |

成功 `data={list,pagination}`，pagination逐字段见基础协议，行对象：

| 响应list[]字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 订单ID | 是/否 | 正整数ID |
| orderNo | string | 订单号 | 是/否 | 成交事实 |
| payerCustomerId | string | 付款客户ID | 是/否 | 不含登录身份凭据 |
| groupId | string/null | 关联拼单ID | 是/是 | 普通单为空 |
| type | string | 订单类型 | 是/否 | single/group |
| lifecycleStatus | string | 订单阶段 | 是/否 | 四个订单合法状态 |
| inventoryStatus | string | 订单库存阶段 | 是/否 | reserved/committed/released |
| deliveryStatus | string/null | 配送阶段 | 是/是 | 无任务为空 |
| paymentStatuses | string[] | 当前所有付款状态 | 是/否 | 去重；无记录[] |
| refundStatuses | string[] | 当前所有退款申请状态 | 是/否 | 去重；无记录[] |
| quantity | integer | 成交总件数 | 是/否 | 各成交明细数量之和 |
| totalCents | integer | 应付总额 | 是/否 | 成交整数分 |
| buildingName | string | 楼栋成交快照 | 是/否 | 不读取当前客户地址 |
| createdAt | string | UTC下单时间 | 是/否 | 持久事实 |
| paymentExpiresAt | string | UTC支付截止时间 | 是/否 | 不能仅据此假定已关单 |
| allowedActions | string[] | 当前可用动作 | 是/否 | close/start_delivery/complete_delivery；无权限动作不出现 |

状态筛选用关联EXISTS或对应投影，多个条件AND；存在一条匹配支付/退款记录即可匹配，不伪造单一综合状态。

## 3. O02：订单详情

`GET /orders/{id}`，权限 `orders:read`。路径 `id:string`必填非空、正整数ID；无请求体。不存在180001。

响应 `data` 包含O01行对象的全部字段和以下字段；其中items始终来自order_items成交快照，既有资料改名/改价/改地址不会替换快照：

| 响应字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| items | object[] | 成交明细 | 是/否 | 逐字段见下表 |
| money | object | 订单金额 | 是/否 | 逐字段见下表 |
| deliveryAddress | object | 收货成交快照 | 是/否 | 逐字段见下表；受隐私裁剪 |
| contactVisible | boolean | 是否完整可见联系资料 | 是/否 | 由服务端权限与履约状态决定 |
| customerNote | string/null | 成交备注 | 是/是 | 无隐私目的时隐藏 |
| etaStart | string | UTC预计送达起点 | 是/否 | 成交快照 |
| etaEnd | string | UTC预计送达终点 | 是/否 | 成交快照 |
| paidAt | string/null | 履约收款认领时间 | 是/是 | 不是所有异常额外收款时间 |
| completedAt | string/null | UTC完成时间 | 是/是 | 真实送达完成事实 |
| closedAt | string/null | UTC关闭时间 | 是/是 | 原关闭事实 |
| closeReason | string/null | 关闭原因 | 是/是 | 不被重复关单覆盖 |
| delivery | object/null | 配送事实 | 是/是 | 无任务为空；字段见下表 |
| payments | object[] | 受控付款摘要 | 按权限/否 | 未授权整个字段省略；字段见下表 |
| refunds | object[] | 受控退款摘要 | 按权限/否 | 未授权整个字段省略；字段见下表 |

嵌套对象完整字段：

| 对象.字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| items[].id | string | 成交明细ID | 是/否 | 正整数ID |
| items[].selectedByCustomerId | string | 选购成员客户ID | 是/否 | 保留成员归属 |
| items[].selectedByNickname | string | 当时选购成员昵称 | 是/否 | 昵称快照 |
| items[].variantId | string | 被购买规格引用 | 是/否 | 历史引用 |
| items[].productName | string | 成交商品名 | 是/否 | 快照 |
| items[].variantName | string | 成交规格名 | 是/否 | 快照 |
| items[].coverImageUrl | string/null | 成交图片 | 是/是 | 快照 |
| items[].quantity | integer | 成交件数 | 是/否 | 1～99 |
| items[].unitPriceCents | integer | 单买原单价 | 是/否 | 整数分 |
| items[].payableUnitPriceCents | integer | 实际成交单价 | 是/否 | 整数分，≤原单价 |
| items[].originalCents | integer | 该行原价额 | 是/否 | 原单价×数量 |
| items[].discountCents | integer | 该行优惠额 | 是/否 | (原单价−成交单价)×数量 |
| items[].subtotalCents | integer | 该行成交额 | 是/否 | 成交单价×数量 |
| money.itemsAmountCents | integer | 商品原价总额 | 是/否 | 整数分 |
| money.discountCents | integer | 商品总优惠 | 是/否 | 整数分 |
| money.deliveryFeeCents | integer | 配送费快照 | 是/否 | 整数分 |
| money.totalCents | integer | 应付额 | 是/否 | 原价−优惠＋配送费 |
| deliveryAddress.buildingName | string | 楼栋快照 | 是/否 | 用户成交时填写的文字 |
| deliveryAddress.room | string/null | 房间快照 | 是/是 | 脱敏模式为空 |
| deliveryAddress.recipientName | string | 联系人快照或脱敏值 | 是/否 | 脱敏后不返回完整姓名 |
| deliveryAddress.recipientPhone | string | 收货电话快照或脱敏值 | 是/否 | 如138****8000 |
| delivery.id | string | 配送ID | 是/否 | 正整数ID |
| delivery.status | string | 配送状态 | 是/否 | preparing/delivering/delivered/stopped |
| delivery.courierName | string/null | 配送联系人 | 是/是 | 历史无隐私权限时脱敏 |
| delivery.courierPhone | string/null | 配送联系电话 | 是/是 | 历史无隐私权限时脱敏 |
| delivery.startedAt | string/null | UTC开始配送 | 是/是 | 发生后填写 |
| delivery.deliveredAt | string/null | UTC送达时间 | 是/是 | 保留已送达事实 |
| delivery.stoppedAt | string/null | UTC停配时间 | 是/是 | 退款停配事实 |
| payments[].id | string | 付款记录ID | 是/否 | 不含授权参数 |
| payments[].status | string | 付款状态 | 是/否 | created/processing/succeeded/closed |
| payments[].provider | string | 服务端渠道 | 是/否 | wechat/alipay |
| payments[].scene | string | 支付场景 | 是/否 | 已有业务枚举 |
| payments[].requestedAmountCents | integer | 请求支付金额 | 是/否 | 整数分 |
| payments[].receivedAmountCents | integer/null | 核验实收 | 是/是 | 未核验为空，不冒称真实资金 |
| payments[].refundedAmountCents | integer | 已成功退款 | 是/否 | 成功渠道退款合计分 |
| payments[].accepted | boolean | 是否被本订单认领履约 | 是/否 | 对照订单accepted_payment_id |
| payments[].createdAt | string | UTC创建时间 | 是/否 | 持久事实 |
| payments[].succeededAt | string/null | UTC核验收款时间 | 是/是 | 无则为空 |
| payments[].closedAt | string/null | UTC渠道关闭时间 | 是/是 | 无则为空 |
| refunds[].id | string | 退款申请ID | 是/否 | 正整数ID |
| refunds[].paymentId | string | 原付款引用 | 是/否 | 正整数ID |
| refunds[].source | string | 客户/系统来源 | 是/否 | customer/system |
| refunds[].amountCents | integer | 原申请金额 | 是/否 | 只读整数分 |
| refunds[].status | string | 申请状态 | 是/否 | 六个既有退款申请状态 |
| refunds[].createdAt | string | UTC申请时间 | 是/否 | 持久事实 |

付款摘要不输出密钥、证书、授权载荷、通知原文或可重放数据；这组接口不将占位付款解释为真实收入，B3资金API另行提供正式来源分类与渠道处理。

## 4. O03：人工关闭未付款订单

`POST /orders/{id}/close`，权限 `orders:close`，路径id必填非空、正整数ID。请求 `{reason:string}` 必填、非空，去空白后1～240字符；仅接受reason，额外金额/商品/地址/状态等字段返回100001。

| 响应data字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 订单ID | 是/否 | 原对象 |
| lifecycleStatus | string | 订单阶段 | 是/否 | closed |
| closedAt | string | UTC关闭时间 | 是/否 | 原事实，重复不覆盖 |
| closeReason | string | 实际关闭原因 | 是/否 | 原事实，重复不覆盖 |
| changed | boolean | 是否本次首次关单 | 是/否 | false不再释放库存或生成成功变更审计 |

外部渠道查单/关渠道单在事务外进行，结果未知返回180004，不释放库存；之后复用共享锁序及关单事务，重新检查付款事实。关闭、库存释放、团结束与成功审计一致提交。后台通过经营入口调用共享关闭规则，不冒充付款客户调用App cancel。并发付款已经认领则拒绝失效关单，已关闭重复请求返回原关闭事实。

## 5. D01：配送工作台列表

`GET /deliveries`，权限 `delivery:read`。

| 查询字段 | 类型 | 用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| status | string | 配送阶段 | 否/否 | preparing/delivering/delivered/stopped |
| orderNo | string | 关联订单号 | 否/否 | 字面包含，≤40字符 |
| buildingName | string | 成交楼栋文字 | 否/否 | 字面包含，≤80字符，不是预设白名单 |
| createdFrom | string | UTC任务创建起点 | 否/否 | ISO UTC，包含边界 |
| createdTo | string | UTC任务创建终点 | 否/否 | ISO UTC，≥起点，包含边界 |
| page | integer | 页码 | 否/否 | 默认1，≥1 |
| pageSize | integer | 每页条数 | 否/否 | 默认20，1～50 |

成功 `data={list,pagination}`；pagination四字段见公共协议。固定按任务创建时间、任务ID倒序，关联items批量读取。`list[]`完整字段：

| 字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 配送任务ID | 是/否 | 正整数ID |
| orderId | string | 原订单ID | 是/否 | 点击进入同一订单详情 |
| orderNo | string | 原订单号 | 是/否 | 成交事实 |
| groupId | string/null | 原拼单引用 | 是/是 | 普通单为空 |
| type | string | 原订单类型 | 是/否 | single/group |
| lifecycleStatus | string | 原订单阶段 | 是/否 | 不代替配送阶段 |
| status | string | 配送阶段 | 是/否 | 四种配送状态 |
| deliveryAddress | object | 成交收货快照 | 是/否 | 四字段及隐私约束同O02 |
| contactVisible | boolean | 是否可完整查看联系信息 | 是/否 | 按权限/状态决定 |
| customerNote | string/null | 备货备注 | 是/是 | 脱敏模式隐藏 |
| items | object[] | 备货成交明细 | 是/否 | O02 items全部13字段，保留成员归属 |
| quantity | integer | 备货总件数 | 是/否 | 明细数量之和 |
| courierName | string/null | 配送联系人 | 是/是 | 尚未开始为空；历史受隐私裁剪 |
| courierPhone | string/null | 配送联系电话 | 是/是 | 同上 |
| startedAt | string/null | UTC开始配送 | 是/是 | 原事实 |
| deliveredAt | string/null | UTC送达 | 是/是 | 原事实 |
| stoppedAt | string/null | UTC停止 | 是/是 | 原事实 |
| createdAt | string | UTC任务创建 | 是/否 | 付款后才有任务 |
| allowedActions | string[] | 合法且获授权的动作 | 是/否 | start_delivery/complete_delivery |

首期为单店履约范围，不宣称分配给个人的任务隔离。

## 6. D02/D03：开始配送与确认送达

- `POST /orders/{orderId}/delivery/start`，权限 `delivery:start`。orderId必填正整数ID字符串。
- `POST /orders/{orderId}/delivery/complete`，权限 `delivery:complete`。orderId同上；无正文或{}，额外状态/时间等字段返回100001。开始配送同样只接受下表两个定义字段，额外字段返回100001。

开始配送请求字段：

| 字段 | 类型 | 用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| courierName | string | 配送联系人姓名 | 是/否 | 去两端空白，1～80字符 |
| courierPhone | string | 配送联系电话 | 是/否 | 去两端空白7～32字符，数字/空格/+()/短横线，至少7个数字 |

两动作成功 `data` 完整字段：

| 字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 配送ID | 是/否 | 既有任务 |
| orderId | string | 原订单ID | 是/否 | 不新建订单或配送 |
| status | string | 最新配送阶段 | 是/否 | start为delivering；complete为delivered |
| courierName | string/null | 已保存联系人 | 是/是 | 重复不覆盖；历史按隐私裁剪 |
| courierPhone | string/null | 已保存电话 | 是/是 | 同上 |
| startedAt | string/null | UTC开始时间 | 是/是 | 不被重复提交改写 |
| deliveredAt | string/null | UTC送达时间 | 是/是 | 不被重复提交改写 |
| stoppedAt | string/null | UTC停止时间 | 是/是 | 无则为空 |
| changed | boolean | 本次是否改变事实 | 是/否 | 重复相同阶段false，成功变更审计不重复 |

共享领域复用group→order→delivery锁序；processing/preparing可开始，processing/delivering可送达。送达与订单completed、审计同事务提交。已停止任务不能开始/送达；送达和停配竞争由锁定后的最新事实决定，失败方刷新。审计动作为delivery.start、delivery.complete，对象为order/<orderId>。变更联系人不在本期，重复开始始终返回原联系人。

## 7. A02：权限裁剪的实时待办

`GET /dashboard/todos`，权限 `dashboard:todos:read`，无请求字段。返回 `{items:[...]}`；没有指标权限时该指标整项省略，不返回0冒充权限裁剪。

| 响应字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| items | object[] | 获授权待办指标 | 是/否 | 无指标权限为[] |
| items[].key | string | 稳定指标键 | 是/否 | 见下表，8种合法值 |
| items[].title | string | 中文标题 | 是/否 | 见下表 |
| items[].count | integer | 实时数据库条数 | 是/否 | ≥0，查询失败不造0 |
| items[].path | string | 已实现页面路径 | 是/否 | /delivery/tasks、/inventory/variants、/payments、/refunds |
| items[].query | object | 页面筛选键值 | 是/否 | 字符串键值，见下表 |

| key | title | 额外实时权限 | count事实 | path | query全部字段 |
|---|---|---|---|---|---|
| preparing | 待备货 | delivery:read | processing订单的preparing任务数 | /delivery/tasks | status:string，固定preparing |
| delivering | 配送中 | delivery:read | processing订单的delivering任务数 | /delivery/tasks | status:string，固定delivering |
| soldOut | 售罄规格 | inventory:stock:read | 库存查询中可售=0的规格数 | /inventory/variants | soldOut:string，固定true |
| paymentProcessing | 支付结果未决 | finance:payment:read | processing付款记录数 | /payments | status:string，固定processing |
| refundPendingReview | 退款待审核 | finance:refund:read | pending_review退款请求数 | /refunds | status:string，固定pending_review |
| refundApproved | 退款待执行 | finance:refund:read | approved退款请求数 | /refunds | status:string，固定approved |
| refundProcessing | 退款处理中 | finance:refund:read | processing退款请求数 | /refunds | status:string，固定processing |
| refundFailed | 退款失败 | finance:refund:read | failed退款请求数 | /refunds | status:string，固定failed |

财务计数复用付款/退款经营查询的精确状态条件，点击进入同条件列表；created付款是待授权，当前不计入未决。付款与退款权限独立，没有资金只读权限的店员不会收到相应key、count或入口。所有数量为记录条数，不作为真实收入或退款金额统计。前端首页保留/home，订单列表/orders，详情由列表 BaseTable 打开；配送关联详情复用同一 TableEditor，两处共用服务端原订单事实。

## 8. 审计和验证

成功变化在业务事务内调用审计，审计失败则回滚。失败过滤器读取服务端安全对象上下文，不保存原请求；失败/成功动作名一致，支持按动作和原对象核查。查看与重复无变化请求不伪造新的业务变更。

HTTP测试覆盖历史/活动隐私、独立资金授权、成交快照、直接越权、当前权限变化、支付未决、重复关单/配送、审计失败回滚、待办裁剪；并发停配/送达与关单/付款需要隔离MySQL实测。H2不证明InnoDB行锁、真实渠道、部署或浏览器/App真机验收。
