-- =====================================================
-- 预测记录测试数据
-- 为仪表盘页面提供测试数据
-- =====================================================

-- 确保 prediction_log 表存在
CREATE TABLE IF NOT EXISTS prediction_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(64) COMMENT '用户ID',
    age INT NOT NULL COMMENT '年龄',
    age_group VARCHAR(10) NOT NULL COMMENT '年龄组',
    input_data JSON COMMENT '输入参数',
    predicted_lifespan DECIMAL(5,1) COMMENT '预测寿命',
    confidence DECIMAL(3,2) COMMENT '置信度',
    risk_level VARCHAR(50) COMMENT '风险等级',
    health_score INT COMMENT '健康评分',
    risk_factors JSON COMMENT '风险因素',
    suggestions JSON COMMENT '健康建议',
    model_version VARCHAR(20) COMMENT '模型版本',
    params_completeness VARCHAR(10) COMMENT '参数完整度',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_age_group (age_group),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预测记录表';

-- 插入测试数据（用户ID: 1194245489702645760）
-- 模拟过去12个月的预测记录
INSERT INTO prediction_log (user_id, age, age_group, input_data, predicted_lifespan, confidence, risk_level, health_score, risk_factors, suggestions, model_version, params_completeness, created_at) VALUES
-- 1月
('1194245489702645760', 35, '30-59', 
 '{"smoking": false, "sbp": 125, "bmi": 24.5, "activity_level": 50, "stress_level": 40}',
 82.5, 0.85, '中等风险', 72,
 '["血压略高", "运动量不足", "工作压力较大"]',
 '["建议每周进行3-4次有氧运动", "注意控制盐分摄入", "学习压力管理技巧"]',
 'v2.1.0', 'high', '2024-01-15 10:30:00'),

-- 2月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 122, "bmi": 24.2, "activity_level": 55, "stress_level": 38}',
 83.0, 0.86, '中等风险', 74,
 '["运动量不足", "工作压力较大"]',
 '["继续保持运动习惯", "建议尝试冥想放松"]',
 'v2.1.0', 'high', '2024-02-18 14:20:00'),

-- 3月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 120, "bmi": 24.0, "activity_level": 60, "stress_level": 35}',
 83.5, 0.87, '低风险', 76,
 '["工作压力较大"]',
 '["保持良好的运动习惯", "注意工作与生活平衡"]',
 'v2.1.0', 'high', '2024-03-20 09:15:00'),

-- 4月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 118, "bmi": 23.8, "activity_level": 65, "stress_level": 32}',
 84.0, 0.88, '低风险', 78,
 '[]',
 '["继续保持健康的生活方式", "定期体检"]',
 'v2.1.0', 'high', '2024-04-22 11:45:00'),

-- 5月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 118, "bmi": 23.5, "activity_level": 70, "stress_level": 30}',
 84.5, 0.89, '低风险', 80,
 '[]',
 '["您的健康状况良好", "建议保持当前的生活习惯"]',
 'v2.1.0', 'high', '2024-05-25 16:30:00'),

-- 6月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 116, "bmi": 23.3, "activity_level": 72, "stress_level": 28}',
 85.0, 0.90, '低风险', 82,
 '[]',
 '["健康状况持续改善", "继续保持"]',
 'v2.1.0', 'high', '2024-06-28 10:00:00'),

-- 7月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 115, "bmi": 23.2, "activity_level": 75, "stress_level": 25}',
 85.5, 0.91, '低风险', 84,
 '[]',
 '["您的健康指标非常优秀", "建议定期复查"]',
 'v2.1.0', 'high', '2024-07-30 14:15:00'),

-- 8月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 118, "bmi": 23.5, "activity_level": 70, "stress_level": 30}',
 85.0, 0.90, '低风险', 82,
 '["睡眠质量下降"]',
 '["注意保证充足睡眠", "避免熬夜"]',
 'v2.1.0', 'high', '2024-08-25 09:30:00'),

-- 9月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 116, "bmi": 23.3, "activity_level": 72, "stress_level": 28}',
 85.5, 0.91, '低风险', 85,
 '[]',
 '["睡眠质量已改善", "继续保持良好作息"]',
 'v2.1.0', 'high', '2024-09-28 11:00:00'),

-- 10月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 115, "bmi": 23.0, "activity_level": 78, "stress_level": 22}',
 86.0, 0.92, '低风险', 87,
 '[]',
 '["健康状况优秀", "建议保持"]',
 'v2.1.0', 'high', '2024-10-30 15:45:00'),

-- 11月
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 114, "bmi": 22.8, "activity_level": 80, "stress_level": 20}',
 86.5, 0.93, '低风险', 89,
 '[]',
 '["您的健康管理非常出色", "继续保持健康的生活方式"]',
 'v2.1.0', 'high', '2024-11-25 10:30:00'),

-- 12月（最新）
('1194245489702645760', 35, '30-59',
 '{"smoking": false, "sbp": 112, "bmi": 22.5, "activity_level": 82, "stress_level": 18}',
 87.0, 0.94, '低风险', 91,
 '[]',
 '["恭喜！您的健康状况达到了最佳水平", "建议每年进行一次全面体检", "保持积极乐观的心态"]',
 'v2.2.0', 'high', '2024-12-20 14:00:00');

-- 验证数据
SELECT COUNT(*) as total_records FROM prediction_log WHERE user_id = '1194245489702645760';
SELECT * FROM prediction_log WHERE user_id = '1194245489702645760' ORDER BY created_at DESC LIMIT 3;


-- =====================================================
-- 更新个人健康数据（使用正确的用户ID）
-- =====================================================
INSERT INTO personal_health_data (user_id, record_date, height, weight, bmi, waist_circumference, systolic_pressure, diastolic_pressure, heart_rate, blood_sugar, blood_sugar_type, smoking, smoking_years, drinking, drinking_frequency, exercise_frequency, exercise_duration, sleep_hours, sleep_quality, diet_preference, stress_level, mental_state, chronic_diseases, family_history, data_source) VALUES
('1194245489702645760', '2024-12-01', 175.00, 70.00, 22.86, 80.00, 120, 80, 72, 5.20, 'fasting', 0, 0, 0, 'never', 'weekly', 60, 7.5, 'good', 'balanced', 30, 'good', '[]', '["高血压"]', 'manual'),
('1194245489702645760', '2024-12-08', 175.00, 69.50, 22.69, 79.50, 118, 78, 70, 5.10, 'fasting', 0, 0, 0, 'never', 'weekly', 60, 7.5, 'good', 'balanced', 25, 'good', '[]', '["高血压"]', 'manual'),
('1194245489702645760', '2024-12-15', 175.00, 69.00, 22.53, 79.00, 116, 76, 68, 5.00, 'fasting', 0, 0, 0, 'never', 'weekly', 60, 8.0, 'good', 'balanced', 20, 'good', '[]', '["高血压"]', 'manual'),
('1194245489702645760', '2024-12-20', 175.00, 68.50, 22.37, 78.50, 114, 74, 66, 4.90, 'fasting', 0, 0, 0, 'never', 'daily', 60, 8.0, 'good', 'balanced', 18, 'good', '[]', '["高血压"]', 'manual')
ON DUPLICATE KEY UPDATE 
    height = VALUES(height),
    weight = VALUES(weight),
    bmi = VALUES(bmi);
