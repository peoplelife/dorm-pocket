# 后台 B1 分类、商品与规格接口

日期：2026-12-14。接口前缀 `/v1/admin`；使用后台 JWT/RBAC，与 App 数据库会话分离。本文对应 C01～C03、P01～P05、V01～V03，共11个接口。运行时契约由 `AdminCatalogController` 与 `AdminCatalogDtos` 定义。

## 1. 公共约定

- 请求头 `Authorization: Bearer <后台JWT>` 必填，不接受 App 会话令牌。操作人由服务端可信认证主体获取，请求不提供操作人字段。
- bigint ID 使用十进制正整数字符串，范围1～9223372036854775807，不转 JavaScript Number。金额为 JSON 整数分，范围1～2147483647。布尔值必须为 JSON `true/false`，不接受字符串或0/1。
- 时间为 UTC ISO-8601 字符串。资料更新回传原 `updatedAt`，保留微秒，不以页面格式化时间替代。
- 所有写入 DTO 拒绝未定义字段，包括库存、订单快照、任意状态及操作者字段。整数、字符串和布尔字段禁止隐式 JSON 类型转换。
- `PATCH` 接口完整替换该 DTO 内的可编辑资料，并非任意字段补丁：全部必填字段均须提供；可空字段省略或 `null` 表示清除。
- 图片URL最长2048字符；允许 `/public/` 上传目录及既有App随包 `/static/` 下规范的 png/jpg/jpeg/gif/webp 路径，拒绝解码后的路径遍历、反斜杠和二次编码；也允许包含有效主机、无用户名密码及片段的 HTTP(S) URL。上传仍使用有文件管理权限的 `/v1/files`；上传自身负责文件类型/大小校验，目录接口不请求远程图片来验证内容。App随包路径不代表后台站点托管了相同资源，后台无法预览时展示图片占位。
- 分类、商品、规格均无物理删除接口。资料编辑不更改任何历史订单/拼单快照。商品创建固定 `draft`；上架/下架分别为 `active/inactive`。
- 商品默认规格始终为ID最小的启用规格，售罄不自动切换；无启用规格返回 `null`。实际库存、占用库存及可售库存均为只读，创建规格两种库存固定0。

### 1.1 响应包络

每个JSON接口显式返回 `Result<T>`；下文的“响应”均指 `data`，外层完整字段如下。

| 字段 | 类型 | 必填/可空 | 用途与约束 |
|---|---|---|---|
| code | integer | 必填非空 | 成功0，失败为稳定数字业务码或协议码 |
| data | T | 必填可空 | 成功时为下文响应模型；失败为null |
| message | string | 必填非空 | 人员可读消息，前端不依据文本判断分支 |
| success | boolean | 必填非空 | 是否成功 |
| traceId | string | 必填非空 | 本次请求追踪标识，由请求链路生成 |
| timestamp | string(date-time) | 必填非空 | UTC响应时间 |
| details | object/array | 必填可空 | 成功null；失败时受控字段校验详情，禁止包含密码或令牌 |

读取/更新成功HTTP200，创建成功HTTP201。业务与校验失败HTTP200且 `success=false`；JSON语法等协议错误保留HTTP400，系统错误保留HTTP500等真实状态。

### 1.2 并发、重复提交与审计

更新均比较 `expectedUpdatedAt` 与锁内最新时间，冲突返回 `180003`，提示刷新核对；写入时间为微秒精度且严格递增。规格的库存操作也可能推进规格更新时间，因此库存变化后旧规格编辑可能冲突，不以旧库存覆盖新值。

目录修改按相关分类ID升序、商品、规格ID升序加锁。分类变更锁其关联规格，商品资料/状态变更锁所属规格，与订单建单的规格锁串行。资料SQL只更新所属白名单字段，绝不更新库存列。成功审计与资料在入口Service同一事务提交；失败由受控经营错误审计记录，回滚不会留下虚假成功。

创建没有请求去重键，重复提交可能创建独立分类/商品/规格；写超时后先查询核对。状态设置以目标值执行：预期版本仍匹配且目标已达到时返回最新资料，不重复修改更新时间；版本已变化时仍返回冲突。资料保存成功后再用旧版本重发会冲突，不伪称首次操作成功。

| 错误码 | 说明 |
|---|---|
| 100001 | 参数、未知字段、类型、价格、上架资料校验失败 |
| 110004 | 缺少接口权限 |
| 110005 | 缺少可信后台身份 |
| 180001 | 分类、商品或规格不存在 |
| 180002 | 状态不允许操作（经营统一错误映射；目录入口当前使用上架字段校验） |
| 180003 | 更新时间冲突，须刷新核对 |
| 500000 | 系统故障；资料与成功审计整体回滚 |

JWT无效/账号禁用等沿用现有后台认证业务码，不重新定义。

## 2. 完整响应模型

### 2.1 Category 分类

| 字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| id | string | 必填非空 | 分类ID，正整数字符串 |
| name | string | 必填非空 | 分类名称，1～64字符且非空白 |
| iconUrl | string | 必填可空 | 分类图标URL，最长2048字符 |
| sortOrder | integer | 必填非空 | 非负排序值，值小优先，同值按ID升序 |
| enabled | boolean | 必填非空 | 分类是否对App有效；停用不改历史引用 |
| createdAt | string(date-time) | 必填非空 | UTC创建时间 |
| updatedAt | string(date-time) | 必填非空 | UTC更新时间，编辑并发标记 |

### 2.2 ProductSummary 商品列表行

| 字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| id | string | 必填非空 | 商品ID，正整数字符串 |
| categoryId | string | 必填非空 | 所属分类ID，正整数字符串 |
| categoryName | string | 必填非空 | 当前分类名称，不是成交快照 |
| name | string | 必填非空 | 商品名称，1～160字符且非空白 |
| coverImageUrl | string | 必填可空 | 单张主图URL，最长2048字符；草稿/下架可无图 |
| description | string | 必填可空 | 纯文本说明，最长20000字符，前端按文本渲染 |
| status | string | 必填非空 | `draft/active/inactive` |
| sortOrder | integer | 必填非空 | 非负排序值，值小优先，同值按ID升序 |
| createdAt | string(date-time) | 必填非空 | UTC创建时间 |
| updatedAt | string(date-time) | 必填非空 | UTC更新时间，商品资料/状态编辑并发标记 |

### 2.3 Variant 规格及只读库存

| 字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| id | string | 必填非空 | 规格ID，正整数字符串 |
| productId | string | 必填非空 | 所属商品ID，正整数字符串 |
| name | string | 必填非空 | 规格名，1～120字符且非空白 |
| priceCents | integer | 必填非空 | 单买价，1～2147483647分 |
| groupPriceCents | integer | 必填可空 | 拼单价，存在时为正整数且不高于单买价；null随团使用单买价 |
| enabled | boolean | 必填非空 | 规格是否启用 |
| onHandQuantity | integer | 必填非空 | 当前实存，只读、非负整数 |
| reservedQuantity | integer | 必填非空 | 当前占用，只读、非负且不大于实存 |
| availableQuantity | integer | 必填非空 | 可售=实存−占用，只读、非负整数 |
| createdAt | string(date-time) | 必填非空 | UTC创建时间 |
| updatedAt | string(date-time) | 必填非空 | UTC更新时间，规格编辑并发标记；库存也可能更新此值 |

### 2.4 ProductDetail 商品详情

包含§2.2 `ProductSummary` 的全部10个字段，名称、类型、必填/可空和用途逐项完全相同，并附以下字段；响应为扁平对象，不嵌套 `product`。

| 字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| defaultVariantId | string | 必填可空 | ID最小的启用规格ID，无启用规格时null，库存0不切换 |
| variants | Variant[] | 必填非空 | §2.3全部字段；含启用和停用规格，按ID升序；可为空数组 |
| allowedActions | string[] | 必填非空 | 状态层面动作提示；active为`update/deactivate/createVariant`，其他为`update/activate/createVariant`；仍需相应权限和执行时业务校验，不承诺activate一定通过资料检查 |

规格的独立新增/编辑/启停不推进商品 `updatedAt`，其成功后客户端重新读取详情以刷新全部规格及默认规格。

### 2.5 AdminPage<T> 经营分页

| 字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| list | T[] | 必填非空 | 当前页行；正常空结果为空数组 |
| pagination | object | 必填非空 | 分页信息 |
| pagination.page | integer | 必填非空 | 当前页，从1起 |
| pagination.pageSize | integer | 必填非空 | 每页数量1～50，默认20 |
| pagination.total | integer(int64) | 必填非空 | 符合条件的总行数，非负 |
| pagination.totalPages | integer | 必填非空 | 总页数，空结果为0 |

## 3. C01 GET /categories

权限 `catalog:category:read`。无请求体；包含停用分类，按排序、ID升序。响应为§2.5 `AdminPage<Category>`，每行完整使用§2.1。

| 请求字段 | 位置/类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| name | query string | 可省略 | 分类名称包含匹配，最多160字符；空白视为无筛选 |
| enabled | query boolean | 可省略 | `true/false`，省略同时返回启停项 |
| page | query integer | 可省略 | 默认1，范围1～2147483647 |
| pageSize | query integer | 可省略 | 默认20，范围1～50 |

查询无写入和成功变更审计，无重复副作用。

## 4. C02 POST /categories

权限 `catalog:category:create`。JSON请求如下；成功201，响应完整使用§2.1 `Category`。审计 `catalog.category.create`，对象 `category`。

| 字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| name | string | 必填非空 | 分类名，1～64字符且非空白 |
| iconUrl | string | 可省略/可空 | 图标URL，遵循§1图片规则 |
| sortOrder | integer | 必填非空 | 非负32位整数 |
| enabled | boolean | 必填非空 | 初始启用状态 |

名称不作为唯一键或去重证据，重复请求可产生另一分类。

## 5. C03 PATCH /categories/{id}

权限 `catalog:category:update`。路径 `id` 为必填非空正整数字符串，表示分类ID。响应完整使用§2.1 `Category`。审计 `catalog.category.update`，对象 `category`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| name | string | 必填非空 | 分类名，1～64字符且非空白 |
| iconUrl | string | 可省略/可空 | 新图标URL；省略/null清除 |
| sortOrder | integer | 必填非空 | 非负32位排序值 |
| enabled | boolean | 必填非空 | 目标启停状态 |
| expectedUpdatedAt | string(date-time) | 必填非空 | 上次读取分类的UTC更新时间，原样回传 |

锁分类及关联规格后比较版本并写入。停用使该分类及其商品不供App新购买，已有成交快照不受影响。不自动改每个商品的上架状态。重复资料请求按§1.2处理。

## 6. P01 GET /products

权限 `catalog:product:read`。无请求体；包含草稿和下架项，按排序、ID升序。响应为§2.5 `AdminPage<ProductSummary>`，每行完整使用§2.2。只读无变更审计。

| 请求字段 | 位置/类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| name | query string | 可省略 | 商品名称包含匹配，最多160字符；空白不筛选 |
| categoryId | query string | 可省略 | 分类ID，正整数字符串 |
| status | query string | 可省略 | `draft/active/inactive`；省略不筛选状态 |
| page | query integer | 可省略 | 默认1，范围1～2147483647 |
| pageSize | query integer | 可省略 | 默认20，范围1～50 |

## 7. P02 GET /products/{id}

权限 `catalog:product:read`。路径 `id` 为必填非空正整数字符串，表示商品ID。无请求体/其他查询字段。响应完整使用§2.4 `ProductDetail`，所有规格完整使用§2.3。商品不存在返回180001；草稿和下架均可读取。只读无变更审计。

## 8. P03 POST /products

权限 `catalog:product:create`。成功201，响应完整使用§2.4 `ProductDetail`。审计 `catalog.product.create`，对象 `product`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| categoryId | string | 必填非空 | 已存在分类的ID，正整数字符串；草稿允许选停用分类 |
| name | string | 必填非空 | 商品名称，1～160字符且非空白 |
| coverImageUrl | string | 可省略/可空 | 单张主图URL，遵循§1图片规则 |
| description | string | 可省略/可空 | 纯文本描述，最多20000字符 |
| sortOrder | integer | 必填非空 | 非负32位排序值 |
| variants | object[] | 可省略/可空 | 0～50项初始规格，每项不可null；字段见下表 |
| variants[].name | string | 必填非空 | 规格名，1～120字符且非空白 |
| variants[].priceCents | integer | 必填非空 | 单买价，1～2147483647分 |
| variants[].groupPriceCents | integer | 可省略/可空 | 正整数分，不高于单买价；null使用单买价 |
| variants[].enabled | boolean | 必填非空 | 初始规格启用状态 |

无 `status`、库存或操作者字段。状态固定draft，所有初始规格实存和占用固定0。商品、初始规格及审计同事务；任一规格失败全部回滚。无请求去重键，超时先查询核对。

## 9. P04 PATCH /products/{id}

权限 `catalog:product:update`。路径 `id` 为必填非空正整数字符串，表示商品ID。响应完整使用§2.4 `ProductDetail`。审计 `catalog.product.update`，对象 `product`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| categoryId | string | 必填非空 | 目标分类ID，已存在的正整数字符串 |
| name | string | 必填非空 | 商品名，1～160字符且非空白 |
| coverImageUrl | string | 可省略/可空 | 单主图URL；省略/null清除；上架商品须有效 |
| description | string | 可省略/可空 | 纯文本说明，最多20000字符；省略/null清除 |
| sortOrder | integer | 必填非空 | 非负32位排序值 |
| expectedUpdatedAt | string(date-time) | 必填非空 | 上次读取商品的UTC更新时间，原样回传 |

不接受规格数组、库存、状态、成交价格或收货快照。比较版本后修改资料；已上架商品仍须满足启用目标分类、有效主图和至少一个合法启用规格。编辑不改商品状态。旧版本重复请求冲突。

## 10. P05 PUT /products/{id}/status

权限 `catalog:product:status`。路径 `id` 为必填非空正整数字符串，表示商品ID。响应完整使用§2.4 `ProductDetail`。审计 `catalog.product.status`，对象 `product`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| status | string | 必填非空 | 仅`active/inactive`；不允许写draft |
| expectedUpdatedAt | string(date-time) | 必填非空 | 上次读取商品的UTC更新时间，原样回传 |

从draft/inactive上架须启用分类、有效主图和至少一个合法启用规格。启用规格单买价须正整数分，拼单价存在时大于0且不高于单买价；0可售库存允许上架并在App显示售罄。下架不删除商品、不改历史履约。重复目标/版本遵循§1.2。

## 11. V01 POST /products/{productId}/variants

权限 `catalog:variant:create`。路径 `productId` 为必填非空正整数字符串，表示已存在商品。成功201，响应完整使用§2.3 `Variant`。审计 `catalog.variant.create`，对象 `variant`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| name | string | 必填非空 | 规格名，1～120字符且非空白 |
| priceCents | integer | 必填非空 | 单买价，1～2147483647分 |
| groupPriceCents | integer | 可省略/可空 | 正整数分，且不高于单买价；null随团使用单买价 |
| enabled | boolean | 必填非空 | 初始启用状态 |

任意现有商品状态均可新增。实存/占用固定0，独立补货；不接受库存。无请求去重键，重复可创建另一规格，超时先查询。

## 12. V02 PATCH /variants/{id}

权限 `catalog:variant:update`。路径 `id` 为必填非空正整数字符串，表示规格ID。响应完整使用§2.3 `Variant`。审计 `catalog.variant.update`，对象 `variant`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| name | string | 必填非空 | 规格名，1～120字符且非空白 |
| priceCents | integer | 必填非空 | 单买价，1～2147483647分 |
| groupPriceCents | integer | 可省略/可空 | 正整数分且不高于单买价；省略/null清除 |
| expectedUpdatedAt | string(date-time) | 必填非空 | 上次读取规格的UTC更新时间，原样回传 |

不接受启用状态及任何库存字段。锁规格后比较版本；资料SQL不触碰库存列。当前价格变化由既有App报价/建单机制要求客户重新确认，历史成交单价保持原快照。旧版本重复请求冲突。

## 13. V03 PUT /variants/{id}/enabled

权限 `catalog:variant:status`。路径 `id` 为必填非空正整数字符串，表示规格ID。响应完整使用§2.3 `Variant`。审计 `catalog.variant.enabled`，对象 `variant`。

| JSON字段 | 类型 | 必填/可空 | 中文用途与约束 |
|---|---|---|---|
| enabled | boolean | 必填非空 | 目标启停状态 |
| expectedUpdatedAt | string(date-time) | 必填非空 | 上次读取规格的UTC更新时间，原样回传 |

停用不物理删除，不改历史成交和当前库存；允许停用最后一个启用规格，此时商品即使记录为active也不再对App有效，不自动修改商品状态。目标已达到且版本未变化时返回当前规格，版本已变化仍冲突。启用不等于商品已上架，App同时校验商品、分类和规格。

## 14. 验证范围

`CatalogManagementServiceTest` 覆盖零库存上架、默认规格、分类/主图/启用规格检查、资料更新保留库存、过期版本冲突、新规格零库存和价格约束。`AdminCatalogControllerTest` 覆盖无编译参数名时的HTTP绑定、只读店员直接调用全部写入口被拒绝、匿名访问、未知库存字段及严格JSON类型。

`CatalogManagementMySqlTest` 通过显式可丢弃的localhost MySQL8.4测试实例，为每个用例创建随机隔离schema，覆盖分类停用等待订单规格锁、同一版本并发资料保存只成功一次、库存竞争后资料保存冲突且不覆余额。没有隔离连接参数时跳过，不访问业务库。

H2用于快速SQL/业务回归，测试会话显式UTC以匹配生产持久化时间约定，不能代替隔离MySQL8.4并发锁、库存/订单竞争和真实上传内容验证；实际执行结果由本批验收记录报告。不连接现有业务库，不代表部署或渠道上线。
