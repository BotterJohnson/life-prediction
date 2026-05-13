import torch
import torch.nn as nn
import torch.optim as optim
import numpy as np
import pandas as pd
from lifelines.utils import concordance_index
from sklearn.preprocessing import StandardScaler

# --- PART 1: 用户数据生成 (保持原样) ---
# 设置固定的随机种子
np.random.seed(42)
torch.manual_seed(42)

n_samples = 10000

# 1. 生活方式
smoking_flag = np.random.choice([0, 1], size=n_samples)
smoking_years = [np.random.randint(0, 21) if flag == 1 else 0 for flag in smoking_flag]

# SBP (修复: normal生成的是浮点数)
sbp = np.random.normal(120, 20, size=n_samples)

# 活动情况
activity_level = np.random.randint(0, 100, size=n_samples)

# BMI & 腰围
bmi = np.random.normal(25, 5, size=n_samples)
waist_circum = np.random.normal(80, 10, size=n_samples)

# 喝酒
alcohol_flag = np.random.choice([0, 1], size=n_samples)
alcohol_years = [np.random.randint(0, 21) if flag == 1 else 0 for flag in alcohol_flag]

# 2. 家族史 (Genetics Proxy)
family_history = np.random.choice([0, 1], size=n_samples)

# 3. 生活环境
living_environment = np.random.choice([0, 1], size=n_samples)

# 4. 心理健康 (Stress)
stress_level = np.random.randint(0, 100, size=n_samples)

# (注意：用户原代码中定义了sleep/depression等变量但未放入DataFrame，
# 这里严格遵照用户指令，只使用 DataFrame 中包含的列进行训练)

# 构造数据框 (Input X)
data = pd.DataFrame({
    'Smoking_Flag': smoking_flag,
    'Smoking_Years': smoking_years,
    'SBP': sbp,
    'Activity_Level': activity_level,
    'BMI': bmi,
    'Waist_Circum': waist_circum,
    'Alcohol_Flag': alcohol_flag,
    'Alcohol_Years': alcohol_years,
    'Family_History': family_history,      # 遗传代表
    'Living_Environment': living_environment, # 环境代表
    'Stress_Level': stress_level           # 环境/心理代表
})

print(">>> 输入数据概览:")
print(data.head())


# --- PART 2: 标签生成逻辑 (注入 40-30-20-10 权重) ---
# 我们没有真实的死亡时间，必须合成一个符合医学逻辑的"真实寿命"让模型去学。
# 在这里，我们给特征分配权重，生成 Target (y)。

def generate_synthetic_labels(df):
    """
    计算公式依据：
    1. 行为 (Behavior) ~ 40%: 吸烟, 酒精, 运动, 肥胖(腰围), 血压(饮食后果)
    2. 遗传 (Genetics) ~ 30%: 家族史 (单特征承载大权重)
    3. 环境 (Env)      ~ 20%: 居住环境, 压力
    4. 医疗 (Medical)  ~ 10%: 随机噪音 (因为数据中无医疗字段)
    """
    labels = []
    events = []

    for i, row in df.iterrows():
        # --- A. 行为评分 (权重 40%) ---
        # 风险越高，得分越高 (减寿越多)
        risk_behavior = (
                (row['Smoking_Flag'] * 2.0) +       # 吸烟极大增加风险
                (row['Smoking_Years'] * 0.1) +      # 年限累积
                (row['Alcohol_Flag'] * 0.5) +       # 酒精
                (row['Alcohol_Years'] * 0.05) +
                ((row['SBP'] - 120) / 20 * 1.5) +   # 血压每高20mmHg风险剧增
                ((row['Waist_Circum'] - 85) / 10 * 1.2) - # 腰围是代谢核心
                (row['Activity_Level'] / 100 * 2.0) # 运动是强保护因子(减分)
        )

        # --- B. 遗传评分 (权重 30%) ---
        # 假设 1=有家族短寿/病史。由于只有这一个特征代表30%的遗传权重，
        # 它的系数必须非常大，才能在总方差中占据比例。
        risk_genetics = row['Family_History'] * 4.5

        # --- C. 环境评分 (权重 20%) ---
        # 环境好(1)减风险，压力大(100)加风险
        risk_env = (
                (row['Living_Environment'] * -2.5) + # 好环境显著延寿
                (row['Stress_Level'] / 100 * 2.0)    # 高压增加风险
        )

        # --- D. 医疗评分 (权重 10%) ---
        # 数据里没有医疗列，用随机噪音模拟"运气/医疗可及性"
        risk_medical = np.random.normal(0, 1.5)

        # --- 总风险 & 寿命计算 ---
        total_risk = risk_behavior + risk_genetics + risk_env + risk_medical

        # 假设基准寿命 85岁 (理想状态)
        # 风险每增加1点，寿命减少2年
        lifespan = 85 - (total_risk * 2)

        # 加入观测噪音
        lifespan += np.random.normal(0, 2)
        lifespan = max(lifespan, 20) # 寿命下限

        labels.append(lifespan)
        events.append(1) # 假设所有人都发生了终点事件(简化训练)

    return np.array(labels), np.array(events)

# 生成标签
true_time, true_event = generate_synthetic_labels(data)

# --- PART 3: 数据预处理 (PyTorch 必要步骤) ---
# 神经网络对数值敏感，必须把 SBP(120) 和 Flag(0/1) 缩放到同一水平
scaler = StandardScaler()
X_scaled = scaler.fit_transform(data)

# 转为 Tensor
X_tensor = torch.tensor(X_scaled, dtype=torch.float32)
Time_tensor = torch.tensor(true_time, dtype=torch.float32)
Event_tensor = torch.tensor(true_event, dtype=torch.float32)

# --- PART 4: 定义模型与公式 (让人信服的部分) ---

class LongevityModel(nn.Module):
    def __init__(self, input_dim):
        super(LongevityModel, self).__init__()
        # 这是一个 3层深度网络，能捕捉特征间的非线性关系
        # (比如：家族史=1 且 吸烟=1 时，风险可能是 1+1>2)
        self.net = nn.Sequential(
            nn.Linear(input_dim, 64),
            nn.ReLU(),
            nn.BatchNorm1d(64), # 保持数据分布稳定
            nn.Dropout(0.3),    # 防止过拟合

            nn.Linear(64, 32),
            nn.ReLU(),
            nn.BatchNorm1d(32),

            nn.Linear(32, 1)    # 输出层：单一风险值 (Log Hazard)
        )

    def forward(self, x):
        return self.net(x)

def cox_loss_function(risk_pred, time_value, event_status):
    """
    让人信服的损失函数：Cox Partial Likelihood
    公式: Loss = - Σ [ h(xi) - log( Σ e^h(xj) ) ]
    逻辑: 我们不预测绝对寿命，我们预测"谁比谁先死"。
    如果模型预测 A 的风险比 B 高，且实际上 A 确实比 B 活得短，Loss 就小。
    """
    # 1. 按生存时间倒序排列 (这是算法要求)
    sort_idx = torch.argsort(time_value, descending=True)
    risk_sorted = risk_pred[sort_idx]
    event_sorted = event_status[sort_idx]

    # 2. 计算分母：在当前时刻还活着的人的风险总和 (Log-Sum-Exp)
    exp_risk = torch.exp(risk_sorted)
    risk_cumsum = torch.cumsum(exp_risk, dim=0) # 累积求和
    log_risk_cumsum = torch.log(risk_cumsum)

    # 3. 计算 Loss (只计算发生了事件的人)
    loss = -torch.sum(event_sorted * (risk_sorted - log_risk_cumsum))
    loss = loss / torch.sum(event_sorted) # 平均化
    return loss

# --- PART 5: 训练过程 ---
model = LongevityModel(input_dim=X_tensor.shape[1])
optimizer = optim.Adam(model.parameters(), lr=0.005, weight_decay=1e-4) # weight_decay防止过拟合

print("\n>>> 开始训练...")

for epoch in range(1500):
    model.train()

    # A. 前向传播 (算风险)
    pred_risk = model(X_tensor)

    # B. 计算损失 (算差距)
    loss = cox_loss_function(pred_risk.squeeze(), Time_tensor, Event_tensor)

    # C. 反向传播 (改参数)
    optimizer.zero_grad()
    loss.backward()
    optimizer.step()

    # D. 验证 (每100轮测一次 C-Index)
    if epoch % 100 == 0:
        model.eval()
        with torch.no_grad():
            train_pred = model(X_tensor).squeeze().numpy()
            # C-Index: 预测风险 vs 真实时间 (应该是负相关)
            c_index = concordance_index(true_time, -train_pred, true_event)
            print(f"Epoch {epoch:03d} | Loss: {loss.item():.4f} | C-Index(准确率): {c_index:.4f}")

# --- PART 6: 输出模型公式 (最终得分计算) ---
print("\n>>> 模型训练完成。")
print(">>> 让人信服的最终预测逻辑：")
print("1. 您的 11 个特征会被输入神经网络。")
print("2. 经过 3 层非线性变换，模型输出一个 'Log Risk Score' (对数风险分)。")
print("3. 风险分越高，预测的剩余寿命越短。")

# 演示预测
for i in range(10000):
    model.eval()
    sample_person = X_tensor[i].unsqueeze(0)
    risk_score = model(sample_person).item()
    predicted_life = 85 - (risk_score * 10) # 简化的映射示例
    print(f"{X_tensor[i]} -> 预测剩余寿命: {predicted_life:.2f} , 预测风险分: {risk_score:.2f}")