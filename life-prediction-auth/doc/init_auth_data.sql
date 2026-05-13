-- ========================================
-- 初始化认证授权数据脚本
-- 包含：角色、权限、角色权限关联、用户角色关联
-- ========================================

-- 使用数据库
USE `life-prediction`;

-- ========================================
-- 1. 初始化角色数据
-- ========================================
INSERT INTO `auth_role` (`id`, `role_code`, `role_name`, `role_level`, `scope_type`, `status`, `is_system`, `sort`, `remark`, `deleted`) VALUES
-- 系统管理层
(1, 'root', '超级管理员', 1, 4, 1, 1, 1, '系统最高权限,不可删除', 0),
(2, 'system_admin', '系统管理员', 2, 4, 1, 1, 2, '平台运营管理', 0),
(3, 'security_admin', '安全管理员', 3, 4, 1, 1, 3, '数据安全、审计日志管理', 0),
-- 医疗机构层
(10, 'hospital_admin', '医院管理员', 10, 3, 1, 0, 10, '医院账号管理、数据统计', 0),
(11, 'doctor', '医生', 11, 2, 1, 0, 11, '查看患者数据、开具建议', 0),
(12, 'nurse', '护士', 12, 2, 1, 0, 12, '录入健康数据、协助医生', 0),
(13, 'medical_tech', '医技人员', 13, 2, 1, 0, 13, '上传检验报告、影像数据', 0),
-- 数据分析层
(20, 'data_analyst', '数据分析师', 20, 4, 1, 0, 20, '查看脱敏数据、生成报表', 0),
(21, 'researcher', '科研人员', 21, 4, 1, 0, 21, '访问匿名化数据集', 0),
-- 业务运营层
(30, 'customer_service', '客服', 30, 1, 1, 0, 30, '处理用户咨询、问题工单', 0),
(31, 'content_operator', '内容运营', 31, 1, 1, 0, 31, '健康知识编辑发布', 0),
-- 普通用户层
(100, 'normal_user', '普通用户', 100, 1, 1, 0, 100, '个人健康数据管理', 0),
(101, 'vip_user', 'VIP用户', 101, 1, 1, 0, 101, '高级功能、优先服务', 0),
(102, 'family_user', '家庭用户', 102, 1, 1, 0, 102, '管理家庭成员健康档案', 0),
-- 第三方集成
(200, 'wearable_device', '可穿戴设备', 200, 1, 1, 0, 200, '上传设备数据', 0),
(201, 'third_party_app', '第三方应用', 201, 1, 1, 0, 201, 'API接口调用', 0)
ON DUPLICATE KEY UPDATE `role_name` = VALUES(`role_name`), `remark` = VALUES(`remark`);

-- ========================================
-- 2. 初始化权限数据
-- ========================================
INSERT INTO `auth_permission` (`id`, `parent_id`, `permission_code`, `permission_name`, `permission_type`, `path`, `api_url`, `api_method`, `status`, `visible`, `sort`, `remark`, `deleted`) VALUES
-- 系统管理权限 (1xx)
(101, 0, 'system:user:view', '查看用户列表', 4, NULL, '/user/**', 'GET', 1, 1, 101, '查看用户列表权限', 0),
(102, 0, 'system:user:create', '创建用户', 4, NULL, '/user/register', 'POST', 1, 1, 102, '创建用户权限', 0),
(103, 0, 'system:user:edit', '编辑用户', 4, NULL, '/user/update*', 'POST', 1, 1, 103, '编辑用户权限', 0),
(104, 0, 'system:user:delete', '删除用户', 4, NULL, '/user/delete*', 'POST', 1, 1, 104, '删除用户权限', 0),
(105, 0, 'system:user:reset-pwd', '重置密码', 4, NULL, '/user/resetPassword', 'POST', 1, 1, 105, '重置密码权限', 0),
(111, 0, 'system:role:view', '查看角色', 4, NULL, '/role/**', 'GET', 1, 1, 111, '查看角色权限', 0),
(112, 0, 'system:role:create', '创建角色', 4, NULL, '/role/create', 'POST', 1, 1, 112, '创建角色权限', 0),
(113, 0, 'system:role:edit', '编辑角色', 4, NULL, '/role/update', 'POST', 1, 1, 113, '编辑角色权限', 0),
(114, 0, 'system:role:delete', '删除角色', 4, NULL, '/role/delete', 'POST', 1, 1, 114, '删除角色权限', 0),
(115, 0, 'system:role:assign', '分配权限', 4, NULL, '/role/assign*', 'POST', 1, 1, 115, '分配权限权限', 0),
(121, 0, 'system:menu:view', '查看菜单', 4, NULL, '/menu/**', 'GET', 1, 1, 121, '查看菜单权限', 0),
(122, 0, 'system:menu:edit', '编辑菜单', 4, NULL, '/menu/**', 'POST', 1, 1, 122, '编辑菜单权限', 0),
(131, 0, 'system:log:view', '查看日志', 4, NULL, '/log/**', 'GET', 1, 1, 131, '查看日志权限', 0),
(132, 0, 'system:log:export', '导出日志', 4, NULL, '/log/export', 'GET', 1, 1, 132, '导出日志权限', 0),
(141, 0, 'system:config:view', '查看配置', 4, NULL, '/config/**', 'GET', 1, 1, 141, '查看配置权限', 0),
(142, 0, 'system:config:edit', '修改配置', 4, NULL, '/config/**', 'POST', 1, 1, 142, '修改配置权限', 0),

-- 健康数据权限 (2xx)
(201, 0, 'health:data:view:self', '查看本人数据', 4, NULL, '/health/self/**', 'GET', 1, 1, 201, '查看本人健康数据', 0),
(202, 0, 'health:data:view:all', '查看所有数据', 4, NULL, '/health/**', 'GET', 1, 1, 202, '查看所有健康数据', 0),
(203, 0, 'health:data:edit:self', '编辑本人数据', 4, NULL, '/health/self/**', 'POST', 1, 1, 203, '编辑本人健康数据', 0),
(204, 0, 'health:data:edit:all', '编辑所有数据', 4, NULL, '/health/**', 'POST', 1, 1, 204, '编辑所有健康数据', 0),
(205, 0, 'health:data:delete', '删除健康数据', 4, NULL, '/health/delete*', 'POST', 1, 1, 205, '删除健康数据', 0),
(206, 0, 'health:data:export', '导出健康数据', 4, NULL, '/health/export', 'GET', 1, 1, 206, '导出健康数据', 0),
(207, 0, 'health:data:sensitive:view', '查看敏感数据', 4, NULL, '/health/sensitive/**', 'GET', 1, 1, 207, '查看敏感数据(基因等)', 0),

-- 预测功能权限 (3xx)
(301, 0, 'predict:submit', '提交预测请求', 4, NULL, '/predict/submit', 'POST', 1, 1, 301, '提交预测请求', 0),
(302, 0, 'predict:result:view', '查看预测结果', 4, NULL, '/predict/result/**', 'GET', 1, 1, 302, '查看预测结果', 0),
(303, 0, 'predict:batch', '批量预测', 4, NULL, '/predict/batch', 'POST', 1, 1, 303, '批量预测', 0),
(304, 0, 'predict:advanced', '高级预测功能', 4, NULL, '/predict/advanced/**', '*', 1, 1, 304, '高级预测功能', 0),

-- 报告权限 (4xx)
(401, 0, 'report:generate', '生成报告', 4, NULL, '/report/generate', 'POST', 1, 1, 401, '生成报告', 0),
(402, 0, 'report:view:self', '查看本人报告', 4, NULL, '/report/self/**', 'GET', 1, 1, 402, '查看本人报告', 0),
(403, 0, 'report:view:all', '查看所有报告', 4, NULL, '/report/**', 'GET', 1, 1, 403, '查看所有报告', 0),
(404, 0, 'report:download', '下载报告', 4, NULL, '/report/download/**', 'GET', 1, 1, 404, '下载报告', 0),
(405, 0, 'report:share', '分享报告', 4, NULL, '/report/share', 'POST', 1, 1, 405, '分享报告', 0),

-- 医院管理权限 (5xx)
(501, 0, 'hospital:patient:view', '查看患者列表', 4, NULL, '/hospital/patient/**', 'GET', 1, 1, 501, '查看患者列表', 0),
(502, 0, 'hospital:patient:detail', '查看患者详情', 4, NULL, '/hospital/patient/detail/**', 'GET', 1, 1, 502, '查看患者详情', 0),
(503, 0, 'hospital:patient:assign', '分配患者', 4, NULL, '/hospital/patient/assign', 'POST', 1, 1, 503, '分配患者', 0),
(504, 0, 'hospital:diagnosis:add', '添加诊断', 4, NULL, '/hospital/diagnosis/**', 'POST', 1, 1, 504, '添加诊断', 0),
(505, 0, 'hospital:prescription:add', '开具处方', 4, NULL, '/hospital/prescription/**', 'POST', 1, 1, 505, '开具处方', 0),
(506, 0, 'hospital:data:upload', '上传检查数据', 4, NULL, '/hospital/data/upload', 'POST', 1, 1, 506, '上传检查数据', 0),

-- 数据分析权限 (6xx)
(601, 0, 'analysis:dashboard:view', '查看数据看板', 4, NULL, '/analysis/dashboard/**', 'GET', 1, 1, 601, '查看数据看板', 0),
(602, 0, 'analysis:report:create', '创建分析报告', 4, NULL, '/analysis/report/**', 'POST', 1, 1, 602, '创建分析报告', 0),
(603, 0, 'analysis:data:export', '导出分析数据', 4, NULL, '/analysis/export', 'GET', 1, 1, 603, '导出分析数据', 0),
(604, 0, 'analysis:anonymized:access', '访问匿名化数据', 4, NULL, '/analysis/anonymized/**', 'GET', 1, 1, 604, '访问匿名化数据', 0),

-- API权限 (7xx)
(701, 0, 'api:call', '调用API接口', 4, NULL, '/api/**', '*', 1, 1, 701, '调用API接口', 0),
(702, 0, 'api:device:upload', '上传设备数据', 4, NULL, '/api/device/upload', 'POST', 1, 1, 702, '上传设备数据', 0)
ON DUPLICATE KEY UPDATE `permission_name` = VALUES(`permission_name`), `remark` = VALUES(`remark`);

-- ========================================
-- 3. 初始化角色权限关联数据
-- ========================================

-- 超级管理员(root) - 拥有所有权限
INSERT INTO `auth_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(1001, 1, 101), (1002, 1, 102), (1003, 1, 103), (1004, 1, 104), (1005, 1, 105),
(1006, 1, 111), (1007, 1, 112), (1008, 1, 113), (1009, 1, 114), (1010, 1, 115),
(1011, 1, 121), (1012, 1, 122), (1013, 1, 131), (1014, 1, 132), (1015, 1, 141), (1016, 1, 142),
(1017, 1, 201), (1018, 1, 202), (1019, 1, 203), (1020, 1, 204), (1021, 1, 205), (1022, 1, 206), (1023, 1, 207),
(1024, 1, 301), (1025, 1, 302), (1026, 1, 303), (1027, 1, 304),
(1028, 1, 401), (1029, 1, 402), (1030, 1, 403), (1031, 1, 404), (1032, 1, 405),
(1033, 1, 501), (1034, 1, 502), (1035, 1, 503), (1036, 1, 504), (1037, 1, 505), (1038, 1, 506),
(1039, 1, 601), (1040, 1, 602), (1041, 1, 603), (1042, 1, 604),
(1043, 1, 701), (1044, 1, 702)
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- 系统管理员(system_admin) - 系统管理权限
INSERT INTO `auth_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(2001, 2, 101), (2002, 2, 102), (2003, 2, 103), (2004, 2, 104), (2005, 2, 105),
(2006, 2, 111), (2007, 2, 112), (2008, 2, 113), (2009, 2, 114), (2010, 2, 115),
(2011, 2, 121), (2012, 2, 122), (2013, 2, 131), (2014, 2, 132), (2015, 2, 141), (2016, 2, 142)
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- 安全管理员(security_admin) - 日志和配置权限
INSERT INTO `auth_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(3001, 3, 101), (3002, 3, 131), (3003, 3, 132), (3004, 3, 141)
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- 医生(doctor) - 医疗相关权限
INSERT INTO `auth_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(4001, 11, 201), (4002, 11, 202), (4003, 11, 203), (4004, 11, 207),
(4005, 11, 301), (4006, 11, 302), (4007, 11, 304),
(4008, 11, 401), (4009, 11, 402), (4010, 11, 403), (4011, 11, 404),
(4012, 11, 501), (4013, 11, 502), (4014, 11, 504), (4015, 11, 505)
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- 普通用户(normal_user) - 基础权限
INSERT INTO `auth_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(5001, 100, 201), (5002, 100, 203),
(5003, 100, 301), (5004, 100, 302),
(5005, 100, 401), (5006, 100, 402), (5007, 100, 404), (5008, 100, 405)
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- VIP用户(vip_user) - 增强权限
INSERT INTO `auth_role_permission` (`id`, `role_id`, `permission_id`) VALUES
(6001, 101, 201), (6002, 101, 203), (6003, 101, 206),
(6004, 101, 301), (6005, 101, 302), (6006, 101, 304),
(6007, 101, 401), (6008, 101, 402), (6009, 101, 404), (6010, 101, 405)
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- ========================================
-- 4. 为现有用户分配角色（将第一个用户设为超级管理员）
-- ========================================

-- 查询现有用户并分配超级管理员角色
-- 注意：这里假设第一个用户应该是超级管理员
INSERT INTO `auth_user_role` (`id`, `user_id`, `role_id`, `effective_time`, `create_time`)
SELECT 
    FLOOR(RAND() * 9000000000000000000) + 1000000000000000000 as id,
    u.id as user_id, 
    1 as role_id,  -- root角色ID
    NOW() as effective_time,
    NOW() as create_time
FROM `auth_user` u 
WHERE u.deleted = 0 
ORDER BY u.create_time ASC 
LIMIT 1
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);

-- ========================================
-- 5. 验证数据
-- ========================================
-- 查看角色数量
SELECT '角色数量' as item, COUNT(*) as count FROM `auth_role` WHERE deleted = 0;
-- 查看权限数量
SELECT '权限数量' as item, COUNT(*) as count FROM `auth_permission` WHERE deleted = 0;
-- 查看角色权限关联数量
SELECT '角色权限关联数量' as item, COUNT(*) as count FROM `auth_role_permission`;
-- 查看用户角色关联数量
SELECT '用户角色关联数量' as item, COUNT(*) as count FROM `auth_user_role`;


-- ========================================
-- 6. 初始化菜单数据
-- ========================================
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

INSERT INTO `auth_menu` (`id`, `parent_id`, `menu_name`, `menu_code_uni`, `type`, `path`, `sort_level`, `icon`, `visible`, `status`, `created_by`, `created_at`) VALUES
-- 顶级菜单
(1, 0, '仪表盘', 'dashboard', 'menu', '/app/dashboard', 1, 'dashboard', 1, 1, 'system', NOW()),
(2, 0, '健康数据', 'health', 'menu', '/app/personal-health', 2, 'favorite', 1, 1, 'system', NOW()),
(3, 0, '寿命预测', 'prediction', 'menu', '/app/prediction', 3, 'analytics', 1, 1, 'system', NOW()),
(4, 0, 'AI助手', 'ai-chat', 'menu', '/app/ai-chat', 4, 'smart_toy', 1, 1, 'system', NOW()),
(5, 0, '体检报告', 'checkup', 'menu', '/app/checkup-report', 5, 'description', 1, 1, 'system', NOW()),
(6, 0, '国家数据', 'country-data', 'menu', '/app/country-data', 6, 'public', 1, 1, 'system', NOW()),
(7, 0, '设置', 'settings', 'menu', '/app/settings', 99, 'settings', 1, 1, 'system', NOW()),

-- 系统管理菜单（仅管理员可见）
(100, 0, '系统管理', 'system', 'menu', '/app/system', 100, 'admin_panel_settings', 1, 1, 'system', NOW()),
(101, 100, '用户管理', 'system:user', 'menu', '/app/system/user', 1, 'group', 1, 1, 'system', NOW()),
(102, 100, '角色管理', 'system:role', 'menu', '/app/system/role', 2, 'shield_person', 1, 1, 'system', NOW()),
(103, 100, '菜单管理', 'system:menu', 'menu', '/app/system/menu', 3, 'menu', 1, 1, 'system', NOW()),
(104, 100, '权限管理', 'system:permission', 'menu', '/app/system/permission', 4, 'key', 1, 1, 'system', NOW()),
(105, 100, '操作日志', 'system:log', 'menu', '/app/system/log', 5, 'history', 1, 1, 'system', NOW()),
(106, 100, '预测模型管理', 'system:predict-model', 'menu', '/app/system/predict-model', 6, 'hub', 1, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`), `path` = VALUES(`path`);

-- ========================================
-- 7. 初始化角色菜单关联数据
-- ========================================

-- 超级管理员(root, id=1) - 所有菜单
INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`) VALUES
(1001, 1, 1, 1, 'system', NOW()),
(1002, 1, 2, 1, 'system', NOW()),
(1003, 1, 3, 1, 'system', NOW()),
(1004, 1, 4, 1, 'system', NOW()),
(1005, 1, 5, 1, 'system', NOW()),
(1006, 1, 6, 1, 'system', NOW()),
(1007, 1, 7, 1, 'system', NOW()),
(1008, 1, 100, 1, 'system', NOW()),
(1009, 1, 101, 1, 'system', NOW()),
(1010, 1, 102, 1, 'system', NOW()),
(1011, 1, 103, 1, 'system', NOW()),
(1012, 1, 104, 1, 'system', NOW()),
(1013, 1, 105, 1, 'system', NOW()),
(1014, 1, 106, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);

-- 系统管理员(system_admin, id=2) - 所有菜单
INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`) VALUES
(2001, 2, 1, 1, 'system', NOW()),
(2002, 2, 2, 1, 'system', NOW()),
(2003, 2, 3, 1, 'system', NOW()),
(2004, 2, 4, 1, 'system', NOW()),
(2005, 2, 5, 1, 'system', NOW()),
(2006, 2, 6, 1, 'system', NOW()),
(2007, 2, 7, 1, 'system', NOW()),
(2008, 2, 100, 1, 'system', NOW()),
(2009, 2, 101, 1, 'system', NOW()),
(2010, 2, 102, 1, 'system', NOW()),
(2011, 2, 103, 1, 'system', NOW()),
(2012, 2, 104, 1, 'system', NOW()),
(2013, 2, 105, 1, 'system', NOW()),
(2014, 2, 106, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);

-- 医生(doctor, id=11) - 业务菜单
INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`) VALUES
(3001, 11, 1, 1, 'system', NOW()),
(3002, 11, 2, 1, 'system', NOW()),
(3003, 11, 3, 1, 'system', NOW()),
(3004, 11, 4, 1, 'system', NOW()),
(3005, 11, 5, 1, 'system', NOW()),
(3006, 11, 6, 1, 'system', NOW()),
(3007, 11, 7, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);

-- 普通用户(normal_user, id=100) - 基础菜单
INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`) VALUES
(4001, 100, 1, 1, 'system', NOW()),
(4002, 100, 2, 1, 'system', NOW()),
(4003, 100, 3, 1, 'system', NOW()),
(4004, 100, 4, 1, 'system', NOW()),
(4005, 100, 7, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);

-- VIP用户(vip_user, id=101) - 增强菜单
INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`) VALUES
(5001, 101, 1, 1, 'system', NOW()),
(5002, 101, 2, 1, 'system', NOW()),
(5003, 101, 3, 1, 'system', NOW()),
(5004, 101, 4, 1, 'system', NOW()),
(5005, 101, 5, 1, 'system', NOW()),
(5006, 101, 6, 1, 'system', NOW()),
(5007, 101, 7, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);

-- ========================================
-- 8. 验证菜单数据
-- ========================================
SELECT '菜单数量' as item, COUNT(*) as count FROM `auth_menu` WHERE status = 1;
SELECT '角色菜单关联数量' as item, COUNT(*) as count FROM `auth_role_menu` WHERE is_active = 1;

-- 查看各角色的菜单
SELECT r.role_name, GROUP_CONCAT(m.menu_name ORDER BY m.sort_level) as menus
FROM auth_role r
LEFT JOIN auth_role_menu rm ON r.id = rm.role_id AND rm.is_active = 1
LEFT JOIN auth_menu m ON rm.menu_id = m.id AND m.status = 1
WHERE r.deleted = 0
GROUP BY r.id, r.role_name
ORDER BY r.role_level;
