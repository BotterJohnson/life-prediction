"""
模型工厂
负责模型的注册、获取和管理
"""
from typing import Dict, Type, List, Optional
from .base import BasePredictor, ModelInfo
import threading


class ModelFactory:
    """
    模型工厂类
    使用单例模式管理所有模型
    """
    _instance = None
    _lock = threading.Lock()
    def __new__(cls):
        if cls._instance is None:
            with cls._lock:
                if cls._instance is None:
                    cls._instance = super().__new__(cls)
                    cls._instance._initialized = False
        return cls._instance
    
    def __init__(self):
        if self._initialized:
            return
        self._predictors: Dict[str, BasePredictor] = {}
        self._predictor_classes: Dict[str, Type[BasePredictor]] = {}
        self._initialized = True
    
    def register_class(self, predictor_class: Type[BasePredictor]):
        """
        注册模型类
        :param predictor_class: 模型类（继承自BasePredictor）
        """
        model_type = predictor_class.MODEL_TYPE
        self._predictor_classes[model_type] = predictor_class
        print(f"[ModelFactory] 注册模型类: {model_type}")
    
    async def get_predictor(self, model_type: str) -> Optional[BasePredictor]:
        """
        获取模型实例（懒加载）
        :param model_type: 模型类型
        :return: 模型实例
        """
        # 如果实例已存在且已加载，直接返回
        if model_type in self._predictors and self._predictors[model_type].is_loaded:
            return self._predictors[model_type]
        
        # 如果类已注册但实例未创建
        if model_type in self._predictor_classes:
            predictor = self._predictor_classes[model_type]()
            await predictor.load()
            self._predictors[model_type] = predictor
            return predictor
        
        return None
    
    def get_available_models(self) -> List[str]:
        """获取所有可用的模型类型"""
        return list(self._predictor_classes.keys())
    
    def get_models_info(self) -> List[ModelInfo]:
        """获取所有模型的详细信息"""
        infos = []
        for model_type, predictor_class in self._predictor_classes.items():
            # 创建临时实例获取信息
            temp_predictor = predictor_class()
            infos.append(temp_predictor.get_info())
        return infos
    
    async def reload_model(self, model_type: str) -> bool:
        """
        重新加载指定模型
        :param model_type: 模型类型
        :return: 是否成功
        """
        if model_type in self._predictors:
            return await self._predictors[model_type].reload()
        elif model_type in self._predictor_classes:
            predictor = self._predictor_classes[model_type]()
            success = await predictor.load()
            if success:
                self._predictors[model_type] = predictor
            return success
        return False
    
    async def reload_all(self) -> Dict[str, bool]:
        """
        重新加载所有模型
        :return: 各模型重载结果
        """
        results = {}
        for model_type in self._predictor_classes.keys():
            results[model_type] = await self.reload_model(model_type)
        return results
    
    def unregister(self, model_type: str):
        """注销模型"""
        if model_type in self._predictors:
            del self._predictors[model_type]
        if model_type in self._predictor_classes:
            del self._predictor_classes[model_type]
        print(f"[ModelFactory] 注销模型: {model_type}")


# 全局模型工厂实例
model_factory = ModelFactory()


def register_model(cls: Type[BasePredictor]) -> Type[BasePredictor]:
    """
    模型注册装饰器
    使用方式:
    @register_model
    class MyPredictor(BasePredictor):
        MODEL_TYPE = "my_model"
        ...
    """
    model_factory.register_class(cls)
    return cls
