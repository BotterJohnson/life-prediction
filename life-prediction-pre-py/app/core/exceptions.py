"""
异常定义模块
"""
from fastapi import Request
from fastapi.responses import JSONResponse
from .response import fail


class BusinessException(Exception):
    """业务异常"""
    def __init__(self, message: str, code: int = 500):
        self.message = message
        self.code = code
        super().__init__(message)


class AuthException(Exception):
    """认证异常"""
    def __init__(self, message: str = "未登录或登录已过期"):
        self.message = message
        self.code = 401
        super().__init__(message)


class ModelNotFoundException(Exception):
    """模型未找到异常"""
    def __init__(self, model_type: str):
        self.message = f"模型类型不存在: {model_type}"
        self.code = 404
        super().__init__(self.message)


class TaskNotFoundException(Exception):
    """任务未找到异常"""
    def __init__(self, task_id: str):
        self.message = f"任务不存在: {task_id}"
        self.code = 404
        super().__init__(self.message)


async def business_exception_handler(request: Request, exc: BusinessException):
    """业务异常处理器"""
    return JSONResponse(
        status_code=200,
        content=fail(message=exc.message, code=exc.code)
    )


async def auth_exception_handler(request: Request, exc: AuthException):
    """认证异常处理器"""
    return JSONResponse(
        status_code=401,
        content=fail(message=exc.message, code=exc.code)
    )


async def model_not_found_handler(request: Request, exc: ModelNotFoundException):
    """模型未找到异常处理器"""
    return JSONResponse(
        status_code=200,
        content=fail(message=exc.message, code=exc.code)
    )


async def task_not_found_handler(request: Request, exc: TaskNotFoundException):
    """任务未找到异常处理器"""
    return JSONResponse(
        status_code=200,
        content=fail(message=exc.message, code=exc.code)
    )


async def global_exception_handler(request: Request, exc: Exception):
    """全局异常处理器"""
    return JSONResponse(
        status_code=500,
        content=fail(message=f"服务器内部错误: {str(exc)}", code=500)
    )
