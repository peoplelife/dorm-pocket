-- 寝口袋完整初始化：仅用于空库。包含23张表、后管基础数据与App联调示例目录。
-- 由 node sql/build-init.mjs 生成；修改源文件后重新生成。
-- 默认管理员及Argon2id密码哈希已包含在基础数据中，登录信息见sql/README.md。
-- 手工导入后保持DORM_MIGRATION_ENABLED=false，详见sql/README.md。

-- Source: sql/00_database.sql
-- 开发、测试、生产统一库名；通过连接实例和凭据区分环境。
-- 此文件仅创建/选择数据库，不删除已有库。
SET NAMES utf8mb4;
SET time_zone = '+00:00';
CREATE DATABASE IF NOT EXISTS `dorm_pocket` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `dorm_pocket`;

-- Source: sql/01_admin_schema.sql
-- 后管系统表：仅用于当前数据库中尚不存在这些表的初始化。
-- 依据现有 Entity/Mapper 与模板后管基线；不改 App V1。
-- buttonPermission 是模板既有物理列名，保留以匹配 Mapper。
SET NAMES utf8mb4;
SET time_zone = '+00:00';

CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '密码哈希；NULL表示无密码登录方式',
  `nickname` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '昵称',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像URL',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
  `last_login` datetime DEFAULT NULL COMMENT '最后登录时间',
  `last_logout` datetime DEFAULT NULL COMMENT '最后退出时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted_at` datetime DEFAULT NULL COMMENT '删除时间（软删除）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_username` (`username`),
  KEY `idx_email` (`email`),
  KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE `user_oauth_accounts` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `user_id` bigint NOT NULL COMMENT '系统用户ID',
  `provider` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '身份提供方',
  `provider_user_id` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '第三方稳定用户ID',
  `provider_username` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '第三方登录名，仅展示',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_oauth_provider_user` (`provider`, `provider_user_id`),
  UNIQUE KEY `uk_oauth_user_provider` (`user_id`, `provider`),
  CONSTRAINT `fk_oauth_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='第三方账号绑定';

CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色编码',
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色描述',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
  `sort` int DEFAULT '0' COMMENT '排序',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_role_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE `menus` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `menu_id` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单ID',
  `parent_id` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT '0' COMMENT '父菜单ID',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单名称',
  `path` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '路由路径',
  `component` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '组件路径',
  `icon` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单图标',
  `sort` int DEFAULT '0' COMMENT '显示顺序',
  `hidden` tinyint(1) DEFAULT '0' COMMENT '是否隐藏（0显示 1隐藏）',
  `is_full` tinyint(1) DEFAULT '0' COMMENT '是否全屏（0否 1是）',
  `type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单类型（M目录 C菜单 B按钮）',
  `buttonPermission` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '按钮权限标识',
  `status` tinyint(1) DEFAULT '1' COMMENT '菜单状态（0停用 1正常）',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单权限表';

CREATE TABLE `user_roles` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_user_role` (`user_id`,`role_id`),
  KEY `fk_ur_role_id` (`role_id`),
  CONSTRAINT `fk_ur_role_id` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_ur_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户和角色关联表';

CREATE TABLE `role_menus` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单ID',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `idx_role_menu` (`role_id`,`menu_id`),
  KEY `fk_rm_menu_id_v2` (`menu_id`),
  CONSTRAINT `fk_rm_menu_id_v2` FOREIGN KEY (`menu_id`) REFERENCES `menus` (`menu_id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_rm_role_id` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色和菜单关联表';

-- Source: src/main/resources/db/dorm-migration/V1__app_business.sql
-- App business schema 2.5. Apply only after checking table-name collisions.
-- No database creation, credentials, template-table changes or seed data.

CREATE TABLE customers (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '客户账户ID',
  PRIMARY KEY (id),
  username VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '账号密码登录的账号',
  password_hash VARCHAR(255) NULL COMMENT '账号密码登录的密码哈希',
  phone VARCHAR(11) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '已验证且绑定本账户的登录手机号',
  nickname VARCHAR(64) NOT NULL COMMENT '展示昵称',
  status VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT '账户状态',
  created_at DATETIME(6) NOT NULL COMMENT '账户注册时间',
  updated_at DATETIME(6) NOT NULL COMMENT '账户最近修改时间',
  UNIQUE KEY uq_customers_1 (username),
  UNIQUE KEY uq_customers_2 (phone),
  CONSTRAINT ck_customers_0 CHECK ((username IS NULL) = (password_hash IS NULL)),
  CONSTRAINT ck_customers_1 CHECK (phone IS NOT NULL OR username IS NOT NULL),
  CONSTRAINT ck_customers_2 CHECK (phone IS NULL OR REGEXP_LIKE(phone, '^1[3-9][0-9]{9}$')),
  CONSTRAINT ck_customers_3 CHECK (status IN ('active','disabled'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户账户';

CREATE TABLE customer_sessions (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '客户会话ID',
  PRIMARY KEY (id),
  customer_id BIGINT NOT NULL COMMENT '登录客户',
  token_hash BINARY(32) NOT NULL COMMENT '随机会话令牌的摘要',
  client_type VARCHAR(16) NOT NULL COMMENT '登录端',
  expires_at DATETIME(6) NOT NULL COMMENT '会话失效时间',
  revoked_at DATETIME(6) NULL COMMENT '主动撤销时间',
  created_at DATETIME(6) NOT NULL COMMENT '会话签发时间',
  UNIQUE KEY uq_customer_sessions_1 (token_hash),
  KEY ix_customer_sessions_2 (customer_id, revoked_at),
  KEY ix_customer_sessions_3 (expires_at),
  CONSTRAINT ck_customer_sessions_0 CHECK (client_type IN ('h5','ios','android')),
  CONSTRAINT ck_customer_sessions_1 CHECK (expires_at > created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户会话';

CREATE TABLE shop_settings (
  id BIGINT NOT NULL COMMENT '单店配置ID',
  PRIMARY KEY (id),
  name VARCHAR(80) NOT NULL COMMENT '店铺展示名',
  delivery_fee_cents INT NOT NULL COMMENT '基础配送费',
  free_delivery_threshold_cents INT NULL COMMENT '免配送费门槛',
  eta_min_minutes SMALLINT NOT NULL COMMENT '最早预计送达分钟数',
  eta_max_minutes SMALLINT NOT NULL COMMENT '最晚预计送达分钟数',
  payment_timeout_minutes SMALLINT NOT NULL COMMENT '订单支付时限',
  group_min_members SMALLINT NOT NULL COMMENT '拼单最低人数',
  group_max_members SMALLINT NOT NULL COMMENT '拼单人数上限',
  group_duration_minutes SMALLINT NOT NULL COMMENT '拼单开放时长',
  support_contact VARCHAR(200) NULL COMMENT '客服联系说明',
  user_agreement_url VARCHAR(2048) NULL COMMENT '用户协议链接',
  privacy_policy_url VARCHAR(2048) NULL COMMENT '隐私政策链接',
  account_closure_url VARCHAR(2048) NULL COMMENT '注销申请指引链接',
  created_at DATETIME(6) NOT NULL COMMENT '店铺配置创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '店铺配置最近修改时间',
  CONSTRAINT ck_shop_settings_0 CHECK (id=1),
  CONSTRAINT ck_shop_settings_1 CHECK (delivery_fee_cents>=0),
  CONSTRAINT ck_shop_settings_2 CHECK (free_delivery_threshold_cents IS NULL OR free_delivery_threshold_cents>=0),
  CONSTRAINT ck_shop_settings_3 CHECK (eta_min_minutes>=0 AND eta_max_minutes>=eta_min_minutes),
  CONSTRAINT ck_shop_settings_4 CHECK (payment_timeout_minutes>0),
  CONSTRAINT ck_shop_settings_5 CHECK (group_min_members>=2 AND group_max_members>=group_min_members AND group_max_members<=20),
  CONSTRAINT ck_shop_settings_6 CHECK (group_duration_minutes>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='店铺配置';

CREATE TABLE customer_addresses (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '客户地址ID',
  PRIMARY KEY (id),
  customer_id BIGINT NOT NULL COMMENT '地址所有者',
  building_name VARCHAR(80) NOT NULL COMMENT '用户填写的宿舍楼名称',
  room VARCHAR(40) NULL COMMENT '用户填写的房间号',
  recipient_name VARCHAR(80) NOT NULL COMMENT '收货联系人',
  recipient_phone VARCHAR(32) NOT NULL COMMENT '收货电话',
  is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认地址',
  CONSTRAINT ck_customer_addresses_is_default CHECK (is_default IN (0,1)),
  default_customer_id BIGINT GENERATED ALWAYS AS (CASE WHEN is_default=1 THEN customer_id ELSE NULL END) STORED COMMENT '默认地址唯一约束',
  created_at DATETIME(6) NOT NULL COMMENT '客户地址创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '客户地址最近修改时间',
  UNIQUE KEY uq_customer_addresses_1 (default_customer_id),
  KEY ix_customer_addresses_2 (customer_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户地址';

CREATE TABLE categories (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  PRIMARY KEY (id),
  name VARCHAR(64) NOT NULL COMMENT '分类名称',
  icon_url VARCHAR(2048) NULL COMMENT '分类图标地址',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否对外展示',
  CONSTRAINT ck_categories_enabled CHECK (enabled IN (0,1)),
  sort_order INT NOT NULL DEFAULT 0 COMMENT '分类顺序',
  created_at DATETIME(6) NOT NULL COMMENT '分类创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '分类最近修改时间',
  KEY ix_categories_1 (enabled, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='分类';

CREATE TABLE products (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品ID',
  PRIMARY KEY (id),
  category_id BIGINT NOT NULL COMMENT '所属分类',
  name VARCHAR(160) NOT NULL COMMENT '商品名称',
  description TEXT NULL COMMENT '商品详情描述',
  cover_image_url VARCHAR(2048) NULL COMMENT '商品主图',
  status VARCHAR(16) NOT NULL DEFAULT 'draft' COMMENT '商品状态',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '推荐/列表顺序',
  created_at DATETIME(6) NOT NULL COMMENT '商品创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '商品最近修改时间',
  KEY ix_products_1 (category_id, status, sort_order, id),
  KEY ix_products_2 (status, sort_order, id),
  CONSTRAINT ck_products_0 CHECK (status IN ('draft','active','inactive')),
  CONSTRAINT ck_products_active_image CHECK (status<>'active' OR (cover_image_url IS NOT NULL AND CHAR_LENGTH(TRIM(cover_image_url))>0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品';

CREATE TABLE product_variants (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品规格ID',
  PRIMARY KEY (id),
  product_id BIGINT NOT NULL COMMENT '所属商品',
  name VARCHAR(120) NOT NULL COMMENT '规格展示名',
  price_cents INT NOT NULL COMMENT '单买单价',
  group_price_cents INT NULL COMMENT '拼单单价',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用规格',
  CONSTRAINT ck_product_variants_enabled CHECK (enabled IN (0,1)),
  on_hand_quantity INT NOT NULL DEFAULT 0 COMMENT '实际库存',
  reserved_quantity INT NOT NULL DEFAULT 0 COMMENT '已占用库存',
  created_at DATETIME(6) NOT NULL COMMENT '规格创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '规格最近修改时间',
  KEY ix_product_variants_1 (product_id, enabled, id),
  CONSTRAINT ck_product_variants_0 CHECK (price_cents>0),
  CONSTRAINT ck_product_variants_1 CHECK (group_price_cents IS NULL OR (group_price_cents>0 AND group_price_cents<=price_cents)),
  CONSTRAINT ck_product_variants_2 CHECK (on_hand_quantity>=0 AND reserved_quantity>=0 AND reserved_quantity<=on_hand_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品规格';

CREATE TABLE stock_movements (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '库存流水ID',
  PRIMARY KEY (id),
  variant_id BIGINT NOT NULL COMMENT '变动规格',
  order_id BIGINT NULL COMMENT '关联订单',
  kind VARCHAR(24) NOT NULL COMMENT '变动类型',
  on_hand_delta INT NOT NULL COMMENT '实存变化量',
  reserved_delta INT NOT NULL COMMENT '占用变化量',
  on_hand_after INT NOT NULL COMMENT '变动后实存',
  reserved_after INT NOT NULL COMMENT '变动后占用',
  reason VARCHAR(240) NOT NULL COMMENT '变动原因',
  actor_ref VARCHAR(80) NOT NULL COMMENT '操作主体',
  created_at DATETIME(6) NOT NULL COMMENT '本次库存变动记录时间',
  UNIQUE KEY uq_stock_movements_1 (order_id, variant_id, kind),
  KEY ix_stock_movements_2 (variant_id, id),
  KEY ix_stock_movements_3 (order_id, kind),
  CONSTRAINT ck_stock_movements_0 CHECK (kind IN ('restock','adjust','reserve','release','sale')),
  CONSTRAINT ck_stock_movements_1 CHECK ((kind IN ('reserve','release','sale') AND order_id IS NOT NULL) OR (kind IN ('restock','adjust') AND order_id IS NULL)),
  CONSTRAINT ck_stock_movements_2 CHECK (on_hand_after>=0 AND reserved_after>=0 AND reserved_after<=on_hand_after),
  CONSTRAINT ck_stock_movements_3 CHECK ((kind='reserve' AND on_hand_delta=0 AND reserved_delta>0) OR (kind='release' AND on_hand_delta=0 AND reserved_delta<0) OR (kind='sale' AND on_hand_delta<0 AND reserved_delta=on_hand_delta) OR (kind='restock' AND on_hand_delta>0 AND reserved_delta=0) OR (kind='adjust' AND reserved_delta=0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='库存流水';

CREATE TABLE shopping_groups (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '宿舍拼单ID',
  PRIMARY KEY (id),
  host_customer_id BIGINT NOT NULL COMMENT '发起客户',
  invitation_code CHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '邀请码',
  status VARCHAR(16) NOT NULL DEFAULT 'open' COMMENT '拼单阶段',
  version BIGINT NOT NULL DEFAULT 1 COMMENT '清单版本',
  min_members SMALLINT NOT NULL COMMENT '最低人数快照',
  max_members SMALLINT NOT NULL COMMENT '最高人数快照',
  expires_at DATETIME(6) NOT NULL COMMENT '开放截止时间',
  building_name VARCHAR(80) NOT NULL COMMENT '用户填写的宿舍楼快照',
  room VARCHAR(40) NULL COMMENT '房间快照',
  recipient_name VARCHAR(80) NOT NULL COMMENT '收货人快照',
  recipient_phone VARCHAR(32) NOT NULL COMMENT '联系电话快照',
  created_at DATETIME(6) NOT NULL COMMENT '拼单发起时间',
  updated_at DATETIME(6) NOT NULL COMMENT '拼单最近变更时间',
  UNIQUE KEY uq_shopping_groups_1 (invitation_code),
  KEY ix_shopping_groups_2 (status, expires_at),
  KEY ix_shopping_groups_3 (host_customer_id, created_at),
  CONSTRAINT ck_shopping_groups_0 CHECK (status IN ('open','locked','completed','expired','cancelled')),
  CONSTRAINT ck_shopping_groups_1 CHECK (version>0),
  CONSTRAINT ck_shopping_groups_2 CHECK (min_members>=2 AND max_members>=min_members AND max_members<=20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='宿舍拼单';

CREATE TABLE shopping_group_members (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '拼单成员记录ID',
  PRIMARY KEY (id),
  group_id BIGINT NOT NULL COMMENT '所属拼单',
  customer_id BIGINT NOT NULL COMMENT '成员客户',
  joined_at DATETIME(6) NOT NULL COMMENT '本次加入时间',
  left_at DATETIME(6) NULL COMMENT '本次退出时间',
  created_at DATETIME(6) NOT NULL COMMENT '成员首次加入该团的时间',
  updated_at DATETIME(6) NOT NULL COMMENT '成员记录最近修改时间',
  UNIQUE KEY uq_shopping_group_members_1 (group_id, customer_id),
  KEY ix_shopping_group_members_2 (customer_id, left_at, group_id),
  UNIQUE KEY uq_shopping_group_members_3 (id, group_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='拼单成员';

CREATE TABLE shopping_group_items (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '成员选购商品行ID',
  PRIMARY KEY (id),
  group_id BIGINT NOT NULL COMMENT '所属拼单',
  member_id BIGINT NOT NULL COMMENT '选购成员',
  variant_id BIGINT NOT NULL COMMENT '选购规格',
  quantity SMALLINT NOT NULL COMMENT '该成员选购数量',
  created_at DATETIME(6) NOT NULL COMMENT '该成员首次添加此规格的时间',
  updated_at DATETIME(6) NOT NULL COMMENT '该选购行最近修改时间',
  UNIQUE KEY uq_shopping_group_items_1 (member_id, variant_id),
  KEY ix_shopping_group_items_2 (group_id, variant_id),
  CONSTRAINT ck_shopping_group_items_0 CHECK (quantity BETWEEN 1 AND 99)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='成员选购商品';

CREATE TABLE orders (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  PRIMARY KEY (id),
  order_no VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '对客订单编号',
  payer_customer_id BIGINT NOT NULL COMMENT '付款客户',
  group_id BIGINT NULL COMMENT '关联拼单',
  submission_key CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '订单提交键',
  lifecycle_status VARCHAR(16) NOT NULL DEFAULT 'pending_payment' COMMENT '订单业务阶段',
  inventory_status VARCHAR(16) NOT NULL DEFAULT 'reserved' COMMENT '库存处理阶段',
  accepted_payment_id BIGINT NULL COMMENT '被认领为本单履约付款的支付记录',
  items_amount_cents INT NOT NULL COMMENT '商品原价合计',
  discount_cents INT NOT NULL DEFAULT 0 COMMENT '商品优惠合计',
  delivery_fee_cents INT NOT NULL COMMENT '本单配送费',
  total_cents INT NOT NULL COMMENT '应付金额',
  payment_expires_at DATETIME(6) NOT NULL COMMENT '支付截止时间',
  paid_at DATETIME(6) NULL COMMENT '履约付款认领时间',
  completed_at DATETIME(6) NULL COMMENT '完成交付时间',
  closed_at DATETIME(6) NULL COMMENT '关闭时间',
  close_reason VARCHAR(240) NULL COMMENT '关闭原因',
  customer_note VARCHAR(500) NULL COMMENT '客户备注',
  building_name VARCHAR(80) NOT NULL COMMENT '用户填写的楼栋成交快照',
  room VARCHAR(40) NULL COMMENT '房间成交快照',
  recipient_name VARCHAR(80) NOT NULL COMMENT '联系人成交快照',
  recipient_phone VARCHAR(32) NOT NULL COMMENT '电话成交快照',
  eta_start DATETIME(6) NOT NULL COMMENT '本次预计送达开始时间',
  eta_end DATETIME(6) NOT NULL COMMENT '本次预计送达结束时间',
  pricing_rules_snapshot JSON NOT NULL COMMENT '费用规则快照',
  created_at DATETIME(6) NOT NULL COMMENT '订单提交成功时间',
  updated_at DATETIME(6) NOT NULL COMMENT '订单最近修改时间',
  UNIQUE KEY uq_orders_1 (order_no),
  UNIQUE KEY uq_orders_2 (payer_customer_id, submission_key),
  UNIQUE KEY uq_orders_3 (group_id),
  UNIQUE KEY uq_orders_4 (accepted_payment_id),
  KEY ix_orders_5 (payer_customer_id, created_at, id),
  KEY ix_orders_6 (lifecycle_status, payment_expires_at),
  CONSTRAINT ck_orders_0 CHECK (lifecycle_status IN ('pending_payment','processing','completed','closed')),
  CONSTRAINT ck_orders_1 CHECK (inventory_status IN ('reserved','committed','released')),
  CONSTRAINT ck_orders_2 CHECK (items_amount_cents>0 AND discount_cents>=0 AND discount_cents<=items_amount_cents AND delivery_fee_cents>=0),
  CONSTRAINT ck_orders_3 CHECK (total_cents>0 AND total_cents=items_amount_cents-discount_cents+delivery_fee_cents),
  CONSTRAINT ck_orders_4 CHECK (eta_end>=eta_start)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单';

CREATE TABLE order_items (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单商品明细ID',
  PRIMARY KEY (id),
  order_id BIGINT NOT NULL COMMENT '所属订单',
  selected_by_customer_id BIGINT NOT NULL COMMENT '选购客户',
  selected_by_nickname VARCHAR(64) NOT NULL COMMENT '选购人昵称快照',
  variant_id BIGINT NOT NULL COMMENT '商品规格引用',
  product_name VARCHAR(160) NOT NULL COMMENT '商品名快照',
  variant_name VARCHAR(120) NOT NULL COMMENT '规格名快照',
  cover_image_url VARCHAR(2048) NULL COMMENT '图片地址快照',
  quantity SMALLINT NOT NULL COMMENT '成交数量',
  unit_price_cents INT NOT NULL COMMENT '单买原单价快照',
  payable_unit_price_cents INT NOT NULL COMMENT '实际成交单价快照',
  created_at DATETIME(6) NOT NULL COMMENT '成交明细创建时间',
  UNIQUE KEY uq_order_items_1 (order_id, selected_by_customer_id, variant_id),
  KEY ix_order_items_2 (selected_by_customer_id, order_id),
  CONSTRAINT ck_order_items_0 CHECK (quantity BETWEEN 1 AND 99),
  CONSTRAINT ck_order_items_1 CHECK (unit_price_cents>0 AND payable_unit_price_cents>0 AND payable_unit_price_cents<=unit_price_cents)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单商品明细';

CREATE TABLE payments (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '支付记录ID',
  PRIMARY KEY (id),
  order_id BIGINT NOT NULL COMMENT '支付订单',
  payer_customer_id BIGINT NOT NULL COMMENT '支付发起客户',
  merchant_payment_no VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '商户支付单号',
  scene VARCHAR(24) NOT NULL COMMENT '支付场景',
  status VARCHAR(16) NOT NULL DEFAULT 'created' COMMENT '渠道支付阶段',
  requested_amount_cents INT NOT NULL COMMENT '请求收款金额',
  received_amount_cents INT NULL COMMENT '渠道确认的交易支付总金额',
  provider_transaction_no VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '渠道收款流水号',
  provider VARCHAR(16) NOT NULL COMMENT '支付渠道',
  expires_at DATETIME(6) NOT NULL COMMENT '渠道支付截止',
  succeeded_at DATETIME(6) NULL COMMENT '渠道确认成功时间',
  closed_at DATETIME(6) NULL COMMENT '渠道关单确认时间',
  unresolved_order_id BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('created','processing') THEN order_id ELSE NULL END) STORED COMMENT '未决支付的订单唯一约束',
  created_at DATETIME(6) NOT NULL COMMENT '支付请求记录创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '支付记录最近修改时间',
  UNIQUE KEY uq_payments_1 (merchant_payment_no),
  UNIQUE KEY uq_payments_2 (provider, provider_transaction_no),
  UNIQUE KEY uq_payments_3 (unresolved_order_id),
  KEY ix_payments_4 (order_id, id),
  KEY ix_payments_5 (status, expires_at),
  CONSTRAINT ck_payments_0 CHECK (status IN ('created','processing','succeeded','closed')),
  CONSTRAINT ck_payments_1 CHECK (provider IN ('wechat','alipay')),
  CONSTRAINT ck_payments_2 CHECK ((provider='wechat' AND scene IN ('wechat_app','wechat_h5')) OR (provider='alipay' AND scene IN ('alipay_app','alipay_wap'))),
  CONSTRAINT ck_payments_3 CHECK (requested_amount_cents>0),
  CONSTRAINT ck_payments_4 CHECK (received_amount_cents IS NULL OR received_amount_cents>=0),
  CONSTRAINT ck_payments_5 CHECK (status<>'succeeded' OR (received_amount_cents IS NOT NULL AND provider_transaction_no IS NOT NULL AND succeeded_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='支付记录';

CREATE TABLE refund_requests (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '退款申请ID',
  PRIMARY KEY (id),
  order_id BIGINT NOT NULL COMMENT '关联订单',
  payment_id BIGINT NOT NULL COMMENT '原路退款的成功收款',
  requested_by_customer_id BIGINT NULL COMMENT '申请客户',
  source VARCHAR(16) NOT NULL COMMENT '申请来源',
  reason VARCHAR(500) NOT NULL COMMENT '退款原因',
  amount_cents INT NOT NULL COMMENT '本次申请退款金额',
  status VARCHAR(24) NOT NULL COMMENT '审核及处理阶段',
  review_note VARCHAR(500) NULL COMMENT '审核说明',
  reviewed_at DATETIME(6) NULL COMMENT '审核时间',
  handled_by VARCHAR(80) NULL COMMENT '处理主体标识',
  active_payment_id BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('pending_review','approved','processing') THEN payment_id ELSE NULL END) STORED COMMENT '同笔收款的在途退款唯一约束',
  created_at DATETIME(6) NOT NULL COMMENT '退款申请创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '退款申请最近修改时间',
  UNIQUE KEY uq_refund_requests_1 (active_payment_id),
  KEY ix_refund_requests_2 (order_id, created_at, id),
  KEY ix_refund_requests_3 (status, created_at),
  CONSTRAINT ck_refund_requests_0 CHECK (source IN ('customer','system')),
  CONSTRAINT ck_refund_requests_1 CHECK (status IN ('pending_review','approved','processing','succeeded','rejected','failed')),
  CONSTRAINT ck_refund_requests_2 CHECK (amount_cents>0),
  CONSTRAINT ck_refund_requests_3 CHECK (source<>'customer' OR requested_by_customer_id IS NOT NULL),
  CONSTRAINT ck_refund_requests_4 CHECK (status<>'rejected' OR (review_note IS NOT NULL AND CHAR_LENGTH(TRIM(review_note))>0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退款申请';

CREATE TABLE refund_transactions (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '渠道退款记录ID',
  PRIMARY KEY (id),
  refund_request_id BIGINT NOT NULL COMMENT '对应退款申请',
  merchant_refund_no VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '商户退款单号',
  provider_refund_no VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '渠道退款流水号',
  provider VARCHAR(16) NOT NULL COMMENT '原路退款渠道',
  amount_cents INT NOT NULL COMMENT '该次渠道请求金额',
  status VARCHAR(16) NOT NULL DEFAULT 'created' COMMENT '渠道退款阶段',
  succeeded_at DATETIME(6) NULL COMMENT '渠道确认退款时间',
  failure_code VARCHAR(80) NULL COMMENT '渠道失败标识',
  active_request_id BIGINT GENERATED ALWAYS AS (CASE WHEN status IN ('created','processing') THEN refund_request_id ELSE NULL END) STORED COMMENT '一份申请一个在途渠道请求',
  created_at DATETIME(6) NOT NULL COMMENT '渠道退款请求创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '渠道退款最近修改时间',
  UNIQUE KEY uq_refund_transactions_1 (merchant_refund_no),
  UNIQUE KEY uq_refund_transactions_2 (provider, provider_refund_no),
  UNIQUE KEY uq_refund_transactions_3 (active_request_id),
  KEY ix_refund_transactions_4 (refund_request_id, id),
  KEY ix_refund_transactions_5 (status, updated_at),
  CONSTRAINT ck_refund_transactions_0 CHECK (status IN ('created','processing','succeeded','failed')),
  CONSTRAINT ck_refund_transactions_1 CHECK (provider IN ('wechat','alipay')),
  CONSTRAINT ck_refund_transactions_2 CHECK (amount_cents>0),
  CONSTRAINT ck_refund_transactions_3 CHECK (status<>'succeeded' OR (provider_refund_no IS NOT NULL AND succeeded_at IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='渠道退款记录';

CREATE TABLE deliveries (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '配送记录ID',
  PRIMARY KEY (id),
  order_id BIGINT NOT NULL COMMENT '配送订单',
  status VARCHAR(16) NOT NULL COMMENT '配送阶段',
  courier_name VARCHAR(80) NULL COMMENT '配送联系人',
  courier_phone VARCHAR(32) NULL COMMENT '配送联系电话',
  started_at DATETIME(6) NULL COMMENT '开始配送时间',
  delivered_at DATETIME(6) NULL COMMENT '送达时间',
  stopped_at DATETIME(6) NULL COMMENT '中止配送时间',
  created_at DATETIME(6) NOT NULL COMMENT '配送任务创建时间',
  updated_at DATETIME(6) NOT NULL COMMENT '配送记录最近修改时间',
  UNIQUE KEY uq_deliveries_1 (order_id),
  KEY ix_deliveries_2 (status, created_at),
  CONSTRAINT ck_deliveries_0 CHECK (status IN ('preparing','delivering','delivered','stopped'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单配送';

-- Add references after all tables exist (orders/payments reference each other).
ALTER TABLE customer_sessions ADD CONSTRAINT fk_customer_sessions_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id);
ALTER TABLE customer_addresses ADD CONSTRAINT fk_customer_addresses_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id);
ALTER TABLE products ADD CONSTRAINT fk_products_category_id FOREIGN KEY (category_id) REFERENCES categories (id);
ALTER TABLE product_variants ADD CONSTRAINT fk_product_variants_product_id FOREIGN KEY (product_id) REFERENCES products (id);
ALTER TABLE stock_movements ADD CONSTRAINT fk_stock_movements_variant_id FOREIGN KEY (variant_id) REFERENCES product_variants (id);
ALTER TABLE stock_movements ADD CONSTRAINT fk_stock_movements_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE shopping_groups ADD CONSTRAINT fk_shopping_groups_host_customer_id FOREIGN KEY (host_customer_id) REFERENCES customers (id);
ALTER TABLE shopping_group_members ADD CONSTRAINT fk_shopping_group_members_group_id FOREIGN KEY (group_id) REFERENCES shopping_groups (id);
ALTER TABLE shopping_group_members ADD CONSTRAINT fk_shopping_group_members_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id);
ALTER TABLE shopping_group_items ADD CONSTRAINT fk_shopping_group_items_group_id FOREIGN KEY (group_id) REFERENCES shopping_groups (id);
ALTER TABLE shopping_group_items ADD CONSTRAINT fk_shopping_group_items_variant_id FOREIGN KEY (variant_id) REFERENCES product_variants (id);
ALTER TABLE shopping_group_items ADD CONSTRAINT fk_group_items_member_group FOREIGN KEY (member_id,group_id) REFERENCES shopping_group_members (id,group_id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_payer_customer_id FOREIGN KEY (payer_customer_id) REFERENCES customers (id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_group_id FOREIGN KEY (group_id) REFERENCES shopping_groups (id);
ALTER TABLE orders ADD CONSTRAINT fk_orders_accepted_payment_id FOREIGN KEY (accepted_payment_id) REFERENCES payments (id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_selected_by_customer_id FOREIGN KEY (selected_by_customer_id) REFERENCES customers (id);
ALTER TABLE order_items ADD CONSTRAINT fk_order_items_variant_id FOREIGN KEY (variant_id) REFERENCES product_variants (id);
ALTER TABLE payments ADD CONSTRAINT fk_payments_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE payments ADD CONSTRAINT fk_payments_payer_customer_id FOREIGN KEY (payer_customer_id) REFERENCES customers (id);
ALTER TABLE refund_requests ADD CONSTRAINT fk_refund_requests_order_id FOREIGN KEY (order_id) REFERENCES orders (id);
ALTER TABLE refund_requests ADD CONSTRAINT fk_refund_requests_payment_id FOREIGN KEY (payment_id) REFERENCES payments (id);
ALTER TABLE refund_requests ADD CONSTRAINT fk_refund_requests_requested_by_customer_id FOREIGN KEY (requested_by_customer_id) REFERENCES customers (id);
ALTER TABLE refund_transactions ADD CONSTRAINT fk_refund_transactions_refund_request_id FOREIGN KEY (refund_request_id) REFERENCES refund_requests (id);
ALTER TABLE deliveries ADD CONSTRAINT fk_deliveries_order_id FOREIGN KEY (order_id) REFERENCES orders (id);

-- Source: sql/02_admin_seed.sql
-- 后管基础数据：首次初始化执行一次；不是应用启动时反复执行的种子。
-- 预置一个管理员账号及密码哈希；不导入模板真实账号、手机号、OAuth绑定或用户业务数据。
-- 已运行的后台按增量变更维护授权，勿重跑本文件恢复已撤销的权限。
SET NAMES utf8mb4;
SET time_zone = '+00:00';
START TRANSACTION;

INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('超级管理员', 'super_admin', '系统超级管理员，拥有所有权限', '1', '1');
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('管理员', 'admin', '系统管理员，拥有大部分权限', '1', '2');
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('普通用户', 'user', '普通用户，拥有基本权限', '1', '3');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1', '-1', '系统管理', '/system', NULL, 'Setting', '1', '0', '0', 'M', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1001', '1', '用户管理', '/system/user', '/system/user/index', 'User', '1', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1002', '1', '菜单管理', '/system/menu', '/system/menu/index', 'Menu', '2', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('2', '-1', '首页', '/home', '/home/index', 'HomeFilled', '0', '0', '0', 'M', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1003', '1', '角色管理', '/system/role', '/system/role/index', 'Avatar', '3', '0', '0', 'C', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('3', '-1', '系统工具', '/tool', '', 'Box', '2', '0', '0', 'M', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1765334818268_277', '3', '表单构建', '/tool/build', '/tool/build/index', 'CreditCard', '0', '0', '0', 'C', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1778841163540_899', '-1', 'AI', '/ai', '', 'Files', '3', '0', '0', 'M', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1778841682940_869', 'menu_1778841163540_899', '知识库问答', '/ai/intelligentConversation', '/ai/intelligentConversation/index', '', '0', '0', '0', 'C', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_ai_rag_evaluation', 'menu_1778841163540_899', '知识库检索评测', '/ai/rag-evaluation', '/ai/ragEvaluation/index', 'DataAnalysis', '1', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_ai_page_agent', 'menu_1778841163540_899', '页面生成', '/ai/page-agent', '/ai/pageAgent/index', 'MagicStick', '2', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_system_file_manage', '1001', '公开文件管理', 4, 0, 0, 'B', 'system:file:manage', 1);

-- 与当前 Controller @Permission 对齐，管理员可实际执行系统管理接口。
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
('menu_system_role_delete', '1003', '删除角色', 3, 0, 0, 'B', 'system:role:delete', 1);

-- 超级管理员保留完整授权记录；admin具备当前模板管理能力。
INSERT INTO role_menus (role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code IN ('super_admin','admin') AND r.status=1 AND m.status=1;

-- 普通注册用户仅保留模板原有基础页面，不获得系统管理/文件写权限。
INSERT INTO role_menus (role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code='user' AND r.status=1 AND m.status=1
  AND m.type IN ('M','C')
  AND m.path IN ('/home','/ai','/ai/intelligentConversation','/ai/page-agent');

-- 默认管理员：密码说明见README，数据库仅保存预生成的Argon2id哈希。
INSERT INTO users (username,password,nickname,status,created_at,updated_at)
VALUES ('admin','$argon2id$v=19$m=16384,t=2,p=1$ZVVqPitN4iCd5OvK1+ZF3A$KKUGJ4e6hDQ3CZicBQGcRMVqGxuR3kf4WR5BPFl+JiQ','超级管理员',1,UTC_TIMESTAMP(),UTC_TIMESTAMP());

INSERT INTO user_roles (user_id,role_id,created_at,updated_at)
SELECT u.id,r.id,UTC_TIMESTAMP(),UTC_TIMESTAMP()
FROM users u CROSS JOIN roles r
WHERE u.username='admin' AND r.code='super_admin';

COMMIT;

-- Source: sql/03_app_seed.sql
-- App 联调示例数据，适用于新17表；不是已确认的正式经营参数。
-- 金额单位为分，时间为UTC。图片来自App自带 /static/home/ 资源。
-- 首次使用前确认下列ID未被其他数据占用；之后仅补缺失ID，保留全部运营修改。
-- 仅本脚本可重复执行；完整init.sql与建表/后管基础数据仍只用于空库。
-- 客户端须遇错停止、回滚并关闭连接。不要在已有业务事务内执行。
SET NAMES utf8mb4;
SET time_zone = '+00:00';

DROP TEMPORARY TABLE IF EXISTS app_seed_new_variants;
CREATE TEMPORARY TABLE app_seed_new_variants (
  id BIGINT NOT NULL PRIMARY KEY,
  product_id BIGINT NOT NULL,
  name VARCHAR(120) NOT NULL,
  price_cents INT NOT NULL,
  group_price_cents INT NULL,
  initial_quantity INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

START TRANSACTION;

-- 单店行的排他锁串行化本脚本的并发导入；重复时不覆盖配置或updated_at。
INSERT INTO shop_settings (
  id,name,delivery_fee_cents,free_delivery_threshold_cents,
  eta_min_minutes,eta_max_minutes,payment_timeout_minutes,
  group_min_members,group_max_members,group_duration_minutes,
  support_contact,user_agreement_url,privacy_policy_url,account_closure_url,created_at,updated_at
) VALUES (
  1,'寝口袋',100,2000,15,30,15,2,6,30,
  NULL,NULL,NULL,NULL,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
) ON DUPLICATE KEY UPDATE id=shop_settings.id;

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

-- 只记录本次尚不存在的规格；已售罄、已停用或已调整的现有规格也全部跳过。
INSERT INTO app_seed_new_variants (id,product_id,name,price_cents,group_price_cents,initial_quantity) VALUES
  (30001,20001,'70g / 单袋',590,490,80),
  (30002,20001,'70g × 2袋',1090,990,40),
  (30003,20002,'80g / 单袋',890,790,60),
  (30004,20002,'80g × 2袋',1690,1490,30);
DELETE seed FROM app_seed_new_variants seed JOIN product_variants existing ON existing.id=seed.id;

-- 插入持有新规格的排他锁；余额与首次restock流水同事务提交，任何一步失败整笔回滚。
INSERT INTO product_variants (
  id,product_id,name,price_cents,group_price_cents,enabled,
  on_hand_quantity,reserved_quantity,created_at,updated_at
)
SELECT id,product_id,name,price_cents,group_price_cents,1,
  initial_quantity,0,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)
FROM app_seed_new_variants ORDER BY id;

INSERT INTO stock_movements (
  variant_id,order_id,kind,on_hand_delta,reserved_delta,
  on_hand_after,reserved_after,reason,actor_ref,created_at
)
SELECT id,NULL,'restock',initial_quantity,0,
  initial_quantity,0,'App示例目录首次入库','system:app-seed',UTC_TIMESTAMP(6)
FROM app_seed_new_variants ORDER BY id;

COMMIT;
DROP TEMPORARY TABLE app_seed_new_variants;
