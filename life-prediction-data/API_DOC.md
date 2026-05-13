# Data 服务接口文档

> 版本: v1.0  
> 更新时间: 2024-12-22  
> 基础路径: `/data`  
> 端口: 10003

---

## 目录

- [概述](#概述)
- [认证说明](#认证说明)
- [国家寿命数据接口](#国家寿命数据接口)
- [个人健康数据接口](#个人健康数据接口)
- [体检报告接口](#体检报告接口)
- [错误码说明](#错误码说明)

---

## 概述

Data服务提供数据查询功能，包括：
1. **国家寿命数据集** - 全球国家/地区人口预期寿命数据查询、对比分析
2. **个人健康数据集** - 个人健康数据的录入、存储与查询
3. **体检报告管理** - 体检报告的上传、查询与管理

### 技术栈
- **框架**: Spring Boot 3.x
- **认证**: Sa-Token + Redis（与Auth服务共享）
- **ORM**: MyBatis-Flex
- **数据库**: MySQL 8.x

---

## 认证说明

本服务与Auth服务共享Sa-Token认证，需在请求头中携带Token：

```
Header: satoken: Botter <token_value>
```

### 权限码说明

| 权限码 | 说明 |
|--------|------|
| `data:country:view` | 查看国家寿命数据 |
| `data:country:export` | 导出国家寿命数据 |
| `data:country:compare` | 国家数据对比分析 |
| `data:personal:view:self` | 查看本人健康数据 |
| `data:personal:edit:self` | 编辑本人健康数据 |
| `data:personal:delete:self` | 删除本人健康数据 |
| `data:personal:view:all` | 查看所有用户健康数据 |
| `data:personal:edit:all` | 编辑所有用户健康数据 |
| `data:checkup:view:self` | 查看本人体检报告 |
| `data:checkup:upload:self` | 上传本人体检报告 |
| `data:checkup:view:all` | 查看所有体检报告 |
| `data:stats:view` | 查看统计分析 |
| `data:report:generate` | 生成定制化报告 |
| `data:research:analysis` | 研究员数据分析 |
| `data:research:export` | 研究员数据导出 |

---

## 国家寿命数据接口

### 1. 分页查询国家寿命数据

**请求:**
```
GET /country/page?pageNum=1&pageSize=10&countryCode=CHN&region=亚洲&year=2023
Authorization: satoken: <token>
```

**权限:** `data:country:view`

**参数:**
| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| pageNum | int | 否 | 1 | 页码 |
| pageSize | int | 否 | 10 | 每页数量 |
| countryCode | string | 否 | - | 国家代码(ISO 3166-1) |
| region | string | 否 | - | 区域(亚洲/欧洲/北美洲等) |
| year | int | 否 | - | 统计年份 |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "pageNumber": 1,
    "pageSize": 10,
    "totalPage": 5,
    "totalRow": 50,
    "records": [
      {
        "id": 1,
        "countryCode": "CHN",
        "countryName": "China",
        "countryNameCn": "中国",
        "region": "亚洲",
        "year": 2023,
        "lifeExpectancyTotal": 78.20,
        "lifeExpectancyMale": 75.50,
        "lifeExpectancyFemale": 81.00,
        "healthyLifeExpectancy": 68.70,
        "population": 1411750000,
        "gdpPerCapita": 12720.00,
        "healthcareExpenditure": 5.35,
        "dataSource": "WHO"
      }
    ]
  }
}
```

---

### 2. 获取国家历史数据

**请求:**
```
GET /country/history/{countryCode}
Authorization: satoken: <token>
```

**权限:** `data:country:view`

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"year": 2000, "lifeExpectancyTotal": 71.40},
    {"year": 2010, "lifeExpectancyTotal": 74.80},
    {"year": 2020, "lifeExpectancyTotal": 77.30},
    {"year": 2023, "lifeExpectancyTotal": 78.20}
  ]
}
```

---

### 3. 获取所有区域列表

**请求:**
```
GET /country/regions
Authorization: satoken: <token>
```

**权限:** 仅需登录

---

### 4. 获取所有年份列表

**请求:**
```
GET /country/years
Authorization: satoken: <token>
```

**权限:** 仅需登录

---

### 5. 国家数据对比分析

**请求:**
```
POST /country/compare?year=2023
Content-Type: application/json
Authorization: satoken: <token>

["CHN", "JPN", "USA", "GBR", "DEU"]
```

**权限:** `data:country:compare`

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"countryCode": "JPN", "countryNameCn": "日本", "lifeExpectancyTotal": 84.30},
    {"countryCode": "DEU", "countryNameCn": "德国", "lifeExpectancyTotal": 81.30},
    {"countryCode": "GBR", "countryNameCn": "英国", "lifeExpectancyTotal": 81.20},
    {"countryCode": "CHN", "countryNameCn": "中国", "lifeExpectancyTotal": 78.20},
    {"countryCode": "USA", "countryNameCn": "美国", "lifeExpectancyTotal": 76.40}
  ]
}
```

---

### 6. 获取区域统计数据

**请求:**
```
GET /country/region-stats?year=2023
Authorization: satoken: <token>
```

**权限:** `data:country:view`

---

## 个人健康数据接口

### 1. 分页查询当前用户健康数据

**请求:**
```
GET /personal/page?pageNum=1&pageSize=10
Authorization: satoken: <token>
```

**权限:** `data:personal:view:self`

---

### 2. 获取最新健康数据

**请求:**
```
GET /personal/latest
Authorization: satoken: <token>
```

**权限:** `data:personal:view:self`

---

### 3. 查询日期范围健康数据

**请求:**
```
GET /personal/range?startDate=2024-12-01&endDate=2024-12-31
Authorization: satoken: <token>
```

**权限:** `data:personal:view:self`

---

### 4. 获取健康趋势数据

**请求:**
```
GET /personal/trend?days=30
Authorization: satoken: <token>
```

**权限:** `data:personal:view:self`

---

### 5. 录入健康数据

**请求:**
```
POST /personal/save
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `data:personal:edit:self`

**请求体:**
```json
{
  "recordDate": "2024-12-22",
  "height": 175.00,
  "weight": 70.00,
  "waistCircumference": 80.00,
  "systolicPressure": 120,
  "diastolicPressure": 80,
  "heartRate": 72,
  "bloodSugar": 5.20,
  "bloodSugarType": "fasting",
  "smoking": 0,
  "drinking": 0,
  "drinkingFrequency": "never",
  "exerciseFrequency": "weekly",
  "exerciseDuration": 60,
  "sleepHours": 7.5,
  "sleepQuality": "good",
  "dietPreference": "balanced",
  "stressLevel": 30,
  "mentalState": "good",
  "chronicDiseases": "[]",
  "familyHistory": "[\"高血压\"]",
  "dataSource": "manual"
}
```

> BMI会自动根据身高体重计算

---

### 6. 更新健康数据

**请求:**
```
PUT /personal/update
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `data:personal:edit:self`

---

### 7. 删除健康数据

**请求:**
```
DELETE /personal/{id}
Authorization: satoken: <token>
```

**权限:** `data:personal:delete:self`

---

### 8. 管理员分页查询所有用户健康数据

**请求:**
```
GET /personal/admin/page?pageNum=1&pageSize=10&userId=1&startDate=2024-12-01&endDate=2024-12-31
Authorization: satoken: <token>
```

**权限:** `data:personal:view:all`

---

## 体检报告接口

### 1. 分页查询当前用户体检报告

**请求:**
```
GET /checkup/page?pageNum=1&pageSize=10
Authorization: satoken: <token>
```

**权限:** `data:checkup:view:self`

---

### 2. 获取最新体检报告

**请求:**
```
GET /checkup/latest
Authorization: satoken: <token>
```

**权限:** `data:checkup:view:self`

---

### 3. 获取所有体检报告列表

**请求:**
```
GET /checkup/list
Authorization: satoken: <token>
```

**权限:** `data:checkup:view:self`

---

### 4. 上传/录入体检报告

**请求:**
```
POST /checkup/save
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `data:checkup:upload:self`

**请求体:**
```json
{
  "reportNo": "RPT202412001",
  "checkupDate": "2024-12-22",
  "checkupInstitution": "重庆市第一人民医院",
  "height": 175.00,
  "weight": 70.00,
  "bmi": 22.86,
  "systolicPressure": 120,
  "diastolicPressure": 80,
  "heartRate": 72,
  "hemoglobin": 145.0,
  "whiteBloodCell": 6.50,
  "platelet": 220.0,
  "totalCholesterol": 4.80,
  "triglyceride": 1.20,
  "hdlCholesterol": 1.50,
  "ldlCholesterol": 2.80,
  "fastingBloodSugar": 5.20,
  "hba1c": 5.5,
  "alt": 25.0,
  "ast": 22.0,
  "creatinine": 85.0,
  "uricAcid": 350.0,
  "healthScore": 85,
  "riskLevel": "low",
  "abnormalItems": "[]",
  "suggestions": "各项指标正常，建议保持良好的生活习惯。"
}
```

---

### 5. 管理员分页查询所有体检报告

**请求:**
```
GET /checkup/admin/page?pageNum=1&pageSize=10&userId=1&riskLevel=high
Authorization: satoken: <token>
```

**权限:** `data:checkup:view:all`

---

## 错误码说明

| 状态码 | 说明 |
|--------|------|
| 200 | 成功 |
| 401 | 未登录或Token失效 |
| 403 | 无权限访问 |
| 500 | 服务器内部错误 |

---

## 数据字典

### 血糖类型 (bloodSugarType)
| 值 | 说明 |
|----|------|
| fasting | 空腹血糖 |
| postprandial | 餐后血糖 |

### 饮酒频率 (drinkingFrequency)
| 值 | 说明 |
|----|------|
| never | 从不 |
| occasionally | 偶尔 |
| weekly | 每周 |
| daily | 每天 |

### 运动频率 (exerciseFrequency)
| 值 | 说明 |
|----|------|
| never | 从不 |
| occasionally | 偶尔 |
| weekly | 每周 |
| daily | 每天 |

### 睡眠质量 (sleepQuality)
| 值 | 说明 |
|----|------|
| good | 良好 |
| normal | 一般 |
| poor | 较差 |

### 心理状态 (mentalState)
| 值 | 说明 |
|----|------|
| good | 良好 |
| normal | 一般 |
| anxious | 焦虑 |
| depressed | 抑郁 |

### 风险等级 (riskLevel)
| 值 | 说明 |
|----|------|
| low | 低风险 |
| medium | 中风险 |
| high | 高风险 |

### 数据来源 (dataSource)
| 值 | 说明 |
|----|------|
| manual | 手动录入 |
| device | 设备同步 |
| hospital | 医院导入 |

---

## 更新日志

### v1.1 (2024-12-23)
- 新增仪表盘接口
- 实现健康概览数据统计
- 实现健康趋势分析
- 实现风险因子分析
- 实现个性化健康建议

### v1.0 (2024-12-22)
- 初始版本
- 实现国家寿命数据查询、对比分析
- 实现个人健康数据CRUD
- 实现体检报告管理
- 集成Sa-Token权限控制

---

## 仪表盘接口

### 1. 获取仪表盘概览数据

**请求:**
```
GET /dashboard/overview
Authorization: satoken: <token>
```

**权限:** 仅需登录

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "predictedAge": 84.5,
    "predictedAgeChange": 0.5,
    "healthScore": 88,
    "healthScoreChange": 1.2,
    "lifespanBoost": 2.1,
    "biologicalAge": 34,
    "biologicalAgeGap": -2,
    "lastSyncTime": "2024-12-23T09:41:00"
  }
}
```

---

### 2. 获取健康评分趋势

**请求:**
```
GET /dashboard/trend?days=365
Authorization: satoken: <token>
```

**权限:** 仅需登录

**参数:**
| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| days | int | 否 | 365 | 查询天数 |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"month": 1, "score": 65},
    {"month": 2, "score": 68},
    {"month": 12, "score": 92}
  ]
}
```

---

### 3. 获取健康风险因子分析

**请求:**
```
GET /dashboard/risk-factors
Authorization: satoken: <token>
```

**权限:** 仅需登录

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"key": "cardiovascular", "value": 75, "status": "low"},
    {"key": "sleep", "value": 45, "status": "warning"},
    {"key": "exercise", "value": 90, "status": "excellent"},
    {"key": "sugar", "value": 70, "status": "normal"}
  ]
}
```

---

### 4. 获取寿命影响因素构成

**请求:**
```
GET /dashboard/life-factors
Authorization: satoken: <token>
```

**权限:** 仅需登录

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"key": "lifestyle", "value": 40, "color": "#3B82F6"},
    {"key": "genetics", "value": 25, "color": "#8B5CF6"},
    {"key": "environment", "value": 20, "color": "#10B981"},
    {"key": "healthcare", "value": 15, "color": "#F59E0B"}
  ]
}
```

---

### 5. 获取个性化健康建议

**请求:**
```
GET /dashboard/suggestions
Authorization: satoken: <token>
```

**权限:** 仅需登录

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"key": "sleep", "icon": "🌙", "iconBg": "bg-blue-100", "impact": "+0.8"},
    {"key": "exercise", "icon": "🏃", "iconBg": "bg-green-100", "impact": "+1.2"},
    {"key": "hydration", "icon": "💧", "iconBg": "bg-cyan-100", "impact": null}
  ]
}
```
