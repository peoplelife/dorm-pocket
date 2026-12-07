CREATE TABLE service_locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    building_name VARCHAR(80) NOT NULL,
    delivery_point VARCHAR(160) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1)),
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name VARCHAR(160) NOT NULL,
    description TEXT,
    cover_image_url TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'active', 'inactive')),
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    updated_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id),
    CHECK (status <> 'active' OR (cover_image_url IS NOT NULL AND cover_image_url LIKE 'https://_%')),
    KEY idx_products_category (category_id, status, sort_order),
    KEY idx_products_display (status, sort_order, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product_skus (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    sku_code VARCHAR(64) NOT NULL UNIQUE,
    spec_name VARCHAR(120) NOT NULL,
    price_cents INT NOT NULL CHECK (price_cents >= 0),
    group_price_cents INT CHECK (group_price_cents >= 0),
    stock_on_hand INT NOT NULL DEFAULT 0 CHECK (stock_on_hand >= 0),
    stock_reserved INT NOT NULL DEFAULT 0 CHECK (stock_reserved >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'inactive' CHECK (status IN ('active', 'inactive')),
    created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    updated_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    CONSTRAINT fk_product_skus_product FOREIGN KEY (product_id) REFERENCES products(id),
    CHECK (group_price_cents <= price_cents),
    CHECK (stock_reserved <= stock_on_hand),
    KEY idx_product_skus_product (product_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE store_settings (
    id SMALLINT PRIMARY KEY CHECK (id = 1),
    is_open TINYINT(1) NOT NULL CHECK (is_open IN (0, 1)),
    business_hours JSON NOT NULL CHECK (JSON_TYPE(business_hours) = 'ARRAY'),
    delivery_fee_cents INT NOT NULL CHECK (delivery_fee_cents >= 0),
    free_delivery_threshold_cents INT NOT NULL CHECK (free_delivery_threshold_cents >= 0),
    group_min_members SMALLINT NOT NULL CHECK (group_min_members > 0),
    group_max_members SMALLINT NOT NULL,
    group_duration_minutes INT NOT NULL CHECK (group_duration_minutes > 0),
    max_active_orders INT CHECK (max_active_orders > 0),
    updated_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    CHECK (group_max_members >= group_min_members)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- A new database cannot accept orders until shop rules and opening hours are set.
INSERT INTO store_settings (id, is_open, business_hours, delivery_fee_cents, free_delivery_threshold_cents,
                            group_min_members, group_max_members, group_duration_minutes)
VALUES (1, 0, JSON_ARRAY(), 0, 0, 2, 4, 15);
