-- 后管基础数据：首次初始化执行一次；不是应用启动时反复执行的种子。
-- 预置一个管理员账号及密码哈希；不导入模板真实账号、手机号、OAuth绑定或用户业务数据。
-- 已运行的后台按增量变更维护授权，勿重跑本文件恢复已撤销的权限。
SET NAMES utf8mb4;
SET time_zone = '+00:00';
START TRANSACTION;

INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('超级管理员', 'super_admin', '系统超级管理员，拥有所有权限', '1', '1');
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('管理员', 'admin', '系统管理员，拥有大部分权限', '1', '2');
INSERT INTO `roles` (`name`,`code`,`description`,`status`,`sort`) VALUES ('普通用户', 'user', '普通用户，拥有基本权限', '1', '3');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1', '-1', '系统管理', '/system', NULL, 'Setting', '1', '0', '0', 'M', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1001', '1', '用户管理', '/system/user', '/system/user/index', 'User', '1', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1002', '1', '菜单管理', '/system/menu', '/system/menu/index', 'Menu', '2', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('2', '-1', '首页', '/home', '/home/index', 'HomeFilled', '0', '0', '0', 'M', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('1003', '1', '角色管理', '/system/role', '/system/role/index', 'Avatar', '3', '0', '0', 'C', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('3', '-1', '系统工具', '/tool', '', 'Box', '2', '0', '0', 'M', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1765334818268_277', '3', '表单构建', '/tool/build', '/tool/build/index', 'CreditCard', '0', '0', '0', 'C', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1778841163540_899', '-1', 'AI', '/ai', '', 'Files', '3', '0', '0', 'M', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_1778841682940_869', 'menu_1778841163540_899', '知识库问答', '/ai/intelligentConversation', '/ai/intelligentConversation/index', '', '0', '0', '0', 'C', '', '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_ai_rag_evaluation', 'menu_1778841163540_899', '知识库检索评测', '/ai/rag-evaluation', '/ai/ragEvaluation/index', 'DataAnalysis', '1', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`path`,`component`,`icon`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_ai_page_agent', 'menu_1778841163540_899', '页面生成', '/ai/page-agent', '/ai/pageAgent/index', 'MagicStick', '2', '0', '0', 'C', NULL, '1');
INSERT INTO `menus` (`menu_id`,`parent_id`,`name`,`sort`,`hidden`,`is_full`,`type`,`buttonPermission`,`status`) VALUES ('menu_system_file_manage', '1001', '公开文件管理', 4, 0, 0, 'B', 'system:file:manage', 1);

-- 与当前 Controller @Permission 对齐，管理员可实际执行系统管理接口。
INSERT INTO menus (menu_id,parent_id,name,sort,hidden,is_full,type,buttonPermission,status) VALUES
('menu_system_user_list', '1001', '查询用户', 0, 0, 0, 'B', 'system:user:list', 1),
('menu_system_user_create', '1001', '新增用户', 1, 0, 0, 'B', 'system:user:create', 1),
('menu_system_user_update', '1001', '修改用户', 2, 0, 0, 'B', 'system:user:update', 1),
('menu_system_user_delete', '1001', '删除用户', 3, 0, 0, 'B', 'system:user:delete', 1),
('menu_system_user_export', '1001', '导出用户', 4, 0, 0, 'B', 'system:user:export', 1),
('menu_system_menu_list', '1002', '查询菜单', 0, 0, 0, 'B', 'system:menu:list', 1),
('menu_system_menu_create', '1002', '新增菜单', 1, 0, 0, 'B', 'system:menu:create', 1),
('menu_system_menu_update', '1002', '修改菜单', 2, 0, 0, 'B', 'system:menu:update', 1),
('menu_system_menu_delete', '1002', '删除菜单', 3, 0, 0, 'B', 'system:menu:delete', 1),
('menu_system_role_list', '1003', '查询角色', 0, 0, 0, 'B', 'system:role:list', 1),
('menu_system_role_create', '1003', '新增角色', 1, 0, 0, 'B', 'system:role:create', 1),
('menu_system_role_update', '1003', '修改角色', 2, 0, 0, 'B', 'system:role:update', 1),
('menu_system_role_delete', '1003', '删除角色', 3, 0, 0, 'B', 'system:role:delete', 1);

-- 超级管理员保留完整授权记录；admin具备当前模板管理能力。
INSERT INTO role_menus (role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code IN ('super_admin','admin') AND r.status=1 AND m.status=1;

-- 普通注册用户仅保留模板原有基础页面，不获得系统管理/文件写权限。
INSERT INTO role_menus (role_id,menu_id)
SELECT r.id,m.menu_id FROM roles r CROSS JOIN menus m
WHERE r.code='user' AND r.status=1 AND m.status=1
  AND m.type IN ('M','C')
  AND m.path IN ('/home','/ai','/ai/intelligentConversation','/ai/page-agent');

-- 默认管理员：密码说明见README，数据库仅保存预生成的Argon2id哈希。
INSERT INTO users (username,password,nickname,status,created_at,updated_at)
VALUES ('admin','$argon2id$v=19$m=16384,t=2,p=1$ZVVqPitN4iCd5OvK1+ZF3A$KKUGJ4e6hDQ3CZicBQGcRMVqGxuR3kf4WR5BPFl+JiQ','超级管理员',1,UTC_TIMESTAMP(),UTC_TIMESTAMP());

INSERT INTO user_roles (user_id,role_id,created_at,updated_at)
SELECT u.id,r.id,UTC_TIMESTAMP(),UTC_TIMESTAMP()
FROM users u CROSS JOIN roles r
WHERE u.username='admin' AND r.code='super_admin';

COMMIT;
