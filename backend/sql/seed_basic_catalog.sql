-- 寝口袋基础商品：5 个分类、10 个商品、14 个规格。
-- 适用 MySQL 8.x，须先启动后端完成 Flyway V1～V6。
-- 在 Navicat / MySQL 客户端以脚本方式完整执行，所有语句使用同一个连接。
-- 不放入 Flyway：仅供开发/联调时按需手动导入，不随启动自动灌入数据。
-- 金额单位为分；库存为演示数量。图片是 HTTPS 文字占位图，可在导入前替换。
-- 重复运行仅补缺失的 sku_code，不覆盖已有价格、状态或库存，也不重复入库。
-- 导入账号需要 CREATE TEMPORARY TABLES、CREATE ROUTINE、ALTER ROUTINE、EXECUTE
-- 及目标业务表的 SELECT / INSERT 权限。请勿并行导入或与经营写操作同时执行。

USE dorm_pocket;
SET NAMES utf8mb4;

DROP TEMPORARY TABLE IF EXISTS dp_seed_catalog_rows;
CREATE TEMPORARY TABLE dp_seed_catalog_rows (
    category_name VARCHAR(64) NOT NULL,
    category_sort INT NOT NULL,
    product_name VARCHAR(160) NOT NULL,
    product_sort INT NOT NULL,
    description VARCHAR(500) NOT NULL,
    image_url VARCHAR(2048) NOT NULL,
    sku_code VARCHAR(64) NOT NULL PRIMARY KEY,
    spec_name VARCHAR(120) NOT NULL,
    price_cents INT NOT NULL,
    group_price_cents INT NULL,
    initial_stock INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 一行一个规格；同一商品的分类、名称、描述、图片保持一致。
-- sku_code 是重复导入的识别依据，请不要随意更改已导入的编码。
INSERT INTO dp_seed_catalog_rows VALUES
('膨化零食', 10, '原切薯片', 10, '追剧分享装，规格和价格以实际供应为准。',
 'https://placehold.co/600x600/F6E5C7/3B563E/png?text=Potato+Chips',
 'DP-BASE-CHIPS-SALT-65', '海盐味 65g', 690, 590, 50),
('膨化零食', 10, '原切薯片', 10, '追剧分享装，规格和价格以实际供应为准。',
 'https://placehold.co/600x600/F6E5C7/3B563E/png?text=Potato+Chips',
 'DP-BASE-CHIPS-TOMATO-65', '番茄味 65g', 690, 590, 50),
('膨化零食', 10, '鲜虾条', 20, '酥脆小食，适合课间或夜宵。',
 'https://placehold.co/600x600/F6E5C7/3B563E/png?text=Shrimp+Crackers',
 'DP-BASE-SHRIMP-70', '原味 70g', 450, 390, 50),
('饼干糕点', 20, '香酥曲奇', 30, '独立小包装，具体配料与过敏原请查看实物。',
 'https://placehold.co/600x600/EADBCB/3B563E/png?text=Cookies',
 'DP-BASE-COOKIE-COCOA-100', '可可味 100g', 890, 790, 40),
('饼干糕点', 20, '香酥曲奇', 30, '独立小包装，具体配料与过敏原请查看实物。',
 'https://placehold.co/600x600/EADBCB/3B563E/png?text=Cookies',
 'DP-BASE-COOKIE-BUTTER-100', '黄油味 100g', 890, 790, 40),
('饼干糕点', 20, '夹心威化', 40, '酥脆夹心，宿舍囤货小零食。',
 'https://placehold.co/600x600/EADBCB/3B563E/png?text=Wafers',
 'DP-BASE-WAFER-VANILLA-80', '香草味 80g', 550, NULL, 40),
('饼干糕点', 20, '夹心威化', 40, '酥脆夹心，宿舍囤货小零食。',
 'https://placehold.co/600x600/EADBCB/3B563E/png?text=Wafers',
 'DP-BASE-WAFER-CHOCOLATE-80', '巧克力味 80g', 550, NULL, 40),
('饮料冲调', 30, '经典可乐', 50, '常温供应，暂不承诺冷藏配送。',
 'https://placehold.co/600x600/DDEAF0/3B563E/png?text=Cola',
 'DP-BASE-COLA-330', '罐装 330ml', 350, 300, 60),
('饮料冲调', 30, '经典可乐', 50, '常温供应，暂不承诺冷藏配送。',
 'https://placehold.co/600x600/DDEAF0/3B563E/png?text=Cola',
 'DP-BASE-COLA-500', '瓶装 500ml', 450, 390, 60),
('饮料冲调', 30, '无糖乌龙茶', 60, '清爽茶饮，常温供应。',
 'https://placehold.co/600x600/DDEAF0/3B563E/png?text=Oolong+Tea',
 'DP-BASE-OOLONG-500', '瓶装 500ml', 500, NULL, 50),
('肉类卤味', 40, '五香牛肉干', 70, '休闲肉类小食，具体配料与过敏原请查看实物。',
 'https://placehold.co/600x600/F1DDD5/3B563E/png?text=Beef+Jerky',
 'DP-BASE-BEEF-50', '五香味 50g', 1290, 1190, 30),
('肉类卤味', 40, '即食鸡胸肉', 80, '开袋即食，按实物包装要求储存。',
 'https://placehold.co/600x600/F1DDD5/3B563E/png?text=Chicken',
 'DP-BASE-CHICKEN-100', '黑椒味 100g', 990, 890, 30),
('坚果果干', 50, '每日混合坚果', 90, '混合坚果小包装，含坚果类过敏原。',
 'https://placehold.co/600x600/E5EBCF/3B563E/png?text=Mixed+Nuts',
 'DP-BASE-NUTS-25', '原味 25g', 390, NULL, 60),
('坚果果干', 50, '无籽葡萄干', 100, '酸甜果干，开袋后尽快食用。',
 'https://placehold.co/600x600/E5EBCF/3B563E/png?text=Raisins',
 'DP-BASE-RAISIN-100', '袋装 100g', 690, 590, 40);

-- 临时辅助过程只为保证错误回滚：任一行失败，整批商品与入库流水一起回滚。
DROP PROCEDURE IF EXISTS dp_seed_basic_catalog_v1;
DELIMITER $$
CREATE PROCEDURE dp_seed_basic_catalog_v1()
SQL SECURITY INVOKER
BEGIN
    DECLARE v_done BOOLEAN DEFAULT FALSE;
    DECLARE v_category_name VARCHAR(64);
    DECLARE v_category_sort INT;
    DECLARE v_product_name VARCHAR(160);
    DECLARE v_product_sort INT;
    DECLARE v_description VARCHAR(500);
    DECLARE v_image_url VARCHAR(2048);
    DECLARE v_sku_code VARCHAR(64);
    DECLARE v_spec_name VARCHAR(120);
    DECLARE v_price INT;
    DECLARE v_group_price INT;
    DECLARE v_stock INT;
    DECLARE v_category_id BIGINT;
    DECLARE v_product_id BIGINT;
    DECLARE v_sku_id BIGINT;
    DECLARE v_created INT DEFAULT 0;
    DECLARE v_skipped INT DEFAULT 0;
    DECLARE catalog_cursor CURSOR FOR
        SELECT category_name, category_sort, product_name, product_sort, description,
               image_url, sku_code, spec_name, price_cents, group_price_cents, initial_stock
        FROM dp_seed_catalog_rows ORDER BY product_sort, sku_code;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_done = TRUE;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;
    OPEN catalog_cursor;
    catalog_loop: LOOP
        FETCH catalog_cursor INTO v_category_name, v_category_sort, v_product_name,
            v_product_sort, v_description, v_image_url, v_sku_code, v_spec_name,
            v_price, v_group_price, v_stock;
        IF v_done THEN LEAVE catalog_loop; END IF;

        -- MIN 聚合即使查不到也会返回一行，避免触发游标的 NOT FOUND 处理。
        SELECT MIN(id) INTO v_sku_id FROM product_skus WHERE sku_code = v_sku_code;
        IF v_sku_id IS NOT NULL THEN
            SET v_skipped = v_skipped + 1;
            ITERATE catalog_loop;
        END IF;

        SELECT MIN(id) INTO v_category_id FROM categories WHERE name = v_category_name;
        IF v_category_id IS NULL THEN
            INSERT INTO categories (name, icon_url, sort_order, is_active)
            VALUES (v_category_name, v_image_url, v_category_sort, 1);
            SET v_category_id = LAST_INSERT_ID();
        END IF;

        SELECT MIN(id) INTO v_product_id FROM products
        WHERE category_id = v_category_id AND name = v_product_name;
        IF v_product_id IS NULL THEN
            INSERT INTO products (category_id, name, description, cover_image_url,
                                  status, sort_order, created_at, updated_at)
            VALUES (v_category_id, v_product_name, v_description, v_image_url,
                    'active', v_product_sort, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));
            SET v_product_id = LAST_INSERT_ID();
        END IF;

        INSERT INTO product_skus (product_id, sku_code, spec_name, price_cents,
                                 group_price_cents, stock_on_hand, stock_reserved,
                                 status, created_at, updated_at)
        VALUES (v_product_id, v_sku_code, v_spec_name, v_price, v_group_price,
                v_stock, 0, 'active', UTC_TIMESTAMP(6), UTC_TIMESTAMP(6));
        SET v_sku_id = LAST_INSERT_ID();

        -- 手动初始化没有经营账号，使用 restock 类型，操作者和订单均为空。
        INSERT INTO inventory_movements (sku_id, order_id, movement_type, on_hand_delta,
                                         reserved_delta, reason, actor_user_id,
                                         idempotency_key, request_hash, created_at)
        VALUES (v_sku_id, NULL, 'restock', v_stock, 0, '基础商品初始化入库（seed_basic_catalog.sql）',
                NULL, NULL, NULL, UTC_TIMESTAMP(6));
        SET v_created = v_created + 1;
    END LOOP;
    CLOSE catalog_cursor;
    COMMIT;
    SELECT v_created AS created_sku_count, v_skipped AS skipped_sku_count;
END$$
DELIMITER ;

CALL dp_seed_basic_catalog_v1();
DROP PROCEDURE dp_seed_basic_catalog_v1;
DROP TEMPORARY TABLE dp_seed_catalog_rows;

-- 导入结果；首次空库应有 14 行，每个新规格都有一条 restock 入库流水。
SELECT c.name AS category_name, p.id AS product_id, p.name AS product_name,
       p.status AS product_status, s.id AS sku_id, s.sku_code, s.spec_name,
       s.price_cents, s.group_price_cents, s.stock_on_hand, s.stock_reserved,
       s.status AS sku_status, p.cover_image_url
FROM product_skus s
JOIN products p ON p.id = s.product_id
JOIN categories c ON c.id = p.category_id
WHERE LEFT(s.sku_code, 8) = 'DP-BASE-'
ORDER BY c.sort_order, p.sort_order, s.id;

-- 此脚本只初始化商品，不修改营业、配送、账号、订单及已有商品数据。
-- 商品可浏览但仍提示停业，是因为新库的 store_settings 默认关闭。
-- 要联调地址和下单，请按 sql/README.md 的可选步骤自行设置真实服务楼栋与营业时段。
