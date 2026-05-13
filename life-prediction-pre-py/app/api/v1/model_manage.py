"""
模型管理接口
"""
from fastapi import APIRouter, Depends
from typing import Dict, Optional
from ...core.response import success, fail
from ...core.auth import auth_required
from ...core.exceptions import ModelNotFoundException
from ...models import model_factory
from ...schemas.prediction import ModelReloadRequest
from ...tasks.scheduler import training_scheduler

router = APIRouter(prefix="/models")


@router.get("", summary="获取可用模型列表")
async def get_models(user: Dict = Depends(auth_required)):
    """
    获取所有可用的模型列表及其详细信息
    """
    available_models = model_factory.get_available_models()
    models_info = model_factory.get_models_info()
    return success(data={
        "models": [
            {
                "model_type": model_type,
                **info.model_dump()
            }
            for model_type, info in zip(available_models, models_info)
        ],
        "total": len(models_info)
    })


@router.post("/reload", summary="重载模型")
async def reload_models(
    request: ModelReloadRequest = None,
    user: Dict = Depends(auth_required)
):
    """
    重新加载模型
    - 不指定model_type: 重载所有模型
    - 指定model_type: 重载指定模型
    """
    if request and request.model_type:
        # 重载指定模型
        model_type = request.model_type
        available = model_factory.get_available_models()
        if model_type not in available:
            raise ModelNotFoundException(model_type)

        result = await model_factory.reload_model(model_type)
        return success(
            data={"model_type": model_type, "success": result},
            message="模型重载成功" if result else "模型重载失败"
        )
    else:
        # 重载所有模型
        results = await model_factory.reload_all()
        all_success = all(results.values())
        return success(
            data={"results": results},
            message="所有模型重载成功" if all_success else "部分模型重载失败"
        )


@router.post("/train", summary="手动触发增量训练")
async def trigger_training(user: Dict = Depends(auth_required)):
    """
    手动触发模型增量训练
    使用收集的数据进行模型优化
    """
    training_scheduler.trigger_manual_training()
    return success(
        data={"status": "triggered"},
        message="增量训练任务已触发，请稍后查看日志"
    )


@router.get("/metadata", summary="获取模型元数据")
async def get_model_metadata(user: Dict = Depends(auth_required)):
    """
    获取模型训练元数据
    包括版本、创建时间、更新时间、训练样本数等
    """
    predictor = await model_factory.get_predictor("life_prediction")
    if not predictor:
        raise ModelNotFoundException("life_prediction")

    return success(data={
        "model_type": "life_prediction",
        "metadata": predictor.metadata
    })


@router.get("/{model_type}", summary="获取指定模型信息")
async def get_model_info(
    model_type: str,
    user: Dict = Depends(auth_required)
):
    """
    获取指定模型的详细信息
    """
    predictor = await model_factory.get_predictor(model_type)
    if not predictor:
        raise ModelNotFoundException(model_type)
    
    return success(data={
        "model_type": model_type,
        **predictor.get_info().model_dump()
    })


@router.get("/{model_type}/schema", summary="获取模型输入输出Schema")
async def get_model_schema(
    model_type: str,
    user: Dict = Depends(auth_required)
):
    """
    获取模型的输入输出数据格式定义
    """
    predictor = await model_factory.get_predictor(model_type)
    if not predictor:
        raise ModelNotFoundException(model_type)
    
    return success(data={
        "model_type": model_type,
        "input_schema": predictor.get_input_schema(),
        "output_schema": predictor.get_output_schema()
    })


