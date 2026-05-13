"""
异步预测任务
使用Celery处理耗时的预测任务
"""
import asyncio
from celery import Celery
from typing import Dict, Any
from ..config import settings

# 创建Celery实例
celery_app = Celery(
    "prediction_tasks",
    broker=settings.CELERY_BROKER_URL,
    backend=settings.CELERY_RESULT_BACKEND
)

# Celery配置
celery_app.conf.update(
    task_serializer="json",
    accept_content=["json"],
    result_serializer="json",
    timezone="Asia/Shanghai",
    enable_utc=True,
    task_track_started=True,
    result_expires=3600,  # 结果保存1小时
)


def run_async(coro):
    """在同步环境中运行异步函数"""
    loop = asyncio.new_event_loop()
    asyncio.set_event_loop(loop)
    try:
        return loop.run_until_complete(coro)
    finally:
        loop.close()


@celery_app.task(bind=True, name="predict_async")
def predict_async_task(self, model_type: str, data: Dict[str, Any]) -> Dict[str, Any]:
    """
    异步预测任务
    :param model_type: 模型类型
    :param data: 输入数据
    :return: 预测结果
    """
    from ..models import model_factory
    
    async def _predict():
        predictor = await model_factory.get_predictor(model_type)
        if not predictor:
            return {
                "success": False,
                "error": f"模型类型不存在: {model_type}"
            }
        
        try:
            result = await predictor.predict(data)
            return {
                "success": True,
                "result": result.model_dump()
            }
        except Exception as e:
            return {
                "success": False,
                "error": str(e)
            }
    
    return run_async(_predict())


def get_task_result(task_id: str) -> Dict[str, Any]:
    """
    获取任务结果
    :param task_id: 任务ID
    :return: 任务状态和结果
    """
    result = celery_app.AsyncResult(task_id)
    
    if result.state == "PENDING":
        return {
            "task_id": task_id,
            "status": "pending",
            "result": None,
            "error": None
        }
    elif result.state == "STARTED":
        return {
            "task_id": task_id,
            "status": "running",
            "result": None,
            "error": None
        }
    elif result.state == "SUCCESS":
        task_result = result.get()
        if task_result.get("success"):
            return {
                "task_id": task_id,
                "status": "success",
                "result": task_result.get("result"),
                "error": None
            }
        else:
            return {
                "task_id": task_id,
                "status": "failed",
                "result": None,
                "error": task_result.get("error")
            }
    elif result.state == "FAILURE":
        return {
            "task_id": task_id,
            "status": "failed",
            "result": None,
            "error": str(result.info)
        }
    else:
        return {
            "task_id": task_id,
            "status": result.state.lower(),
            "result": None,
            "error": None
        }
