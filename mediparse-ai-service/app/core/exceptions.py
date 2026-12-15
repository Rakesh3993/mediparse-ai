from fastapi import FastAPI, Request, status
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field

from app.core.logging import get_logger

logger = get_logger(__name__)


class ErrorResponse(BaseModel):
    """Standardized error response schema."""

    success: bool = False
    errorCode: str
    message: str
    details: list[str] = Field(default_factory=list)


class AppException(Exception):
    """Base application exception mapped to a structured HTTP error response."""

    def __init__(
        self,
        error_code: str,
        message: str,
        status_code: int = status.HTTP_500_INTERNAL_SERVER_ERROR,
        details: list[str] | None = None,
    ) -> None:
        super().__init__(message)
        self.error_code = error_code
        self.message = message
        self.status_code = status_code
        self.details = details or []


class UnauthorizedException(AppException):
    def __init__(self, message: str = "Missing or invalid internal authentication token") -> None:
        super().__init__(
            error_code="UNAUTHORIZED",
            message=message,
            status_code=status.HTTP_401_UNAUTHORIZED,
        )


class ForbiddenException(AppException):
    def __init__(self, message: str = "Access denied: invalid internal authentication token") -> None:
        super().__init__(
            error_code="FORBIDDEN",
            message=message,
            status_code=status.HTTP_403_FORBIDDEN,
        )


class NotFoundException(AppException):
    def __init__(self, error_code: str = "RESOURCE_NOT_FOUND", message: str = "Requested resource not found") -> None:
        super().__init__(
            error_code=error_code,
            message=message,
            status_code=status.HTTP_404_NOT_FOUND,
        )


class ValidationException(AppException):
    def __init__(
        self,
        error_code: str = "VALIDATION_ERROR",
        message: str = "Request validation failed",
        details: list[str] | None = None,
    ) -> None:
        super().__init__(
            error_code=error_code,
            message=message,
            status_code=status.HTTP_422_UNPROCESSABLE_ENTITY,
            details=details,
        )


class ServiceUnavailableException(AppException):
    def __init__(
        self,
        error_code: str = "SERVICE_UNAVAILABLE",
        message: str = "Required processing service is currently unavailable",
    ) -> None:
        super().__init__(
            error_code=error_code,
            message=message,
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
        )


def register_exception_handlers(app: FastAPI) -> None:
    """Register centralized exception handlers on the FastAPI application."""

    @app.exception_handler(AppException)
    async def app_exception_handler(_request: Request, exc: AppException) -> JSONResponse:
        logger.warning(
            "Application error handled",
            extra={"errorCode": exc.error_code, "statusCode": exc.status_code},
        )
        body = ErrorResponse(
            errorCode=exc.error_code,
            message=exc.message,
            details=exc.details,
        )
        return JSONResponse(status_code=exc.status_code, content=body.model_dump())

    @app.exception_handler(RequestValidationError)
    async def request_validation_handler(_request: Request, exc: RequestValidationError) -> JSONResponse:
        details = [
            f"{'.'.join(str(part) for part in err.get('loc', ()))}: {err.get('msg', 'invalid value')}"
            for err in exc.errors()
        ]
        logger.warning("Request validation error", extra={"errorCode": "REQUEST_VALIDATION_FAILED"})
        body = ErrorResponse(
            errorCode="REQUEST_VALIDATION_FAILED",
            message="Invalid request payload or parameters",
            details=details,
        )
        return JSONResponse(status_code=status.HTTP_422_UNPROCESSABLE_ENTITY, content=body.model_dump())

    @app.exception_handler(Exception)
    async def unhandled_exception_handler(_request: Request, exc: Exception) -> JSONResponse:
        logger.error(
            "Unhandled internal error",
            extra={"errorCode": "INTERNAL_SERVER_ERROR", "exceptionType": type(exc).__name__},
        )
        body = ErrorResponse(
            errorCode="INTERNAL_SERVER_ERROR",
            message="An unexpected internal error occurred",
            details=[],
        )
        return JSONResponse(status_code=status.HTTP_500_INTERNAL_SERVER_ERROR, content=body.model_dump())
