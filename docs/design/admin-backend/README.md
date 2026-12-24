# 经营后台接口与页面实现

依据[后台需求规格说明书](../../../寝口袋_后台管理需求规格说明书.md)，在现有`admin/`、`admin-backend/`内开发。经营接口固定`/v1/admin`，复用后台JWT/RBAC；系统和App公开契约保持兼容。页面按实际完成的模块登记菜单，不以菜单存在证明库已升级或已上线。

实际交付范围、验证证据、初始化前置和未执行项见[P0开发交付记录](delivery-report.md)。

经营页面的新增、编辑和详情由列表 BaseTable 的独立模式和 schema 配置，在当前列表的右侧抽屉中完成；关联记录和交易命令复用同一 TableEditor，不再单独实现 detail/edit 抽屉组件或返回整套编辑器配置的业务 hook。状态、读取和提交直接放在页面 setup，接入公共组件生命周期；详情字段及分区通过纯 schema 与显式 detailRender 配置。筛选、表格列、编辑和详情字段按模板分别维护在 search-schema、table-schema、edit-schema、detail-schema 文件中，公共组件不依赖经营规则，具体约定见[后台前端说明](../../../admin/docs/management.md)。

| 模块 | 详细字段契约/设计 | 页面组件 |
|---|---|---|
| 分类、商品和规格 | [catalog-api.md](catalog-api.md) | `/catalog/categories/index`、`/catalog/products/index` |
| 店铺、库存和操作审计 | [foundation-api.md](foundation-api.md) | `/shop/settings/index`、`/inventory/variants/index`、`/inventory/movements/index`、`/operationLogs/index` |
| 订单、配送和待办 | [fulfilment-api.md](fulfilment-api.md) | `/fulfilment/orders/index`、`/fulfilment/delivery/index`、`/home/index` |
| 支付和退款 | [finance-api.md](finance-api.md) | `/payments/index`、`/refunds/index` |
| 客户和拼单 | [customer-group-api.md](customer-group-api.md) | `/customers/index`、`/groups/index` |
| 审计字段、索引和约束 | [management-data.md](management-data.md) | 只读查询，不提供修改/删除 |
| 支付/退款来源字段 | [finance-data.md](finance-data.md) | 持久资金来源与首次触发来源 |

## 统一通信与权限

后台业务失败返回HTTP200及`success=false`，成功`code=0`。分页为`list + pagination{page,pageSize,total,totalPages}`，默认20、范围1～50，页码从1开始。新API的ID是正十进制字符串、金额是整数分、时间为UTC ISO8601。JSON整数不接受小数、数字字符串或布尔值；ID正文不接受JSON数字。协议格式错误保留HTTP400；系统错误保留真实500/503。

| 数字码 | 含义 |
|---|---|
| 100001 | 参数/字段校验失败 |
| 110004 / 110005 | 无权限 / 缺少认证 |
| 180001 / 180002 / 180003 | 对象不存在 / 当前状态不允许 / 版本或余额冲突 |
| 180004 / 180005 / 180006 | 支付未决 / 库存不足 / 不可退款 |
| 180007 | 当前渠道或功能未开放 |
| 500000 / 180101 | 系统故障HTTP500 / 依赖不可用HTTP503 |

新角色`operations_manager`负责经营模块，`clerk`负责商品/库存只读及订单履约；旧`admin`、`user`授权保留。菜单、按钮和每个接口都按实时有效授权检查，不信任客户端角色。新角色不自动绑定已有账号，需超级管理员分配。具体模块权限见各契约；正式默认矩阵见需规第4章。

## 库存、审计与初始化

商品、规格资料保存不覆盖库存；新规格库存固定0。人工补货/盘点锁规格行、比较预期实存和目标实存，不能低于占用；余额、流水和成功审计同事务。目标已达到只返回“无需调整”，不证明旧命令成功。网络超时先读余额和流水，禁止自动重放旧写入。

关键经营修改和系统人员/角色/菜单修改有持久成功审计；审计写入失败会回滚对应写入。失败尝试在MVC结束及原事务结束后用独立事务记录受控类别；不复制请求正文、凭据或渠道原文。审计数据库本身不可用时保留原错误响应，并在服务端记录追踪ID供排障。

公共文件删除会检查规范化本地路径是否被分类图标、商品主图或成交明细快照引用；仍有引用时返回参数业务错误并保留文件。经营上传界面不提供自动删除旧图片的操作，替换主图不会清理历史文件。

完整初始化使用 [schema.sql](../../../admin-backend/sql/schema.sql) 和 [seed.sql](../../../admin-backend/sql/seed.sql)，执行条件见[数据库说明](../../../admin-backend/sql/README.md)。新库先建库及26张完整表（后管6表、App19表、经营审计1表，含支付/退款来源字段），再导入全部种子；重跑种子保留现有密码、授权、商品资料、库存及流水。已有库增量SQL只维护在 [deploy/updates/](../../../deploy/updates/)，对应命令放在 [deploy/commands/](../../../deploy/commands/)；购物袋两表按[本次命令文档](../../../deploy/commands/2026-12-23-01-add-cart.md)启用，不重跑完整建表脚本。当前后端不使用Flyway，应用启动和流水线不自动改表；本次开发未连接实际经营库或执行部署。

## 验证入口

后端使用JDK21执行`mvn -ntp test`；真实行锁另用隔离MySQL8.4及现有`DORM_TEST_JDBC_URL`入口。前端使用`pnpm test:unit`、`pnpm typecheck`、`pnpm build`、`pnpm test:e2e`；现有`pnpm test`仍是启动Vite test模式。浏览器接口替身用于UI边界验证，不代替真实接口/数据库联调。实际通过数量和未验证项在交付记录中列出。
