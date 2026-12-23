-- 已有库增量更新：新增个人购物袋两张表，仅执行一次。
-- 前置：customers、product_variants 已存在，customer_carts、cart_items 尚未创建。
-- 使用最新 schema.sql 初始化的新库已包含本变更，无需再执行。
SET NAMES utf8mb4;
USE dorm_pocket;

CREATE TABLE customer_carts (
  customer_id BIGINT NOT NULL COMMENT '购物袋所属客户',
  created_at DATETIME(6) NOT NULL COMMENT '购物袋首次创建时间',
  PRIMARY KEY (customer_id),
  CONSTRAINT fk_customer_carts_customer_id FOREIGN KEY (customer_id) REFERENCES customers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户购物袋，写入时锁定本行';

CREATE TABLE cart_items (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物袋条目ID',
  PRIMARY KEY (id),
  customer_id BIGINT NOT NULL COMMENT '所属客户',
  variant_id BIGINT NOT NULL COMMENT '选购规格',
  quantity INT NOT NULL COMMENT '选购数量',
  selected TINYINT NOT NULL DEFAULT 1 COMMENT '是否勾选参与结算',
  created_at DATETIME(6) NOT NULL COMMENT '首次加购时间',
  updated_at DATETIME(6) NOT NULL COMMENT '最近修改时间',
  UNIQUE KEY uq_cart_items_customer_variant (customer_id, variant_id),
  KEY ix_cart_items_customer_id (customer_id, id),
  CONSTRAINT fk_cart_items_customer_id FOREIGN KEY (customer_id) REFERENCES customer_carts (customer_id),
  CONSTRAINT fk_cart_items_variant_id FOREIGN KEY (variant_id) REFERENCES product_variants (id),
  CONSTRAINT ck_cart_items_quantity CHECK (quantity BETWEEN 1 AND 99),
  CONSTRAINT ck_cart_items_selected CHECK (selected IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='客户普通购物袋';
