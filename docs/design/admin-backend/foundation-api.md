# 后台经营基础接口：店铺、库存与审计

版本：1.0，2026-12-14。实现属于 B0/B1；L01/L02 提前提供基础审计查询。需求依据：[后台需规](../../../寝口袋_后台管理需求规格说明书.md)、[开发总计划](../../superpowers/plans/2026-12-14-admin-management-plan.md)。

## 1. 公共协议

- 路径前缀固定 `/v1/admin`，使用后台 JWT/RBAC；`Authorization: Bearer <JWT>`，不接受 App 会话令牌。
- 除协议/系统故障外均 HTTP 200。成功 `code=0, success=true`；业务失败 `success=false`，不根据中文 message 分支。
- ID 是十进制正整数字符串，范围 1～9223372036854775807。金额为 JSON 整数分，不接受小数、数字字符串或静默舍入。时间为 ISO 8601 UTC 字符串，例如 `2026-12-14T00:00:00Z`。
- 写入只消费明确列出的字段，不接受客户端操作人、占用数、渠道凭据或任意状态。身份来自 JWT 过滤器建立的可信后台身份。
- 分页页码从1开始，默认每页20，范围1～50。默认排序由各接口固定，不能传入任意 SQL 排序。
- 成功变更与审计同事务；关键审计失败导致变更回滚。认证后的失败写入由独立事务记录受控失败类别，失败摘要不复制请求正文。

每个 JSON 接口的外层响应字段如下；各节展开 `data` 内全部字段。

| 字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| code | integer | 稳定结果码 | 必有/否 | 成功0；错误见第9节 |
| success | boolean | 是否成功 | 必有/否 | 由服务端事实决定 |
| message | string | 可读提示 | 必有/否 | 不用作程序分支 |
| data | object/null | 业务结果 | 必有/是 | 成功为本节对象；失败为空 |
| details | object/array/null | 受控错误详情 | 必有/是 | 不含SQL、堆栈或完整请求 |
| traceId | string | 追踪ID | 必有/否 | 与响应 `X-Trace-Id` 一致 |
| timestamp | string | 服务端响应时间 | 必有/否 | UTC时间 |

所有列表接口的 `data` 都展开为：

| 字段 | 类型 | 用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| list | array | 当前页记录 | 必有/否 | 无记录为[]；行字段在各接口展开 |
| pagination | object | 分页元数据 | 必有/否 | 下列四项都必有 |
| pagination.page | integer | 请求页码 | 必有/否 | ≥1 |
| pagination.pageSize | integer | 每页条数 | 必有/否 | 1～50 |
| pagination.total | integer | 筛选后总条数 | 必有/否 | ≥0 |
| pagination.totalPages | integer | 总页数 | 必有/否 | 向上取整；总条数0时为0 |

## 2. S01：读取店铺

`GET /v1/admin/shop`，权限 `shop:settings:read`。无查询参数、无请求体。配置缺失返回180007，不编造默认经营规则。

成功 `data`：

| 字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 单店配置ID | 必有/否 | 固定"1" |
| name | string | 店铺名 | 必有/否 | 1～80字符 |
| deliveryFeeCents | integer | 基础配送费 | 必有/否 | 0～2147483647分 |
| freeDeliveryThresholdCents | integer/null | 免配送费门槛 | 必有/是 | null禁用；0始终免配送；否则非负分 |
| etaMinMinutes | integer | 最早预计送达 | 必有/否 | 0～32767分钟 |
| etaMaxMinutes | integer | 最晚预计送达 | 必有/否 | 不小于最早值，≤32767分钟 |
| paymentTimeoutMinutes | integer | 支付时限 | 必有/否 | 1～32767分钟 |
| groupMinMembers | integer | 拼单最低人数 | 必有/否 | 2～20 |
| groupMaxMembers | integer | 拼单人数上限 | 必有/否 | 不小于最低人数，≤20 |
| groupDurationMinutes | integer | 拼单开放时长 | 必有/否 | 1～32767分钟 |
| supportContact | string/null | 客服说明 | 必有/是 | 最多200字符 |
| userAgreementUrl | string/null | 用户协议链接 | 必有/是 | 最多2048字符 |
| privacyPolicyUrl | string/null | 隐私政策链接 | 必有/是 | 最多2048字符 |
| accountClosureUrl | string/null | 注销指引链接 | 必有/是 | 链接不代表已实现自动注销 |
| updatedAt | string | 并发版本时间 | 必有/否 | UTC；保存时原样提交为expectedUpdatedAt |

## 3. S02：保存店铺

`PATCH /v1/admin/shop`，权限 `shop:settings:update`，审计动作 `shop.update`、对象 `shop/1`。该 PATCH 为白名单完整保存；必填字段每次提交，可空字段省略或null都会清空，表单应完整提交当前值。

请求体：

| 字段 | 类型 | 中文用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| expectedUpdatedAt | string | 本次编辑读取的版本 | 是/否 | ISO UTC，与数据库更新时间一致 |
| name | string | 店铺名 | 是/否 | 去两端空白后1～80字符 |
| deliveryFeeCents | integer | 基础配送费 | 是/否 | 0～2147483647分 |
| freeDeliveryThresholdCents | integer/null | 免配送门槛 | 否/是 | null禁用；0始终免费；非负整数分 |
| etaMinMinutes | integer | 最早预计分钟 | 是/否 | 0～32767 |
| etaMaxMinutes | integer | 最晚预计分钟 | 是/否 | 0～32767，且≥etaMinMinutes |
| paymentTimeoutMinutes | integer | 付款时限分钟 | 是/否 | 1～32767 |
| groupMinMembers | integer | 拼单最小人数 | 是/否 | 2～20 |
| groupMaxMembers | integer | 拼单人数上限 | 是/否 | 2～20，且≥groupMinMembers |
| groupDurationMinutes | integer | 拼单开放分钟 | 是/否 | 1～32767 |
| supportContact | string/null | 客服说明 | 否/是 | 最多200字符；空白归null |
| userAgreementUrl | string/null | 用户协议 | 否/是 | 空白归null；非空为http/https绝对链接，≤2048字符，禁止URL身份凭据 |
| privacyPolicyUrl | string/null | 隐私政策 | 否/是 | 同用户协议约束 |
| accountClosureUrl | string/null | 注销指引 | 否/是 | 同用户协议约束 |

成功 `data` 的字段、类型、用途、可空性完整等同 S01 的15个字段：`id,name,deliveryFeeCents,freeDeliveryThresholdCents,etaMinMinutes,etaMaxMinutes,paymentTimeoutMinutes,groupMinMembers,groupMaxMembers,groupDurationMinutes,supportContact,userAgreementUrl,privacyPolicyUrl,accountClosureUrl,updatedAt`。返回本次保存后的配置和新版本时间。

并发与重复：锁定配置行后比较expectedUpdatedAt；不一致返回180003，页面保留输入并重新读取核对。成功更新版本时间严格前进；同一旧请求再次提交也会冲突。无字段值变化的合法保存仍更新版本并审计核对行为。只影响新读取和新报价，不追改历史团、订单快照。不设置营业开关、营业时段或配送楼栋白名单。

## 4. I01：查询规格库存

`GET /v1/admin/inventory/variants`，权限 `inventory:stock:read`。固定按规格ID升序；包含草稿/下架商品及停用规格，供经营核对。

查询参数：

| 字段 | 类型 | 中文用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| page | integer | 页码 | 否/否 | 默认1，≥1 |
| pageSize | integer | 每页条数 | 否/否 | 默认20，1～50 |
| variantId | string | 精确定位规格 | 否/否 | 正整数ID字符串；可用于超时核对 |
| productId | string | 所属商品筛选 | 否/否 | 正整数ID字符串 |
| keyword | string | 商品/规格名搜索 | 否/否 | 去两端空白，≤160字符；字面包含，非SQL通配符 |
| soldOut | boolean | 售罄筛选 | 否/否 | true可售=0，false可售>0；省略不过滤 |

成功 `data.list[]`：

| 字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| variantId | string | 规格ID | 必有/否 | 正整数ID字符串 |
| productId | string | 商品ID | 必有/否 | 正整数ID字符串 |
| productName | string | 当前商品名称 | 必有/否 | 不伪称历史快照 |
| variantName | string | 当前规格名称 | 必有/否 | 同上 |
| productStatus | string | 商品状态 | 必有/否 | draft/active/inactive |
| enabled | boolean | 规格是否启用 | 必有/否 | 不由库存模块修改 |
| onHandQuantity | integer | 实际库存 | 必有/否 | 0～2147483647 |
| reservedQuantity | integer | 订单已占用 | 必有/否 | 0～onHandQuantity |
| availableQuantity | integer | 可售余额 | 必有/否 | onHandQuantity−reservedQuantity |
| updatedAt | string | 规格最近更新时间 | 必有/否 | UTC |

`data.pagination` 四字段见第1节，全部必有。筛选条件之间为 AND。

## 5. I02：补货或盘点

`POST /v1/admin/inventory/adjustments`，权限 `inventory:stock:adjust`，审计动作 `inventory.adjust`、对象 `variant/<variantId>`。成功沿用HTTP200。客户端不得传actorRef；服务端写入 `admin:<认证后台ID>`。

请求体：

| 字段 | 类型 | 中文用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| variantId | string | 被调整规格 | 是/否 | 正整数ID字符串 |
| expectedOnHandQuantity | integer | 读取时实存 | 是/否 | 0～2147483647 |
| targetOnHandQuantity | integer | 期望调整后实存 | 是/否 | 0～2147483647且≥最新占用；补货时>expected |
| kind | string | 调整类型 | 是/否 | restock补货、adjust盘点 |
| reason | string | 原因 | 是/否 | 非空，最多240字符，保存时去两端空白 |

成功 `data`：

| 字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| status | string | 本次执行结果 | 必有/否 | applied / unchanged |
| movementId | string/null | 本次新流水ID | 必有/是 | applied为真实流水ID；unchanged为空 |
| balance | object | 服务端最新余额 | 必有/否 | 以下各字段必有 |
| balance.variantId | string | 规格ID | 必有/否 | 正整数ID字符串 |
| balance.productId | string | 商品ID | 必有/否 | 正整数ID字符串 |
| balance.productName | string | 当前商品名 | 必有/否 | 当前资料 |
| balance.variantName | string | 当前规格名 | 必有/否 | 当前资料 |
| balance.productStatus | string | 商品状态 | 必有/否 | draft/active/inactive |
| balance.enabled | boolean | 规格启用状态 | 必有/否 | 原状态 |
| balance.onHandQuantity | integer | 最新实存 | 必有/否 | 非负整数 |
| balance.reservedQuantity | integer | 最新占用 | 必有/否 | 不因人工调整改变 |
| balance.availableQuantity | integer | 最新可售 | 必有/否 | 实存−占用 |
| balance.updatedAt | string | 规格UTC更新时间 | 必有/否 | 数据库保存结果 |

执行顺序：验证命令→锁规格→目标已达到则unchanged→比较预期余额→验证占用下限→只更新实存→同事务写流水与成功审计。预期冲突返回180003，不产生变更流水；低于占用或补货目标不增加返回100001。业务异常导致整个事务回滚。

`unchanged` 仅表示当前目标已达到，不代表旧命令曾成功，不返回虚构旧流水，也不追加变更审计。没有库存事件键或严格请求去重；余额先变后恢复不能由expected识别。网络超时须先I01按variantId读取、I03核对真实流水，供人员重新确认，不自动重放增加量。退款不自动补库，实际回收且可售后另行提交有原因的调整。

## 6. I03：库存流水

`GET /v1/admin/stock-movements`，权限 `inventory:movement:read`。固定按流水ID倒序，不提供编辑/删除。

查询参数：

| 字段 | 类型 | 中文用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| page | integer | 页码 | 否/否 | 默认1，≥1 |
| pageSize | integer | 每页条数 | 否/否 | 默认20，1～50 |
| variantId | string | 规格筛选 | 否/否 | 正整数ID字符串 |
| orderId | string | 关联订单筛选 | 否/否 | 正整数ID字符串 |
| actorRef | string | 操作账户或主体标识 | 否/否 | 精确匹配账户或稳定标识，≤80字符；如经营账号、客户账号、admin:1/customer:1/system:order |
| kind | string | 流水类型 | 否/否 | restock/adjust/reserve/release/sale |
| createdFrom | string | 时间起点 | 否/否 | ISO UTC，包含边界 |
| createdTo | string | 时间终点 | 否/否 | ISO UTC，包含边界，≥起点 |

成功 `data.list[]`：

| 字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 流水ID | 必有/否 | 正整数ID字符串 |
| variantId | string | 规格ID | 必有/否 | 正整数ID字符串 |
| productId | string | 商品ID | 必有/否 | 正整数ID字符串 |
| productName | string | 当前商品名称 | 必有/否 | 不作为成交快照 |
| variantName | string | 当前规格名称 | 必有/否 | 不作为成交快照 |
| orderId | string/null | 关联订单ID | 必有/是 | 人工盘点/补货为空 |
| kind | string | 类型 | 必有/否 | restock/adjust/reserve/release/sale |
| onHandDelta | integer | 实存变化量 | 必有/否 | 带符号整数 |
| reservedDelta | integer | 占用变化量 | 必有/否 | 人工调整固定0 |
| onHandAfter | integer | 变更后实存 | 必有/否 | 发生时事实 |
| reservedAfter | integer | 变更后占用 | 必有/否 | 发生时事实，0～实存 |
| reason | string | 原因 | 必有/否 | 最大240字符 |
| actorRef | string | 稳定操作主体 | 必有/否 | 后台人工admin:ID；客户下单或取消customer:ID；付款核验及超时处理system:order；初始化system:app-seed |
| actorName | string | 操作账户或来源名称 | 必有/否 | 后台账号显示username；客户显示username，无账号时显示昵称；系统订单显示“订单自动处理”，种子入库显示“初始化入库”；无法关联的历史主体保留原标识 |
| createdAt | string | UTC发生时间 | 必有/否 | 持久记录时间 |

`data.pagination` 四字段见第1节，全部必有。流水继续承担库存账本职责，通用审计不取代流水。

## 7. L01：操作审计列表

`GET /v1/admin/operation-logs`，权限 `system:operation-log:read`。固定按createdAt、ID倒序，只读。

查询参数：

| 字段 | 类型 | 中文用途 | 必填/可空 | 约束 |
|---|---|---|---|---|
| page | integer | 页码 | 否/否 | 默认1，≥1 |
| pageSize | integer | 每页条数 | 否/否 | 默认20，1～50 |
| actorRef | string | 操作主体 | 否/否 | 精确匹配，≤100字符 |
| objectType | string | 对象类型 | 否/否 | 精确匹配，≤50字符 |
| objectId | string | 对象ID | 否/否 | 精确匹配，≤64字符 |
| action | string | 动作标识 | 否/否 | 精确匹配，≤100字符 |
| result | string | 操作结果 | 否/否 | success/failed |
| traceId | string | 追踪ID | 否/否 | 精确匹配，≤128字符 |
| createdFrom | string | UTC时间起点 | 否/否 | ISO UTC，包含边界 |
| createdTo | string | UTC时间终点 | 否/否 | ISO UTC，包含边界，≥起点 |

成功 `data.list[]`：

| 字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 审计ID | 必有/否 | 正整数ID字符串 |
| actorRef | string | 操作主体 | 必有/否 | 如admin:1 |
| actorName | string | 当时的账号名快照 | 必有/否 | 不随账号改名更新 |
| action | string | 服务端动作标识 | 必有/否 | 最长100字符 |
| objectType | string | 业务对象类型 | 必有/否 | 最长50字符 |
| objectId | string/null | 对象ID | 必有/是 | 无法安全确定时为空 |
| summary | string | 白名单变更摘要 | 必有/否 | 最长2000字符；无完整请求、凭据 |
| result | string | 结果 | 必有/否 | success/failed |
| failureCategory | string/null | 失败类别 | 必有/是 | success为空，failed为受控分类 |
| traceId | string/null | 请求追踪ID | 必有/是 | 无请求上下文可为空 |
| createdAt | string | UTC发生时间 | 必有/否 | 数据库持久时间 |

`data.pagination` 四字段见第1节，全部必有。

## 8. L02：操作审计详情

`GET /v1/admin/operation-logs/{id}`，权限 `system:operation-log:read`。路径字段 `id:string` 必填、非空，为正整数ID字符串；无请求体和查询参数。不存在返回180001。

成功 `data` 完整字段如下，均与L01行对象相同：

| 字段 | 类型 | 中文用途 | 必有/可空 | 约束 |
|---|---|---|---|---|
| id | string | 审计ID | 必有/否 | 正整数ID字符串 |
| actorRef | string | 服务端操作主体 | 必有/否 | 最长100字符 |
| actorName | string | 账号名称快照 | 必有/否 | 最长100字符 |
| action | string | 动作标识 | 必有/否 | 最长100字符 |
| objectType | string | 对象类型 | 必有/否 | 最长50字符 |
| objectId | string/null | 对象ID | 必有/是 | 最长64字符 |
| summary | string | 受控摘要 | 必有/否 | 最长2000字符 |
| result | string | 操作结果 | 必有/否 | success/failed |
| failureCategory | string/null | 失败类别 | 必有/是 | 成功为空；失败必有 |
| traceId | string/null | 追踪ID | 必有/是 | 最长128字符 |
| createdAt | string | UTC发生时间 | 必有/否 | ISO UTC |

详情不包含任何额外原始请求或私密字段；重复读取无业务副作用，不提供编辑或删除接口。

## 9. 错误、审计与验证边界

| code | HTTP | 情况 | 页面处理 |
|---|---|---|---|
| 100001 | 200 | 非法字段/类型/范围、下限、URL、分页 | 就近提示并保留输入 |
| 110004 | 200 | 当前权限不足 | 刷新授权事实；不显示成功 |
| 110005 | 200 | 缺少有效后台认证 | 使用现有登录处理 |
| 180001 | 200 | 规格/日志不存在 | 提示对象已不可用并刷新 |
| 180003 | 200 | 店铺版本或库存预期冲突 | 重读原对象和流水，人员核对后再提交 |
| 180007 | 200 | 店铺未配置 | 显示真实未配置，不造默认值 |
| 400 | 400 | 无法解析的JSON等HTTP协议错误 | 请求失败 |
| 500000 | 500 | 存储/审计写入等系统故障 | 不认定成功，查询原对象核对 |
| 180101 | 503 | 依赖暂不可用 | 保留输入，稍后查询 |

成功审计API `success(actor,action,objectType,objectId,summary)` 必须加入调用方事务；失败API `failed(...,failureCategory)` 另起事务，失败分类只允许受控短标识。当前失败拦截器记录认证后的Controller写入失败，不保存请求正文；基础结构可支持system主体，当前这两个API只接受可信后台人员。

自动化用例见 `AdminFoundationHttpTest` 与可选 `InventoryManagementMySqlTest`。H2用于HTTP、校验和事务回滚；并发锁与MySQL语法须在明确提供的隔离MySQL执行，不能以H2结果宣称InnoDB验证通过。没有启动业务库、部署服务或完成真实渠道/三端真机验收的隐含承诺。
