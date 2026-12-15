from functools import lru_cache
from pathlib import Path
from pydantic import AliasChoices, Field
from pydantic_settings import BaseSettings, SettingsConfigDict


_BASE_DIR = Path(__file__).resolve().parents[2]


class Settings(BaseSettings):
    """Application settings loaded from environment variables and optional .env file."""

    model_config = SettingsConfigDict(
        env_file=str(_BASE_DIR / ".env"),
        env_file_encoding="utf-8",
        extra="ignore",
        populate_by_name=True,
    )

    # Application
    app_name: str = Field(default="MediParse AI Service", validation_alias=AliasChoices("APP_NAME"))
    app_version: str = Field(default="0.1.0", validation_alias=AliasChoices("APP_VERSION"))
    app_env: str = Field(
        default="development",
        validation_alias=AliasChoices("APP_ENV", "AI_SERVICE_ENV"),
    )
    host: str = Field(default="0.0.0.0", validation_alias=AliasChoices("HOST"))
    port: int = Field(
        default=8000,
        validation_alias=AliasChoices("PORT", "AI_SERVICE_PORT"),
    )
    log_level: str = Field(default="INFO", validation_alias=AliasChoices("LOG_LEVEL"))

    # Internal API Security
    internal_api_token: str = Field(
        default="mediparse-internal-dev-key",
        repr=False,
        validation_alias=AliasChoices("INTERNAL_API_TOKEN", "AI_SERVICE_INTERNAL_KEY"),
    )
    health_require_auth: bool = Field(
        default=False,
        validation_alias=AliasChoices("HEALTH_REQUIRE_AUTH"),
    )

    # LLM Provider
    llm_provider: str = Field(default="gemini", validation_alias=AliasChoices("LLM_PROVIDER"))
    gemini_api_key: str = Field(
        default="",
        repr=False,
        validation_alias=AliasChoices("GEMINI_API_KEY"),
    )
    gemini_model: str = Field(default="gemini-2.5-flash", validation_alias=AliasChoices("GEMINI_MODEL"))
    openai_api_key: str = Field(
        default="",
        repr=False,
        validation_alias=AliasChoices("OPENAI_API_KEY"),
    )
    openai_model: str = Field(default="gpt-4o", validation_alias=AliasChoices("OPENAI_MODEL"))
    local_llm_base_url: str = Field(
        default="http://localhost:11434/v1",
        validation_alias=AliasChoices("LOCAL_LLM_BASE_URL"),
    )
    local_llm_model: str = Field(
        default="qwen2.5vl:7b",
        validation_alias=AliasChoices("LOCAL_LLM_MODEL"),
    )
    llm_temperature: float = Field(default=0.0, validation_alias=AliasChoices("LLM_TEMPERATURE"))
    llm_timeout_seconds: int = Field(default=120, validation_alias=AliasChoices("LLM_TIMEOUT_SECONDS"))
    llm_max_retries: int = Field(default=2, validation_alias=AliasChoices("LLM_MAX_RETRIES"))

    # OCR Engine
    ocr_provider: str = Field(
        default="paddleocr",
        validation_alias=AliasChoices("OCR_PROVIDER", "OCR_ENGINE"),
    )
    ocr_use_gpu: bool = Field(default=False, validation_alias=AliasChoices("OCR_USE_GPU"))

    # Limits & Storage
    max_upload_size_mb: int = Field(default=20, validation_alias=AliasChoices("MAX_UPLOAD_SIZE_MB"))
    max_pdf_pages: int = Field(default=30, validation_alias=AliasChoices("MAX_PDF_PAGES"))
    max_concurrent_jobs: int = Field(default=2, validation_alias=AliasChoices("MAX_CONCURRENT_JOBS"))
    job_timeout_seconds: int = Field(default=300, validation_alias=AliasChoices("JOB_TIMEOUT_SECONDS"))
    storage_dir: str = Field(default="./storage", validation_alias=AliasChoices("STORAGE_DIR"))

    @property
    def is_development(self) -> bool:
        return self.app_env.strip().lower() in {"development", "dev", "local"}

    @property
    def docs_enabled(self) -> bool:
        return self.app_env.strip().lower() in {"development", "dev", "local", "test"}

    @property
    def max_upload_size_bytes(self) -> int:
        return self.max_upload_size_mb * 1024 * 1024

    @property
    def uploads_dir(self) -> Path:
        return Path(self.storage_dir) / "uploads"

    @property
    def processed_dir(self) -> Path:
        return Path(self.storage_dir) / "processed"


@lru_cache
def get_settings() -> Settings:
    """Return cached application settings instance."""
    return Settings()
