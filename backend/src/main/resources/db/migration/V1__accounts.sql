CREATE TABLE users (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  password_hash TEXT NOT NULL,
  password_changed_at DATETIME(6) NOT NULL,
  nickname VARCHAR(64) NOT NULL,
  phone VARCHAR(32),
  role VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  UNIQUE KEY uk_users_username (username),
  CONSTRAINT ck_users_username CHECK (REGEXP_LIKE(username, '^[a-z0-9_]{4,32}$', 'c')),
  CONSTRAINT ck_users_role CHECK (role IN ('student', 'operator', 'courier')),
  CONSTRAINT ck_users_status CHECK (status IN ('active', 'disabled'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE user_sessions (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  expires_at DATETIME(6) NOT NULL,
  revoked_at DATETIME(6),
  created_at DATETIME(6) NOT NULL,
  UNIQUE KEY uk_user_sessions_token_hash (token_hash),
  KEY ix_user_sessions_user_revoked (user_id, revoked_at),
  KEY ix_user_sessions_expires (expires_at),
  CONSTRAINT fk_user_sessions_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT ck_user_sessions_time CHECK (expires_at > created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
