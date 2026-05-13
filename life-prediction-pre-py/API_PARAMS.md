# 寿命预测API参数说明

## 接口地址

```
POST http://localhost:10000/pre/v1/predict
```

## 请求格式

```json
{
  "model_type": "life_prediction",
  "data": {
    "age": 45,
    // 其他参数根据年龄段选择
  }
}
```

---

## 参数说明

### 通用参数（必填）

| 参数 | 类型 | 必填 | 说明 | 示例 |
|------|------|------|------|------|
| age | int | ✅ | 年龄 (0-120) | 45 |

---

### 0-29岁参数

| 参数 | 类型 | 必填 | 说明 | 默认值 | 示例 |
|------|------|------|------|--------|------|
| parents_avg_age | float | ❌ | 父母平均寿命 | 75 | 80 |
| grand_longevity | bool | ❌ | 是否有家族长寿史 | false | true |
| parents_education | int | ❌ | 父母教育程度 (0-10) | 5 | 8 |
| birth_health_score | float | ❌ | 出生健康评分 (0-10) | 8 | 9 |
| current_education | int | ❌ | 当前教育程度 (0-10) | 5 | 7 |
| risk_taking_score | int | ❌ | 冒险倾向 (0-100) | 30 | 20 |
| mental_stability | bool | ❌ | 心理稳定性 | true | true |

**示例请求：**
```json
{
  "model_type": "life_prediction",
  "data": {
    "age": 25,
    "parents_avg_age": 80,
    "grand_longevity": true,
    "risk_taking_score": 20,
    "mental_stability": true
  }
}
```

---

### 30-59岁参数

| 参数 | 类型 | 必填 | 说明 | 默认值 | 示例 |
|------|------|------|------|--------|------|
| smoking | bool | ❌ | 是否吸烟 | false | true |
| smoking_years | int | ❌ | 吸烟年数 | 0 | 15 |
| sbp | float | ❌ | 收缩压 (mmHg) | 120 | 135 |
| activity_level | int | ❌ | 运动水平 (0-100) | 50 | 30 |
| bmi | float | ❌ | BMI指数 | 25 | 27 |
| waist_circum | float | ❌ | 腰围 (cm) | 80 | 88 |
| drinking | bool | ❌ | 是否饮酒 | false | true |
| alcohol_years | int | ❌ | 饮酒年数 | 0 | 10 |
| family_history | bool | ❌ | 是否有家族病史 | false | true |
| good_environment | bool | ❌ | 居住环境是否良好 | true | false |
| stress_level | int | ❌ | 压力水平 (0-100) | 30 | 70 |

**示例请求：**
```json
{
  "model_type": "life_prediction",
  "data": {
    "age": 45,
    "smoking": true,
    "smoking_years": 15,
    "sbp": 135,
    "activity_level": 30,
    "bmi": 27,
    "stress_level": 60,
    "family_history": true
  }
}
```

---

### 60+岁参数

| 参数 | 类型 | 必填 | 说明 | 默认值 | 示例 |
|------|------|------|------|--------|------|
| adl_score | int | ❌ | ADL功能评分 (0-4) | 0 | 2 |
| cognitive_impairment | bool | ❌ | 是否有认知障碍 | false | true |
| chronic_disease_count | int | ❌ | 慢性病数量 | 0 | 3 |
| smoking | bool | ❌ | 是否吸烟 | false | false |

**ADL评分说明：**
- 0分：完全独立
- 1分：轻度依赖
- 2分：中度依赖
- 3分：重度依赖
- 4分：完全依赖

**示例请求：**
```json
{
  "model_type": "life_prediction",
  "data": {
    "age": 72,
    "adl_score": 2,
    "cognitive_impairment": true,
    "chronic_disease_count": 3,
    "smoking": false
  }
}
```

---

## 响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "model_type": "life_prediction",
    "model_version": "2.0.0",
    "prediction": {
      "predicted_lifespan": 78.5,
      "remaining_years": 13.5,  // 仅60+岁返回
      "unit": "years",
      "age_group": "60+",
      "risk_level": "虚弱前期 (Pre-frail)",
      "cox_risk_score": 2.35  // 仅60+岁返回
    },
    "confidence": 0.56,
    "details": {
      "risk_factors": ["认知功能异常", "多种慢性病"],
      "suggestions": ["建议进行认知训练...", "建议规范管理慢性病..."],
      "health_score": 70,
      "model_used": "XGBoost_Cox_Survival",
      "missing_params": ["ADL功能评分"],
      "confidence_tips": ["缺少以下参数: ADL功能评分，建议补充以提高预测准确性"],
      "params_completeness": "75%"
    }
  },
  "timestamp": 1703059200000
}
```

---

## 置信度说明

| 参数完整度 | 置信度 | 说明 |
|------------|--------|------|
| 100% | 70-80% | 最高置信度 |
| 70-99% | 60-70% | 建议补充缺失参数 |
| 50-69% | 50-60% | 结果仅供参考 |
| <50% | 30-50% | 关键参数缺失警告 |

---

## 数据库表结构

### prediction_log (预测记录表)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| user_id | VARCHAR(64) | 用户ID |
| age | INT | 年龄 |
| age_group | VARCHAR(10) | 年龄组 |
| input_data | JSON | 输入参数 |
| predicted_lifespan | DECIMAL(5,1) | 预测寿命 |
| confidence | DECIMAL(3,2) | 置信度 |
| risk_level | VARCHAR(50) | 风险等级 |
| health_score | INT | 健康评分 |
| risk_factors | JSON | 风险因素 |
| suggestions | JSON | 健康建议 |
| model_version | VARCHAR(20) | 模型版本 |
| created_at | DATETIME | 创建时间 |

---

## 测试命令

```bash
# 0-29岁完整参数
curl -X POST http://localhost:10000/pre/v1/predict -H "Content-Type: application/json" -H "satoken: Botter YOUR_TOKEN" -d '{"model_type": "life_prediction", "data": {"age": 25, "parents_avg_age": 80, "grand_longevity": true, "parents_education": 8, "birth_health_score": 9, "current_education": 7, "risk_taking_score": 20, "mental_stability": true}}'

# 30-59岁完整参数
curl -X POST http://localhost:10000/pre/v1/predict -H "Content-Type: application/json" -H "satoken: Botter YOUR_TOKEN" -d '{"model_type": "life_prediction", "data": {"age": 45, "smoking": true, "smoking_years": 15, "sbp": 135, "activity_level": 30, "bmi": 27, "waist_circum": 88, "drinking": true, "alcohol_years": 10, "family_history": true, "good_environment": false, "stress_level": 70}}'

# 60+岁完整参数
curl -X POST http://localhost:10000/pre/v1/predict -H "Content-Type: application/json" -H "satoken: Botter YOUR_TOKEN" -d '{"model_type": "life_prediction", "data": {"age": 72, "adl_score": 2, "cognitive_impairment": true, "chronic_disease_count": 3, "smoking": false}}'

# 查询预测历史
curl http://localhost:10000/pre/v1/predict/history -H "satoken: Botter YOUR_TOKEN"

# 查询统计数据
curl http://localhost:10000/pre/v1/predict/stats -H "satoken: Botter YOUR_TOKEN"
```
