"""
统一响应格式 - 与Java服务保持一致
"""
from typing import Any, Optional, Generic, TypeVar
from pydantic import BaseModel
import time

T = TypeVar("T")


class Result(BaseModel, Generic[T]):
    """统一响应结果类"""
    code: int = 200
    message: str = "success"
    data: Optional[T] = None
    timestamp: int = 0
    
    def __init__(self, **data):
        if "timestamp" not in data or data["timestamp"] == 0:
            data["timestamp"] = int(time.time() * 1000)
        super().__init__(**data)


def success(data: Any = None, message: str = "success") -> dict:
    """成功响应"""
    return Result(code=200, message=message, data=data).model_dump()


def fail(message: str = "fail", code: int = 500, data: Any = None) -> dict:
    """失败响应"""
    return Result(code=code, message=message, data=data).model_dump()
