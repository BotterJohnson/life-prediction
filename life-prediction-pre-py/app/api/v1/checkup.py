"""
体检报告解析接口
支持上传图片，通过AI提取体检指标
"""
import base64
import os
import httpx
from fastapi import APIRouter, UploadFile, File, Depends
from typing import Dict, Any
from ...core.response import success
from ...core.auth import auth_required
from ...core.exceptions import BusinessException
from ...config.settings import settings

router = APIRouter()

ZHIPU_API_URL = "https://open.bigmodel.cn/api/paas/v4/chat/completions"
ALLOWED_TYPES = {"image/jpeg", "image/png", "image/jpg", "image/webp"}
MAX_SIZE_MB = 10


def _get_api_key() -> str:
    key = os.getenv("ZHIPU_KEY", "") or settings.ZHIPU_KEY
    if not key:
        raise BusinessException("AI服务未配置，请联系管理员", code=503)
    return key


def _build_parse_prompt() -> str:
    return """你是一位专业的医学数据提取专家。请从这张体检报告图片中提取所有可识别的健康指标数据。

请严格按照以下JSON格式返回，只返回JSON，不要有任何其他文字：
{
  "checkupDate": "YYYY-MM-DD格式的体检日期，如无则null",
  "checkupInstitution": "体检机构名称，如无则null",
  "height": 身高数值cm或null,
  "weight": 体重数值kg或null,
  "bmi": BMI数值或null,
  "systolicPressure": 收缩压mmHg或null,
  "diastolicPressure": 舒张压mmHg或null,
  "heartRate": 心率bpm或null,
  "hemoglobin": 血红蛋白g/L或null,
  "whiteBloodCell": 白细胞计数或null,
  "platelet": 血小板计数或null,
  "totalCholesterol": 总胆固醇mmol/L或null,
  "triglyceride": 甘油三酯mmol/L或null,
  "hdlCholesterol": 高密度脂蛋白mmol/L或null,
  "ldlCholesterol": 低密度脂蛋白mmol/L或null,
  "fastingBloodSugar": 空腹血糖mmol/L或null,
  "hba1c": 糖化血红蛋白百分比或null,
  "alt": 谷丙转氨酶U/L或null,
  "ast": 谷草转氨酶U/L或null,
  "creatinine": 肌酐umol/L或null,
  "uricAcid": 尿酸umol/L或null
}

注意：数值只填写数字，无法识别的字段填null，日期格式必须是YYYY-MM-DD"""


async def _call_zhipu_vision(image_b64: str, media_type: str, api_key: str) -> str:
    """调用智谱AI视觉接口解析图片"""
    headers = {
        "Authorization": f"Bearer {api_key}",
        "Content-Type": "application/json"
    }
    payload = {
        "model": "glm-4v-flash",
        "messages": [
            {
                "role": "user",
                "content": [
                    {
                        "type": "image_url",
                        "image_url": {"url": f"data:{media_type};base64,{image_b64}"}
                    },
                    {
                        "type": "text",
                        "text": _build_parse_prompt()
                    }
                ]
            }
        ],
        "temperature": 0.1,
        "max_tokens": 1000
    }
    async with httpx.AsyncClient(timeout=60.0) as client:
        resp = await client.post(ZHIPU_API_URL, headers=headers, json=payload)
        resp.raise_for_status()
        data = resp.json()
        return data["choices"][0]["message"]["content"]


def _parse_ai_response(raw: str) -> Dict[str, Any]:
    """从AI响应中提取JSON"""
    import json
    import re

    try:
        return json.loads(raw.strip())
    except Exception:
        pass

    match = re.search(r"```(?:json)?\s*([\s\S]+?)\s*```", raw)
    if match:
        try:
            return json.loads(match.group(1))
        except Exception:
            pass

    match = re.search(r"\{[\s\S]+\}", raw)
    if match:
        try:
            return json.loads(match.group(0))
        except Exception:
            pass

    raise BusinessException("AI解析结果格式异常，请重试", code=500)


@router.post("/checkup/parse", summary="上传体检报告图片并AI解析")
async def parse_checkup_report(
    file: UploadFile = File(..., description="体检报告图片（JPG/PNG/WEBP）"),
    user: Dict = Depends(auth_required)
):
    """
    上传体检报告图片，AI自动提取健康指标
    - 支持格式：JPG、PNG、WEBP
    - 最大文件大小：10MB
    - 返回结构化的体检指标数据，可直接用于填充表单
    """
    content_type = file.content_type or ""
    if content_type not in ALLOWED_TYPES:
        raise BusinessException("仅支持 JPG、PNG、WEBP 格式的图片", code=400)

    content = await file.read()

    if len(content) > MAX_SIZE_MB * 1024 * 1024:
        raise BusinessException(f"文件大小不能超过 {MAX_SIZE_MB}MB", code=400)

    api_key = _get_api_key()
    image_b64 = base64.b64encode(content).decode("utf-8")
    raw_result = await _call_zhipu_vision(image_b64, content_type, api_key)
    parsed = _parse_ai_response(raw_result)

    return success(data=parsed)
