-- 开发、测试、生产统一库名；通过连接实例和凭据区分环境。
-- 此文件仅创建/选择数据库，不删除已有库。
SET NAMES utf8mb4;
SET time_zone = '+00:00';
CREATE DATABASE IF NOT EXISTS `dorm_pocket` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `dorm_pocket`;
