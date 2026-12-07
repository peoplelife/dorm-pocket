CREATE TABLE group_buys (
    id BIGINT NOT NULL AUTO_INCREMENT,
    invite_code VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    host_user_id BIGINT NOT NULL,
    service_location_id BIGINT NOT NULL,
    address_snapshot JSON NOT NULL,
    status VARCHAR(20) NOT NULL,
    min_members SMALLINT NOT NULL,
    max_members SMALLINT NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    locked_at DATETIME(6),
    closed_at DATETIME(6),
    close_reason VARCHAR(500),
    closed_by_user_id BIGINT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_group_buys_invite_code (invite_code),
    KEY idx_group_buys_expiry (status, expires_at),
    CONSTRAINT fk_group_buys_host FOREIGN KEY (host_user_id) REFERENCES users (id),
    CONSTRAINT fk_group_buys_location FOREIGN KEY (service_location_id) REFERENCES service_locations (id),
    CONSTRAINT fk_group_buys_closed_by FOREIGN KEY (closed_by_user_id) REFERENCES users (id),
    CONSTRAINT chk_group_buys_members CHECK (min_members >= 2 AND max_members >= min_members),
    CONSTRAINT chk_group_buys_status CHECK (status IN ('forming', 'locked', 'succeeded', 'failed', 'cancelled')),
    CONSTRAINT chk_group_buys_expiry CHECK (expires_at > created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE group_members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    group_buy_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    joined_at DATETIME(6) NOT NULL,
    left_at DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uq_group_members_user (group_buy_id, user_id),
    CONSTRAINT fk_group_members_group FOREIGN KEY (group_buy_id) REFERENCES group_buys (id),
    CONSTRAINT fk_group_members_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT chk_group_members_status CHECK (status IN ('active', 'left'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE group_cart_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    group_buy_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    sku_id BIGINT NOT NULL,
    quantity INTEGER NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_group_cart_items_member_sku (group_buy_id, user_id, sku_id),
    CONSTRAINT fk_group_cart_items_member FOREIGN KEY (group_buy_id, user_id) REFERENCES group_members (group_buy_id, user_id),
    CONSTRAINT fk_group_cart_items_sku FOREIGN KEY (sku_id) REFERENCES product_skus (id),
    CONSTRAINT chk_group_cart_items_quantity CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
