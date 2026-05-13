-- 问卷表
CREATE TABLE `questionnaire` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '问卷ID',
  `title` VARCHAR(200) NOT NULL COMMENT '问卷标题',
  `description` TEXT COMMENT '问卷描述',
  `age_group` VARCHAR(20) NOT NULL COMMENT '适用年龄段: 0-29, 30-59, 60+',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
  `version` INT NOT NULL DEFAULT 1 COMMENT '版本号',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `create_by` BIGINT COMMENT '创建人ID',
  `update_by` BIGINT COMMENT '更新人ID',
  PRIMARY KEY (`id`),
  INDEX `idx_age_group` (`age_group`),
  INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问卷表';

-- 问卷题目表
CREATE TABLE `questionnaire_question` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '题目ID',
  `questionnaire_id` BIGINT NOT NULL COMMENT '问卷ID',
  `question_key` VARCHAR(100) NOT NULL COMMENT '题目唯一标识(用于API字段名)',
  `question_type` VARCHAR(20) NOT NULL COMMENT '题目类型: slider-滑块, radio-单选, checkbox-多选, input-输入框',
  `title_zh` VARCHAR(500) NOT NULL COMMENT '题目标题(中文)',
  `title_en` VARCHAR(500) COMMENT '题目标题(英文)',
  `description_zh` TEXT COMMENT '题目描述(中文)',
  `description_en` TEXT COMMENT '题目描述(英文)',
  `icon` VARCHAR(100) COMMENT 'Material Symbols图标名称',
  `icon_color` VARCHAR(50) COMMENT '图标颜色',
  `required` TINYINT NOT NULL DEFAULT 1 COMMENT '是否必填: 0-否 1-是',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序序号',
  `step_number` INT NOT NULL DEFAULT 1 COMMENT '所属步骤',
  `config` JSON COMMENT '题目配置(min/max/options等)',
  `default_value` VARCHAR(200) COMMENT '默认值',
  `validation_rule` VARCHAR(500) COMMENT '验证规则',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_questionnaire_key` (`questionnaire_id`, `question_key`),
  INDEX `idx_questionnaire_id` (`questionnaire_id`),
  INDEX `idx_sort_order` (`sort_order`),
  CONSTRAINT `fk_question_questionnaire` FOREIGN KEY (`questionnaire_id`) REFERENCES `questionnaire` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问卷题目表';

-- 用户问卷答案表
CREATE TABLE `questionnaire_answer` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '答案ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `questionnaire_id` BIGINT NOT NULL COMMENT '问卷ID',
  `question_id` BIGINT NOT NULL COMMENT '题目ID',
  `answer_value` TEXT NOT NULL COMMENT '答案值',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_question` (`user_id`, `question_id`),
  INDEX `idx_user_questionnaire` (`user_id`, `questionnaire_id`),
  CONSTRAINT `fk_answer_question` FOREIGN KEY (`question_id`) REFERENCES `questionnaire_question` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户问卷答案表';

-- 插入初始问卷数据 (0-29岁)
INSERT INTO `questionnaire` (`title`, `description`, `age_group`, `status`, `version`) 
VALUES ('青年健康问卷', '适用于18-29岁年龄段的健康评估问卷', '0-29', 1, 1);

SET @questionnaire_id_0_29 = LAST_INSERT_ID();

-- 0-29岁问卷题目
INSERT INTO `questionnaire_question` 
(`questionnaire_id`, `question_key`, `question_type`, `title_zh`, `title_en`, `icon`, `icon_color`, `required`, `sort_order`, `step_number`, `config`, `default_value`) 
VALUES
-- 步骤1: 基本信息
(@questionnaire_id_0_29, 'age', 'slider', '您的年龄', 'Your Age', 'cake', 'text-primary', 1, 1, 1, '{"min": 18, "max": 29, "unit": "岁", "unit_en": "years"}', '25'),

-- 步骤2: 遗传因素
(@questionnaire_id_0_29, 'parents_avg_age', 'slider', '父母平均寿命', 'Parents Average Lifespan', 'family_restroom', 'text-primary', 1, 2, 2, '{"min": 50, "max": 100, "unit": "岁", "unit_en": "years"}', '75'),
(@questionnaire_id_0_29, 'grand_longevity', 'radio', '家族长寿史', 'Family Longevity History', 'elderly', 'text-primary', 1, 3, 2, '{"options": [{"value": false, "label_zh": "无", "label_en": "No"}, {"value": true, "label_zh": "有", "label_en": "Yes"}]}', 'false'),
(@questionnaire_id_0_29, 'parents_education', 'slider', '父母教育程度', 'Parents Education Level', 'school', 'text-primary', 1, 4, 2, '{"min": 0, "max": 10, "unit": "级", "unit_en": "level"}', '5'),
(@questionnaire_id_0_29, 'birth_health_score', 'slider', '出生健康评分', 'Birth Health Score', 'health_and_safety', 'text-primary', 1, 5, 2, '{"min": 0, "max": 10, "step": 0.5, "unit": "分", "unit_en": "points"}', '8'),
(@questionnaire_id_0_29, 'current_education', 'slider', '当前教育程度', 'Current Education Level', 'school', 'text-primary', 1, 6, 2, '{"min": 0, "max": 10, "unit": "级", "unit_en": "level"}', '5'),

-- 步骤3: 心理与行为
(@questionnaire_id_0_29, 'risk_taking_score', 'slider', '冒险倾向评分', 'Risk Taking Score', 'warning', 'text-orange-500', 1, 7, 3, '{"min": 0, "max": 100, "unit": "分", "unit_en": "points"}', '30'),
(@questionnaire_id_0_29, 'mental_stability', 'radio', '心理稳定性', 'Mental Stability', 'psychology', 'text-primary', 1, 8, 3, '{"options": [{"value": false, "label_zh": "不稳定", "label_en": "Unstable"}, {"value": true, "label_zh": "稳定", "label_en": "Stable"}]}', 'true');

-- 插入初始问卷数据 (30-59岁)
INSERT INTO `questionnaire` (`title`, `description`, `age_group`, `status`, `version`) 
VALUES ('中年健康问卷', '适用于30-59岁年龄段的健康评估问卷', '30-59', 1, 1);

SET @questionnaire_id_30_59 = LAST_INSERT_ID();

-- 30-59岁问卷题目
INSERT INTO `questionnaire_question` 
(`questionnaire_id`, `question_key`, `question_type`, `title_zh`, `title_en`, `icon`, `icon_color`, `required`, `sort_order`, `step_number`, `config`, `default_value`) 
VALUES
-- 步骤1: 基本信息
(@questionnaire_id_30_59, 'age', 'slider', '您的年龄', 'Your Age', 'cake', 'text-primary', 1, 1, 1, '{"min": 30, "max": 59, "unit": "岁", "unit_en": "years"}', '45'),

-- 步骤2: 生活习惯
(@questionnaire_id_30_59, 'smoking', 'radio', '吸烟状态', 'Smoking Status', 'smoking_rooms', 'text-orange-500', 1, 2, 2, '{"options": [{"value": false, "label_zh": "不吸烟", "label_en": "Non-smoker", "icon": "smoke_free", "icon_color": "text-green-500"}, {"value": true, "label_zh": "吸烟", "label_en": "Smoker", "icon": "smoking_rooms", "icon_color": "text-red-500"}]}', 'false'),
(@questionnaire_id_30_59, 'smoking_years', 'slider', '吸烟年数', 'Years of Smoking', 'schedule', 'text-orange-500', 0, 3, 2, '{"min": 0, "max": 40, "unit": "年", "unit_en": "years", "showIf": {"field": "smoking", "value": true}}', '0'),
(@questionnaire_id_30_59, 'drinking', 'radio', '饮酒状态', 'Drinking Status', 'local_bar', 'text-purple-500', 1, 4, 2, '{"options": [{"value": false, "label_zh": "不饮酒", "label_en": "Non-drinker"}, {"value": true, "label_zh": "饮酒", "label_en": "Drinker"}]}', 'false'),
(@questionnaire_id_30_59, 'alcohol_years', 'slider', '饮酒年数', 'Years of Drinking', 'schedule', 'text-purple-500', 0, 5, 2, '{"min": 0, "max": 40, "unit": "年", "unit_en": "years", "showIf": {"field": "drinking", "value": true}}', '0'),

-- 步骤3: 健康指标
(@questionnaire_id_30_59, 'sbp', 'slider', '收缩压', 'Systolic Blood Pressure', 'cardiology', 'text-red-500', 1, 6, 3, '{"min": 90, "max": 180, "unit": "mmHg", "unit_en": "mmHg"}', '120'),
(@questionnaire_id_30_59, 'bmi', 'slider', 'BMI指数', 'BMI Index', 'calculate', 'text-purple-500', 1, 7, 3, '{"min": 15, "max": 40, "step": 0.1, "unit": "", "unit_en": ""}', '22.5'),
(@questionnaire_id_30_59, 'waist_circum', 'slider', '腰围', 'Waist Circumference', 'straighten', 'text-blue-500', 1, 8, 3, '{"min": 60, "max": 120, "unit": "cm", "unit_en": "cm"}', '80'),
(@questionnaire_id_30_59, 'activity_level', 'slider', '运动水平', 'Activity Level', 'directions_run', 'text-green-500', 1, 9, 3, '{"min": 0, "max": 100, "unit": "%", "unit_en": "%"}', '50'),

-- 步骤4: 环境因素
(@questionnaire_id_30_59, 'family_history', 'radio', '家族病史', 'Family Medical History', 'medical_information', 'text-red-500', 1, 10, 4, '{"options": [{"value": false, "label_zh": "无", "label_en": "No"}, {"value": true, "label_zh": "有", "label_en": "Yes"}]}', 'false'),
(@questionnaire_id_30_59, 'good_environment', 'radio', '居住环境', 'Living Environment', 'home', 'text-green-500', 1, 11, 4, '{"options": [{"value": false, "label_zh": "一般", "label_en": "Average"}, {"value": true, "label_zh": "良好", "label_en": "Good"}]}', 'true'),
(@questionnaire_id_30_59, 'stress_level', 'slider', '压力水平', 'Stress Level', 'psychology_alt', 'text-orange-500', 1, 12, 4, '{"min": 0, "max": 100, "unit": "分", "unit_en": "points"}', '30');

-- 插入初始问卷数据 (60+岁)
INSERT INTO `questionnaire` (`title`, `description`, `age_group`, `status`, `version`) 
VALUES ('老年健康问卷', '适用于60岁以上年龄段的健康评估问卷', '60+', 1, 1);

SET @questionnaire_id_60_plus = LAST_INSERT_ID();

-- 60+岁问卷题目
INSERT INTO `questionnaire_question` 
(`questionnaire_id`, `question_key`, `question_type`, `title_zh`, `title_en`, `icon`, `icon_color`, `required`, `sort_order`, `step_number`, `config`, `default_value`) 
VALUES
-- 步骤1: 基本信息
(@questionnaire_id_60_plus, 'age', 'slider', '您的年龄', 'Your Age', 'cake', 'text-primary', 1, 1, 1, '{"min": 60, "max": 100, "unit": "岁", "unit_en": "years"}', '65'),

-- 步骤2: 功能评估
(@questionnaire_id_60_plus, 'adl_score', 'slider', 'ADL功能评分', 'ADL Function Score', 'accessibility', 'text-primary', 1, 2, 2, '{"min": 0, "max": 4, "unit": "分", "unit_en": "points"}', '0'),
(@questionnaire_id_60_plus, 'cognitive_impairment', 'radio', '认知障碍', 'Cognitive Impairment', 'psychology', 'text-orange-500', 1, 3, 2, '{"options": [{"value": false, "label_zh": "无", "label_en": "No"}, {"value": true, "label_zh": "有", "label_en": "Yes"}]}', 'false'),

-- 步骤3: 健康状况
(@questionnaire_id_60_plus, 'chronic_disease_count', 'slider', '慢性病数量', 'Chronic Disease Count', 'medical_services', 'text-red-500', 1, 4, 3, '{"min": 0, "max": 10, "unit": "种", "unit_en": "types"}', '0'),
(@questionnaire_id_60_plus, 'smoking', 'radio', '吸烟状态', 'Smoking Status', 'smoking_rooms', 'text-orange-500', 1, 5, 3, '{"options": [{"value": false, "label_zh": "不吸烟", "label_en": "Non-smoker"}, {"value": true, "label_zh": "仍在吸烟", "label_en": "Still smoking"}]}', 'false');
