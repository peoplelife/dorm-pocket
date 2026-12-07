CREATE TABLE orders (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(32) NOT NULL UNIQUE,
    group_buy_id BIGINT NULL UNIQUE,
    buyer_user_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'pending_payment',
    payment_status VARCHAR(24) NOT NULL DEFAULT 'unpaid',
    accepted_payment_id BIGINT NULL UNIQUE,
    items_amount_cents INT NOT NULL,
    discount_cents INT NOT NULL,
    delivery_fee_cents INT NOT NULL,
    free_delivery_threshold_cents INT NULL,
    total_cents INT NOT NULL,
    address_snapshot JSON NOT NULL,
    delivery_eta_start DATETIME(6) NULL,
    delivery_eta_end DATETIME(6) NULL,
    customer_note VARCHAR(500) NULL,
    idempotency_key VARCHAR(80) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    payment_expires_at DATETIME(6) NOT NULL,
    paid_at DATETIME(6) NULL,
    cancel_reason VARCHAR(500) NULL,
    cancelled_at DATETIME(6) NULL,
    cancelled_by_user_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_order_buyer FOREIGN KEY (buyer_user_id) REFERENCES users(id),
    CONSTRAINT fk_order_group FOREIGN KEY (group_buy_id) REFERENCES group_buys(id),
    CONSTRAINT fk_order_cancel_user FOREIGN KEY (cancelled_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_order_status CHECK (status IN ('pending_payment','paid','preparing','completed','cancelled')),
    CONSTRAINT ck_order_payment CHECK (payment_status IN ('unpaid','paid','partially_refunded','refunded')),
    CONSTRAINT ck_order_money CHECK (items_amount_cents >= 0 AND discount_cents >= 0
        AND discount_cents <= items_amount_cents AND delivery_fee_cents >= 0 AND total_cents > 0
        AND total_cents = items_amount_cents - discount_cents + delivery_fee_cents),
    CONSTRAINT ck_order_cancellation CHECK (status <> 'cancelled' OR (cancel_reason IS NOT NULL AND cancelled_at IS NOT NULL)),
    UNIQUE KEY uk_order_key (buyer_user_id, idempotency_key),
    KEY idx_order_buyer_created (buyer_user_id, created_at, id),
    KEY idx_order_expiry (status, payment_expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_items (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    sku_id BIGINT NOT NULL,
    selected_by_user_id BIGINT NOT NULL,
    product_name_snapshot VARCHAR(160) NOT NULL,
    spec_snapshot VARCHAR(120) NOT NULL,
    unit_price_cents INT NOT NULL,
    quantity INT NOT NULL,
    line_amount_cents INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_orderitem_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_orderitem_sku FOREIGN KEY (sku_id) REFERENCES product_skus(id),
    CONSTRAINT fk_orderitem_user FOREIGN KEY (selected_by_user_id) REFERENCES users(id),
    CONSTRAINT ck_orderitem_money CHECK (unit_price_cents >= 0 AND quantity > 0 AND line_amount_cents = unit_price_cents * quantity),
    KEY idx_orderitem_member (selected_by_user_id, order_id),
    UNIQUE KEY uk_orderitem (order_id, selected_by_user_id, sku_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE inventory_movements (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sku_id BIGINT NOT NULL,
    order_id BIGINT NULL,
    movement_type VARCHAR(20) NOT NULL,
    on_hand_delta INT NOT NULL,
    reserved_delta INT NOT NULL,
    reason VARCHAR(240) NOT NULL,
    actor_user_id BIGINT NULL,
    idempotency_key VARCHAR(80) NULL,
    request_hash CHAR(64) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_movement_sku FOREIGN KEY (sku_id) REFERENCES product_skus(id),
    CONSTRAINT fk_movement_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_movement_actor FOREIGN KEY (actor_user_id) REFERENCES users(id),
    CONSTRAINT ck_movement_type CHECK (movement_type IN ('reserve','commit','release','adjust','restock')),
    CONSTRAINT ck_movement_key CHECK (
        (movement_type = 'adjust' AND actor_user_id IS NOT NULL AND idempotency_key IS NOT NULL
            AND request_hash IS NOT NULL AND on_hand_delta <> 0 AND reserved_delta = 0)
        OR (movement_type <> 'adjust' AND idempotency_key IS NULL AND request_hash IS NULL)),
    UNIQUE KEY uk_movement_key (actor_user_id, sku_id, idempotency_key),
    KEY idx_movement_order (order_id, id),
    KEY idx_movement_sku (sku_id, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
