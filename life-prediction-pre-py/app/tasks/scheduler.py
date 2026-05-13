"""
定时任务调度器
每日凌晨执行模型增量训练
"""
import asyncio
from datetime import datetime, time, timedelta
from typing import Optional
import threading
from .data_collector import data_collector


class ModelTrainingScheduler:
    """
    模型训练调度器
    每日凌晨2点执行增量训练
    """
    
    def __init__(self):
        self._running = False
        self._thread: Optional[threading.Thread] = None
        self._training_time = time(2, 0, 0)  # 凌晨2点
    
    def start(self):
        """启动调度器"""
        if self._running:
            return
        
        self._running = True
        self._thread = threading.Thread(target=self._run_scheduler, daemon=True)
        self._thread.start()
        print(f"[Scheduler] 模型训练调度器已启动，每日 {self._training_time} 执行增量训练")
    
    def stop(self):
        """停止调度器"""
        self._running = False
        if self._thread:
            self._thread.join(timeout=5)
        print("[Scheduler] 模型训练调度器已停止")
    
    def _run_scheduler(self):
        """调度器主循环"""
        while self._running:
            now = datetime.now()
            
            # 计算下次执行时间
            next_run = datetime.combine(now.date(), self._training_time)
            if now.time() >= self._training_time:
                next_run += timedelta(days=1)
            
            # 等待到执行时间
            wait_seconds = (next_run - now).total_seconds()
            print(f"[Scheduler] 下次训练时间: {next_run}, 等待 {wait_seconds/3600:.1f} 小时")
            
            # 分段等待，便于响应停止信号
            while wait_seconds > 0 and self._running:
                sleep_time = min(wait_seconds, 60)  # 每分钟检查一次
                threading.Event().wait(sleep_time)
                wait_seconds -= sleep_time
            
            if self._running:
                self._execute_training()
    
    def _execute_training(self):
        """执行增量训练"""
        print(f"[Scheduler] 开始执行每日增量训练 - {datetime.now()}")
        
        try:
            # 先刷新所有缓存数据
            data_collector.flush_all()
            
            # 获取模型实例
            from ..models.model_factory import model_factory
            
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)
            
            try:
                predictor = loop.run_until_complete(
                    model_factory.get_predictor("life_prediction")
                )
                
                if predictor is None:
                    print("[Scheduler] 无法获取预测模型")
                    return
                
                # 对每个年龄组执行增量训练
                for age_group in ["0-29", "30-59", "60+"]:
                    self._train_age_group(predictor, age_group, loop)
                
            finally:
                loop.close()
            
            print(f"[Scheduler] 每日增量训练完成 - {datetime.now()}")
            
        except Exception as e:
            print(f"[Scheduler] 增量训练失败: {e}")
            import traceback
            traceback.print_exc()
    
    def _train_age_group(self, predictor, age_group: str, loop):
        """训练指定年龄组"""
        from datetime import date, timedelta
        
        # 获取昨天的数据
        yesterday = (date.today() - timedelta(days=1)).isoformat()
        data = data_collector.get_daily_data(age_group, yesterday)
        
        if data.empty:
            print(f"[Scheduler] {age_group} 无新数据，跳过训练")
            return
        
        # 数据预处理
        processed_data = self._preprocess_data(data, age_group)
        
        if processed_data.empty or len(processed_data) < 10:
            print(f"[Scheduler] {age_group} 有效数据不足，跳过训练")
            return
        
        # 执行增量训练
        success = loop.run_until_complete(
            predictor.incremental_train(processed_data, age_group)
        )
        
        if success:
            # 归档已处理的数据
            data_collector.archive_processed_data(age_group, yesterday)
            print(f"[Scheduler] {age_group} 增量训练成功")
        else:
            print(f"[Scheduler] {age_group} 增量训练失败")
    
    def _preprocess_data(self, data, age_group: str):
        """数据预处理"""
        import pandas as pd
        
        try:
            # 移除无效数据
            data = data.dropna(subset=['predicted_lifespan'])
            
            # 根据年龄组选择特征
            if age_group == "0-29":
                required_cols = [
                    'parents_avg_age', 'grand_longevity', 'parents_education',
                    'birth_health_score', 'current_education', 'risk_taking_score',
                    'mental_stability'
                ]
            elif age_group == "30-59":
                required_cols = [
                    'Smoking_Flag', 'Smoking_Years', 'SBP', 'Activity_Level',
                    'BMI', 'Waist_Circum', 'Alcohol_Flag', 'Alcohol_Years',
                    'Family_History', 'Living_Environment', 'Stress_Level'
                ]
            else:  # 60+
                required_cols = [
                    'ADL_Score', 'Cognitive_State_Score', 'Chronic_Disease_Score',
                    'Smoking_Status_Score'
                ]
            
            # 检查必需列
            available_cols = [col for col in required_cols if col in data.columns]
            if len(available_cols) < len(required_cols) * 0.5:
                return pd.DataFrame()
            
            # 选择特征和标签
            result = data[available_cols + ['predicted_lifespan']].copy()
            result = result.rename(columns={'predicted_lifespan': 'lifespan'})
            
            # 填充缺失值
            result = result.fillna(result.median())
            
            return result
            
        except Exception as e:
            print(f"[Scheduler] 数据预处理失败: {e}")
            return pd.DataFrame()
    
    def trigger_manual_training(self):
        """手动触发训练（用于测试）"""
        threading.Thread(target=self._execute_training, daemon=True).start()


# 全局调度器实例
training_scheduler = ModelTrainingScheduler()
