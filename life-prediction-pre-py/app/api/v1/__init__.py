from fastapi import APIRouter
from .prediction import router as prediction_router
from .model_manage import router as model_router
from .checkup import router as checkup_router

v1_router = APIRouter(prefix="/v1")
v1_router.include_router(prediction_router, tags=["预测接口"])
v1_router.include_router(model_router, tags=["模型管理"])
v1_router.include_router(checkup_router, tags=["体检报告"])

__all__ = ["v1_router"]
