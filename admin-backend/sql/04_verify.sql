-- 只读核对，可重复执行；不展示密码/令牌或第三方绑定信息。
SELECT DATABASE() AS current_database, VERSION() AS mysql_version, @@session.time_zone AS session_time_zone;

SELECT TABLE_NAME, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA=DATABASE()
ORDER BY TABLE_NAME;

SELECT r.code,r.status,COUNT(DISTINCT rm.menu_id) AS menu_count
FROM roles r LEFT JOIN role_menus rm ON rm.role_id=r.id
GROUP BY r.id,r.code,r.status ORDER BY r.sort;

SELECT m.menu_id,m.name,m.path,m.component,m.type,m.buttonPermission
FROM menus m ORDER BY m.sort,m.id;

SELECT 'orphan_user_roles' AS check_name,COUNT(*) AS violations
FROM user_roles ur LEFT JOIN users u ON u.id=ur.user_id LEFT JOIN roles r ON r.id=ur.role_id
WHERE u.id IS NULL OR r.id IS NULL
UNION ALL
SELECT 'orphan_role_menus',COUNT(*)
FROM role_menus rm LEFT JOIN roles r ON r.id=rm.role_id LEFT JOIN menus m ON m.menu_id=rm.menu_id
WHERE r.id IS NULL OR m.id IS NULL
UNION ALL
SELECT 'orphan_menu_parents',COUNT(*)
FROM menus m LEFT JOIN menus p ON p.menu_id=m.parent_id
WHERE m.parent_id IS NOT NULL AND m.parent_id NOT IN ('','0','-1') AND p.id IS NULL;

SELECT COUNT(DISTINCT u.id) AS active_super_admin_accounts
FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id
WHERE u.status=1 AND u.deleted_at IS NULL AND r.status=1 AND r.code='super_admin';

-- 首次完整初始化预期1店铺、5分类、2商品、4规格、4条首次入库流水。
-- 后续经营数量允许变化；这些统计不代表短信/支付渠道已经开通。
SELECT (SELECT COUNT(*) FROM shop_settings) AS shop_count,
  (SELECT COUNT(*) FROM categories) AS category_count,
  (SELECT COUNT(*) FROM products) AS product_count,
  (SELECT COUNT(*) FROM product_variants) AS variant_count,
  (SELECT COUNT(*) FROM stock_movements) AS stock_movement_count;

SELECT p.id,p.name,p.status,v.id AS variant_id,v.name AS variant_name,
  v.enabled,v.price_cents,v.group_price_cents,v.on_hand_quantity,v.reserved_quantity,
  v.on_hand_quantity-v.reserved_quantity AS available_quantity
FROM products p JOIN product_variants v ON v.product_id=p.id
ORDER BY p.sort_order,p.id,v.id;

-- 下列violation计数预期全为0；历史流水不可为“修复”核对结果而覆盖。
SELECT 'stock_balance_mismatch' AS check_name,COUNT(*) AS violations
FROM product_variants v LEFT JOIN (
  SELECT variant_id,SUM(on_hand_delta) AS on_hand_total,SUM(reserved_delta) AS reserved_total
  FROM stock_movements GROUP BY variant_id
) ledger ON ledger.variant_id=v.id
WHERE v.on_hand_quantity<>COALESCE(ledger.on_hand_total,0)
  OR v.reserved_quantity<>COALESCE(ledger.reserved_total,0)
UNION ALL
SELECT 'stock_latest_snapshot_mismatch',COUNT(*)
FROM product_variants v JOIN stock_movements s ON s.id=(
  SELECT MAX(latest.id) FROM stock_movements latest WHERE latest.variant_id=v.id
)
WHERE v.on_hand_quantity<>s.on_hand_after OR v.reserved_quantity<>s.reserved_after
UNION ALL
SELECT 'active_product_without_enabled_variant',COUNT(*)
FROM products p WHERE p.status='active'
  AND NOT EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id=p.id AND v.enabled=1);
