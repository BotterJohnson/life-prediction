"""
数据收集模块
收集预测请求数据用于模型增量训练
"""
import os
import json
import pandas as pd
from datetime import datetime, date
from typing import Dict, Any, List, Optional
from ..config import settings


class DataCollector:
    """
    数据收集器
    收集每日预测数据，用于模型增量训练
    """
    def __init__(self):
        self.data_dir = os.path.join(settings.MODEL_DIR, "collected_data")
        os.makedirs(self.data_dir, exist_ok=True)
        # 内存缓存
        self._cache: Dict[str, List[Dict[str, Any]]] = {
            "0-29": [],
            "30-59": [],
            "60+": []
        }
        # 每日数据文件
        self._current_date = date.today().isoformat()
    
    def _get_age_group(self, age: int) -> str:
        """根据年龄获取分组"""
        if age < 30:
            return "0-29"
        elif age < 60:
            return "30-59"
        else:
            return "60+"
    
    def collect(self, input_data: Dict[str, Any], prediction_result: Dict[str, Any]):
        """
        收集预测数据
        :param input_data: 输入数据
        :param prediction_result: 预测结果
        """
        try:
            age = input_data.get("age", 30)
            age_group = self._get_age_group(age)
            # 构建训练样本
            sample = {
                **input_data,
                "predicted_lifespan": prediction_result.get("prediction", {}).get("predicted_lifespan"),
                "collected_at": datetime.now().isoformat()
            }
            # 添加到缓存
            self._cache[age_group].append(sample)
            # 检查是否需要刷新到文件
            if len(self._cache[age_group]) >= 100:
                self._flush_to_file(age_group)
                
        except Exception as e:
            print(f"[DataCollector] 数据收集失败: {e}")
    
    def _flush_to_file(self, age_group: str):
        """将缓存数据刷新到文件"""
        if not self._cache[age_group]:
            return
        
        today = date.today().isoformat()
        file_path = os.path.join(self.data_dir, f"{age_group}_{today}.json")
        
        # 读取已有数据
        existing_data = []
        if os.path.exists(file_path):
            with open(file_path, 'r', encoding='utf-8') as f:
                existing_data = json.load(f)
        
        # 合并数据
        existing_data.extend(self._cache[age_group])
        
        # 写入文件
        with open(file_path, 'w', encoding='utf-8') as f:
            json.dump(existing_data, f, ensure_ascii=False, indent=2)
        
        print(f"[DataCollector] 保存 {len(self._cache[age_group])} 条数据到 {file_path}")
        
        # 清空缓存
        self._cache[age_group] = []
    
    def flush_all(self):
        """刷新所有缓存数据"""
        for age_group in self._cache.keys():
            self._flush_to_file(age_group)
    
    def get_daily_data(self, age_group: str, target_date: Optional[str] = None) -> pd.DataFrame:
        """
        获取指定日期的数据
        :param age_group: 年龄组
        :param target_date: 目标日期 (YYYY-MM-DD)，默认为昨天
        :return: DataFrame
        """
        if target_date is None:
            from datetime import timedelta
            target_date = (date.today() - timedelta(days=1)).isoformat()
        
        file_path = os.path.join(self.data_dir, f"{age_group}_{target_date}.json")
        
        if not os.path.exists(file_path):
            return pd.DataFrame()
        
        with open(file_path, 'r', encoding='utf-8') as f:
            data = json.load(f)
        
        return pd.DataFrame(data)
    
    def get_all_pending_data(self, age_group: str) -> pd.DataFrame:
        """
        获取所有待处理的数据（用于增量训练）
        :param age_group: 年龄组
        :return: DataFrame
        """
        all_data = []
        
        for filename in os.listdir(self.data_dir):
            if filename.startswith(f"{age_group}_") and filename.endswith(".json"):
                file_path = os.path.join(self.data_dir, filename)
                with open(file_path, 'r', encoding='utf-8') as f:
                    data = json.load(f)
                    all_data.extend(data)
        
        return pd.DataFrame(all_data)
    
    def archive_processed_data(self, age_group: str, target_date: str):
        """
        归档已处理的数据
        :param age_group: 年龄组
        :param target_date: 目标日期
        """
        file_path = os.path.join(self.data_dir, f"{age_group}_{target_date}.json")
        archive_dir = os.path.join(self.data_dir, "archive")
        os.makedirs(archive_dir, exist_ok=True)
        
        if os.path.exists(file_path):
            archive_path = os.path.join(archive_dir, f"{age_group}_{target_date}.json")
            os.rename(file_path, archive_path)
            print(f"[DataCollector] 归档数据: {file_path} -> {archive_path}")


# 全局数据收集器实例
data_collector = DataCollector()
