# 寝口袋数据库初始化

适用工程：`admin-backend`，MySQL 8.4、InnoDB、utf8mb4。开发、测试、生产的库名均为 `dorm_pocket`，通过数据库实例和连接凭据区分。

## 文件与内容

| 文件 | 内容 | 使用时机 |
|---|---|---|
| [init.sql](init.sql) | 建库、后管6表、App17表、后管基础数据、默认管理员及App联调示例目录 | 新建空库，手工完整导入 |
| [00_database.sql](00_database.sql) | 创建并选择 dorm_pocket，设置会话UTC | 分步初始化时先执行 |
| [01_admin_schema.sql](01_admin_schema.sql) | 后管6表及字段说明、索引、外键 | 尚无后管表时执行一次 |
| [02_admin_seed.sql](02_admin_seed.sql) | 角色、菜单、按钮权限、角色授权、管理员与密码哈希 | 后管空表初始化时执行一次 |
| [03_app_seed.sql](03_app_seed.sql) | 示例店铺、5分类、2商品、4规格及首次入库流水 | App17表就绪后执行；可单独重复执行 |
| [04_verify.sql](04_verify.sql) | 只读核对表、菜单、关联、授权、管理员、商品和库存流水余额 | 导入后或排查时可重复执行 |
| [build-init.mjs](build-init.mjs) | 从源文件生成/校验完整SQL | SQL源文件修改后执行 |
| [App V1](../src/main/resources/db/dorm-migration/V1__app_business.sql) | App业务表的唯一源文件 | 手工包由此生成，或由Flyway执行 |

后管表：`users`、`roles`、`menus`、`user_roles`、`role_menus`、`user_oauth_accounts`。保留当前模板物理列 `menus.buttonPermission`，与已有Entity/Mapper一致。

App表：`customers`、`customer_sessions`、`shop_settings`、`customer_addresses`、`categories`、`products`、`product_variants`、`stock_movements`、`shopping_groups`、`shopping_group_members`、`shopping_group_items`、`orders`、`order_items`、`payments`、`refund_requests`、`refund_transactions`、`deliveries`。共23张业务/系统表；Flyway路线额外有1张历史表。

## 后管基础数据

| 数据 | 初始内容 |
|---|---|
| 角色 | super_admin 超级管理员、admin 管理员、user 普通用户 |
| 系统菜单 | 首页、系统管理、用户管理、角色管理、菜单管理、系统工具、表单构建 |
| AI菜单 | AI目录、知识库问答、知识库检索评测、页面生成 |
| 按钮权限 | 用户查询/新增/修改/删除/导出，角色与菜单查询/新增/修改/删除，公开文件管理 |
| 超级管理员、管理员授权 | 当前25条菜单/按钮全部授权；超级管理员仍遵循现有代码的全部权限规则 |
| 普通用户授权 | 首页、AI目录、知识库问答、页面生成，共4条；不授予系统管理、评测菜单、公开文件写权限 |
| 初始管理员 | 用户名 `admin`，密码 `Dorm@123456`；SQL中仅保存Argon2id哈希，关联super_admin角色 |

不导入模板的真实账号、手机号、第三方绑定或历史数据。`user` 是后管普通角色，与App的 `customers` 不是同一种用户。尚未实现的经营端商品/订单管理不生成空菜单。AI的会话、向量库与评测内容由Python服务维护，原PostgreSQL/Alembic不并入这份MySQL脚本。

## 路线一：空库完整手工导入

1. 连接目标MySQL实例，在Navicat、DataGrip或MySQL客户端执行完整 [init.sql](init.sql)。它已包含建库、`USE dorm_pocket`、后管及App示例数据，不需要再逐个执行00/01/02/03或App V1。
2. 导入时已创建默认管理员和App示例目录，直接执行 [04_verify.sql](04_verify.sql)。预期23张表、3个角色、25条菜单/按钮、54条角色菜单关系、1个管理员及1条用户角色关系；另有1条店铺配置、5个分类、2个商品、4个规格及4条首次入库流水。孤儿关联与库存核对违规计数均为0。
3. 在对应dev/test/prod的YAML填写数据源，默认dev；生产激活prod，无需叠加dorm。保持 `spring.flyway.enabled: false`（默认值）。

这条路线没有Flyway历史，不能随后直接开启V1迁移，否则会因表已存在失败。以后转用Flyway时，先在确认结构与V1一致的前提下，通过Flyway工具将当前版本显式 `baseline` 为 `1`，然后只执行V2及后续迁移；不要手写/伪造历史表。需要从第一天由Flyway管理App结构时，选择路线二。

完整包与01/02只用于首次初始化，遇到已有同名表/角色会报错停止，不删除、覆盖或重置已有内容。只有03可在其首次导入后的库中单独重导。数据库工具须遇错停止；失败后回滚当前事务并关闭该会话，修复原因后再处理，不把完整包当作可反复执行的补丁。

## 路线二：后管手工初始化，App交给Flyway

1. 在同一目标连接依次执行00、01、02，02已包含默认管理员及密码哈希。此时不要导入 `init.sql` 或手工执行App V1。
2. 在所选环境YAML配置 `spring.flyway.enabled: true` 后启动后端，Flyway沿用 `dorm_schema_history`、`baseline-version=0`，在已有后管表的库中登记基线并执行App V1。
3. App V1成功后，在同一目标库单独执行 [03_app_seed.sql](03_app_seed.sql)，再执行04核对。03不是Flyway迁移，不在启动时自动执行。预期23张表加1张Flyway历史表及上述App示例目录；后续可保持Flyway开启，按新迁移版本演进。已有后管库不执行00/01/02覆盖初始化，先确认6表结构及当前授权，再按实际差异编写增量迁移。

两条路线共用未修改的App V1，没有第二份独立维护的App建表结构。

## 默认管理员

- 用户名：`admin`
- 密码：`Dorm@123456`
- 角色：`super_admin`（超级管理员）

直接导入完整init.sql，或分步执行02_admin_seed.sql，即会创建该账号及角色关系；无需生成密码、填写会话变量或运行额外工具。数据库users.password保存预先生成的Argon2id哈希，后管登录及后续新增用户继续使用Argon2id校验/存储。

登录接口为 `POST /v1/auth/login`，请求正文：

```json
{"username":"admin","password":"Dorm@123456"}
```

## App商品与经营配置

完整初始化包含03的联调样例，完全依据新17表，不读取旧后端表或接口。5个分类为膨化零食、饼干糕点、坚果炒货、糖果巧克力、饮料冲调；后3类暂为空。2个商品为海盐薯片、可可曲奇，各有单袋/双袋2个规格。价格为整数分，规格初始实存依次80、40、60、30，占用均为0；每个规格都有同事务写入的1条`restock`流水，不伪造客户、地址、团、订单、支付、退款或配送数据。

商品及前2类图片使用App随包资源 `/static/home/sea-salt-chips.png` 与 `/static/home/cocoa-cookies.png`。H5由App前端站点提供，iOS/Android从随包静态目录加载；Java不托管这些图片。其余分类`icon_url=NULL`，页面使用分类首字兜底。替换实际商品时应一起更换图片，不能将这些地址当作独立图片CDN。

店铺样例为配送费100分、满2000分免配送、预计15～30分钟、支付时限15分钟、拼单2～6人且开放30分钟；这些数值及商品价格/库存只用于本地联调，不确认正式经营规则。上线前由经营方核实并替换。客服、用户协议、隐私政策和注销指引暂为NULL，须填写正式有效内容后再开放相关能力。店铺全天开放，没有营业开关或楼栋白名单。短信和支付仍依赖真实渠道适配；导入样例不会开通支付，默认支付适配器下`/v1/app/shop`仍返回`canOrder=false`。

03使用固定ID：分类10001～10005、商品20001～20002、规格30001～30004。首次执行仅用于新App库，须先确认这些ID没有其他含义的数据；脚本以ID识别原样例，不按已改过的名称合并数据。首次执行后可以单独重导：已有配置、分类、商品及规格的名称、价格、开关、顺序、时间和库存全部保留，已有流水不改不补；只创建缺失ID，并为本次新建的规格写首次入库。已售罄或有订单占用的规格不会重新补满。商品/规格采用停用方式退出经营，不要物理删除样例ID后用重导代替库存调整。

03在一个事务中执行，先通过单店行排他锁串行化并发重导，新规格插入时持有规格锁，余额与流水一起提交；入库流水失败时整笔回滚。客户端必须遇错停止、回滚并关闭连接，不要在其他业务事务内运行。后续真实补货、盘点、占用、释放和实扣仍由库存领域按锁及流水规范执行，不通过重导修改库存。

## 维护与验证

```powershell
# admin-backend目录；生成完整包或检查它与源文件一致。
node sql/build-init.mjs
node sql/build-init.mjs --check

# JDK21；真实MySQL使用隔离实例，环境变量规则见App运行说明。
mvn -ntp "-Dtest=DatabaseInitializationMySqlTest,AdminPasswordLoginTest" test
```

真实测试覆盖完整导入及Flyway后单独导入03、管理员登录与普通用户权限边界、菜单组件存在性、账户/角色/OAuth关联约束、默认管理员直接登录、重复导入不重置密码、商品目录及详情可读、支付未开通时不可下单、库存余额/流水一致、重导保留经营改动与已占用库存、并发重导及流水失败整笔回滚。更多环境配置见 [App运行说明](../docs/app-api.md) 和 [后端README](../README.md)。
