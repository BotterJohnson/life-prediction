-- =====================================================
-- Data 服务初始化数据脚本
-- 数据查询服务 - 国家寿命数据集、个人健康数据集
-- =====================================================

-- =====================================================
-- 1. 国家寿命数据表
-- 涵盖全球主要国家/地区的人口预期寿命数据
-- =====================================================
CREATE TABLE IF NOT EXISTS country_life_expectancy (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    country_code VARCHAR(10) NOT NULL COMMENT '国家/地区代码(ISO 3166-1)',
    country_name VARCHAR(100) NOT NULL COMMENT '国家/地区名称',
    country_name_cn VARCHAR(100) COMMENT '国家/地区中文名称',
    region VARCHAR(50) COMMENT '所属区域(亚洲/欧洲/北美等)',
    year INT NOT NULL COMMENT '统计年份',
    life_expectancy_total DECIMAL(5,2) COMMENT '总体预期寿命(岁)',
    life_expectancy_male DECIMAL(5,2) COMMENT '男性预期寿命(岁)',
    life_expectancy_female DECIMAL(5,2) COMMENT '女性预期寿命(岁)',
    healthy_life_expectancy DECIMAL(5,2) COMMENT '健康预期寿命(岁)',
    population BIGINT COMMENT '人口数量',
    gdp_per_capita DECIMAL(12,2) COMMENT '人均GDP(美元)',
    healthcare_expenditure DECIMAL(5,2) COMMENT '医疗支出占GDP比例(%)',
    data_source VARCHAR(100) COMMENT '数据来源(WHO/WorldBank等)',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除:0-未删除,1-已删除',
    INDEX idx_country_code (country_code),
    INDEX idx_year (year),
    INDEX idx_region (region),
    UNIQUE KEY uk_country_year (country_code, year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='国家寿命数据表';

-- =====================================================
-- 2. 个人健康数据表
-- 存储用户的健康相关数据
-- =====================================================
CREATE TABLE IF NOT EXISTS personal_health_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    record_date DATE NOT NULL COMMENT '记录日期',
    
    -- 基础信息
    height DECIMAL(5,2) COMMENT '身高(cm)',
    weight DECIMAL(5,2) COMMENT '体重(kg)',
    bmi DECIMAL(4,2) COMMENT 'BMI指数',
    waist_circumference DECIMAL(5,2) COMMENT '腰围(cm)',
    hip_circumference DECIMAL(5,2) COMMENT '臀围(cm)',
    
    -- 血压血糖
    systolic_pressure INT COMMENT '收缩压(mmHg)',
    diastolic_pressure INT COMMENT '舒张压(mmHg)',
    heart_rate INT COMMENT '心率(次/分)',
    blood_sugar DECIMAL(4,2) COMMENT '血糖(mmol/L)',
    blood_sugar_type VARCHAR(20) COMMENT '血糖类型:fasting-空腹,postprandial-餐后',
    
    -- 生活习惯
    smoking TINYINT DEFAULT 0 COMMENT '是否吸烟:0-否,1-是',
    smoking_years INT COMMENT '吸烟年数',
    daily_cigarettes INT COMMENT '每日吸烟量(支)',
    drinking TINYINT DEFAULT 0 COMMENT '是否饮酒:0-否,1-是',
    drinking_frequency VARCHAR(20) COMMENT '饮酒频率:never/occasionally/weekly/daily',
    exercise_frequency VARCHAR(20) COMMENT '运动频率:never/occasionally/weekly/daily',
    exercise_duration INT COMMENT '每次运动时长(分钟)',
    sleep_hours DECIMAL(3,1) COMMENT '每日睡眠时长(小时)',
    sleep_quality VARCHAR(20) COMMENT '睡眠质量:good/normal/poor',
    
    -- 饮食习惯
    diet_preference VARCHAR(50) COMMENT '饮食偏好:balanced/meat/vegetarian/vegan',
    salt_intake VARCHAR(20) COMMENT '盐摄入:low/normal/high',
    sugar_intake VARCHAR(20) COMMENT '糖摄入:low/normal/high',
    
    -- 心理健康
    stress_level INT COMMENT '压力水平(0-100)',
    mental_state VARCHAR(20) COMMENT '心理状态:good/normal/anxious/depressed',
    
    -- 疾病史
    chronic_diseases VARCHAR(500) COMMENT '慢性病(JSON数组)',
    family_history VARCHAR(500) COMMENT '家族病史(JSON数组)',
    
    -- 其他
    remark VARCHAR(500) COMMENT '备注',
    data_source VARCHAR(50) DEFAULT 'manual' COMMENT '数据来源:manual-手动录入,device-设备同步,hospital-医院导入',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除:0-未删除,1-已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_record_date (record_date),
    INDEX idx_user_date (user_id, record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='个人健康数据表';

-- =====================================================
-- 3. 体检报告表
-- 存储用户的体检报告数据
-- =====================================================
CREATE TABLE IF NOT EXISTS health_checkup_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    report_no VARCHAR(50) COMMENT '报告编号',
    checkup_date DATE NOT NULL COMMENT '体检日期',
    checkup_institution VARCHAR(200) COMMENT '体检机构',
    
    -- 常规检查
    height DECIMAL(5,2) COMMENT '身高(cm)',
    weight DECIMAL(5,2) COMMENT '体重(kg)',
    bmi DECIMAL(4,2) COMMENT 'BMI指数',
    systolic_pressure INT COMMENT '收缩压(mmHg)',
    diastolic_pressure INT COMMENT '舒张压(mmHg)',
    heart_rate INT COMMENT '心率(次/分)',
    
    -- 血常规
    hemoglobin DECIMAL(5,1) COMMENT '血红蛋白(g/L)',
    white_blood_cell DECIMAL(5,2) COMMENT '白细胞计数(10^9/L)',
    platelet DECIMAL(6,1) COMMENT '血小板计数(10^9/L)',
    
    -- 血脂
    total_cholesterol DECIMAL(4,2) COMMENT '总胆固醇(mmol/L)',
    triglyceride DECIMAL(4,2) COMMENT '甘油三酯(mmol/L)',
    hdl_cholesterol DECIMAL(4,2) COMMENT '高密度脂蛋白(mmol/L)',
    ldl_cholesterol DECIMAL(4,2) COMMENT '低密度脂蛋白(mmol/L)',
    
    -- 血糖
    fasting_blood_sugar DECIMAL(4,2) COMMENT '空腹血糖(mmol/L)',
    hba1c DECIMAL(3,1) COMMENT '糖化血红蛋白(%)',
    
    -- 肝功能
    alt DECIMAL(6,1) COMMENT '谷丙转氨酶(U/L)',
    ast DECIMAL(6,1) COMMENT '谷草转氨酶(U/L)',
    
    -- 肾功能
    creatinine DECIMAL(5,1) COMMENT '肌酐(μmol/L)',
    uric_acid DECIMAL(5,1) COMMENT '尿酸(μmol/L)',
    
    -- 综合评估
    health_score INT COMMENT '健康评分(0-100)',
    risk_level VARCHAR(20) COMMENT '风险等级:low/medium/high',
    abnormal_items VARCHAR(1000) COMMENT '异常项目(JSON数组)',
    suggestions TEXT COMMENT '健康建议',
    
    -- 报告文件
    report_file_url VARCHAR(500) COMMENT '报告文件URL',
    
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除:0-未删除,1-已删除',
    INDEX idx_user_id (user_id),
    INDEX idx_checkup_date (checkup_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='体检报告表';


-- =====================================================
-- 4. 数据查询权限表（扩展auth_permission）
-- =====================================================
INSERT INTO auth_permission (id, parent_id, permission_code, permission_name, permission_type, status, visible, deleted, create_time) VALUES
-- 国家数据权限
(1062041668176130101, 0, 'data:country:view', '查看国家寿命数据', 4, 1, 1, 0, NOW()),
(1062041668176130102, 0, 'data:country:export', '导出国家寿命数据', 4, 1, 1, 0, NOW()),
(1062041668176130103, 0, 'data:country:compare', '国家数据对比分析', 4, 1, 1, 0, NOW()),
-- 个人数据权限
(1062041668176130104, 0, 'data:personal:view:self', '查看本人健康数据', 4, 1, 1, 0, NOW()),
(1062041668176130105, 0, 'data:personal:edit:self', '编辑本人健康数据', 4, 1, 1, 0, NOW()),
(1062041668176130106, 0, 'data:personal:delete:self', '删除本人健康数据', 4, 1, 1, 0, NOW()),
(1062041668176130107, 0, 'data:personal:view:all', '查看所有用户健康数据', 4, 1, 1, 0, NOW()),
(1062041668176130108, 0, 'data:personal:edit:all', '编辑所有用户健康数据', 4, 1, 1, 0, NOW()),
-- 体检报告权限
(1062041668176130109, 0, 'data:checkup:view:self', '查看本人体检报告', 4, 1, 1, 0, NOW()),
(1062041668176130110, 0, 'data:checkup:upload:self', '上传本人体检报告', 4, 1, 1, 0, NOW()),
(1062041668176130111, 0, 'data:checkup:view:all', '查看所有体检报告', 4, 1, 1, 0, NOW()),
-- 统计分析权限
(1062041668176130112, 0, 'data:stats:view', '查看统计分析', 4, 1, 1, 0, NOW()),
(1062041668176130113, 0, 'data:report:generate', '生成定制化报告', 4, 1, 1, 0, NOW())
ON DUPLICATE KEY UPDATE permission_name = VALUES(permission_name);

-- 为普通用户添加数据查询权限
INSERT INTO auth_role_permission (id, role_id, permission_id, create_time) VALUES
(1062041668176150101, 1062041668176140003, 1062041668176130101, NOW()),
(1062041668176150102, 1062041668176140003, 1062041668176130104, NOW()),
(1062041668176150103, 1062041668176140003, 1062041668176130105, NOW()),
(1062041668176150104, 1062041668176140003, 1062041668176130106, NOW()),
(1062041668176150105, 1062041668176140003, 1062041668176130109, NOW()),
(1062041668176150106, 1062041668176140003, 1062041668176130110, NOW())
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 为VIP用户添加更多权限
INSERT INTO auth_role_permission (id, role_id, permission_id, create_time) VALUES
(1062041668176150107, 1062041668176140004, 1062041668176130101, NOW()),
(1062041668176150108, 1062041668176140004, 1062041668176130102, NOW()),
(1062041668176150109, 1062041668176140004, 1062041668176130103, NOW()),
(1062041668176150110, 1062041668176140004, 1062041668176130104, NOW()),
(1062041668176150111, 1062041668176140004, 1062041668176130105, NOW()),
(1062041668176150112, 1062041668176140004, 1062041668176130106, NOW()),
(1062041668176150113, 1062041668176140004, 1062041668176130109, NOW()),
(1062041668176150114, 1062041668176140004, 1062041668176130110, NOW()),
(1062041668176150115, 1062041668176140004, 1062041668176130112, NOW()),
(1062041668176150116, 1062041668176140004, 1062041668176130113, NOW())
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 为研究员添加查看所有数据权限（公共卫生研究、数据分析、政策参考）
INSERT INTO auth_role_permission (id, role_id, permission_id, create_time) VALUES
(1062041668176150117, 1062041668176140005, 1062041668176130101, NOW()),
(1062041668176150118, 1062041668176140005, 1062041668176130102, NOW()),
(1062041668176150119, 1062041668176140005, 1062041668176130103, NOW()),
(1062041668176150120, 1062041668176140005, 1062041668176130107, NOW()),
(1062041668176150121, 1062041668176140005, 1062041668176130108, NOW()),
(1062041668176150122, 1062041668176140005, 1062041668176130111, NOW()),
(1062041668176150123, 1062041668176140005, 1062041668176130112, NOW()),
(1062041668176150124, 1062041668176140005, 1062041668176130113, NOW())
ON DUPLICATE KEY UPDATE role_id = role_id;

-- 为超级管理员添加所有数据权限
INSERT INTO auth_role_permission (id, role_id, permission_id, create_time) VALUES
(1062041668176150125, 1062041668176140001, 1062041668176130101, NOW()),
(1062041668176150126, 1062041668176140001, 1062041668176130102, NOW()),
(1062041668176150127, 1062041668176140001, 1062041668176130103, NOW()),
(1062041668176150128, 1062041668176140001, 1062041668176130104, NOW()),
(1062041668176150129, 1062041668176140001, 1062041668176130105, NOW()),
(1062041668176150130, 1062041668176140001, 1062041668176130106, NOW()),
(1062041668176150131, 1062041668176140001, 1062041668176130107, NOW()),
(1062041668176150132, 1062041668176140001, 1062041668176130108, NOW()),
(1062041668176150133, 1062041668176140001, 1062041668176130109, NOW()),
(1062041668176150134, 1062041668176140001, 1062041668176130110, NOW()),
(1062041668176150135, 1062041668176140001, 1062041668176130111, NOW()),
(1062041668176150136, 1062041668176140001, 1062041668176130112, NOW()),
(1062041668176150137, 1062041668176140001, 1062041668176130113, NOW())
ON DUPLICATE KEY UPDATE role_id = role_id;

-- =====================================================
-- 5. 插入国家寿命测试数据
-- 数据来源：世界卫生组织(WHO)、世界银行
-- =====================================================
INSERT INTO country_life_expectancy (country_code, country_name, country_name_cn, region, year, life_expectancy_total, life_expectancy_male, life_expectancy_female, healthy_life_expectancy, population, gdp_per_capita, healthcare_expenditure, data_source) VALUES
-- 2023年数据
('CHN', 'China', '中国', '亚洲', 2023, 78.20, 75.50, 81.00, 68.70, 1411750000, 12720.00, 5.35, 'WHO'),
('JPN', 'Japan', '日本', '亚洲', 2023, 84.30, 81.50, 87.10, 74.10, 125124989, 33815.00, 10.74, 'WHO'),
('KOR', 'South Korea', '韩国', '亚洲', 2023, 83.60, 80.50, 86.50, 73.10, 51784059, 32255.00, 8.10, 'WHO'),
('USA', 'United States', '美国', '北美洲', 2023, 76.40, 73.50, 79.30, 66.10, 334914895, 76399.00, 16.60, 'WHO'),
('GBR', 'United Kingdom', '英国', '欧洲', 2023, 81.20, 79.00, 83.00, 70.10, 67886011, 46125.00, 11.30, 'WHO'),
('DEU', 'Germany', '德国', '欧洲', 2023, 81.30, 78.70, 83.40, 70.90, 84358845, 48718.00, 11.70, 'WHO'),
('FRA', 'France', '法国', '欧洲', 2023, 82.50, 79.40, 85.30, 72.10, 68070697, 42330.00, 11.10, 'WHO'),
('ITA', 'Italy', '意大利', '欧洲', 2023, 83.50, 81.10, 85.40, 72.80, 58870762, 34085.00, 8.70, 'WHO'),
('ESP', 'Spain', '西班牙', '欧洲', 2023, 83.60, 80.70, 86.20, 72.10, 47519628, 29674.00, 9.10, 'WHO'),
('CAN', 'Canada', '加拿大', '北美洲', 2023, 82.30, 80.00, 84.40, 71.30, 40097761, 52051.00, 10.80, 'WHO'),
('AUS', 'Australia', '澳大利亚', '大洋洲', 2023, 83.50, 81.30, 85.40, 73.00, 26439111, 64674.00, 9.30, 'WHO'),
('BRA', 'Brazil', '巴西', '南美洲', 2023, 75.90, 72.40, 79.40, 65.40, 215313498, 8917.00, 9.60, 'WHO'),
('IND', 'India', '印度', '亚洲', 2023, 70.80, 69.50, 72.20, 60.30, 1428627663, 2389.00, 3.00, 'WHO'),
('RUS', 'Russia', '俄罗斯', '欧洲', 2023, 73.40, 68.20, 78.00, 64.20, 144444359, 12195.00, 5.30, 'WHO'),
('SGP', 'Singapore', '新加坡', '亚洲', 2023, 84.10, 81.90, 86.10, 73.60, 5453600, 65233.00, 4.10, 'WHO'),
('CHE', 'Switzerland', '瑞士', '欧洲', 2023, 84.00, 82.00, 85.70, 73.40, 8796669, 92101.00, 11.30, 'WHO'),
('SWE', 'Sweden', '瑞典', '欧洲', 2023, 83.10, 81.30, 84.70, 72.40, 10551707, 55566.00, 10.90, 'WHO'),
('NOR', 'Norway', '挪威', '欧洲', 2023, 83.30, 81.50, 84.90, 72.80, 5474360, 87925.00, 10.50, 'WHO'),
('NLD', 'Netherlands', '荷兰', '欧洲', 2023, 82.10, 80.30, 83.70, 71.40, 17618299, 57025.00, 10.10, 'WHO'),
('THA', 'Thailand', '泰国', '亚洲', 2023, 78.70, 75.30, 82.00, 67.70, 71801279, 7066.00, 3.80, 'WHO'),
-- 2022年数据
('CHN', 'China', '中国', '亚洲', 2022, 77.90, 75.20, 80.70, 68.50, 1412175000, 12814.00, 5.30, 'WHO'),
('JPN', 'Japan', '日本', '亚洲', 2022, 84.10, 81.30, 86.90, 74.00, 125502000, 34358.00, 10.70, 'WHO'),
('USA', 'United States', '美国', '北美洲', 2022, 76.10, 73.20, 79.10, 65.90, 333287557, 76343.00, 16.50, 'WHO'),
('GBR', 'United Kingdom', '英国', '欧洲', 2022, 81.00, 78.80, 82.80, 69.90, 67508936, 45850.00, 11.20, 'WHO'),
('DEU', 'Germany', '德国', '欧洲', 2022, 81.10, 78.50, 83.20, 70.70, 84079811, 48636.00, 11.60, 'WHO'),
-- 2020年数据
('CHN', 'China', '中国', '亚洲', 2020, 77.30, 74.70, 80.00, 68.10, 1411778724, 10408.00, 5.20, 'WHO'),
('JPN', 'Japan', '日本', '亚洲', 2020, 84.60, 81.60, 87.70, 74.10, 126226568, 40193.00, 10.90, 'WHO'),
('USA', 'United States', '美国', '北美洲', 2020, 77.00, 74.20, 79.90, 66.10, 331449281, 63544.00, 16.80, 'WHO'),
-- 历史数据 2010年
('CHN', 'China', '中国', '亚洲', 2010, 74.80, 72.90, 77.00, 66.00, 1337705000, 4550.00, 4.90, 'WHO'),
('JPN', 'Japan', '日本', '亚洲', 2010, 83.00, 79.60, 86.40, 73.00, 128070000, 44508.00, 9.50, 'WHO'),
('USA', 'United States', '美国', '北美洲', 2010, 78.70, 76.20, 81.10, 68.50, 309327143, 48468.00, 16.40, 'WHO'),
-- 历史数据 2000年
('CHN', 'China', '中国', '亚洲', 2000, 71.40, 69.60, 73.30, 63.20, 1262645000, 959.00, 4.60, 'WHO'),
('JPN', 'Japan', '日本', '亚洲', 2000, 81.20, 77.70, 84.60, 72.30, 126926000, 38532.00, 7.60, 'WHO'),
('USA', 'United States', '美国', '北美洲', 2000, 76.80, 74.10, 79.30, 67.20, 282162411, 36330.00, 13.00, 'WHO');


-- =====================================================
-- 6. 插入个人健康测试数据
-- =====================================================
INSERT INTO personal_health_data (user_id, record_date, height, weight, bmi, waist_circumference, systolic_pressure, diastolic_pressure, heart_rate, blood_sugar, blood_sugar_type, smoking, smoking_years, drinking, drinking_frequency, exercise_frequency, exercise_duration, sleep_hours, sleep_quality, diet_preference, stress_level, mental_state, chronic_diseases, family_history, data_source) VALUES
-- 用户1的健康数据（多条记录）
(1, '2024-12-01', 175.00, 70.00, 22.86, 80.00, 120, 80, 72, 5.20, 'fasting', 0, 0, 0, 'never', 'weekly', 60, 7.5, 'good', 'balanced', 30, 'good', '[]', '["高血压"]', 'manual'),
(1, '2024-12-08', 175.00, 69.50, 22.69, 79.50, 118, 78, 70, 5.10, 'fasting', 0, 0, 0, 'never', 'weekly', 60, 7.5, 'good', 'balanced', 25, 'good', '[]', '["高血压"]', 'manual'),
(1, '2024-12-15', 175.00, 69.00, 22.53, 79.00, 116, 76, 68, 5.00, 'fasting', 0, 0, 0, 'never', 'weekly', 60, 8.0, 'good', 'balanced', 20, 'good', '[]', '["高血压"]', 'manual'),
-- 用户2的健康数据
(2, '2024-12-01', 168.00, 75.00, 26.57, 90.00, 135, 88, 80, 6.10, 'fasting', 1, 10, 1, 'weekly', 'occasionally', 30, 6.0, 'normal', 'meat', 60, 'anxious', '["高血脂"]', '["糖尿病","高血压"]', 'manual'),
(2, '2024-12-15', 168.00, 74.00, 26.22, 89.00, 132, 86, 78, 5.90, 'fasting', 1, 10, 1, 'weekly', 'occasionally', 30, 6.5, 'normal', 'meat', 55, 'normal', '["高血脂"]', '["糖尿病","高血压"]', 'manual'),
-- 用户3的健康数据（老年人）
(3, '2024-12-01', 165.00, 60.00, 22.04, 85.00, 145, 90, 75, 6.80, 'fasting', 0, 0, 0, 'never', 'never', 0, 6.0, 'poor', 'balanced', 40, 'normal', '["高血压","糖尿病"]', '["心脏病","糖尿病"]', 'hospital'),
-- 用户4的健康数据（年轻人）
(4, '2024-12-01', 180.00, 72.00, 22.22, 78.00, 115, 75, 65, 4.80, 'fasting', 0, 0, 0, 'occasionally', 'daily', 90, 8.0, 'good', 'balanced', 20, 'good', '[]', '[]', 'manual'),
-- 用户5的健康数据
(5, '2024-12-01', 160.00, 55.00, 21.48, 70.00, 110, 70, 68, 4.90, 'fasting', 0, 0, 0, 'never', 'weekly', 45, 7.0, 'good', 'vegetarian', 35, 'good', '[]', '["乳腺癌"]', 'manual');

-- =====================================================
-- 7. 插入体检报告测试数据
-- =====================================================
INSERT INTO health_checkup_report (user_id, report_no, checkup_date, checkup_institution, height, weight, bmi, systolic_pressure, diastolic_pressure, heart_rate, hemoglobin, white_blood_cell, platelet, total_cholesterol, triglyceride, hdl_cholesterol, ldl_cholesterol, fasting_blood_sugar, hba1c, alt, ast, creatinine, uric_acid, health_score, risk_level, abnormal_items, suggestions) VALUES
-- 用户1的体检报告
(1, 'RPT202412001', '2024-12-01', '重庆市第一人民医院', 175.00, 70.00, 22.86, 120, 80, 72, 145.0, 6.50, 220.0, 4.80, 1.20, 1.50, 2.80, 5.20, 5.5, 25.0, 22.0, 85.0, 350.0, 85, 'low', '[]', '各项指标正常，建议保持良好的生活习惯，定期复查。'),
-- 用户2的体检报告
(2, 'RPT202412002', '2024-12-01', '重庆医科大学附属医院', 168.00, 75.00, 26.57, 135, 88, 80, 138.0, 7.20, 200.0, 5.80, 2.50, 1.10, 3.50, 6.10, 6.2, 45.0, 38.0, 95.0, 420.0, 65, 'medium', '["血压偏高","血脂偏高","BMI超标","转氨酶偏高"]', '1. 建议控制饮食，减少高脂肪食物摄入；2. 增加运动量，每周至少3次有氧运动；3. 戒烟限酒；4. 定期监测血压血脂；5. 3个月后复查肝功能。'),
-- 用户3的体检报告
(3, 'RPT202412003', '2024-12-01', '重庆市中医院', 165.00, 60.00, 22.04, 145, 90, 75, 125.0, 5.80, 180.0, 5.20, 1.80, 1.20, 3.20, 6.80, 6.8, 30.0, 28.0, 110.0, 380.0, 55, 'high', '["血压偏高","血糖偏高","肌酐偏高"]', '1. 高血压需要药物控制，请遵医嘱服药；2. 血糖偏高，建议糖尿病专科就诊；3. 肾功能需要关注，建议肾内科随访；4. 低盐低糖饮食；5. 每月复查血压血糖。');

-- =====================================================
-- 验证查询
-- =====================================================
-- SELECT COUNT(*) FROM country_life_expectancy;
-- SELECT COUNT(*) FROM personal_health_data;
-- SELECT COUNT(*) FROM health_checkup_report;
-- SELECT * FROM auth_permission WHERE permission_code LIKE 'data:%';
