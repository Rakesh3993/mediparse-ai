from contextvars import ContextVar
from datetime import datetime, timezone
import json
import logging
import sys
from typing import Any

_request_id_ctx: ContextVar[str | None] = ContextVar("request_id", default=None)
_job_id_ctx: ContextVar[str | None] = ContextVar("job_id", default=None)
_document_id_ctx: ContextVar[str | None] = ContextVar("document_id", default=None)

_STANDARD_LOG_ATTRS = frozenset(logging.LogRecord("", 0, "", 0, "", (), None).__dict__.keys())
_SENSITIVE_KEYS = frozenset(
    {
        "x-internal-token",
        "authorization",
        "api_key",
        "apikey",
        "gemini_api_key",
        "openai_api_key",
        "internal_api_token",
        "token",
        "secret",
        "password",
    }
)


def set_request_context(
    *,
    request_id: str | None = None,
    job_id: str | None = None,
    document_id: str | None = None,
) -> None:
    if request_id is not None:
        _request_id_ctx.set(request_id)
    if job_id is not None:
        _job_id_ctx.set(job_id)
    if document_id is not None:
        _document_id_ctx.set(document_id)


def clear_request_context() -> None:
    _request_id_ctx.set(None)
    _job_id_ctx.set(None)
    _document_id_ctx.set(None)


def get_request_id() -> str | None:
    return _request_id_ctx.get()


def _sanitize_value(key: str, value: Any) -> Any:
    if key.lower() in _SENSITIVE_KEYS:
        return "***REDACTED***"
    if isinstance(value, dict):
        return {k: _sanitize_value(str(k), v) for k, v in value.items()}
    return value


class StructuredJsonFormatter(logging.Formatter):
    """Formats log records as single-line JSON without leaking sensitive values."""

    def format(self, record: logging.LogRecord) -> str:
        payload: dict[str, Any] = {
            "timestamp": datetime.fromtimestamp(record.created, tz=timezone.utc).isoformat(),
            "level": record.levelname,
            "logger": record.name,
            "message": record.getMessage(),
        }

        request_id = _request_id_ctx.get()
        job_id = _job_id_ctx.get()
        document_id = _document_id_ctx.get()

        if request_id:
            payload["requestId"] = request_id
        if job_id:
            payload["jobId"] = job_id
        if document_id:
            payload["documentId"] = document_id

        for key, value in record.__dict__.items():
            if key not in _STANDARD_LOG_ATTRS and not key.startswith("_"):
                payload[key] = _sanitize_value(key, value)

        if record.exc_info and record.exc_info[0] is not None:
            payload["exceptionType"] = record.exc_info[0].__name__

        return json.dumps(payload, default=str)


def configure_logging(log_level: str = "INFO") -> None:
    """Configure root and application loggers to emit structured JSON logs."""
    level = getattr(logging, log_level.upper(), logging.INFO)
    handler = logging.StreamHandler(sys.stdout)
    handler.setFormatter(StructuredJsonFormatter())

    root_logger = logging.getLogger()
    root_logger.handlers.clear()
    root_logger.addHandler(handler)
    root_logger.setLevel(level)

    for noisy_logger in ("uvicorn.access",):
        logging.getLogger(noisy_logger).setLevel(logging.WARNING)


def get_logger(name: str) -> logging.Logger:
    return logging.getLogger(name)
