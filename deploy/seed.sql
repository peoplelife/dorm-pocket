-- 寝口袋种子数据：后台管理员、5角色、页面/按钮权限及App联调目录。
-- 先执行schema.sql；本文件仅补缺失记录，不重置密码/授权/商品资料/库存。
-- 样例经营参数不是正式决定；不创建客户、订单或资金记录。
-- 客户端须遇错停止、ROLLBACK并关闭连接，不在已有业务事务内执行。
SET NAMES utf8mb4;
SET time_zone = '+00:00';
USE `dorm_pocket`;

START TRANSACTION;

-- 首先锁定单店行，串行化整个种子导入；原值不更新。
INSERT INTO shop_settings (
  id,name,delivery_fee_cents,free_delivery_threshold_cents,
  eta_min_minutes,eta_max_minutes,payment_timeout_minutes,
  group_min_members,group_max_members,group_duration_minutes,
  support_contact,user_agreement_url,privacy_policy_url,account_closure_url,created_at,updated_at
) VALUES (
  1,'寝口袋',100,2000,15,30,15,2,6,30,
  NULL,NULL,NULL,NULL,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
) ON DUPLICATE KEY UPDATE id=shop_settings.id;

-- 后台基础角色和菜单
SET @seed_create_super_admin = (SELECT COUNT(*) = 0 FROM roles WHERE code='super_admin');
SET @seed_create_admin = (SELECT COUNT(*) = 0 FROM roles WHERE code='admin');
SET @seed_create_user = (SELECT COUNT(*) = 0 FROM roles WHERE code='user');
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('超级管理员', 'super_admin', '系统超级管理员，拥有所有权限', '1', '1') ON DUPLICATE KEY UPDATE id=roles.id;
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('管理员', 'admin', '系统管理员，拥有大部分权限', '1', '2') ON DUPLICATE KEY UPDATE id=roles.id;
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('普通用户', 'user', '普通用户，拥有基本权限', '1', '3') ON DUPLICATE KEY UPDATE id=roles.id;

INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1', '-1', '系统管理', '/system', NULL, 'Setting', '1', '0', '0', 'M', NULL, '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1001', '1', '用户管理', '/system/user', '/system/user/index', 'User', '1', '0', '0', 'C', NULL, '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1002', '1', '菜单管理', '/system/menu', '/system/menu/index', 'Menu', '2', '0', '0', 'C', NULL, '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('2', '-1', '首页', '/home', '/home/index', 'HomeFilled', '0', '0', '0', 'M', NULL, '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1003', '1', '角色管理', '/system/role', '/system/role/index', 'Avatar', '3', '0', '0', 'C', '', '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('3', '-1', '系统工具', '/tool', '', 'Box', '2', '0', '0', 'M', '', '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1765334818268_277', '3', '表单构建', '/tool/build', '/tool/build/index', 'CreditCard', '0', '0', '0', 'C', '', '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1778841163540_899', '-1', 'AI', '/ai', '', 'Files', '3', '0', '0', 'M', '', '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1778841682940_869', 'menu_1778841163540_899', '知识库问答', '/ai/intelligentConversation', '/ai/intelligentConversation/index', '', '0', '0', '0', 'C', '', '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_ai_rag_evaluation', 'menu_1778841163540_899', '知识库检索评测', '/ai/rag-evaluation', '/ai/ragEvaluation/index', 'DataAnalysis', '1', '0', '0', 'C', NULL, '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_ai_page_agent', 'menu_1778841163540_899', '页面生成', '/ai/page-agent', '/ai/pageAgent/index', 'MagicStick', '2', '0', '0', 'C', NULL, '1')
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_system_file_manage', '1001', '公开文件管理', 4, 0, 0, 'B', 'system:file:manage', 1)
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;
INSERT INTO menus (menu_id,parent_id,name,sort,hidden,is_full,type,buttonPermission,status) VALUES
('menu_system_user_list', '1001', '查询用户', 0, 0, 0, 'B', 'system:user:list', 1),
('menu_system_user_create', '1001', '新增用户', 1, 0, 0, 'B', 'system:user:create', 1),
('menu_system_user_update', '1001', '修改用户', 2, 0, 0, 'B', 'system:user:update', 1),
('menu_system_user_delete', '1001', '删除用户', 3, 0, 0, 'B', 'system:user:delete', 1),
('menu_system_user_export', '1001', '导出用户', 4, 0, 0, 'B', 'system:user:export', 1),
('menu_system_menu_list', '1002', '查询菜单', 0, 0, 0, 'B', 'system:menu:list', 1),
('menu_system_menu_create', '1002', '新增菜单', 1, 0, 0, 'B', 'system:menu:create', 1),
('menu_system_menu_update', '1002', '修改菜单', 2, 0, 0, 'B', 'system:menu:update', 1),
('menu_system_menu_delete', '1002', '删除菜单', 3, 0, 0, 'B', 'system:menu:delete', 1),
('menu_system_role_list', '1003', '查询角色', 0, 0, 0, 'B', 'system:role:list', 1),
('menu_system_role_create', '1003', '新增角色', 1, 0, 0, 'B', 'system:role:create', 1),
('menu_system_role_update', '1003', '修改角色', 2, 0, 0, 'B', 'system:role:update', 1),
('menu_system_role_delete', '1003', '删除角色', 3, 0, 0, 'B', 'system:role:delete', 1)
ON DUPLICATE KEY UPDATE menu_id=menus.menu_id;

-- 仅首次创建角色时授予模板默认权限；重导不恢复已撤销的授权。
INSERT INTO role_menus (role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE ((r.code='super_admin' AND @seed_create_super_admin) OR (r.code='admin' AND @seed_create_admin))
  AND r.status=1 AND m.status=1
  AND m.menu_id IN ('1','1001','1002','2','1003','3','menu_1765334818268_277','menu_1778841163540_899','menu_1778841682940_869','menu_ai_rag_evaluation','menu_ai_page_agent','menu_system_file_manage','menu_system_user_list','menu_system_user_create','menu_system_user_update','menu_system_user_delete','menu_system_user_export','menu_system_menu_list','menu_system_menu_create','menu_system_menu_update','menu_system_menu_delete','menu_system_role_list','menu_system_role_create','menu_system_role_update','menu_system_role_delete')
  AND NOT EXISTS (SELECT 1 FROM role_menus current_grant WHERE current_grant.role_id=r.id AND current_grant.menu_id=m.menu_id);

INSERT INTO role_menus (role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code='user' AND @seed_create_user AND r.status=1 AND m.status=1
  AND m.type IN ('M','C') AND m.path IN ('/home','/ai','/ai/intelligentConversation','/ai/page-agent')
  AND NOT EXISTS (SELECT 1 FROM role_menus current_grant WHERE current_grant.role_id=r.id AND current_grant.menu_id=m.menu_id);

-- 账号仅缺失时创建；不改已有密码、状态或人员角色关系。
SET @seed_create_admin_account = (SELECT COUNT(*) = 0 FROM users WHERE username='admin');
INSERT INTO users (username,password,nickname,status,created_at,updated_at)
SELECT 'admin','$argon2id$v=19$m=16384,t=2,p=1$ZVVqPitN4iCd5OvK1+ZF3A$KKUGJ4e6hDQ3CZicBQGcRMVqGxuR3kf4WR5BPFl+JiQ','超级管理员',1,UTC_TIMESTAMP(),UTC_TIMESTAMP()
WHERE @seed_create_admin_account;

INSERT INTO user_roles (user_id,role_id,created_at,updated_at)
SELECT u.id,r.id,UTC_TIMESTAMP(),UTC_TIMESTAMP()
FROM users u CROSS JOIN roles r
WHERE @seed_create_admin_account AND u.username='admin' AND r.code='super_admin';

-- 经营角色和页面；不为现存工作人员自动分配新角色
SET @create_operations_manager = (SELECT COUNT(*) = 0 FROM roles WHERE code='operations_manager');
SET @create_clerk = (SELECT COUNT(*) = 0 FROM roles WHERE code='clerk');
INSERT INTO roles(name,code,description,status,sort)
SELECT '经营管理员','operations_manager','单店经营管理；不默认拥有人员与角色授权能力',1,10
WHERE @create_operations_manager;
INSERT INTO roles(name,code,description,status,sort)
SELECT '店员','clerk','商品与库存只读，以及订单备货配送；无资金和配置维护权限',1,20
WHERE @create_clerk;

-- 仅登记实际存在的业务页面；按钮权限与Controller显式注解一致。
INSERT INTO menus(menu_id,parent_id,name,path,component,icon,sort,hidden,is_full,type,buttonPermission,status)
SELECT seed.* FROM (
  SELECT 'ops_catalog' menu_id,'-1' parent_id,'商品管理' name,'/catalog' path,NULL component,'Goods' icon,10 sort,0 hidden,0 is_full,'M' type,NULL buttonPermission,1 status
  UNION ALL SELECT 'ops_categories','ops_catalog','分类管理','/catalog/categories','/catalog/categories/index','Menu',1,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_products','ops_catalog','商品列表','/catalog/products','/catalog/products/index','Goods',2,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_product_edit','ops_catalog','商品编辑','/catalog/products/edit','/catalog/products/edit','Edit',3,1,0,'C',NULL,1
  UNION ALL SELECT 'ops_inventory','-1','库存管理','/inventory',NULL,'Box',20,0,0,'M',NULL,1
  UNION ALL SELECT 'ops_variants','ops_inventory','规格库存','/inventory/variants','/inventory/variants/index','Box',1,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_movements','ops_inventory','库存流水','/inventory/movements','/inventory/movements/index','List',2,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_fulfilment','-1','订单履约','/fulfilment',NULL,'Tickets',30,0,0,'M',NULL,1
  UNION ALL SELECT 'ops_orders','ops_fulfilment','订单列表','/orders','/fulfilment/orders/index','Tickets',1,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_order_detail','ops_fulfilment','订单详情','/orders/detail','/orders/detail','Document',2,1,0,'C',NULL,1
  UNION ALL SELECT 'ops_deliveries','ops_fulfilment','配送工作台','/delivery/tasks','/fulfilment/delivery/index','Van',3,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_finance','-1','支付与售后','/finance',NULL,'Wallet',40,0,0,'M',NULL,1
  UNION ALL SELECT 'ops_refunds','ops_finance','退款申请','/refunds','/refunds/index','RefreshLeft',1,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_refund_detail','ops_finance','退款详情','/refunds/detail','/refunds/detail','Document',2,1,0,'C',NULL,1
  UNION ALL SELECT 'ops_payments','ops_finance','支付记录','/payments','/payments/index','Wallet',3,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_groups','-1','拼单监控','/groups','/groups/index','Connection',45,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_group_detail','-1','拼单详情','/groups/detail','/groups/detail','Document',46,1,0,'C',NULL,1
  UNION ALL SELECT 'ops_customers','-1','客户列表','/customers','/customers/index','User',47,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_customer_detail','-1','客户详情','/customers/detail','/customers/detail','Document',48,1,0,'C',NULL,1
  UNION ALL SELECT 'ops_shop','-1','店铺设置','/shop/settings','/shop/settings/index','Shop',50,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_logs','-1','操作日志','/operation-logs','/operationLogs/index','List',60,0,0,'C',NULL,1
  UNION ALL SELECT 'ops_dashboard_read','2','查询经营待办',NULL,NULL,NULL,1,0,0,'B','dashboard:todos:read',1
  UNION ALL SELECT 'ops_category_read','ops_categories','查询分类',NULL,NULL,NULL,1,0,0,'B','catalog:category:read',1
  UNION ALL SELECT 'ops_category_create','ops_categories','新增分类',NULL,NULL,NULL,2,0,0,'B','catalog:category:create',1
  UNION ALL SELECT 'ops_category_update','ops_categories','修改分类',NULL,NULL,NULL,3,0,0,'B','catalog:category:update',1
  UNION ALL SELECT 'ops_product_read','ops_products','查询商品规格',NULL,NULL,NULL,1,0,0,'B','catalog:product:read',1
  UNION ALL SELECT 'ops_product_create','ops_products','创建商品草稿',NULL,NULL,NULL,2,0,0,'B','catalog:product:create',1
  UNION ALL SELECT 'ops_product_update','ops_products','修改商品',NULL,NULL,NULL,3,0,0,'B','catalog:product:update',1
  UNION ALL SELECT 'ops_product_status','ops_products','商品上下架',NULL,NULL,NULL,4,0,0,'B','catalog:product:status',1
  UNION ALL SELECT 'ops_variant_create','ops_products','新增规格',NULL,NULL,NULL,5,0,0,'B','catalog:variant:create',1
  UNION ALL SELECT 'ops_variant_update','ops_products','修改规格价格',NULL,NULL,NULL,6,0,0,'B','catalog:variant:update',1
  UNION ALL SELECT 'ops_variant_status','ops_products','规格启停',NULL,NULL,NULL,7,0,0,'B','catalog:variant:status',1
  UNION ALL SELECT 'ops_stock_read','ops_variants','查询库存',NULL,NULL,NULL,1,0,0,'B','inventory:stock:read',1
  UNION ALL SELECT 'ops_stock_adjust','ops_variants','补货盘点',NULL,NULL,NULL,2,0,0,'B','inventory:stock:adjust',1
  UNION ALL SELECT 'ops_movement_read','ops_movements','查询库存流水',NULL,NULL,NULL,1,0,0,'B','inventory:movement:read',1
  UNION ALL SELECT 'ops_shop_read','ops_shop','查询店铺配置',NULL,NULL,NULL,1,0,0,'B','shop:settings:read',1
  UNION ALL SELECT 'ops_shop_update','ops_shop','修改店铺配置',NULL,NULL,NULL,2,0,0,'B','shop:settings:update',1
  UNION ALL SELECT 'ops_order_read','ops_orders','查询订单',NULL,NULL,NULL,1,0,0,'B','orders:read',1
  UNION ALL SELECT 'ops_order_close','ops_orders','关闭未付款订单',NULL,NULL,NULL,2,0,0,'B','orders:close',1
  UNION ALL SELECT 'ops_order_privacy','ops_orders','查看历史收货隐私',NULL,NULL,NULL,3,0,0,'B','orders:privacy:read',1
  UNION ALL SELECT 'ops_delivery_read','ops_deliveries','查询配送任务',NULL,NULL,NULL,1,0,0,'B','delivery:read',1
  UNION ALL SELECT 'ops_delivery_start','ops_deliveries','开始配送',NULL,NULL,NULL,2,0,0,'B','delivery:start',1
  UNION ALL SELECT 'ops_delivery_complete','ops_deliveries','确认送达',NULL,NULL,NULL,3,0,0,'B','delivery:complete',1
  UNION ALL SELECT 'ops_refund_read','ops_refunds','查询退款',NULL,NULL,NULL,1,0,0,'B','finance:refund:read',1
  UNION ALL SELECT 'ops_refund_review','ops_refunds','审核退款',NULL,NULL,NULL,2,0,0,'B','finance:refund:review',1
  UNION ALL SELECT 'ops_refund_execute','ops_refunds','人工处理原退款',NULL,NULL,NULL,3,0,0,'B','finance:refund:execute',1
  UNION ALL SELECT 'ops_payment_read','ops_payments','查询支付',NULL,NULL,NULL,1,0,0,'B','finance:payment:read',1
  UNION ALL SELECT 'ops_payment_reconcile','ops_payments','核验原支付',NULL,NULL,NULL,2,0,0,'B','finance:payment:reconcile',1
  UNION ALL SELECT 'ops_group_read','ops_groups','查询拼单',NULL,NULL,NULL,1,0,0,'B','group:read',1
  UNION ALL SELECT 'ops_group_invite','ops_groups','查看拼单邀请码',NULL,NULL,NULL,2,0,0,'B','group:invite:read',1
  UNION ALL SELECT 'ops_customer_read','ops_customers','查询客户',NULL,NULL,NULL,1,0,0,'B','customer:read',1
  UNION ALL SELECT 'ops_customer_status','ops_customers','启用禁用客户',NULL,NULL,NULL,2,0,0,'B','customer:status',1
  UNION ALL SELECT 'ops_log_read','ops_logs','查询经营审计',NULL,NULL,NULL,10,0,0,'B','system:operation-log:read',1
) seed WHERE NOT EXISTS (SELECT 1 FROM menus current_menu WHERE current_menu.menu_id=seed.menu_id);

INSERT INTO role_menus(role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code='operations_manager' AND @create_operations_manager
  AND (LEFT(m.menu_id,4)='ops_' OR m.menu_id='2' OR m.buttonPermission='system:file:manage')
  AND NOT EXISTS (SELECT 1 FROM role_menus existing WHERE existing.role_id=r.id AND existing.menu_id=m.menu_id);

INSERT INTO role_menus(role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code='clerk' AND @create_clerk AND m.menu_id IN (
  '2','ops_catalog','ops_categories','ops_products','ops_product_edit','ops_category_read','ops_product_read',
  'ops_inventory','ops_variants','ops_stock_read','ops_dashboard_read',
  'ops_fulfilment','ops_orders','ops_order_detail','ops_order_read','ops_deliveries','ops_delivery_read','ops_delivery_start','ops_delivery_complete'
)
  AND NOT EXISTS (SELECT 1 FROM role_menus existing WHERE existing.role_id=r.id AND existing.menu_id=m.menu_id);

-- App联调目录：只补缺失ID，不覆盖经营修改
INSERT INTO categories (id,name,icon_url,enabled,sort_order,created_at,updated_at) VALUES
  (10001,'膨化零食','/static/home/sea-salt-chips.png',1,10,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
  (10002,'饼干糕点','/static/home/cocoa-cookies.png',1,20,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
  (10003,'坚果炒货',NULL,1,30,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
  (10004,'糖果巧克力',NULL,1,40,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
  (10005,'饮料冲调',NULL,1,50,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
ON DUPLICATE KEY UPDATE id=categories.id;

INSERT INTO products (
  id,category_id,name,description,cover_image_url,status,sort_order,created_at,updated_at
) VALUES
  (20001,10001,'海盐薯片','轻脆薯片，海盐风味；提供单袋和双袋装。','/static/home/sea-salt-chips.png','active',10,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
  (20002,10002,'可可曲奇','酥脆曲奇，可可风味；提供单袋和双袋装。','/static/home/cocoa-cookies.png','active',20,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
ON DUPLICATE KEY UPDATE id=products.id;

-- 仅为本次新建的规格写首次入库；余额和流水在同一事务
INSERT INTO product_variants (
  id,product_id,name,price_cents,group_price_cents,enabled,
  on_hand_quantity,reserved_quantity,created_at,updated_at
)
SELECT 30001,20001,'70g / 单袋',590,490,1,80,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM product_variants existing WHERE existing.id=30001);
SET @seed_variant_inserted = ROW_COUNT();

INSERT INTO stock_movements (
  variant_id,order_id,kind,on_hand_delta,reserved_delta,
  on_hand_after,reserved_after,reason,actor_ref,created_at
)
SELECT 30001,NULL,'restock',80,0,80,0,'App示例目录首次入库','system:app-seed',UTC_TIMESTAMP(6)
WHERE @seed_variant_inserted=1;

INSERT INTO product_variants (
  id,product_id,name,price_cents,group_price_cents,enabled,
  on_hand_quantity,reserved_quantity,created_at,updated_at
)
SELECT 30002,20001,'70g × 2袋',1090,990,1,40,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM product_variants existing WHERE existing.id=30002);
SET @seed_variant_inserted = ROW_COUNT();

INSERT INTO stock_movements (
  variant_id,order_id,kind,on_hand_delta,reserved_delta,
  on_hand_after,reserved_after,reason,actor_ref,created_at
)
SELECT 30002,NULL,'restock',40,0,40,0,'App示例目录首次入库','system:app-seed',UTC_TIMESTAMP(6)
WHERE @seed_variant_inserted=1;

INSERT INTO product_variants (
  id,product_id,name,price_cents,group_price_cents,enabled,
  on_hand_quantity,reserved_quantity,created_at,updated_at
)
SELECT 30003,20002,'80g / 单袋',890,790,1,60,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM product_variants existing WHERE existing.id=30003);
SET @seed_variant_inserted = ROW_COUNT();

INSERT INTO stock_movements (
  variant_id,order_id,kind,on_hand_delta,reserved_delta,
  on_hand_after,reserved_after,reason,actor_ref,created_at
)
SELECT 30003,NULL,'restock',60,0,60,0,'App示例目录首次入库','system:app-seed',UTC_TIMESTAMP(6)
WHERE @seed_variant_inserted=1;

INSERT INTO product_variants (
  id,product_id,name,price_cents,group_price_cents,enabled,
  on_hand_quantity,reserved_quantity,created_at,updated_at
)
SELECT 30004,20002,'80g × 2袋',1690,1490,1,30,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
WHERE NOT EXISTS (SELECT 1 FROM product_variants existing WHERE existing.id=30004);
SET @seed_variant_inserted = ROW_COUNT();

INSERT INTO stock_movements (
  variant_id,order_id,kind,on_hand_delta,reserved_delta,
  on_hand_after,reserved_after,reason,actor_ref,created_at
)
SELECT 30004,NULL,'restock',30,0,30,0,'App示例目录首次入库','system:app-seed',UTC_TIMESTAMP(6)
WHERE @seed_variant_inserted=1;

COMMIT;
