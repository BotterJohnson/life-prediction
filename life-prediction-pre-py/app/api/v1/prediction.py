"""
预测接口
"""
from fastapi import APIRouter, Depends, Request
from typing import Dict, Any
from ...core.response import success, fail
from ...core.auth import auth_required
from ...core.exceptions import ModelNotFoundException, TaskNotFoundException, BusinessException
from ...core.database import db_manager
from ...models import model_factory
from ...schemas.prediction import PredictRequest, AsyncPredictResponse, TaskResultResponse
from ...tasks.prediction_task import predict_async_task, get_task_result
from ...tasks.data_collector import data_collector

router = APIRouter()


def _get_age_group(age: int) -> str:
    """根据年龄获取分组"""
    if age < 30:
        return "0-29"
    elif age < 60:
        return "30-59"
    else:
        return "60+"

@router.post("/predict", summary="同步预测", description="执行同步预测，适用于小数据量快速返回场景")
async def predict(
    request: PredictRequest,
    user: Dict = Depends(auth_required)
):
    """
    同步预测接口
    - model_type: 模型类型
    - data: 预测输入数据
    """
    predictor = await model_factory.get_predictor(request.model_type)
    if not predictor:
        raise ModelNotFoundException(request.model_type)
    try:
        result = await predictor.predict(request.data)
        result_dict = result.model_dump()
        # 收集数据用于增量训练
        data_collector.collect(request.data, result_dict)
        # 保存到MySQL
        age = request.data.get("age", 30)
        age_group = _get_age_group(age)
        user_id = user.get("login_id") if user else None
        if not user_id:
            raise BusinessException("当前预测请求未识别到登录用户，无法保存预测记录", code=401)

        prediction_id = await db_manager.save_prediction(
            user_id=user_id,
            age=age,
            age_group=age_group,
            input_data=request.data,
            prediction_result=result_dict
        )
        if not prediction_id:
            raise BusinessException("预测结果生成成功，但保存预测记录失败，请稍后重试", code=500)
        return success(data=result_dict)
    except ValueError as e:
        raise BusinessException(str(e), code=400)
    except Exception as e:
        raise BusinessException(f"预测失败: {str(e)}")


@router.post("/predict/async", summary="异步预测", description="提交异步预测任务，返回任务ID")
async def predict_async(
    request: PredictRequest,
    user: Dict = Depends(auth_required)
):
    """
    异步预测接口
    适用于耗时较长的预测任务
    返回任务ID，通过 /predict/result/{task_id} 查询结果
    """
    # 检查模型是否存在
    available_models = model_factory.get_available_models()
    if request.model_type not in available_models:
        raise ModelNotFoundException(request.model_type)
    
    # 提交异步任务
    task = predict_async_task.delay(request.model_type, request.data)
    
    return success(data=AsyncPredictResponse(
        task_id=task.id,
        status="pending",
        message="任务已提交，请通过任务ID查询结果"
    ).model_dump())


@router.get("/predict/result/{task_id}", summary="查询异步预测结果")
async def get_predict_result(
    task_id: str,
    user: Dict = Depends(auth_required)
):
    """
    查询异步预测任务结果
    - task_id: 任务ID
    """
    result = get_task_result(task_id)
    
    if result["status"] == "pending" and result["result"] is None and result["error"] is None:
        # 检查任务是否真的存在（简单判断）
        pass
    
    return success(data=TaskResultResponse(**result).model_dump())


@router.get("/health", summary="健康检查")
async def health_check():
    """
    健康检查接口
    无需鉴权
    """
    return success(data={
        "status": "healthy",
        "service": "life-prediction-pre-py"
    })


@router.get("/predict/history", summary="查询预测历史")
async def get_prediction_history(
    limit: int = 10,
    user: Dict = Depends(auth_required)
):
    """
    查询当前用户的预测历史记录
    - limit: 返回记录数量，默认10条
    """
    # 注意: auth模块返回的是 login_id，不是 user_id
    user_id = user.get("login_id") if user else None
    if not user_id:
        return success(data={"records": [], "total": 0})
    
    records = await db_manager.get_user_predictions(user_id, limit)
    
    # 格式化日期
    for record in records:
        if record.get("created_at"):
            record["created_at"] = record["created_at"].strftime("%Y-%m-%d %H:%M:%S")
    
    return success(data={
        "records": records,
        "total": len(records)
    })


@router.get("/predict/stats", summary="获取预测统计")
async def get_prediction_stats(
    date: str = None,
    user: Dict = Depends(auth_required)
):
    """
    获取预测统计数据
    - date: 日期 (YYYY-MM-DD)，默认今天
    """
    stats = await db_manager.get_daily_stats(date)
    return success(data={
        "date": date,
        "stats": stats
    })
