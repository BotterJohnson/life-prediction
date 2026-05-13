SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- 预测模型管理菜单
INSERT INTO `auth_menu` (`id`, `parent_id`, `menu_name`, `menu_code_uni`, `type`, `path`, `sort_level`, `icon`, `visible`, `status`, `created_by`, `created_at`) VALUES
(106, 100, '预测模型管理', 'system:predict-model', 'menu', '/app/system/predict-model', 6, 'hub', 1, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`), `path` = VALUES(`path`);

INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`) VALUES
(1014, 1, 106, 1, 'system', NOW()),
(2014, 2, 106, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);
