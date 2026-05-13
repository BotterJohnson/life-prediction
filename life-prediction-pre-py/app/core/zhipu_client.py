"""
智谱AI客户端
用于生成健康建议
"""
import os
import httpx
from typing import Dict, Any, List, Optional
import json


from app.config.settings import settings

class ZhipuClient:
    """智谱AI客户端"""
    
    API_URL = "https://open.bigmodel.cn/api/paas/v4/chat/completions"
    
    def __init__(self):
        self.api_key = settings.ZHIPU_KEY
        if not self.api_key:
            print("[ZhipuClient] 警告: ZHIPU_KEY 未在 settings 中设置")
    
    async def generate_health_suggestions(
        self,
        age: int,
        age_group: str,
        risk_factors: List[str],
        predicted_lifespan: float,
        health_score: int,
        input_data: Dict[str, Any]
    ) -> List[Dict[str, Any]]:
        """
        生成健康建议
        :param age: 年龄
        :param age_group: 年龄组
        :param risk_factors: 风险因素列表
        :param predicted_lifespan: 预测寿命
        :param health_score: 健康评分
        :param input_data: 用户输入数据
        :return: 建议列表
        """
        if not self.api_key:
            return self._get_default_suggestions(risk_factors)
        
        try:
            prompt = self._build_prompt(
                age, age_group, risk_factors, 
                predicted_lifespan, health_score, input_data
            )
            
            response = await self._call_api(prompt)
            suggestions = self._parse_response(response)
            
            return suggestions if suggestions else self._get_default_suggestions(risk_factors)
            
        except Exception as e:
            print(f"[ZhipuClient] 生成建议失败: {e}")
            return self._get_default_suggestions(risk_factors)
    
    def _build_prompt(
        self,
        age: int,
        age_group: str,
        risk_factors: List[str],
        predicted_lifespan: float,
        health_score: int,
        input_data: Dict[str, Any]
    ) -> str:
        """构建提示词"""
        risk_str = "、".join(risk_factors) if risk_factors else "无明显风险因素"
        
        # 构建用户健康画像
        profile_parts = [f"年龄: {age}岁"]
        
        if "bmi" in input_data:
            profile_parts.append(f"BMI: {input_data['bmi']}")
        if "smoking" in input_data:
            profile_parts.append(f"吸烟: {'是' if input_data['smoking'] else '否'}")
        if "drinking" in input_data:
            profile_parts.append(f"饮酒: {'是' if input_data['drinking'] else '否'}")
        if "activity_level" in input_data:
            profile_parts.append(f"运动水平: {input_data['activity_level']}/100")
        if "stress_level" in input_data:
            profile_parts.append(f"压力水平: {input_data['stress_level']}/100")
        if "sbp" in input_data:
            profile_parts.append(f"收缩压: {input_data['sbp']}mmHg")
        if "chronic_disease_count" in input_data:
            profile_parts.append(f"慢性病数量: {input_data['chronic_disease_count']}")
        
        profile = "\n".join(profile_parts)
        
        prompt = f"""你是一位专业的健康顾问。根据以下用户健康信息，提供6-8条个性化、具体可行的健康建议。

用户健康画像:
{profile}

年龄组: {age_group}
健康评分: {health_score}/100
识别的风险因素: {risk_str}
预测寿命: {predicted_lifespan:.1f}岁

要求:
1. 建议要具体、可操作，涵盖饮食、运动、睡眠、心理、环境、医疗体系。
2. 针对识别的风险因子必须提出明确的遏制方案。
3. 请提供 6 个执行计划卡片。必须按照时间周期分为："日计划"、"周计划"、"月计划"或"年计划"四个频次档位。
4. 每张卡片包含一个凝练的 `title`（标题），以及一个包含 3 条非常具体的细分执行动作的数组 `tasks`。
5. 请**严格只返回 JSON 格式的数组**，不要包含任何 markdown 标记（如 ```json），不要包含任何额外说明文本。直接输出有效的 JSON 数组。

输出JSON格式范例：
[
  {
    "period": "日计划",
    "title": "控制热量与降低炎症指标",
    "tasks": [
      "早餐引入低GI的全谷物食品",
      "将精炼种子油替换为纯正橄榄油或牛油果",
      "限制晚餐摄入量以延长夜间自噬时间"
    ]
  },
  {
    "period": "周计划",
    "title": "每周两次的最大心率冲刺",
    "tasks": [
      "周二进行20分钟的HIIT混合训练",
      "周末安排45分钟左右的户外慢跑",
      "监控安静心率变化数据"
    ]
  }
]"""

        return prompt
    
    async def _call_api(self, prompt: str) -> str:
        """调用智谱API"""
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json"
        }
        
        payload = {
            "model": "glm-4-flash",
            "messages": [
                {"role": "user", "content": prompt}
            ],
            "temperature": 0.7,
            "max_tokens": 500
        }
        
        async with httpx.AsyncClient(timeout=30.0) as client:
            response = await client.post(
                self.API_URL,
                headers=headers,
                json=payload
            )
            response.raise_for_status()
            data = response.json()
            
            return data["choices"][0]["message"]["content"]
    
    def _parse_response(self, response: str) -> List[Dict[str, Any]]:
        """解析API响应为JSON"""
        text = response.strip()
        
        # 清除常见的 markdown json 渲染块
        if text.startswith("```json"):
            text = text[7:]
        if text.startswith("```"):
            text = text[3:]
        if text.endswith("```"):
            text = text[:-3]
        text = text.strip()
            
        try:
            import json
            data = json.loads(text)
            if isinstance(data, list) and len(data) > 0 and 'title' in data[0]:
                return data
        except Exception as e:
            print(f"[ZhipuClient] JSON解析失败: {e}, 响应文本: {text}")
            
        # fallback to default if failure
        return []

    def _get_default_suggestions(self, risk_factors: List[str]) -> List[Dict[str, Any]]:
        """返回默认的结构化健康建议"""
        return [
            {
                "period": "日计划",
                "title": "优化基础睡眠与生物钟设定",
                "tasks": ["制定每日睡眠作息表", "确保午夜前入睡，达成7-8小时长睡眠", "睡前一小时远离电子屏幕"]
            },
            {
                "period": "日计划",
                "title": "地中海饮食结构重塑",
                "tasks": ["每餐增加1/2的深色蔬菜比例", "使用初榨橄榄油替代传统烹饪油", "严格戒断附加糖分的饮品摄入"]
            },
            {
                "period": "周计划",
                "title": "中高强度心肺与抗阻训练",
                "tasks": ["每周安排至多三次的核心有氧（如快跑、游泳）", "每周进行两次大重量抗阻训练（如深蹲）", "每次运动达到150分钟的周活跃度"]
            },
            {
                "period": "周计划",
                "title": "深度压力环境排解",
                "tasks": ["每周留出一次远离工作社交的独处时间", "参与2次正念冥想或户外深度徒步", "监控压力阈值波动"]
            },
            {
                "period": "月计划",
                "title": "生活环境与微型习惯排查",
                "tasks": ["排查并替换老化的水源净化系统", "彻底清理冰箱内的过期及霉变风险品", "调整床垫软硬度与卧室遮光设施"]
            },
            {
                "period": "年计划",
                "title": "长寿专项预防性医疗干预",
                "tasks": ["完成一次全方位的早期超声与癌症筛查", "注射必需的老年或流感防病疫苗", "整理并留存一年的三高检查报表"]
            }
        ]

# 全局客户端实例
zhipu_client = ZhipuClient()
