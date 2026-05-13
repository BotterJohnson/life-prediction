import pandas as pd
import numpy as np
import xgboost as xgb
from sklearn.model_selection import train_test_split

np.random.seed(42)
n_samples = 10000

# --- 1. 数据生成 (完全基于 0-29 岁特征) ---

# A. 遗传因素 (Genetics) - 核心权重
# 父母平均寿命 (假设父母还健在，用预测值或祖辈寿命代理)
parents_avg_age = np.random.normal(75, 10, n_samples)
# 是否有家族长寿史 (0=无, 1=有)
grand_longevity = np.random.choice([0, 1], size=n_samples, p=[0.8, 0.2])

# B. 社会与环境 (Social & Env) - 关键权重
# 父母教育程度评分 (0-10): 决定了早期的营养和医疗素养
parents_education = np.random.randint(0, 11, size=n_samples)
# 出生体重/早期健康评分 (0-10)
birth_health_score = np.random.normal(8, 2, size=n_samples)
# 当前受教育程度
current_education = np.random.randint(0, 11, size=n_samples)

# C. 风险行为 (Risk Behavior) - 唯一的减分项
# 冒险倾向 (Risk Taking): 0-100 (飙车、极限运动、情绪冲动)
risk_taking_score = np.random.randint(0, 100, size=n_samples)
# 心理稳定性 (0=不稳定, 1=稳定)
mental_stability = np.random.choice([0, 1], size=n_samples, p=[0.2, 0.8])

# 构造 DataFrame
X_0_29 = pd.DataFrame({
    'parents_avg_age': parents_avg_age,
    'grand_longevity': grand_longevity,
    'parents_education': parents_education,
    'birth_health_score': birth_health_score,
    'current_education': current_education,
    'risk_taking_score': risk_taking_score,
    'mental_stability': mental_stability
})

# --- 2. 标签生成器 (Label Generation) ---
# 这里我们需要让模型学到：遗传决定上限，意外决定下限
def generate_youth_lifespan(row):
    # 1. 基础天花板 (由遗传决定)
    # 父母寿命每增加1岁，子女遗传增益约 0.2 岁
    genetic_base = 70 + (row['parents_avg_age'] - 70) * 0.25 + (row['grand_longevity'] * 3)

    # 2. 环境修正 (SES)
    # 教育好、底子好 -> +2 到 +5 岁
    env_bonus = (row['parents_education'] * 0.3) + (row['birth_health_score'] * 0.2)

    # 3. 意外折损 (Risk) - 这是年轻人的最大杀手
    # 如果风险分极高，有一定概率发生“早夭”（大幅减寿）
    accident_penalty = 0
    if row['risk_taking_score'] > 80 and row['mental_stability'] == 0:
        # 模拟高危人群：有 5% 概率发生严重意外
        if np.random.rand() < 0.05:
            accident_penalty = 40 # 模拟英年早逝
        else:
            accident_penalty = row['risk_taking_score'] * 0.05 # 也就是作点小死
    else:
        accident_penalty = row['risk_taking_score'] * 0.02

    return genetic_base + env_bonus - accident_penalty + np.random.normal(0, 2)

# 生成真实寿命 Label
y_lifespan = X_0_29.apply(generate_youth_lifespan, axis=1)

# --- 3. 训练模型 (XGBoost Regressor) ---
# 对于年轻人，我们直接预测“预期寿命数值”，而不是风险比
model_0_29 = xgb.XGBRegressor(objective='reg:squarederror', n_estimators=100)
model_0_29.fit(X_0_29, y_lifespan)

# --- 4. 验证权重 ---
print(">>> 0-29岁模型 特征重要性 (Feature Importance):")
importance = model_0_29.get_booster().get_score(importance_type='gain')
# 按重要性排序
for f, s in sorted(importance.items(), key=lambda x:x[1], reverse=True):
    print(f"{f}: {s:.2f}")

# 预期结果：
# risk_taking_score 和 parents_avg_age 应该排在前两位
# 这符合逻辑：年轻人要么拼爹(基因)，要么拼命(意外)。