"""
FastAPI 应用入口
"""
import os
from contextlib import asynccontextmanager
from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from .config import settings
from .api.v1 import v1_router
from .core.response import fail
from .core.exceptions import (
    BusinessException, AuthException, ModelNotFoundException, TaskNotFoundException,
    business_exception_handler, auth_exception_handler,
    model_not_found_handler, task_not_found_handler, global_exception_handler
)
from .core.nacos_client import nacos_client
from .models.model_loader import model_loader
from .tasks.scheduler import training_scheduler
from .tasks.data_collector import data_collector
from .core.database import db_manager


@asynccontextmanager
async def lifespan(app: FastAPI):
    """应用生命周期管理"""
    # 启动时
    print("=" * 50)
    print(f"[{settings.APP_NAME}] 服务启动中...")
    
    # 1. 加载所有模型
    await model_loader.load_all_models()
    
    # 2. 启动模型热加载监控
    model_loader.start_watching()
    
    # 3. 注册到Nacos
    nacos_client.register()
    
    # 4. 启动定时训练调度器
    training_scheduler.start()
    
    # 5. 初始化数据库连接
    await db_manager.init()
    
    print(f"[{settings.APP_NAME}] 服务启动完成")
    print(f"[{settings.APP_NAME}] API文档: http://{settings.APP_HOST}:{settings.APP_PORT}/docs")
    print("=" * 50)
    
    yield
    
    # 关闭时
    print(f"[{settings.APP_NAME}] 服务关闭中...")
    
    # 0. 刷新收集的数据
    data_collector.flush_all()
    
    # 1. 停止定时训练调度器
    training_scheduler.stop()
    
    # 2. 停止模型监控
    model_loader.stop_watching()
    
    # 3. 从Nacos注销
    nacos_client.deregister()
    
    # 4. 关闭数据库连接
    await db_manager.close()
    
    print(f"[{settings.APP_NAME}] 服务已关闭")


# 创建FastAPI应用
app = FastAPI(
    title="寿命预测服务",
    description="基于机器学习的寿命预测微服务，提供模型预测、异步任务、模型热加载等功能",
    version="1.0.0",
    lifespan=lifespan,
    docs_url="/docs",
    redoc_url="/redoc"
)

# CORS中间件
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# 注册异常处理器
app.add_exception_handler(BusinessException, business_exception_handler)
app.add_exception_handler(AuthException, auth_exception_handler)
app.add_exception_handler(ModelNotFoundException, model_not_found_handler)
app.add_exception_handler(TaskNotFoundException, task_not_found_handler)
app.add_exception_handler(Exception, global_exception_handler)

# 注册路由
app.include_router(v1_router)


@app.get("/", summary="根路径")
async def root():
    """服务根路径"""
    return {
        "service": settings.APP_NAME,
        "version": "1.0.0",
        "docs": "/docs"
    }


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "app.main:app",
        host=settings.APP_HOST,
        port=settings.APP_PORT,
        reload=settings.DEBUG
    )
