# 数据库初始化与更新

当前后端维护两份完整初始化 SQL，已有库的增量更新脚本统一放在仓库 `deploy/updates/`，适用于 MySQL 8.4、InnoDB、utf8mb4。库名统一为 `dorm_pocket`，不同环境通过连接实例与凭据区分。

| 文件 | 内容 |
|---|---|
| [schema.sql](schema.sql) | 创建数据库与全部26张表，包含完整字段、索引、外键和CHECK约束；不插入数据 |
| [seed.sql](seed.sql) | 初始管理员、5个角色、页面/按钮权限、店铺及商品样例；不创建业务表 |
| [deploy/updates/](../../deploy/updates/) | 已有库需要执行的增量 SQL，按日期、序号命名并依次执行 |

新增表、修改字段或索引时，同时更新 `schema.sql` 中的完整定义，并在 `deploy/updates/` 新增本次变更脚本；涉及基础数据时同步维护 `seed.sql`。不引入 SQL 拼接生成器或 Flyway，服务启动不自动执行 SQL。

## 执行顺序

1. 在 Navicat、DataGrip 或 MySQL 客户端连接目标 MySQL 实例，完整执行 `schema.sql`。
2. 在同一实例完整执行 `seed.sql`。两份文件均包含 `USE dorm_pocket`，执行前核对连接实例。
3. 在所选 dev/test/prod YAML 配置数据库连接后启动后端。默认 dev，不需要额外数据库迁移开关。

`schema.sql` 用于首次初始化，不删除或覆盖已有表；已有同名表时会报错停止。已有库只执行尚未应用的增量脚本，不重跑完整 `schema.sql`；新库使用最新完整结构后，不再执行已包含的历史增量脚本。本次开发未连接业务库。

`seed.sql` 整体使用一个事务，首先锁定单店配置行以串行化并发导入。客户端须遇错停止、执行 `ROLLBACK` 并关闭连接，不要在其他业务事务内运行；余额、初始库存流水及其余种子一起提交或回滚。

## 已有库增量更新

- 文件名采用 `YYYY-MM-DD-序号-说明.sql`，同一天的序号使用两位数字，如 `2026-12-23-01-add-cart.sql`。
- 每份脚本只放本次需要执行的变更；按文件名顺序执行本环境尚未应用的脚本，每份仅执行一次，并在发布记录中记下已执行文件名。
- 已执行的脚本保留不改，后续调整新增脚本。完整结构仍同步维护在 `schema.sql`。
- 增量脚本只维护在 `deploy/updates/`，随部署文件上传服务器；当前流水线不上传或自动执行 SQL，服务器先更新数据库，再批准依赖新结构的程序上线。

| 脚本 | 适用条件 | 内容 |
|---|---|---|
| [2026-12-23-01-add-cart.sql](../../deploy/updates/2026-12-23-01-add-cart.sql) | 已初始化旧版数据库，已有 `customers`、`product_variants`，尚未创建两张购物袋表 | 创建 `customer_carts`、`cart_items`，不写入购物袋数据 |

执行命令文档统一放在 `deploy/commands/`，与对应增量 SQL 使用相同日期、序号和用途命名。本次命令见 [购物袋上线执行命令](../../deploy/commands/2026-12-23-01-add-cart.md)，通用规则见 [部署步骤](../../deploy/部署步骤.md#14-更新已有数据库)。

## 初始数据

- 后管角色：`super_admin`、`admin`、`user`、`operations_manager`、`clerk`。经营角色不自动绑定现存工作人员。
- 默认管理员：用户名 `admin`，初始密码 `Dorm@123456`，关联 `super_admin`。SQL 只保存预生成的 Argon2id 哈希，登录和新增后台账号继续校验/保存哈希。
- 页面和按钮：原系统/AI菜单及实际实现的经营页面，对应当前 Controller 权限。经营管理员拥有经营和图片上传权限；店员只有商品/库存只读与订单履约权限。
- App 样例：1条店铺配置、5分类、2商品、4规格和4条首次入库流水。不会创建客户、地址、购物袋、拼单、订单、支付、退款或配送记录；审计初始为空。

重复执行种子只补缺失记录，保留已有管理员密码与状态、角色定义、菜单修改、人员关系、已撤销权限，以及商品资料、价格、实存、占用和历史流水。默认角色授权只在该角色首次创建时添加，默认管理员关联也只在该账号首次创建时添加。新增规格才写首次入库流水，不能通过重导为既有规格补货。

样例固定ID为分类10001～10005、商品20001～20002、规格30001～30004；首次向已有数据的库导入前须确认这些ID未被其他业务占用，脚本不按名称合并数据。

商品图片来自 App 随包 `/static/home/sea-salt-chips.png` 与 `/static/home/cocoa-cookies.png`。H5由App站点提供，iOS/Android使用随包资源；Java不托管这些图片。上线时应改为实际商品图片地址。

样例配送费100分、满2000分免配送、预计15～30分钟、支付时限15分钟、拼单2～6人且开放30分钟，以及样例价格/库存均只供联调，正式值由经营方确认。店铺全天开放，没有营业开关或楼栋白名单；客服、协议、隐私政策和注销指引需要正式有效内容。

当前支付为占位渠道，不发生真实扣款；`canOrder=true` 仅表示店铺配置与当前端支付选项齐备，不代表真实渠道已开通。真实短信、支付和退款另行接入。

## 结构范围与验证

后管6表：`users`、`roles`、`menus`、`user_roles`、`role_menus`、`user_oauth_accounts`。

App19表：`customers`、`customer_sessions`、`shop_settings`、`customer_addresses`、`categories`、`products`、`product_variants`、`customer_carts`、`cart_items`、`stock_movements`、`shopping_groups`、`shopping_group_members`、`shopping_group_items`、`orders`、`order_items`、`payments`、`refund_requests`、`refund_transactions`、`deliveries`。

另有经营审计表 `operation_logs`，合计26表。`payments.funding_source` 与 `refund_transactions.initiated_by` 直接包含在建表中，不另执行加列脚本。

自动化测试使用随机隔离库读取同一份 `schema.sql`，需要初始数据的用例再执行 `seed.sql`；测试仅替换数据库选择，验证实际 SQL、登录/RBAC、重跑保留、并发及失败回滚。测试连接与环境约束见 [App运行说明](../docs/app-api.md)。

购物袋增量脚本验证（2026-12-23）：在独立临时MySQL 8.0.28实例的新建测试库中先导入旧24表结构，再执行 `deploy/updates/2026-12-23-01-add-cart.sql`，成功创建customer_carts和cart_items，共26表。两表定义与完整schema.sql一致；没有连接或升级业务库，目标MySQL 8.4本次未验证。
