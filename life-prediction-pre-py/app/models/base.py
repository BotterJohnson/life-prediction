"""
模型基类定义
所有预测模型都需要继承此基类
"""
from abc import ABC, abstractmethod
from typing import Any, Dict, Optional
from pydantic import BaseModel


class ModelInfo(BaseModel):
    """模型信息"""
    name: str
    version: str
    description: str
    input_schema: Dict[str, Any]
    output_schema: Dict[str, Any]


class PredictResult(BaseModel):
    """预测结果"""
    model_type: str
    model_version: str
    prediction: Any
    confidence: Optional[float] = None
    details: Optional[Dict[str, Any]] = None


class BasePredictor(ABC):
    """
    预测模型基类
    所有模型必须继承此类并实现抽象方法
    """
    
    # 模型类型标识，子类必须覆盖
    MODEL_TYPE: str = "base"
    MODEL_VERSION: str = "1.0.0"
    MODEL_NAME: str = "Base Predictor"
    MODEL_DESCRIPTION: str = "Base predictor class"
    
    def __init__(self):
        self._model = None
        self._loaded = False
    
    @abstractmethod
    async def load(self) -> bool:
        """
        加载模型
        返回是否加载成功
        """
        pass
    
    @abstractmethod
    async def predict(self, data: Dict[str, Any]) -> PredictResult:
        """
        执行预测
        :param data: 输入数据
        :return: 预测结果
        """
        pass
    
    @abstractmethod
    def get_input_schema(self) -> Dict[str, Any]:
        """
        获取输入数据schema
        用于接口文档和数据验证
        """
        pass
    
    @abstractmethod
    def get_output_schema(self) -> Dict[str, Any]:
        """
        获取输出数据schema
        """
        pass
    
    def get_info(self) -> ModelInfo:
        """获取模型信息"""
        return ModelInfo(
            name=self.MODEL_NAME,
            version=self.MODEL_VERSION,
            description=self.MODEL_DESCRIPTION,
            input_schema=self.get_input_schema(),
            output_schema=self.get_output_schema()
        )
    
    async def reload(self) -> bool:
        """重新加载模型"""
        self._loaded = False
        return await self.load()
    
    @property
    def is_loaded(self) -> bool:
        """模型是否已加载"""
        return self._loaded
    
    async def validate_input(self, data: Dict[str, Any]) -> bool:
        """
        验证输入数据
        子类可覆盖实现自定义验证逻辑
        """
        schema = self.get_input_schema()
        required_fields = schema.get("required", [])
        for field in required_fields:
            if field not in data:
                raise ValueError(f"缺少必填字段: {field}")
        return True
