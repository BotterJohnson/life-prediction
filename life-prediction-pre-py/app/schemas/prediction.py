"""
预测相关的数据模型
"""
from typing import Any, Dict, Optional
from pydantic import BaseModel, Field


class PredictRequest(BaseModel):
    """预测请求"""
    model_type: str = Field(..., description="模型类型", example="life_prediction")
    data: Dict[str, Any] = Field(..., description="预测输入数据")
    
    class Config:
        json_schema_extra = {
            "example": {
                "model_type": "life_prediction",
                "data": {
                    "age": 30,
                    "gender": "male",
                    "bmi": 22.5,
                    "exercise_hours_per_week": 5,
                    "sleep_hours_per_day": 7,
                    "smoking": False,
                    "drinking": False
                }
            }
        }


class AsyncPredictResponse(BaseModel):
    """异步预测响应"""
    task_id: str = Field(..., description="任务ID")
    status: str = Field(default="pending", description="任务状态")
    message: str = Field(default="任务已提交", description="消息")


class TaskResultResponse(BaseModel):
    """任务结果响应"""
    task_id: str = Field(..., description="任务ID")
    status: str = Field(..., description="任务状态: pending/running/success/failed")
    result: Optional[Dict[str, Any]] = Field(None, description="预测结果")
    error: Optional[str] = Field(None, description="错误信息")


class ModelReloadRequest(BaseModel):
    """模型重载请求"""
    model_type: Optional[str] = Field(None, description="模型类型，为空则重载所有模型")
