# 数据库初始化

当前后端只维护两份初始化 SQL，适用于 MySQL 8.4、InnoDB、utf8mb4。库名统一为 `dorm_pocket`，不同环境通过连接实例与凭据区分。

| 文件 | 内容 |
|---|---|
| [schema.sql](schema.sql) | 创建数据库与全部24张表，包含完整字段、索引、外键和CHECK约束；不插入数据 |
| [seed.sql](seed.sql) | 初始管理员、5个角色、页面/按钮权限、店铺及商品样例；不创建业务表 |

不再维护拆分 SQL、拼接生成器或 Flyway 迁移副本，结构和种子直接在这两个文件中修改。服务启动不自动建库、建表或导入种子。

## 执行顺序

1. 在 Navicat、DataGrip 或 MySQL 客户端连接目标 MySQL 实例，完整执行 `schema.sql`。
2. 在同一实例完整执行 `seed.sql`。两份文件均包含 `USE dorm_pocket`，执行前核对连接实例。
3. 在所选 dev/test/prod YAML 配置数据库连接后启动后端。默认 dev，不需要额外数据库迁移开关。

`schema.sql` 用于首次初始化，不删除或覆盖已有表；已有同名表时会报错停止。它不是既有库的增量升级脚本。本次文件整理不会连接或修改现有业务库。

`seed.sql` 整体使用一个事务，首先锁定单店配置行以串行化并发导入。客户端须遇错停止、执行 `ROLLBACK` 并关闭连接，不要在其他业务事务内运行；余额、初始库存流水及其余种子一起提交或回滚。

## 初始数据

- 后管角色：`super_admin`、`admin`、`user`、`operations_manager`、`clerk`。经营角色不自动绑定现存工作人员。
- 默认管理员：用户名 `admin`，初始密码 `Dorm@123456`，关联 `super_admin`。SQL 只保存预生成的 Argon2id 哈希，登录和新增后台账号继续校验/保存哈希。
- 页面和按钮：原系统/AI菜单及实际实现的经营页面，对应当前 Controller 权限。经营管理员拥有经营和图片上传权限；店员只有商品/库存只读与订单履约权限。
- App 样例：1条店铺配置、5分类、2商品、4规格和4条首次入库流水。不会创建客户、地址、拼单、订单、支付、退款或配送记录；审计初始为空。

重复执行种子只补缺失记录，保留已有管理员密码与状态、角色定义、菜单修改、人员关系、已撤销权限，以及商品资料、价格、实存、占用和历史流水。默认角色授权只在该角色首次创建时添加，默认管理员关联也只在该账号首次创建时添加。新增规格才写首次入库流水，不能通过重导为既有规格补货。

样例固定ID为分类10001～10005、商品20001～20002、规格30001～30004；首次向已有数据的库导入前须确认这些ID未被其他业务占用，脚本不按名称合并数据。

商品图片来自 App 随包 `/static/home/sea-salt-chips.png` 与 `/static/home/cocoa-cookies.png`。H5由App站点提供，iOS/Android使用随包资源；Java不托管这些图片。上线时应改为实际商品图片地址。

样例配送费100分、满2000分免配送、预计15～30分钟、支付时限15分钟、拼单2～6人且开放30分钟，以及样例价格/库存均只供联调，正式值由经营方确认。店铺全天开放，没有营业开关或楼栋白名单；客服、协议、隐私政策和注销指引需要正式有效内容。

当前支付为占位渠道，不发生真实扣款；`canOrder=true` 仅表示店铺配置与当前端支付选项齐备，不代表真实渠道已开通。真实短信、支付和退款另行接入。

## 结构范围与验证

后管6表：`users`、`roles`、`menus`、`user_roles`、`role_menus`、`user_oauth_accounts`。

App17表：`customers`、`customer_sessions`、`shop_settings`、`customer_addresses`、`categories`、`products`、`product_variants`、`stock_movements`、`shopping_groups`、`shopping_group_members`、`shopping_group_items`、`orders`、`order_items`、`payments`、`refund_requests`、`refund_transactions`、`deliveries`。

另有经营审计表 `operation_logs`，合计24表。`payments.funding_source` 与 `refund_transactions.initiated_by` 直接包含在建表中，不另执行加列脚本。

自动化测试使用随机隔离库读取同一份 `schema.sql`，需要初始数据的用例再执行 `seed.sql`；测试仅替换数据库选择，验证实际 SQL、登录/RBAC、重跑保留、并发及失败回滚。测试连接与环境约束见 [App运行说明](../docs/app-api.md)。
