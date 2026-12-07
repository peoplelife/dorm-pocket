# 手动初始化基础商品

[seed_basic_catalog.sql](./seed_basic_catalog.sql) 用于没有经营页面时初始化开发/联调商品。先启动后端完成 Flyway V1～V6，再在 Navicat 等客户端连接目标 MySQL 实例，用 **运行 SQL 文件 / 完整执行脚本** 导入；库名为 `dorm_pocket`，脚本包含 `DELIMITER` 和临时存储过程，不能只选中其中几条 INSERT 执行。

脚本新增 5 个分类、10 个商品、14 个规格，覆盖多规格、有/无拼单价的商品。价格全部使用整数分，例如 `690` 表示 6.90 元；初始库存为每规格 30～60 件的联调数量，可在导入前修改数据段。分类图标和商品封面使用 `placehold.co` 的 HTTPS 文字占位图，需要网络访问；可在首次导入前替换成自己的图片地址。通过后续经营 API 修改图片时，还须配置该图片域名的 `DORMPOCKET_CATALOG_IMAGE_HOSTS` 白名单。

导入需要业务表 SELECT/INSERT，以及创建临时表、创建/执行/删除临时辅助存储过程的权限。过程以调用者权限运行，不需要创建用户或填入经营账号。所有业务插入在同一事务中，失败会回滚；辅助过程及临时表在成功后清理。如客户端在报错后停止执行，可修正原因后重新完整运行脚本。只应单连接串行导入，不与其他商品写操作同时运行。

首次导入空商品库应返回 `created_sku_count=14`、`skipped_sku_count=0`；再次执行应为 `0`、`14`。依据 `DP-BASE-` 前缀的唯一 `sku_code` 判断已有规格，不覆盖已有数据或再次增加库存。相同名称的分类、相同分类下相同名称的商品会复用最小 ID；若这些记录已停用，脚本保留其停用状态。不要把该脚本当成价格、补货、重新上架或改图脚本；删除/修改种子编码后不再具有同样的去重语义。

导入后可以刷新用户端，或调用 `GET /api/v1/categories`、`GET /api/v1/products`、`GET /api/v1/products/{productId}` 检查；已有记录停用时按实际状态显示。初始库存会同时生成 `inventory_movements` 的 `restock` 流水，不会伪造订单或支付结果。本脚本不属于 Flyway 迁移，不会随服务启动自动执行。

如果还要联调选地址和下单，需要在数据库中配置服务楼栋和营业。以下是独立的可选示例，按实际楼栋、配送点和试营业时间改好后再执行：

```sql
USE dorm_pocket;

-- 服务位置：重复执行不重复新增，不重新启用已有停用记录。
INSERT INTO service_locations (building_name, delivery_point, is_active, sort_order)
SELECT '示例宿舍 1 栋', '一楼门厅', 1, 10
WHERE NOT EXISTS (
    SELECT 1 FROM service_locations
    WHERE building_name = '示例宿舍 1 栋' AND delivery_point = '一楼门厅'
);

-- 仅供联调：每天 18:00～23:30 营业，北京时间。
-- 只修改营业开关和时段，配送费、拼单人数等沿用你已有配置。
UPDATE store_settings
SET is_open = 1,
    business_hours = JSON_ARRAY(
        JSON_OBJECT('weekday', 1, 'start', '18:00', 'end', '23:30'),
        JSON_OBJECT('weekday', 2, 'start', '18:00', 'end', '23:30'),
        JSON_OBJECT('weekday', 3, 'start', '18:00', 'end', '23:30'),
        JSON_OBJECT('weekday', 4, 'start', '18:00', 'end', '23:30'),
        JSON_OBJECT('weekday', 5, 'start', '18:00', 'end', '23:30'),
        JSON_OBJECT('weekday', 6, 'start', '18:00', 'end', '23:30'),
        JSON_OBJECT('weekday', 7, 'start', '18:00', 'end', '23:30')
    ),
    updated_at = UTC_TIMESTAMP(6)
WHERE id = 1;
```

设置后，用户自行添加收货地址。营业时段之外仍显示停业；当前后端尚未实现支付和履约，下单只会进入待付款，支持取消，不能完成收款。

已在独立临时 MySQL 8.0.28 实例上执行 V1～V6 后验证：首次导入数量正确；重复导入跳过全部规格并保留已改价格、已消耗/占用库存及停用状态；末条规格库存非法时整批回滚；营业、位置、账号和订单不变；成功后辅助过程被清理。未连接已有业务数据库，目标 MySQL 8.4 LTS 尚未实测。
