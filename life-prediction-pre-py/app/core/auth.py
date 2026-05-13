"""
Sa-Token 鉴权模块
通过Redis验证token有效性，与Java服务共享认证状态
"""
import redis
from fastapi import Request, Depends
from fastapi.security import APIKeyHeader
from typing import Optional
from ..config import settings
from .exceptions import AuthException

# Token header
token_header = APIKeyHeader(name=settings.SA_TOKEN_NAME, auto_error=False)

# Redis连接池
redis_pool = redis.ConnectionPool(
    host=settings.REDIS_HOST,
    port=settings.REDIS_PORT,
    password=settings.REDIS_PASSWORD,
    db=settings.REDIS_DB,
    decode_responses=True
)


def get_redis_client() -> redis.Redis:
    """获取Redis客户端"""
    return redis.Redis(connection_pool=redis_pool)


def verify_token(token: str) -> Optional[dict]:
    """
    验证Sa-Token
    Sa-Token在Redis中的存储格式: satoken:login:token:{token} -> loginId
    """
    if not token:
        return None
    
    # 移除token前缀
    if token.startswith(settings.SA_TOKEN_PREFIX + " "):
        token = token[len(settings.SA_TOKEN_PREFIX) + 1:]
    
    try:
        client = get_redis_client()
        # Sa-Token的Redis key格式
        token_key = f"satoken:login:token:{token}"
        login_id = client.get(token_key)
        
        if login_id:
            return {"login_id": login_id, "token": token}
        return None
    except Exception as e:
        print(f"Token验证失败: {e}")
        return None


def is_white_list(path: str) -> bool:
    """检查路径是否在白名单中"""
    for white_path in settings.AUTH_WHITE_LIST:
        if path.startswith(white_path):
            return True
    return False


async def auth_required(request: Request, token: Optional[str] = Depends(token_header)):
    """
    鉴权依赖
    用于需要登录的接口
    """
    # 白名单放行
    if is_white_list(request.url.path):
        return None
    
    if not token:
        raise AuthException("请先登录")
    
    user_info = verify_token(token)
    if not user_info:
        raise AuthException("登录已过期，请重新登录")
    
    # 将用户信息存入request.state
    request.state.user = user_info
    return user_info


async def auth_optional(request: Request, token: Optional[str] = Depends(token_header)):
    """
    可选鉴权依赖
    用于可登录可不登录的接口
    """
    if not token:
        return None
    
    user_info = verify_token(token)
    if user_info:
        request.state.user = user_info
    return user_info
