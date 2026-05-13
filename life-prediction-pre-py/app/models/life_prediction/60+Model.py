import xgboost as xgb
import pandas as pd
from sklearn.model_selection import train_test_split
import numpy as np
import torch
from sympy.strategies.core import switch
pd.set_option('display.max_columns', None)  # 显示所有列
# pd.set_option('display.max_rows', None)     # 显示所有行（如果数据行数多，慎用）
pd.set_option('display.width', None)        # 不限制显示宽度
pd.set_option('display.max_colwidth', None) # 显示列的完整内容（不截断字符串）
pd.set_option('display.expand_frame_repr', False)  # 不自动换行
"""
$$\text{风险评分 (Score)} = \sum (\text{权重}_i \times \text{衰退因子}_i)$$
$$\text{预测寿命} = \text{当前年龄} + \text{基础余寿} \times (1 - \text{风险折扣率})$$
"""
# 基于 CLHLS 指标
# ADL
# ADL 功能	穿衣、吃饭、洗澡、如厕	每项缺失 +2分	功能丧失是短期死亡的最强预测因子
np.random.seed(42)
torch.manual_seed(42)


total_count = 10000
adl_score = np.random.randint(0, 5, size=total_count)

#认知状态，无法回答年份、无法倒数 「异常 + 1.5分」
cognitive_state = np.random.choice([0, 1], size=total_count)
cognitive_state_score = [1.5 if state == 1 else 1 for state in cognitive_state]
# 慢性病状态,糖尿病、癌症、心脏病史 , 每项 +1分
chronic_disease_score = np.random.randint(0, 5, size=total_count)
# 吸烟状态 , 目前是否还在吸烟 , socre+1
smoking_status = np.random.choice([0, 1], size=total_count)
smoking_status_score = [1 if status == 1 else 0 for status in smoking_status]

# 风险折扣率转换表Calibration

data = pd.DataFrame({
    'ADL_Score': adl_score,
    'Cognitive_State_Score': cognitive_state_score,
    'Chronic_Disease_Score': chronic_disease_score,
    'Smoking_Status_Score': smoking_status_score
})
data["Total_Score"] = data.sum(axis=1)
def get_calibration(score):
    if score <= 1:
        return 1    #< 5%
    elif score <= 3:
        return 0.8  #< 10%
    elif score <= 5:
        return 0.6  #< 20%
    else:
        return 0.4
def get_calibration_leval(calibaration):
    match calibaration:
        case 1:
            return "健康 (Robust)"
        case 0.8:
            return "虚弱前期 (Pre-frail)"
        case 0.6:
            return "虚弱 (Frail)"
        case _:
            return "高危 (Critical)"
data["Calibration"] = data["Total_Score"].map(get_calibration)
data["Calibration_leval"] = data["Calibration"].map(get_calibration_leval)
data["Calibration_flag"] = data["Calibration_leval"].map(lambda x : x.split(" ")[0] )
print(data)