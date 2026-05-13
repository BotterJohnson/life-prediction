-- 添加问卷管理菜单
-- 注意：需要根据实际的父菜单ID调整parent_id

-- 查找系统管理菜单的ID
SET @system_menu_id = (SELECT id FROM auth_menu WHERE name = '系统管理' AND type = 1 LIMIT 1);

-- 如果没有系统管理菜单，先创建
INSERT INTO auth_menu (parent_id, name, path, component, icon, type, sort_order, status, create_time, update_time)
SELECT 0, '系统管理', '/app/system', '', 'settings', 1, 90, 1, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM auth_menu WHERE name = '系统管理' AND type = 1);

-- 重新获取系统管理菜单ID
SET @system_menu_id = (SELECT id FROM auth_menu WHERE name = '系统管理' AND type = 1 LIMIT 1);

-- 插入问卷管理菜单
INSERT INTO auth_menu (parent_id, name, path, component, icon, type, sort_order, status, create_time, update_time)
VALUES (@system_menu_id, '问卷管理', '/app/system/questionnaire', 'system/questionnaire', 'quiz', 2, 60, 1, NOW(), NOW());

-- 获取刚插入的问卷管理菜单ID
SET @questionnaire_menu_id = LAST_INSERT_ID();

-- 插入问卷管理的权限
INSERT INTO auth_permission (menu_id, permission_code, permission_name, create_time, update_time)
VALUES 
(@questionnaire_menu_id, 'system:questionnaire:view', '查看问卷', NOW(), NOW()),
(@questionnaire_menu_id, 'system:questionnaire:add', '新增题目', NOW(), NOW()),
(@questionnaire_menu_id, 'system:questionnaire:edit', '编辑题目', NOW(), NOW()),
(@questionnaire_menu_id, 'system:questionnaire:delete', '删除题目', NOW(), NOW()),
(@questionnaire_menu_id, 'system:questionnaire:reorder', '调整顺序', NOW(), NOW());

-- 为管理员角色分配问卷管理菜单权限（假设管理员角色ID为1）
INSERT INTO auth_role_menu (role_id, menu_id, create_time)
SELECT 1, @questionnaire_menu_id, NOW()
WHERE NOT EXISTS (SELECT 1 FROM auth_role_menu WHERE role_id = 1 AND menu_id = @questionnaire_menu_id);

-- 为管理员角色分配问卷管理的所有权限
INSERT INTO auth_role_permission (role_id, permission_id, create_time)
SELECT 1, id, NOW()
FROM auth_permission
WHERE menu_id = @questionnaire_menu_id
AND NOT EXISTS (
    SELECT 1 FROM auth_role_permission 
    WHERE role_id = 1 AND permission_id = auth_permission.id
);

SELECT '问卷管理菜单添加成功！' AS message;
