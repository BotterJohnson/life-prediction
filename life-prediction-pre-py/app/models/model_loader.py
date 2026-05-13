"""
模型热加载模块
监控模型文件变化，自动重新加载
"""
import os
import asyncio
import importlib
import importlib.util
from typing import Set
from watchdog.observers import Observer
from watchdog.events import FileSystemEventHandler, FileModifiedEvent, FileCreatedEvent
from ..config import settings
from .model_factory import model_factory


class ModelFileHandler(FileSystemEventHandler):
    """模型文件变化处理器"""
    
    def __init__(self, loader: "ModelLoader"):
        self.loader = loader
        self._pending_reloads: Set[str] = set()
        self._debounce_task = None
    
    def on_modified(self, event):
        if not event.is_directory and event.src_path.endswith('.py'):
            self._schedule_reload(event.src_path)
    
    def on_created(self, event):
        if not event.is_directory and event.src_path.endswith('.py'):
            self._schedule_reload(event.src_path)
    
    def _schedule_reload(self, file_path: str):
        """延迟重载，避免频繁触发"""
        self._pending_reloads.add(file_path)
        if self._debounce_task:
            self._debounce_task.cancel()
        
        loop = asyncio.get_event_loop()
        self._debounce_task = loop.call_later(1.0, self._do_reload)
    
    def _do_reload(self):
        """执行重载"""
        files = list(self._pending_reloads)
        self._pending_reloads.clear()
        
        for file_path in files:
            print(f"[ModelLoader] 检测到文件变化: {file_path}")
            asyncio.create_task(self.loader.reload_from_file(file_path))


class ModelLoader:
    """
    模型加载器
    负责动态加载模型文件和热重载
    """
    
    def __init__(self):
        self.observer = None
        self.model_dir = settings.MODEL_DIR
        self._loaded_modules = {}
    
    def start_watching(self):
        """开始监控模型目录"""
        if not settings.MODEL_HOT_RELOAD:
            print("[ModelLoader] 热加载已禁用")
            return
        
        if not os.path.exists(self.model_dir):
            os.makedirs(self.model_dir)
            print(f"[ModelLoader] 创建模型目录: {self.model_dir}")
        
        self.observer = Observer()
        handler = ModelFileHandler(self)
        self.observer.schedule(handler, self.model_dir, recursive=True)
        self.observer.start()
        print(f"[ModelLoader] 开始监控模型目录: {self.model_dir}")
    
    def stop_watching(self):
        """停止监控"""
        if self.observer:
            self.observer.stop()
            self.observer.join()
            print("[ModelLoader] 停止监控模型目录")
    
    async def load_all_models(self):
        """加载所有模型"""
        # 1. 加载内置模型
        await self._load_builtin_models()
        
        # 2. 加载外部模型文件
        await self._load_external_models()
    
    async def _load_builtin_models(self):
        """加载内置模型"""
        # 导入内置模型模块，触发@register_model装饰器
        try:
            from .life_prediction import predictor
            print("[ModelLoader] 内置模型加载完成")
        except Exception as e:
            print(f"[ModelLoader] 内置模型加载失败: {e}")
    
    async def _load_external_models(self):
        """加载外部模型文件"""
        if not os.path.exists(self.model_dir):
            return
        
        for filename in os.listdir(self.model_dir):
            if filename.endswith('.py') and not filename.startswith('_'):
                file_path = os.path.join(self.model_dir, filename)
                await self._load_module_from_file(file_path)
    
    async def _load_module_from_file(self, file_path: str):
        """从文件加载模块"""
        try:
            module_name = os.path.splitext(os.path.basename(file_path))[0]
            spec = importlib.util.spec_from_file_location(module_name, file_path)
            module = importlib.util.module_from_spec(spec)
            spec.loader.exec_module(module)
            self._loaded_modules[file_path] = module
            print(f"[ModelLoader] 加载外部模型: {file_path}")
        except Exception as e:
            print(f"[ModelLoader] 加载模型失败 {file_path}: {e}")
    
    async def reload_from_file(self, file_path: str):
        """重新加载指定文件的模型"""
        if file_path in self._loaded_modules:
            try:
                module = self._loaded_modules[file_path]
                importlib.reload(module)
                print(f"[ModelLoader] 重新加载模型: {file_path}")
            except Exception as e:
                print(f"[ModelLoader] 重新加载失败 {file_path}: {e}")
        else:
            await self._load_module_from_file(file_path)


# 全局模型加载器实例
model_loader = ModelLoader()
