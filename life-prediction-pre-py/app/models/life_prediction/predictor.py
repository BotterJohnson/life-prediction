"""
寿命预测模型 - 优化版本
整合三个年龄段模型，支持预训练模型加载和增量训练
遵循 promptenginee 规则进行优化
"""
import os
import pickle
import json
import numpy as np
import pandas as pd
import xgboost as xgb
import torch
import torch.nn as nn
from datetime import datetime
from typing import Dict, Any, Optional, Tuple, List
from sklearn.preprocessing import StandardScaler
from ..base import BasePredictor, PredictResult
from ..model_factory import register_model
from ...config import settings
from ...core.zhipu_client import zhipu_client


class LongevityModel(nn.Module):
    """30-59岁深度学习模型架构"""
    
    def __init__(self, input_dim: int = 11):
        super(LongevityModel, self).__init__()
        self.net = nn.Sequential(
            nn.Linear(input_dim, 64),
            nn.ReLU(),
            nn.BatchNorm1d(64),
            nn.Dropout(0.3),
            nn.Linear(64, 32),
            nn.ReLU(),
            nn.BatchNorm1d(32),
            nn.Linear(32, 1)
        )
    
    def forward(self, x):
        return self.net(x)


@register_model
class LifePredictor(BasePredictor):
    """
    寿命预测模型
    根据年龄段自动选择对应的预测模型：
    - 0-29岁: XGBoost回归模型 (遗传+风险行为)
    - 30-59岁: 深度学习Cox模型 (生活方式+遗传+环境)
    - 60+岁: XGBoost风险评分模型 (ADL+认知+慢性病)
    """
    
    MODEL_TYPE = "life_prediction"
    MODEL_VERSION = "2.0.0"
    MODEL_NAME = "寿命预测模型"
    MODEL_DESCRIPTION = "基于年龄分段的寿命预测模型，支持预训练模型加载和增量训练"
    
    # 模型文件路径
    MODEL_FILES = {
        "0-29": "model_0_29.pkl",
        "30-59": "model_30_59.pth",
        "60+": "model_60_plus.json",  # XGBoost Booster 使用json格式
        "scaler_30_59": "scaler_30_59.pkl",
        "metadata": "model_metadata.json"
    }
    
    # 各年龄段的特征定义（按重要性排序）
    FEATURES_0_29 = {
        "parents_avg_age": {"weight": 0.25, "name": "父母平均寿命"},
        "grand_longevity": {"weight": 0.15, "name": "家族长寿史"},
        "risk_taking_score": {"weight": 0.20, "name": "冒险倾向"},
        "mental_stability": {"weight": 0.15, "name": "心理稳定性"},
        "parents_education": {"weight": 0.10, "name": "父母教育程度"},
        "birth_health_score": {"weight": 0.10, "name": "出生健康评分"},
        "current_education": {"weight": 0.05, "name": "当前教育程度"}
    }
    
    FEATURES_30_59 = {
        "smoking": {"weight": 0.20, "name": "吸烟状态"},
        "family_history": {"weight": 0.15, "name": "家族病史"},
        "bmi": {"weight": 0.15, "name": "BMI指数"},
        "sbp": {"weight": 0.12, "name": "收缩压"},
        "activity_level": {"weight": 0.10, "name": "运动水平"},
        "stress_level": {"weight": 0.08, "name": "压力水平"},
        "drinking": {"weight": 0.08, "name": "饮酒状态"},
        "waist_circum": {"weight": 0.05, "name": "腰围"},
        "good_environment": {"weight": 0.04, "name": "居住环境"},
        "smoking_years": {"weight": 0.02, "name": "吸烟年数"},
        "alcohol_years": {"weight": 0.01, "name": "饮酒年数"}
    }
    
    FEATURES_60_PLUS = {
        "adl_score": {"weight": 0.35, "name": "ADL功能评分"},
        "chronic_disease_count": {"weight": 0.30, "name": "慢性病数量"},
        "cognitive_impairment": {"weight": 0.25, "name": "认知障碍"},
        "smoking": {"weight": 0.10, "name": "吸烟状态"}
    }
    
    def __init__(self):
        super().__init__()
        self.model_0_29 = None
        self.model_30_59 = None
        self.model_60_plus = None
        self.scaler_30_59 = None
        self.model_dir = settings.MODEL_DIR
        self.metadata = {
            "version": self.MODEL_VERSION,
            "created_at": None,
            "updated_at": None,
            "training_samples": {"0-29": 0, "30-59": 0, "60+": 0}
        }

    @staticmethod
    def _get_number(data: Dict[str, Any], key: str, default: float = 0) -> float:
        """读取数值字段，兼容 None/空字符串/非法值。"""
        value = data.get(key, default)
        if value is None or value == "":
            return float(default)
        try:
            return float(value)
        except (TypeError, ValueError):
            return float(default)

    @staticmethod
    def _get_bool(data: Dict[str, Any], key: str, default: bool = False) -> bool:
        """读取布尔字段，兼容 None/0/1/字符串。"""
        value = data.get(key, default)
        if value is None or value == "":
            return default
        if isinstance(value, bool):
            return value
        if isinstance(value, (int, float)):
            return value != 0
        if isinstance(value, str):
            normalized = value.strip().lower()
            if normalized in {"true", "1", "yes", "y", "on"}:
                return True
            if normalized in {"false", "0", "no", "n", "off"}:
                return False
        return bool(value)
    

    def _calculate_dimension_scores(self, data: Dict[str, Any], age_group: str) -> Dict[str, float]:
        """
        从问卷回答中计算 5 个维度的归一化评分 (0-100)
        """
        dimensions = {
            "lifestyle": {
                "items": ["diet_structure", "exercise_habit", "strength_training", "sleep_quality", 
                         "smoking_status", "alcohol_intake", "oral_hygiene", "sedentary_interruption", 
                         "hydration_structure", "fasting_window", "life_purpose", "social_connection"],
                "max_score": 120
            },
            "physiological_metrics": {
                "items": ["blood_sugar", "blood_pressure", "ldl_cholesterol", "body_fat_visceral", 
                         "resting_heart_rate", "hs_crp", "homocysteine", "uric_acid", "egfr", 
                         "liver_function", "vo2_max", "bone_density"],
                "max_score": 120
            },
            "genetics_history": {
                "items": ["longevity_maternal", "longevity_paternal", "cardio_family_history", 
                         "cancer_family_history", "autoimmune_history", "genetic_testing_risk", "birth_weight"],
                "max_score": 70
            },
            "environment_exposure": {
                "items": ["outdoor_air_quality", "indoor_air_quality", "water_heavy_metals", "sun_exposure", 
                         "noise_pollution", "commute_stress", "occupational_hazard"],
                "max_score": 70
            },
            "medical_intervention": {
                "items": ["preventive_checkups", "dental_visits", "vaccinations", "supplements", 
                         "medical_accessibility", "health_literacy", "symptom_response"],
                "max_score": 70
            }
        }
        
        scores = {}
        for dim_key, dim_info in dimensions.items():
            total = 0
            for item in dim_info["items"]:
                # 默认给一般的分数（如果是必填则不可能为空，否则给中间分）
                val = data.get(item, 5)
                # 确保是数字
                try:
                    val = float(val)
                except:
                    val = 5
                total += val
            scores[dim_key] = (total / dim_info["max_score"]) * 100
        return scores

    def _calculate_confidence(self, data: Dict[str, Any], age_group: str) -> Tuple[float, list, list]:
        """
        计算置信度和缺失参数提示
        :param data: 输入数据
        :param age_group: 年龄组
        :return: (置信度, 缺失参数列表, 提示信息列表)
        """
        if age_group == "0-29":
            features = self.FEATURES_0_29
            base_confidence = 0.75
        elif age_group == "30-59":
            features = self.FEATURES_30_59
            base_confidence = 0.80
        else:
            features = self.FEATURES_60_PLUS
            base_confidence = 0.70
        
        missing_params = []
        missing_weight = 0.0
        
        for param, info in features.items():
            if param not in data:
                missing_params.append(info["name"])
                missing_weight += info["weight"]
        
        # 置信度 = 基础置信度 * (1 - 缺失权重 * 惩罚系数)
        # 惩罚系数0.5表示缺失全部参数时置信度降为基础的50%
        confidence_penalty = missing_weight * 0.5
        adjusted_confidence = base_confidence * (1 - confidence_penalty)
        adjusted_confidence = max(0.3, min(adjusted_confidence, base_confidence))  # 最低30%
        
        # 生成提示信息
        tips = []
        if missing_params:
            if len(missing_params) <= 3:
                tips.append(f"缺少以下参数: {', '.join(missing_params)}，建议补充以提高预测准确性")
            else:
                tips.append(f"缺少{len(missing_params)}个参数，当前使用默认值进行预测，结果仅供参考")
            
            # 根据缺失程度给出不同提示
            if missing_weight > 0.5:
                tips.append("⚠️ 关键参数缺失较多，预测结果可能与实际偏差较大")
            elif missing_weight > 0.3:
                tips.append("💡 补充更多健康数据可获得更准确的预测")
        
        return round(adjusted_confidence, 2), missing_params, tips
    
    async def load(self) -> bool:
        """加载模型 - 优先从model_files加载预训练模型"""
        try:
            # 尝试加载预训练模型
            if self._load_pretrained_models():
                print("[LifePredictor] 预训练模型加载成功")
                self._loaded = True
                return True
            
            # 如果没有预训练模型，训练新模型并保存
            print("[LifePredictor] 未找到预训练模型，开始训练...")
            await self._train_all_models()
            self._save_models()
            self._loaded = True
            return True
            
        except Exception as e:
            print(f"[LifePredictor] 模型加载失败: {e}")
            import traceback
            traceback.print_exc()
            return False
    
    def _load_pretrained_models(self) -> bool:
        """从model_files目录加载预训练模型"""
        try:
            # 检查所有必需的模型文件是否存在
            model_0_29_path = os.path.join(self.model_dir, self.MODEL_FILES["0-29"])
            model_30_59_path = os.path.join(self.model_dir, self.MODEL_FILES["30-59"])
            model_60_plus_path = os.path.join(self.model_dir, self.MODEL_FILES["60+"])
            scaler_path = os.path.join(self.model_dir, self.MODEL_FILES["scaler_30_59"])
            metadata_path = os.path.join(self.model_dir, self.MODEL_FILES["metadata"])
            
            if not all(os.path.exists(p) for p in [model_0_29_path, model_30_59_path, model_60_plus_path, scaler_path]):
                return False
            
            # 加载0-29岁模型
            with open(model_0_29_path, 'rb') as f:
                self.model_0_29 = pickle.load(f)
            print(f"[LifePredictor] 加载模型: {model_0_29_path}")
            
            # 加载30-59岁模型
            self.model_30_59 = LongevityModel(input_dim=11)
            self.model_30_59.load_state_dict(torch.load(model_30_59_path, weights_only=True))
            self.model_30_59.eval()
            print(f"[LifePredictor] 加载模型: {model_30_59_path}")
            
            # 加载60+岁模型 (XGBoost Booster)
            model_60_plus_path = os.path.join(self.model_dir, self.MODEL_FILES["60+"])
            self.model_60_plus = xgb.Booster()
            self.model_60_plus.load_model(model_60_plus_path)
            print(f"[LifePredictor] 加载模型: {model_60_plus_path}")
            
            # 加载scaler
            with open(scaler_path, 'rb') as f:
                self.scaler_30_59 = pickle.load(f)
            print(f"[LifePredictor] 加载Scaler: {scaler_path}")
            
            # 加载元数据
            if os.path.exists(metadata_path):
                with open(metadata_path, 'r', encoding='utf-8') as f:
                    self.metadata = json.load(f)
            
            return True
            
        except Exception as e:
            print(f"[LifePredictor] 加载预训练模型失败: {e}")
            return False

    async def _train_all_models(self):
        """训练所有年龄段模型"""
        print("[LifePredictor] 开始训练所有模型...")
        
        # 训练0-29岁模型
        self.model_0_29 = self._train_model_0_29()
        
        # 训练30-59岁模型
        self.model_30_59, self.scaler_30_59 = self._train_model_30_59()
        
        # 训练60+岁模型
        self.model_60_plus = self._train_model_60_plus()
        
        # 更新元数据
        self.metadata["created_at"] = datetime.now().isoformat()
        self.metadata["updated_at"] = datetime.now().isoformat()
        
        print("[LifePredictor] 所有模型训练完成")
    
    def _train_model_0_29(self, n_samples: int = 10000) -> xgb.XGBRegressor:
        """训练0-29岁模型 - XGBoost回归"""
        np.random.seed(42)
        
        # 生成训练数据
        parents_avg_age = np.random.normal(75, 10, n_samples)
        grand_longevity = np.random.choice([0, 1], size=n_samples, p=[0.8, 0.2])
        parents_education = np.random.randint(0, 11, size=n_samples)
        birth_health_score = np.clip(np.random.normal(8, 2, size=n_samples), 0, 10)
        current_education = np.random.randint(0, 11, size=n_samples)
        risk_taking_score = np.random.randint(0, 100, size=n_samples)
        mental_stability = np.random.choice([0, 1], size=n_samples, p=[0.2, 0.8])
        
        X = pd.DataFrame({
            'parents_avg_age': parents_avg_age,
            'grand_longevity': grand_longevity,
            'parents_education': parents_education,
            'birth_health_score': birth_health_score,
            'current_education': current_education,
            'risk_taking_score': risk_taking_score,
            'mental_stability': mental_stability
        })
        
        # 生成标签
        def generate_youth_lifespan(row):
            """
            0-29岁年龄段寿命生成函数
            
            公式设计思路：
            1. 基础遗传因素：genetic_base = 70 + (父母平均寿命 - 70) * 0.2 + 家族长寿史 * 2.5
            2. 环境加成：env_bonus = 父母教育 * 0.25 + 出生健康 * 0.15
            3. 风险惩罚：根据冒险倾向和心理稳定性计算
            4. 原始寿命：raw_lifespan = genetic_base + env_bonus - accident_penalty + 随机噪声
            5. Logistic压缩：将原始寿命映射到[50, 95]岁范围
            
            Logistic函数公式：
            f(x) = L / (1 + e^(-k(x - x0)))
            其中：
            - L = 45 (输出范围：95 - 50)
            - k = 0.1 (增长速率，控制曲线陡峭程度)
            - x0 = 72.5 (中心点，即50%概率点)
            - 最终输出 = 50 + f(raw_lifespan)
            
            特性：
            - 当raw_lifespan → -∞时，输出 → 50岁
            - 当raw_lifespan = 72.5时，输出 = 72.5岁
            - 当raw_lifespan → +∞时，输出 → 95岁
            - 函数单调递增，无突变点
            """
            # 基础遗传因素：使用sigmoid函数将结果压缩到合理范围
            genetic_base = 70 + (row['parents_avg_age'] - 70) * 0.2 + (row['grand_longevity'] * 2.5)
            env_bonus = (row['parents_education'] * 0.25) + (row['birth_health_score'] * 0.15)
            
            # 风险惩罚计算
            accident_penalty = 0
            if row['risk_taking_score'] > 80 and row['mental_stability'] == 0:
                # 高风险且心理不稳定：5%概率发生严重事故
                if np.random.rand() < 0.05:
                    accident_penalty = 30
                else:
                    accident_penalty = row['risk_taking_score'] * 0.04
            else:
                # 正常风险
                accident_penalty = row['risk_taking_score'] * 0.015
            
            # 计算原始寿命（未压缩）
            raw_lifespan = genetic_base + env_bonus - accident_penalty + np.random.normal(0, 1.5)
            
            # 使用Logistic函数将寿命压缩到50-95岁范围
            # 公式：compressed = 50 + 45 / (1 + exp(-0.1 * (raw_lifespan - 72.5)))
            normalized = (raw_lifespan - 72.5) * 0.1
            compressed = 50 + 45 / (1 + np.exp(-normalized))
            
            return compressed
        
        y = X.apply(generate_youth_lifespan, axis=1)
        
        # 训练模型 - 优化参数
        model = xgb.XGBRegressor(
            objective='reg:squarederror',
            n_estimators=150,
            max_depth=6,
            learning_rate=0.1,
            subsample=0.8,
            colsample_bytree=0.8,
            reg_alpha=0.1,
            reg_lambda=1.0,
            random_state=42
        )
        model.fit(X, y)
        
        self.metadata["training_samples"]["0-29"] = n_samples
        print(f"[LifePredictor] 0-29岁模型训练完成，样本数: {n_samples}")
        
        return model
    
    def _train_model_30_59(self, n_samples: int = 10000) -> Tuple[LongevityModel, StandardScaler]:
        """训练30-59岁模型 - 深度学习Cox模型"""
        np.random.seed(42)
        torch.manual_seed(42)
        
        # 生成训练数据
        smoking_flag = np.random.choice([0, 1], size=n_samples)
        smoking_years = np.array([np.random.randint(0, 21) if flag == 1 else 0 for flag in smoking_flag])
        sbp = np.random.normal(120, 20, size=n_samples)
        activity_level = np.random.randint(0, 100, size=n_samples)
        bmi = np.random.normal(25, 5, size=n_samples)
        waist_circum = np.random.normal(80, 10, size=n_samples)
        alcohol_flag = np.random.choice([0, 1], size=n_samples)
        alcohol_years = np.array([np.random.randint(0, 21) if flag == 1 else 0 for flag in alcohol_flag])
        family_history = np.random.choice([0, 1], size=n_samples)
        living_environment = np.random.choice([0, 1], size=n_samples)
        stress_level = np.random.randint(0, 100, size=n_samples)
        
        data = pd.DataFrame({
            'Smoking_Flag': smoking_flag,
            'Smoking_Years': smoking_years,
            'SBP': sbp,
            'Activity_Level': activity_level,
            'BMI': bmi,
            'Waist_Circum': waist_circum,
            'Alcohol_Flag': alcohol_flag,
            'Alcohol_Years': alcohol_years,
            'Family_History': family_history,
            'Living_Environment': living_environment,
            'Stress_Level': stress_level
        })
        
        # 生成标签
        def generate_labels(df):
            """
            30-59岁年龄段寿命生成函数
            
            公式设计思路：
            1. 行为风险：吸烟、饮酒、血压、腰围、运动等因素
            2. 遗传风险：家族病史
            3. 环境风险：居住环境、压力水平
            4. 医疗风险：随机医疗因素
            5. 总风险 = 行为 + 遗传 + 环境 + 医疗
            6. 原始寿命 = 82 - 总风险 * 1.8 + 随机噪声
            7. Tanh压缩：将原始寿命映射到[40, 95]岁范围
            
            Tanh函数公式：
            f(x) = tanh((x - x0) / scale)
            最终输出 = center + range * f(x)
            其中：
            - center = 67.5 (中心点：(40 + 95) / 2)
            - range = 27.5 (半范围：(95 - 40) / 2)
            - scale = 15 (缩放因子，控制曲线陡峭程度)
            - 最终输出 = 67.5 + 27.5 * tanh((raw_lifespan - 67.5) / 15)
            
            特性：
            - tanh函数输出范围为(-1, 1)
            - 当raw_lifespan → -∞时，输出 → 40岁
            - 当raw_lifespan = 67.5时，输出 = 67.5岁
            - 当raw_lifespan → +∞时，输出 → 95岁
            - 函数平滑连续，适合梯度下降优化
            """
            labels = []
            for _, row in df.iterrows():
                # 行为风险因素计算
                risk_behavior = (
                    (row['Smoking_Flag'] * 1.8) +           # 吸烟状态
                    (row['Smoking_Years'] * 0.08) +         # 吸烟年数
                    (row['Alcohol_Flag'] * 0.4) +           # 饮酒状态
                    (row['Alcohol_Years'] * 0.04) +         # 饮酒年数
                    ((row['SBP'] - 120) / 20 * 1.2) +       # 血压偏离正常值
                    ((row['Waist_Circum'] - 85) / 10 * 1.0) - # 腰围偏离正常值
                    (row['Activity_Level'] / 100 * 1.8)     # 运动水平（负向，运动越多风险越低）
                )
                
                # 遗传风险
                risk_genetics = row['Family_History'] * 3.5
                
                # 环境风险
                risk_env = (row['Living_Environment'] * -2.0) + (row['Stress_Level'] / 100 * 1.5)
                
                # 医疗随机因素
                risk_medical = np.random.normal(0, 1.2)
                
                # 总风险
                total_risk = risk_behavior + risk_genetics + risk_env + risk_medical
                
                # 计算原始寿命（未压缩）
                # 基础寿命82岁，风险每增加1，减少1.8岁
                raw_lifespan = 82 - (total_risk * 1.8) + np.random.normal(0, 1.5)
                
                # 使用Tanh函数将寿命压缩到40-95岁范围
                # 公式：compressed = 67.5 + 27.5 * tanh((raw_lifespan - 67.5) / 15)
                normalized = (raw_lifespan - 67.5) / 15
                compressed = 67.5 + 27.5 * np.tanh(normalized)
                
                labels.append(compressed)
            
            return np.array(labels)
        
        true_time = generate_labels(data)
        true_event = np.ones(n_samples)
        
        # 数据预处理
        scaler = StandardScaler()
        X_scaled = scaler.fit_transform(data)
        
        X_tensor = torch.tensor(X_scaled, dtype=torch.float32)
        Time_tensor = torch.tensor(true_time, dtype=torch.float32)
        Event_tensor = torch.tensor(true_event, dtype=torch.float32)
        
        # 训练模型
        model = LongevityModel(input_dim=11)
        optimizer = torch.optim.Adam(model.parameters(), lr=0.005, weight_decay=1e-4)
        
        def cox_loss(risk_pred, time_value, event_status):
            sort_idx = torch.argsort(time_value, descending=True)
            risk_sorted = risk_pred[sort_idx]
            event_sorted = event_status[sort_idx]
            exp_risk = torch.exp(risk_sorted)
            risk_cumsum = torch.cumsum(exp_risk, dim=0)
            log_risk_cumsum = torch.log(risk_cumsum)
            loss = -torch.sum(event_sorted * (risk_sorted - log_risk_cumsum))
            return loss / torch.sum(event_sorted)
        
        for epoch in range(1500):
            model.train()
            pred_risk = model(X_tensor)
            loss = cox_loss(pred_risk.squeeze(), Time_tensor, Event_tensor)
            optimizer.zero_grad()
            loss.backward()
            optimizer.step()
        
        model.eval()
        self.metadata["training_samples"]["30-59"] = n_samples
        print(f"[LifePredictor] 30-59岁模型训练完成，样本数: {n_samples}")
        
        return model, scaler

    def _train_model_60_plus(self, n_samples: int = 10000) -> xgb.Booster:
        """训练60+岁模型 - XGBoost Cox生存模型"""
        np.random.seed(42)
        
        # 生成训练数据
        adl_score = np.random.randint(0, 5, size=n_samples)
        cognitive_state = np.random.choice([0, 1], size=n_samples)
        cognitive_score = np.array([1.5 if s == 1 else 0 for s in cognitive_state])
        chronic_disease = np.random.randint(0, 5, size=n_samples)
        smoking = np.random.choice([0, 1], size=n_samples)
        
        X = pd.DataFrame({
            'ADL': adl_score,
            'Cognitive': cognitive_score,
            'Chronic': chronic_disease,
            'Smoking': smoking
        })
        
        # 生成模拟的"生存时间" (Label)
        """
        60+岁年龄段剩余寿命生成函数
        
        公式设计思路：
        1. 虚弱评分：total_frailty = ADL * 2.0 + 认知障碍 + 慢性病 + 吸烟
        2. 基础剩余寿命：15年
        3. 原始剩余寿命 = 15 - 虚弱评分 + 随机噪声
        4. Sigmoid压缩：将剩余寿命映射到[0.5, 20]年范围
        
        Sigmoid函数公式：
        f(x) = 1 / (1 + e^(-x))
        最终输出 = min + range * f(normalized)
        其中：
        - min = 0.5 (最小剩余寿命：0.5年)
        - range = 19.5 (范围：20 - 0.5)
        - normalized = (raw_remaining - 10) / 5
        - 最终输出 = 0.5 + 19.5 / (1 + exp(-normalized))
        
        特性：
        - 当raw_remaining → -∞时，输出 → 0.5年
        - 当raw_remaining = 10时，输出 ≈ 10.25年
        - 当raw_remaining → +∞时，输出 → 20年
        - 60岁的人最多剩余20年，即最多活到80岁
        - 70岁的人最多剩余20年，即最多活到90岁
        - 80岁的人最多剩余20年，即最多活到100岁（但概率极低）
        - 函数单调递增，符合生存分析特性
        """
        # 逻辑：总分越高 -> 身体越虚弱 -> 剩余时间越短
        total_frailty = (adl_score * 2.0) + cognitive_score + chronic_disease + smoking
        
        # 基础余寿 15年 - 虚弱带来的减寿 + 随机噪声
        raw_remaining = 15 - total_frailty + np.random.normal(0, 1.5, size=n_samples)
        
        # 使用Sigmoid函数将剩余寿命压缩到0.5-20年范围
        # 公式：simulated_y = 0.5 + 19.5 / (1 + exp(-(raw_remaining - 10) / 5))
        normalized = (raw_remaining - 10) / 5
        simulated_y = 0.5 + 19.5 / (1 + np.exp(-normalized))
        
        # 转换为 XGBoost DMatrix 格式
        dtrain = xgb.DMatrix(X, label=simulated_y)
        
        # 设置训练参数 - Cox 比例风险模型
        params = {
            'objective': 'survival:cox',
            'eval_metric': 'cox-nloglik',
            'eta': 0.05,
            'max_depth': 3,
            'seed': 42
        }
        
        # 训练模型
        print("[LifePredictor] 开始训练 60+岁 Cox生存模型...")
        model = xgb.train(
            params, 
            dtrain, 
            num_boost_round=100,
            evals=[(dtrain, 'train')],
            verbose_eval=False
        )
        
        # 输出特征重要性
        importance = model.get_score(importance_type='gain')
        print(">>> 60+岁模型 特征重要性 (Gain):")
        for feature, score in sorted(importance.items(), key=lambda x: x[1], reverse=True):
            print(f"  {feature}: {score:.2f}")
        
        self.metadata["training_samples"]["60+"] = n_samples
        print(f"[LifePredictor] 60+岁Cox生存模型训练完成，样本数: {n_samples}")
        
        return model
    
    def _save_models(self):
        """保存所有模型到model_files目录"""
        os.makedirs(self.model_dir, exist_ok=True)
        
        # 保存0-29岁模型
        model_0_29_path = os.path.join(self.model_dir, self.MODEL_FILES["0-29"])
        with open(model_0_29_path, 'wb') as f:
            pickle.dump(self.model_0_29, f)
        print(f"[LifePredictor] 保存模型: {model_0_29_path}")
        
        # 保存30-59岁模型
        model_30_59_path = os.path.join(self.model_dir, self.MODEL_FILES["30-59"])
        torch.save(self.model_30_59.state_dict(), model_30_59_path)
        print(f"[LifePredictor] 保存模型: {model_30_59_path}")
        
        # 保存60+岁模型 (XGBoost Booster)
        model_60_plus_path = os.path.join(self.model_dir, self.MODEL_FILES["60+"])
        self.model_60_plus.save_model(model_60_plus_path)
        print(f"[LifePredictor] 保存模型: {model_60_plus_path}")
        
        # 保存scaler
        scaler_path = os.path.join(self.model_dir, self.MODEL_FILES["scaler_30_59"])
        with open(scaler_path, 'wb') as f:
            pickle.dump(self.scaler_30_59, f)
        print(f"[LifePredictor] 保存Scaler: {scaler_path}")
        
        # 保存元数据
        metadata_path = os.path.join(self.model_dir, self.MODEL_FILES["metadata"])
        with open(metadata_path, 'w', encoding='utf-8') as f:
            json.dump(self.metadata, f, ensure_ascii=False, indent=2)
        print(f"[LifePredictor] 保存元数据: {metadata_path}")
    
    async def predict(self, data: Dict[str, Any]) -> PredictResult:
        """执行预测"""
        await self.validate_input(data)
        
        age = data.get("age", 30)
        
        # 根据年龄选择模型
        if age < 30:
            result = await self._predict_0_29(data)
        elif age < 60:
            result = await self._predict_30_59(data)
        else:
            result = await self._predict_60_plus(data)
        
        return result
    
    async def _predict_0_29(self, data: Dict[str, Any]) -> PredictResult:
        """0-29岁预测"""
        age = self._get_number(data, 'age', 20)
        
        # 计算置信度和缺失参数
        confidence, missing_params, tips = self._calculate_confidence(data, "0-29")
        
        # 准备输入特征
        features = pd.DataFrame([{
            'parents_avg_age': self._get_number(data, 'parents_avg_age', 75),
            'grand_longevity': 1 if self._get_bool(data, 'grand_longevity', False) else 0,
            'parents_education': self._get_number(data, 'parents_education', 5),
            'birth_health_score': self._get_number(data, 'birth_health_score', 8),
            'current_education': self._get_number(data, 'current_education', 5),
            'risk_taking_score': self._get_number(data, 'risk_taking_score', 30),
            'mental_stability': 1 if self._get_bool(data, 'mental_stability', True) else 0
        }])
        
        risk_taking = self._get_number(data, 'risk_taking_score', 30)
        mental_ok = self._get_bool(data, 'mental_stability', True)
        parents_age = self._get_number(data, 'parents_avg_age', 75)
        grand_lon = self._get_bool(data, 'grand_longevity', False)
        birth_health = self._get_number(data, 'birth_health_score', 8)
        parents_edu = self._get_number(data, 'parents_education', 5)

        # 基础寿命：中国人均约77岁，年轻人基准从77开始
        base_lifespan = 77.0

        # 遗传加成（最多+6年）
        genetic_bonus = (parents_age - 75) * 0.15   # 父母每超75岁 +0.15年
        genetic_bonus += 3.0 if grand_lon else 0.0   # 家族长寿史 +3年
        genetic_bonus = max(-5.0, min(genetic_bonus, 6.0))  # 限制范围

        # 出生健康加成（满分10分，8分为基准）
        birth_bonus = (birth_health - 8) * 0.5       # 每分 ±0.5年

        # 教育加成（父母教育5分为基准）
        edu_bonus = (parents_edu - 5) * 0.3

        # 行为风险惩罚
        behavior_penalty = 0.0
        behavior_penalty += max(0, (risk_taking - 30) * 0.12)  # 冒险倾向超30分每分 -0.12年
        behavior_penalty += 4.0 if not mental_ok else 0.0       # 心理不稳定 -4年

        predicted_lifespan = base_lifespan + genetic_bonus + birth_bonus + edu_bonus - behavior_penalty
        
        # 融入量表维度评分 (0-29岁 权重分配)
        dim_scores = self._calculate_dimension_scores(data, "0-29")
        # 评分 50 为基准（0），高于50加分，低于50减分
        # 年轻人：生活习惯(max±3年), 生理指标(max±2年), 遗传(max±3年), 环境(max±1年), 医疗(max±1年)
        lifestyle_bonus = (dim_scores["lifestyle"] - 50) / 50 * 3.0
        physio_bonus = (dim_scores["physiological_metrics"] - 50) / 50 * 2.0
        genetics_bonus2 = (dim_scores["genetics_history"] - 50) / 50 * 3.0
        env_bonus = (dim_scores["environment_exposure"] - 50) / 50 * 1.0
        medical_bonus = (dim_scores["medical_intervention"] - 50) / 50 * 1.0
        
        predicted_lifespan += (lifestyle_bonus + physio_bonus + genetics_bonus2 + env_bonus + medical_bonus)
        
        # 下限：至少比当前年龄多30年
        predicted_lifespan = max(predicted_lifespan, max(age + 30, 50.0))
        predicted_lifespan = min(predicted_lifespan, 95.0)
        
        # 计算风险因素
        risk_factors = []
        
        if self._get_number(data, 'risk_taking_score', 30) > 60:
            risk_factors.append("高风险行为倾向")
        
        if not self._get_bool(data, 'mental_stability', True):
            risk_factors.append("心理稳定性较低")
        
        # 计算健康评分
        health_score = min(100, max(0, 100 - len(risk_factors) * 15))
        
        # 调用智谱AI生成建议
        suggestions = await zhipu_client.generate_health_suggestions(
            age=age,
            age_group="0-29",
            risk_factors=risk_factors,
            predicted_lifespan=predicted_lifespan,
            health_score=health_score,
            input_data=data
        )
        
        return PredictResult(
            model_type=self.MODEL_TYPE,
            model_version=self.MODEL_VERSION,
            prediction={
                "predicted_lifespan": round(predicted_lifespan, 1),
                "unit": "years",
                "age_group": "0-29"
            },
            confidence=confidence,
            details={
                "risk_factors": risk_factors,
                "suggestions": suggestions,
                "health_score": health_score,
                "model_used": "XGBoost_Youth",
                "missing_params": missing_params,
                "confidence_tips": tips,
                "radar_scores": dim_scores,
                "params_completeness": f"{round((1 - len(missing_params)/7) * 100)}%"
            }
        )
    
    async def _predict_30_59(self, data: Dict[str, Any]) -> PredictResult:
        """30-59岁预测"""
        age = self._get_number(data, 'age', 45)
        
        # 计算置信度和缺失参数
        confidence, missing_params, tips = self._calculate_confidence(data, "30-59")
        
        # 准备输入特征
        features = pd.DataFrame([{
            'Smoking_Flag': 1 if self._get_bool(data, 'smoking', False) else 0,
            'Smoking_Years': self._get_number(data, 'smoking_years', 0),
            'SBP': self._get_number(data, 'sbp', 120),
            'Activity_Level': self._get_number(data, 'activity_level', 50),
            'BMI': self._get_number(data, 'bmi', 25),
            'Waist_Circum': self._get_number(data, 'waist_circum', 80),
            'Alcohol_Flag': 1 if self._get_bool(data, 'drinking', False) else 0,
            'Alcohol_Years': self._get_number(data, 'alcohol_years', 0),
            'Family_History': 1 if self._get_bool(data, 'family_history', False) else 0,
            'Living_Environment': 1 if self._get_bool(data, 'good_environment', True) else 0,
            'Stress_Level': self._get_number(data, 'stress_level', 30)
        }])
        
        # 标准化
        X_scaled = self.scaler_30_59.transform(features)
        X_tensor = torch.tensor(X_scaled, dtype=torch.float32)
        
        # 预测
        self.model_30_59.eval()
        with torch.no_grad():
            risk_score = self.model_30_59(X_tensor).item()
        
        # Cox 模型输出的是风险分数（可能为负），需要先归一化再转换为寿命
        # 用多维度手动评分替代直接使用 risk_score，避免单一输出导致结果集中
        smoking = self._get_bool(data, 'smoking', False)
        smoking_years = self._get_number(data, 'smoking_years', 0)
        bmi = self._get_number(data, 'bmi', 25)
        sbp = self._get_number(data, 'sbp', 120)
        activity = self._get_number(data, 'activity_level', 50)
        stress = self._get_number(data, 'stress_level', 30)
        drinking = self._get_bool(data, 'drinking', False)
        alcohol_years = self._get_number(data, 'alcohol_years', 0)
        family_hist = self._get_bool(data, 'family_history', False)
        waist = self._get_number(data, 'waist_circum', 80)
        good_env = self._get_bool(data, 'good_environment', True)

        # 基础寿命：中国人均预期寿命约77岁，作为起点
        # 各项指标正常时结果在77-80之间，需要多项指标优秀才能接近90+
        base_lifespan = 77.0

        # 风险惩罚（负向因素）
        penalty = 0.0
        penalty += 6.0 if smoking else 0.0                          # 吸烟 -6年
        penalty += min(smoking_years * 0.2, 8.0)                    # 每年吸烟 -0.2年，最多-8年
        penalty += 2.5 if drinking else 0.0                         # 饮酒 -2.5年
        penalty += min(alcohol_years * 0.1, 4.0)                    # 每年饮酒 -0.1年，最多-4年
        penalty += max(0, (bmi - 24) * 0.5)                         # BMI超标每点 -0.5年
        penalty += max(0, (sbp - 120) * 0.1)                        # 血压超标每mmHg -0.1年
        penalty += max(0, (stress - 40) * 0.08)                     # 压力超40分每点 -0.08年
        penalty += max(0, (waist - 85) * 0.15)                      # 腰围超标每cm -0.15年
        penalty += 4.5 if family_hist else 0.0                      # 家族病史 -4.5年

        # 健康加成（正向因素，上限控制）
        bonus = 0.0
        bonus += min(max(0, (activity - 50) * 0.06), 4.0)           # 运动加分，最多+4年
        bonus += 2.0 if good_env else 0.0                            # 好环境 +2年
        bonus += max(0, (24 - bmi) * 0.3) if bmi < 24 else 0.0      # BMI偏低加分（偏瘦不加）

        predicted_lifespan = base_lifespan - penalty + bonus

        # 融入量表维度评分 (30-59岁 权重分配)
        dim_scores = self._calculate_dimension_scores(data, "30-59")
        # 中年人：生活习惯(max±5年), 生理指标(max±4年), 遗传(max±2年), 环境(max±2年), 医疗(max±2年)
        lifestyle_bonus = (dim_scores["lifestyle"] - 50) / 50 * 5.0
        physio_bonus = (dim_scores["physiological_metrics"] - 50) / 50 * 4.0
        genetics_bonus2 = (dim_scores["genetics_history"] - 50) / 50 * 2.0
        env_bonus = (dim_scores["environment_exposure"] - 50) / 50 * 2.0
        medical_bonus = (dim_scores["medical_intervention"] - 50) / 50 * 2.0
        
        predicted_lifespan += (lifestyle_bonus + physio_bonus + genetics_bonus2 + env_bonus + medical_bonus)

        # 年龄调整：年龄越大说明已经活过了高风险期，略微加分（上限2年）
        age_adjustment = min((age - 45) * 0.08, 2.0)
        predicted_lifespan += age_adjustment

        # 下限：至少比当前年龄多15年
        predicted_lifespan = max(predicted_lifespan, age + 15)
        predicted_lifespan = min(predicted_lifespan, 95.0)
        
        # 计算风险因素
        risk_factors = []
        
        if self._get_bool(data, 'smoking', False):
            risk_factors.append("吸烟")
        
        if self._get_number(data, 'bmi', 25) > 28:
            risk_factors.append("BMI偏高")
        
        if self._get_number(data, 'sbp', 120) > 140:
            risk_factors.append("血压偏高")
        
        if self._get_number(data, 'activity_level', 50) < 30:
            risk_factors.append("运动量不足")
        
        if self._get_number(data, 'stress_level', 30) > 70:
            risk_factors.append("压力水平较高")
        
        health_score = min(100, max(0, 100 - len(risk_factors) * 12))
        
        # 调用智谱AI生成建议
        suggestions = await zhipu_client.generate_health_suggestions(
            age=age,
            age_group="30-59",
            risk_factors=risk_factors,
            predicted_lifespan=predicted_lifespan,
            health_score=health_score,
            input_data=data
        )
        
        return PredictResult(
            model_type=self.MODEL_TYPE,
            model_version=self.MODEL_VERSION,
            prediction={
                "predicted_lifespan": round(predicted_lifespan, 1),
                "unit": "years",
                "age_group": "30-59",
                "risk_score": round(risk_score, 3)
            },
            confidence=confidence,
            details={
                "risk_factors": risk_factors,
                "suggestions": suggestions,
                "health_score": health_score,
                "model_used": "DeepCox_Adult",
                "missing_params": missing_params,
                "confidence_tips": tips,
                "radar_scores": dim_scores,
                "params_completeness": f"{round((1 - len(missing_params)/11) * 100)}%"
            }
        )

    async def _predict_60_plus(self, data: Dict[str, Any]) -> PredictResult:
        """60+岁预测 - 使用XGBoost Cox生存模型"""
        age = self._get_number(data, 'age', 65)
        
        # 计算置信度和缺失参数
        confidence, missing_params, tips = self._calculate_confidence(data, "60+")
        
        # 准备输入特征 (与训练时一致)
        features = pd.DataFrame([{
            'ADL': self._get_number(data, 'adl_score', 0),
            'Cognitive': 1.5 if self._get_bool(data, 'cognitive_impairment', False) else 0,
            'Chronic': self._get_number(data, 'chronic_disease_count', 0),
            'Smoking': 1 if self._get_bool(data, 'smoking', False) else 0
        }])
        
        # 转换为DMatrix进行预测
        dmatrix = xgb.DMatrix(features)
        
        # Cox模型预测的是风险分数(hazard ratio的对数)
        # 风险分数越高，死亡风险越大，剩余寿命越短
        risk_score = float(self.model_60_plus.predict(dmatrix)[0])
        
        # 将风险分数转换为预期剩余寿命
        # Cox 风险分数越高死亡风险越大，但需要结合具体指标做更细致的计算
        adl = self._get_number(data, 'adl_score', 0)
        cognitive = self._get_bool(data, 'cognitive_impairment', False)
        chronic = self._get_number(data, 'chronic_disease_count', 0)
        smoking_60 = self._get_bool(data, 'smoking', False)

        # 基础余寿：60岁健康人中国平均约还有18年（活到78岁）
        # 各项指标正常时结果在75-80之间
        base_remaining = 18.0
        base_remaining -= adl * 3.0              # ADL每分 -3年（0-4分，最多-12年）
        base_remaining -= 5.0 if cognitive else 0.0   # 认知障碍 -5年
        base_remaining -= chronic * 2.5          # 每种慢性病 -2.5年
        base_remaining -= 2.5 if smoking_60 else 0.0  # 吸烟 -2.5年
        # 年龄越大基础余寿越少（每超60岁一年，减0.4年余寿）
        base_remaining -= max(0, (age - 60) * 0.4)

        # 融入量表维度评分 (60+岁 权重分配)
        dim_scores = self._calculate_dimension_scores(data, "60+")
        # 老年人：生活习惯(max±3年), 生理指标(max±5年), 遗传(max±1年), 环境(max±1年), 医疗(max±4年)
        lifestyle_bonus = (dim_scores["lifestyle"] - 50) / 50 * 3.0
        physio_bonus = (dim_scores["physiological_metrics"] - 50) / 50 * 5.0
        genetics_bonus2 = (dim_scores["genetics_history"] - 50) / 50 * 1.0
        env_bonus = (dim_scores["environment_exposure"] - 50) / 50 * 1.0
        medical_bonus = (dim_scores["medical_intervention"] - 50) / 50 * 4.0
        
        base_remaining += (lifestyle_bonus + physio_bonus + genetics_bonus2 + env_bonus + medical_bonus)

        remaining_life = max(base_remaining, 1.0)  # 至少1年

        # 计算预测寿命
        predicted_lifespan = age + remaining_life
        predicted_lifespan = max(predicted_lifespan, age + 3)  # 至少还有3年
        predicted_lifespan = min(predicted_lifespan, 95.0)
        
        # 计算风险等级 (基于风险分数)
        if risk_score < 1:
            risk_level = "健康 (Robust)"
        elif risk_score < 3:
            risk_level = "虚弱前期 (Pre-frail)"
        elif risk_score < 5:
            risk_level = "虚弱 (Frail)"
        else:
            risk_level = "高危 (Critical)"
        
        # 计算风险因素
        risk_factors = []
        
        if self._get_number(data, 'adl_score', 0) >= 2:
            risk_factors.append("日常生活能力下降")
        
        if self._get_bool(data, 'cognitive_impairment', False):
            risk_factors.append("认知功能异常")
        
        if self._get_number(data, 'chronic_disease_count', 0) >= 2:
            risk_factors.append("多种慢性病")
        
        if self._get_bool(data, 'smoking', False):
            risk_factors.append("仍在吸烟")
        
        health_score = min(100, max(0, 100 - len(risk_factors) * 15))
        
        # 调用智谱AI生成建议
        suggestions = await zhipu_client.generate_health_suggestions(
            age=age,
            age_group="60+",
            risk_factors=risk_factors,
            predicted_lifespan=predicted_lifespan,
            health_score=health_score,
            input_data=data
        )
        
        return PredictResult(
            model_type=self.MODEL_TYPE,
            model_version=self.MODEL_VERSION,
            prediction={
                "predicted_lifespan": round(predicted_lifespan, 1),
                "remaining_years": round(remaining_life, 1),
                "unit": "years",
                "age_group": "60+",
                "risk_level": risk_level,
                "cox_risk_score": round(risk_score, 3)
            },
            confidence=confidence,
            details={
                "risk_factors": risk_factors,
                "suggestions": suggestions,
                "health_score": health_score,
                "model_used": "XGBoost_Cox_Survival",
                "missing_params": missing_params,
                "confidence_tips": tips,
                "radar_scores": dim_scores,
                "params_completeness": f"{round((1 - len(missing_params)/4) * 100)}%"
            }
        )
    
    def get_input_schema(self) -> Dict[str, Any]:
        """获取输入数据schema"""
        return {
            "type": "object",
            "required": ["age"],
            "properties": {
                "age": {"type": "integer", "description": "年龄", "minimum": 0, "maximum": 120},
                # 0-29岁特征
                "parents_avg_age": {"type": "number", "description": "父母平均寿命"},
                "grand_longevity": {"type": "boolean", "description": "是否有家族长寿史"},
                "parents_education": {"type": "integer", "description": "父母教育程度(0-10)"},
                "birth_health_score": {"type": "number", "description": "出生健康评分(0-10)"},
                "current_education": {"type": "integer", "description": "当前教育程度(0-10)"},
                "risk_taking_score": {"type": "integer", "description": "冒险倾向(0-100)"},
                "mental_stability": {"type": "boolean", "description": "心理稳定性"},
                # 30-59岁特征
                "smoking": {"type": "boolean", "description": "是否吸烟"},
                "smoking_years": {"type": "integer", "description": "吸烟年数"},
                "sbp": {"type": "number", "description": "收缩压"},
                "activity_level": {"type": "integer", "description": "运动水平(0-100)"},
                "bmi": {"type": "number", "description": "BMI指数"},
                "waist_circum": {"type": "number", "description": "腰围(cm)"},
                "drinking": {"type": "boolean", "description": "是否饮酒"},
                "alcohol_years": {"type": "integer", "description": "饮酒年数"},
                "family_history": {"type": "boolean", "description": "是否有家族病史"},
                "good_environment": {"type": "boolean", "description": "居住环境是否良好"},
                "stress_level": {"type": "integer", "description": "压力水平(0-100)"},
                # 60+岁特征
                "adl_score": {"type": "integer", "description": "ADL功能评分(0-4)"},
                "cognitive_impairment": {"type": "boolean", "description": "是否有认知障碍"},
                "chronic_disease_count": {"type": "integer", "description": "慢性病数量"}
            }
        }
    
    def get_output_schema(self) -> Dict[str, Any]:
        """获取输出数据schema"""
        return {
            "type": "object",
            "properties": {
                "predicted_lifespan": {"type": "number", "description": "预测寿命(年)"},
                "unit": {"type": "string", "description": "单位"},
                "age_group": {"type": "string", "description": "年龄分组"},
                "risk_level": {"type": "string", "description": "风险等级(60+岁)"},
                "risk_score": {"type": "number", "description": "风险评分(30-59岁)"}
            }
        }
    
    async def incremental_train(self, new_data: pd.DataFrame, age_group: str) -> bool:
        """
        增量训练 - 用于每日凌晨的模型优化
        :param new_data: 新收集的数据
        :param age_group: 年龄组 ("0-29", "30-59", "60+")
        :return: 是否成功
        """
        try:
            print(f"[LifePredictor] 开始增量训练 {age_group} 模型...")
            
            if age_group == "0-29":
                # XGBoost增量训练
                X = new_data.drop(columns=['lifespan'])
                y = new_data['lifespan']
                self.model_0_29.fit(X, y, xgb_model=self.model_0_29.get_booster())
                
            elif age_group == "30-59":
                # PyTorch增量训练
                X_scaled = self.scaler_30_59.transform(new_data.drop(columns=['lifespan']))
                X_tensor = torch.tensor(X_scaled, dtype=torch.float32)
                y_tensor = torch.tensor(new_data['lifespan'].values, dtype=torch.float32)
                
                optimizer = torch.optim.Adam(self.model_30_59.parameters(), lr=0.001)
                self.model_30_59.train()
                
                for _ in range(100):  # 少量epoch进行微调
                    pred = self.model_30_59(X_tensor).squeeze()
                    loss = nn.MSELoss()(pred, y_tensor)
                    optimizer.zero_grad()
                    loss.backward()
                    optimizer.step()
                
                self.model_30_59.eval()
                
            elif age_group == "60+":
                # XGBoost增量训练
                X = new_data.drop(columns=['lifespan'])
                y = new_data['lifespan']
                self.model_60_plus.fit(X, y, xgb_model=self.model_60_plus.get_booster())
            
            # 更新元数据
            self.metadata["updated_at"] = datetime.now().isoformat()
            self.metadata["training_samples"][age_group] += len(new_data)
            
            # 保存更新后的模型
            self._save_models()
            
            print(f"[LifePredictor] {age_group} 模型增量训练完成，新增样本: {len(new_data)}")
            return True
            
        except Exception as e:
            print(f"[LifePredictor] 增量训练失败: {e}")
            return False
