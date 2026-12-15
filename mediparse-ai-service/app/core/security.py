import hmac
from fastapi import Depends, Header

from app.core.config import Settings, get_settings
from app.core.exceptions import ForbiddenException, ServiceUnavailableException, UnauthorizedException


def verify_internal_token(
    x_internal_token: str | None = Header(default=None, alias="X-Internal-Token"),
    settings: Settings = Depends(get_settings),
) -> str:
    """Validate the X-Internal-Token header using constant-time comparison."""
    configured_token = settings.internal_api_token.strip()
    if not configured_token:
        raise ServiceUnavailableException(
            error_code="INTERNAL_AUTH_NOT_CONFIGURED",
            message="Internal API authentication token is not configured",
        )

    if not x_internal_token:
        raise UnauthorizedException("Missing X-Internal-Token header")

    if not hmac.compare_digest(x_internal_token.encode("utf-8"), configured_token.encode("utf-8")):
        raise ForbiddenException("Invalid X-Internal-Token")

    return x_internal_token
