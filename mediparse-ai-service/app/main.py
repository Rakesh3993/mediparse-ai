from contextlib import asynccontextmanager
import time
import uuid
from fastapi import FastAPI, Request, Response

from app.api.routes import extractions_router, health_router, internal_health_router
from app.core.config import Settings, get_settings
from app.core.exceptions import register_exception_handlers
from app.core.logging import clear_request_context, configure_logging, get_logger, set_request_context

logger = get_logger(__name__)


def _ensure_storage_directories(settings: Settings) -> None:
    try:
        settings.uploads_dir.mkdir(parents=True, exist_ok=True)
        settings.processed_dir.mkdir(parents=True, exist_ok=True)
    except OSError as exc:
        logger.warning(
            "Unable to initialize storage directories",
            extra={"errorCode": "STORAGE_INIT_WARNING", "exceptionType": type(exc).__name__},
        )


@asynccontextmanager
async def lifespan(app: FastAPI):
    settings = get_settings()
    configure_logging(settings.log_level)
    _ensure_storage_directories(settings)
    logger.info(
        "Starting MediParse AI Service",
        extra={
            "environment": settings.app_env,
            "llmProvider": settings.llm_provider,
            "ocrProvider": settings.ocr_provider,
        },
    )
    yield
    logger.info("Shutting down MediParse AI Service")


def create_app() -> FastAPI:
    """Create and configure the FastAPI application."""
    settings = get_settings()
    configure_logging(settings.log_level)

    docs_url = "/docs" if settings.docs_enabled else None
    redoc_url = "/redoc" if settings.docs_enabled else None
    openapi_url = "/openapi.json" if settings.docs_enabled else None

    application = FastAPI(
        title=settings.app_name,
        description="AI-Powered Prescription Intelligence & Medical Document Extraction Service",
        version=settings.app_version,
        docs_url=docs_url,
        redoc_url=redoc_url,
        openapi_url=openapi_url,
        lifespan=lifespan,
    )

    @application.middleware("http")
    async def request_context_middleware(request: Request, call_next) -> Response:
        request_id = request.headers.get("X-Request-ID") or str(uuid.uuid4())
        set_request_context(request_id=request_id)
        start = time.perf_counter()
        try:
            response = await call_next(request)
            duration_ms = round((time.perf_counter() - start) * 1000, 2)
            response.headers["X-Request-ID"] = request_id
            logger.info(
                "HTTP request completed",
                extra={
                    "method": request.method,
                    "path": request.url.path,
                    "statusCode": response.status_code,
                    "durationMs": duration_ms,
                },
            )
            return response
        finally:
            clear_request_context()

    register_exception_handlers(application)
    application.include_router(health_router)
    application.include_router(internal_health_router)
    application.include_router(extractions_router)

    return application


app = create_app()
