# Life Prediction Python Service

寿命预测Python微服务，提供模型预测接口，支持模型热加载、异步预测、Sa-Token鉴权。

## 功能特性

- ✅ RESTful API 接口
- ✅ Nacos 服务注册与发现
- ✅ Sa-Token 鉴权（与Java服务共享Redis）
- ✅ 模型热加载（watchdog监控）
- ✅ 异步预测（Celery + Redis）
- ✅ 统一响应格式（与Java服务一致）

## 项目结构

```
life-prediction-pre-py/
├── app/
│   ├── main.py                 # FastAPI入口
│   ├── config/                 # 配置
│   ├── api/v1/                 # API接口
│   ├── core/                   # 核心模块（响应、鉴权、异常）
│   ├── models/                 # 预测模型
│   ├── schemas/                # 数据模型
│   └── tasks/                  # 异步任务
├── model_files/                # 模型文件目录（热加载监控）
├── requirements.txt
├── Dockerfile
└── docker-compose.yml
```

## 快速开始

### 1. 安装依赖

```bash
cd life-prediction-pre-py
pip install -r requirements.txt
```

### 2. 配置环境变量（可选）

创建 `.env` 文件：

```env
NACOS_SERVER=127.0.0.1:8848
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_PASSWORD=your_password
REDIS_DB=3
```

### 3. 启动服务

```bash
# 开发模式
python -m uvicorn app.main:app --host 0.0.0.0 --port 10004 --reload

# 生产模式
uvicorn app.main:app --host 0.0.0.0 --port 10004 --workers 4
```

### 4. 启动Celery Worker（异步任务）

```bash
celery -A app.tasks.prediction_task worker --loglevel=info
```

### 5. Docker部署

```bash
docker-compose up -d
```

## API接口

| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/v1/predict` | 同步预测 | ✓ |
| POST | `/v1/predict/async` | 异步预测 | ✓ |
| GET | `/v1/predict/result/{task_id}` | 查询异步结果 | ✓ |
| GET | `/v1/models` | 获取模型列表 | ✓ |
| POST | `/v1/models/reload` | 重载模型 | ✓ |
| GET | `/v1/health` | 健康检查 | ✗ |

### 请求示例

```bash
# 同步预测
curl -X POST http://localhost:10003/v1/predict \
  -H "Content-Type: application/json" \
  -H "satoken: Botter your_token" \
  -d '{
    "model_type": "life_prediction",
    "data": {
      "age": 30,
      "bmi": 22.5,
      "exercise_hours_per_week": 5,
      "sleep_hours_per_day": 7,
      "smoking": false,
      "drinking": false
    }
  }'
```

### 响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "model_type": "life_prediction",
    "model_version": "1.0.0",
    "prediction": {
      "predicted_lifespan": 82.5,
      "unit": "years"
    },
    "confidence": 0.85,
    "details": {
      "risk_factors": [],
      "suggestions": [],
      "health_score": 100
    }
  },
  "timestamp": 1702300000000
}
```

## 新增模型

### 方式一：内置模型

在 `app/models/` 下创建新模型：

```python
from app.models.base import BasePredictor, PredictResult
from app.models.model_factory import register_model

@register_model
class MyPredictor(BasePredictor):
    MODEL_TYPE = "my_model"
    MODEL_VERSION = "1.0.0"
    MODEL_NAME = "我的模型"
    MODEL_DESCRIPTION = "模型描述"
    
    async def load(self) -> bool:
        # 加载模型逻辑
        self._loaded = True
        return True
    
    async def predict(self, data: dict) -> PredictResult:
        # 预测逻辑
        return PredictResult(
            model_type=self.MODEL_TYPE,
            model_version=self.MODEL_VERSION,
            prediction={"result": "xxx"}
        )
    
    def get_input_schema(self) -> dict:
        return {"type": "object", "properties": {...}}
    
    def get_output_schema(self) -> dict:
        return {"type": "object", "properties": {...}}
```

### 方式二：热加载模型

将模型文件放入 `model_files/` 目录，服务会自动检测并加载。

## 网关配置

在 `life-prediction-gateway` 的 `application.yml` 中添加路由：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: prediction-py-service
          uri: lb://life-prediction-pre-py
          predicates:
            - Path=/pre/**
          filters:
            - StripPrefix=1
```

## 技术栈

- FastAPI
- Nacos SDK
- Redis (Sa-Token验证 + Celery)
- Celery (异步任务)
- Watchdog (热加载)
- Pydantic (数据验证)
