ALTER TABLE categories
    ADD COLUMN icon_url VARCHAR(2048) NULL COMMENT '分类图标 HTTPS 地址' AFTER name;
