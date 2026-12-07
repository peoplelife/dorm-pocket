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
