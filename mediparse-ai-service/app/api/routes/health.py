from datetime import datetime, timezone
import importlib.util
from fastapi import APIRouter, Depends
from pydantic import BaseModel

from app.api.dependencies import verify_health_access, verify_internal_token
from app.core.config import Settings, get_settings

router = APIRouter(tags=["Health"])
internal_router = APIRouter(
    prefix="/internal/v1",
    tags=["Internal Health"],
    dependencies=[Depends(verify_internal_token)],
)


class ComponentStatus(BaseModel):
    status: str
    configured: bool
    detail: str


class HealthResponse(BaseModel):
    service: str
    status: str
    version: str
    environment: str
    llmProvider: str
    ocrProvider: str
    timestamp: str
    components: dict[str, ComponentStatus]


def _check_ocr_component(settings: Settings) -> ComponentStatus:
    provider = settings.ocr_provider.strip().lower()
    if provider == "paddleocr":
        installed = importlib.util.find_spec("paddleocr") is not None
        return ComponentStatus(
            status="UP" if installed else "DEGRADED",
            configured=True,
            detail="paddleocr package available" if installed else "paddleocr not installed yet (Phase 3)",
        )
    return ComponentStatus(
        status="DEGRADED",
        configured=bool(provider),
        detail=f"Configured OCR provider: {provider or 'none'}",
    )


def _check_llm_component(settings: Settings) -> ComponentStatus:
    provider = settings.llm_provider.strip().lower()
    if provider == "gemini":
        has_key = bool(settings.gemini_api_key.strip())
        return ComponentStatus(
            status="UP" if has_key else "DEGRADED",
            configured=has_key,
            detail=f"gemini ({settings.gemini_model}) configured" if has_key else "GEMINI_API_KEY not set",
        )
    if provider == "openai":
        has_key = bool(settings.openai_api_key.strip())
        return ComponentStatus(
            status="UP" if has_key else "DEGRADED",
            configured=has_key,
            detail=f"openai ({settings.openai_model}) configured" if has_key else "OPENAI_API_KEY not set",
        )
    if provider == "local":
        has_url = bool(settings.local_llm_base_url.strip())
        return ComponentStatus(
            status="UP" if has_url else "DEGRADED",
            configured=has_url,
            detail=f"local ({settings.local_llm_model}) configured" if has_url else "LOCAL_LLM_BASE_URL not set",
        )
    return ComponentStatus(
        status="DEGRADED",
        configured=False,
        detail=f"Unsupported LLM provider: {provider or 'none'}",
    )


def _check_storage_component(settings: Settings) -> ComponentStatus:
    uploads_exists = settings.uploads_dir.exists()
    processed_exists = settings.processed_dir.exists()
    ready = uploads_exists and processed_exists
    return ComponentStatus(
        status="UP" if ready else "DEGRADED",
        configured=True,
        detail="Storage directories ready" if ready else "Storage directories not initialized",
    )


def _build_health_payload(settings: Settings) -> HealthResponse:
    components = {
        "fastapi": ComponentStatus(status="UP", configured=True, detail="Application running"),
        "ocr": _check_ocr_component(settings),
        "llm": _check_llm_component(settings),
        "jobProcessor": ComponentStatus(
            status="UP",
            configured=settings.max_concurrent_jobs > 0,
            detail=f"Max concurrent jobs: {settings.max_concurrent_jobs}",
        ),
        "storage": _check_storage_component(settings),
    }

    return HealthResponse(
        service="mediparse-ai-service",
        status="UP",
        version=settings.app_version,
        environment=settings.app_env,
        llmProvider=settings.llm_provider,
        ocrProvider=settings.ocr_provider,
        timestamp=datetime.now(timezone.utc).isoformat(),
        components=components,
    )


@router.get("/health", response_model=HealthResponse, dependencies=[Depends(verify_health_access)])
def health_check(settings: Settings = Depends(get_settings)) -> HealthResponse:
    """Public (or optionally authenticated) service health check."""
    return _build_health_payload(settings)


@internal_router.get("/health", response_model=HealthResponse)
def internal_health_check(settings: Settings = Depends(get_settings)) -> HealthResponse:
    """Authenticated internal health check for Spring Boot backend."""
    return _build_health_payload(settings)
