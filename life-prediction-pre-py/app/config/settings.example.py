from pydantic_settings import BaseSettings
from typing import List
import os


class Settings(BaseSettings):
    APP_NAME: str = "life-prediction-pre-py"
    APP_HOST: str = "0.0.0.0"
    APP_PORT: int = 10004
    DEBUG: bool = False

    ZHIPU_KEY: str = "replace-with-your-zhipu-key"

    NACOS_SERVER: str = "127.0.0.1:8848"
    NACOS_NAMESPACE: str = "public"
    NACOS_GROUP: str = "DEFAULT_GROUP"
    NACOS_USERNAME: str = "nacos"
    NACOS_PASSWORD: str = "nacos"

    REDIS_HOST: str = "127.0.0.1"
    REDIS_PORT: int = 6379
    REDIS_PASSWORD: str = "change-me"
    REDIS_DB: int = 3

    SA_TOKEN_NAME: str = "satoken"
    SA_TOKEN_PREFIX: str = "Botter"

    AUTH_WHITE_LIST: List[str] = [
        "/v1/health",
        "/docs",
        "/redoc",
        "/openapi.json"
    ]

    MODEL_DIR: str = os.path.join(
        os.path.dirname(os.path.dirname(os.path.dirname(__file__))),
        "model_files"
    )
    MODEL_HOT_RELOAD: bool = True

    CELERY_BROKER_URL: str = "redis://127.0.0.1:6379/4"
    CELERY_RESULT_BACKEND: str = "redis://127.0.0.1:6379/5"

    MYSQL_HOST: str = "127.0.0.1"
    MYSQL_PORT: int = 3306
    MYSQL_USER: str = "root"
    MYSQL_PASSWORD: str = "change-me"
    MYSQL_DATABASE: str = "life-prediction"

    class Config:
        env_file = ".env"
        case_sensitive = True


settings = Settings()
