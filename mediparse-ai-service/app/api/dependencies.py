from fastapi import Depends, Header

from app.core.config import Settings, get_settings
from app.core.security import verify_internal_token


def get_app_settings() -> Settings:
    """Dependency returning cached application settings."""
    return get_settings()


def verify_health_access(
    x_internal_token: str | None = Header(default=None, alias="X-Internal-Token"),
    settings: Settings = Depends(get_settings),
) -> None:
    """Enforce internal token on /health only when HEALTH_REQUIRE_AUTH is enabled."""
    if settings.health_require_auth:
        verify_internal_token(x_internal_token=x_internal_token, settings=settings)


__all__ = ["get_app_settings", "verify_health_access", "verify_internal_token"]
