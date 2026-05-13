-- 为操作日志表添加 module 字段
-- 执行此脚本前请确保已选择正确的数据库

USE `life-prediction`;

-- 添加 module 字段
ALTER TABLE `sys_operation_log` 
ADD COLUMN `module` VARCHAR(100) NULL COMMENT '操作模块' AFTER `username`;

-- 更新现有数据：从 operation 字段中提取 module
-- 如果 operation 包含 " - "，则提取前面部分作为 module
UPDATE `sys_operation_log` 
SET `module` = SUBSTRING_INDEX(`operation`, ' - ', 1)
WHERE `operation` LIKE '% - %';

-- 更新 operation 字段：移除 module 前缀
UPDATE `sys_operation_log` 
SET `operation` = SUBSTRING_INDEX(`operation`, ' - ', -1)
WHERE `operation` LIKE '% - %';

-- 验证
SELECT id, module, operation FROM `sys_operation_log` LIMIT 10;
