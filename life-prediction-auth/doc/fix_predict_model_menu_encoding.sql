SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

UPDATE `auth_menu`
SET
    `parent_id` = 100,
    `menu_name` = '预测模型管理',
    `menu_code_uni` = 'system:predict-model',
    `type` = 'menu',
    `path` = '/app/system/predict-model',
    `sort_level` = 6,
    `icon` = 'hub',
    `visible` = 1,
    `status` = 1
WHERE `id` = 106
   OR `menu_code_uni` = 'system:predict-model'
   OR `path` = '/app/system/predict-model';

INSERT INTO `auth_role_menu` (`id`, `role_id`, `menu_id`, `is_active`, `created_by`, `created_at`)
VALUES
    (1014, 1, 106, 1, 'system', NOW()),
    (2014, 2, 106, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE `is_active` = VALUES(`is_active`);
