CREATE TABLE user_addresses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    service_location_id BIGINT NOT NULL,
    room VARCHAR(40),
    contact_name VARCHAR(80) NOT NULL,
    contact_phone VARCHAR(32) NOT NULL,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    default_user_id BIGINT GENERATED ALWAYS AS (CASE WHEN is_default = 1 THEN user_id ELSE NULL END) STORED,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_addresses_default_user (default_user_id),
    KEY idx_addresses_user (user_id, is_default, id),
    KEY idx_addresses_location (service_location_id),
    CONSTRAINT fk_addresses_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_addresses_location FOREIGN KEY (service_location_id) REFERENCES service_locations (id),
    CONSTRAINT chk_addresses_default CHECK (is_default IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
