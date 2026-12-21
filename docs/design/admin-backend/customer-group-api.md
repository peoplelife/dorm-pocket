# B3 客户与拼单经营接口

日期：2026-12-14。前缀`/v1/admin`，后台JWT；所有ID为十进制正整数字符串，时间为UTC ISO-8601，金额为整数分。统一返回Result（code/data/message/success/traceId/timestamp/details），成功code0；业务失败HTTP200，字段100001、无权110004、无认证110005、不存在180001、版本冲突180003；协议与系统故障保留真实状态。

所有路径与查询参数均显式命名。分页默认page1/pageSize20，每页1～50，响应`{list,pagination:{page,pageSize,total,totalPages}}`；空列表list=[]、totalPages=0。创建时间筛选为闭区间，from不得晚于to。客户端不得依据错误中文文案分支。

## 完整响应模型

### CustomerSummary

| 字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| id | string | 必填非空 | 客户ID，1～9223372036854775807 |
| username | string | 必填可空 | 密码登录账号，短信自动注册可空 |
| nickname | string | 必填非空 | 昵称，最多64字符 |
| phone | string | 必填可空 | 已验证登录手机，默认前三位+****+后四位；无号码null |
| status | string | 必填非空 | 实际账户枚举active/disabled |
| createdAt | string(date-time) | 必填非空 | UTC注册时间 |
| updatedAt | string(date-time) | 必填非空 | UTC更新时间；编辑原样回传 |

### CustomerDetail

| 字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| customer | CustomerSummary | 必填非空 | 上表全部字段，始终脱敏 |
| recentOrders | OrderBrief[] | 必填可空 | 实时orders:read授权时最新最多5条付款订单，否则null |
| recentOrders[].id | string | 必填非空 | 订单ID |
| recentOrders[].lifecycleStatus | string | 必填非空 | pending_payment/processing/completed/closed |
| recentOrders[].totalCents | integer | 必填非空 | 应付金额，非负整数分 |
| recentOrders[].createdAt | string(date-time) | 必填非空 | UTC下单时间 |
| recentGroups | GroupBrief[] | 必填可空 | 实时group:read授权时最新最多5条参与拼单，否则null |
| recentGroups[].id | string | 必填非空 | 拼单ID |
| recentGroups[].status | string | 必填非空 | open/locked/completed/expired/cancelled |
| recentGroups[].createdAt | string(date-time) | 必填非空 | UTC开团时间 |

不返回密码哈希、会话、验证码、地址簿、支付授权或渠道资金流水。关联查询使用独立经营投影，不冒充App客户读取本人接口。

### GroupSummary

| 字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| id | string | 必填非空 | 拼单ID |
| ownerCustomerId | string | 必填非空 | 发起客户ID |
| status | string | 必填非空 | open/locked/completed/expired/cancelled，completed代表付款认领，非送达 |
| minMembers | integer | 必填非空 | 最低人数快照，2～20 |
| maxMembers | integer | 必填非空 | 上限快照，minMembers～20 |
| memberCount | integer | 必填非空 | 未退出成员数量，非负 |
| orderId | string | 必填可空 | 关联订单ID，无订单null |
| expiresAt | string(date-time) | 必填非空 | UTC选购截止时间 |
| createdAt | string(date-time) | 必填非空 | UTC开团时间 |
| updatedAt | string(date-time) | 必填非空 | UTC更新时间 |

### GroupDetail

| 字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| group | GroupSummary | 必填非空 | 上表全部字段 |
| version | string | 必填非空 | 清单正整数版本，只读 |
| invitationCode | string | 条件提供非空 | 仅额外group:invite:read授权时出现在JSON，否则字段省略 |
| shipping | object | 必填可空 | 额外orders:privacy:read授权时提供完整收货快照，否则null |
| shipping.buildingName | string | 对象存在时必填非空 | 楼栋文字快照 |
| shipping.room | string | 对象存在时必填可空 | 房间快照 |
| shipping.recipientName | string | 对象存在时必填非空 | 收货姓名快照 |
| shipping.recipientPhone | string | 对象存在时必填非空 | 收货电话，与登录手机独立 |
| members | object[] | 必填非空 | 按成员ID升序，最多100项，可含退出成员 |
| members[].id | string | 必填非空 | 成员记录ID |
| members[].customerId | string | 必填非空 | 客户ID |
| members[].nickname | string | 必填非空 | 当前客户昵称 |
| members[].phone | string | 必填可空 | 默认脱敏；额外orders:privacy:read授权才原号 |
| members[].joinedAt | string(date-time) | 必填非空 | UTC最近加入时间 |
| members[].leftAt | string(date-time) | 必填可空 | UTC退出时间，未退出null |
| items | object[] | 必填非空 | 当前选购行，按ID升序，最多1000项 |
| items[].id | string | 必填非空 | 选购行ID |
| items[].memberId | string | 必填非空 | 选购成员记录ID |
| items[].customerId | string | 必填非空 | 选购客户ID |
| items[].variantId | string | 必填非空 | 规格ID |
| items[].quantity | integer | 必填非空 | 数量1～99 |
| items[].productName | string | 必填非空 | 当前商品名，非成交快照 |
| items[].variantName | string | 必填非空 | 当前规格名 |
| items[].priceCents | integer | 必填非空 | 当前单买价，正整数分 |
| items[].groupPriceCents | integer | 必填可空 | 当前拼单价，正整数分；空时使用单买价 |
| membersTruncated | boolean | 必填非空 | 超过100项成员记录时true |
| itemsTruncated | boolean | 必填非空 | 超过1000项选购行时true |

当前目录资料可能随经营编辑变化；已成交商品名/价格/数量快照由关联订单详情读取，不把当前选购投影当成交凭证。

## U01 GET /customers

权限customer:read，无请求体。响应AdminPage<CustomerSummary>，完整字段见上表。

| 查询字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| id | string | 可省略 | 精确客户ID |
| keyword | string | 可省略 | 账号或昵称包含匹配，最多80字符；不按手机号暴露搜号能力 |
| status | string | 可省略 | active/disabled |
| createdFrom | string(date-time) | 可省略 | UTC注册开始时间 |
| createdTo | string(date-time) | 可省略 | UTC注册结束时间 |
| page | integer | 可省略 | 默认1，正整数 |
| pageSize | integer | 可省略 | 默认20，1～50 |

## U02 GET /customers/{id}

权限customer:read；路径id必填正整数字符串，表示客户ID，无请求体。响应CustomerDetail，字段全部见完整模型。关联记录按实时额外权限裁剪；空结果[]与无权null区别。只读无变更审计，不返回隐私地址簿。

## U03 PUT /customers/{id}/status

权限同时要求customer:read与customer:status，避免仅写权读取返回详情；路径id必填正整数字符串，表示客户ID。响应CustomerDetail全部字段，额外关联仍按实时权限裁剪。成功审计customer.status，对象customer。

| JSON字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| status | string | 必填非空 | 目标active/disabled，拒绝JSON数值 |
| reason | string | 必填非空 | 调整原因，1～240字符且非空白 |
| expectedUpdatedAt | string(date-time) | 必填非空 | 上次读取更新时间，原样回传UTC微秒 |

拒绝所有额外JSON字段。与登录共用客户行锁，比较锁内更新时间；禁用与撤销全部旧会话同事务，成功审计失败则整体回滚。启用不恢复已撤销会话，不改手机号/密码，不改既有订单付款或拼单成员。版本冲突要求重读；同目标且版本匹配可返回当前事实，旧版本重发仍冲突。无请求去重键，不按超时自动重发。

## G01 GET /groups

权限group:read，无请求体。响应AdminPage<GroupSummary>，完整字段见上表。

| 查询字段 | 类型 | 必填/可空 | 用途/约束 |
|---|---|---|---|
| id | string | 可省略 | 精确拼单ID |
| ownerCustomerId | string | 可省略 | 发起客户ID |
| status | string | 可省略 | open/locked/completed/expired/cancelled |
| createdFrom | string(date-time) | 可省略 | UTC开团开始时间 |
| createdTo | string(date-time) | 可省略 | UTC开团结束时间 |
| page | integer | 可省略 | 默认1，正整数 |
| pageSize | integer | 可省略 | 默认20，1～50 |

## G02 GET /groups/{id}

权限group:read；路径id必填正整数字符串，表示拼单ID，无请求体。响应GroupDetail，字段全部见完整模型。邀请码与隐私独立额外授权，不能通过只读拼单接口绕过权限。此接口不改成员/选购/付款，不提供后台强制成团或重开旧团的写能力。

所有只读接口无业务写入副作用；分页按创建时间及ID降序，重复查询反映当前事实。
