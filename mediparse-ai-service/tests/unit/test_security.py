import pytest

from app.core.config import Settings
from app.core.exceptions import ForbiddenException, ServiceUnavailableException, UnauthorizedException
from app.core.security import verify_internal_token


def test_verify_internal_token_accepts_valid_token():
    settings = Settings(_env_file=None, internal_api_token="valid-token")
    result = verify_internal_token(x_internal_token="valid-token", settings=settings)
    assert result == "valid-token"


def test_verify_internal_token_rejects_missing_token():
    settings = Settings(_env_file=None, internal_api_token="valid-token")
    with pytest.raises(UnauthorizedException) as exc_info:
        verify_internal_token(x_internal_token=None, settings=settings)
    assert exc_info.value.status_code == 401
    assert exc_info.value.error_code == "UNAUTHORIZED"


def test_verify_internal_token_rejects_invalid_token():
    settings = Settings(_env_file=None, internal_api_token="valid-token")
    with pytest.raises(ForbiddenException) as exc_info:
        verify_internal_token(x_internal_token="wrong-token", settings=settings)
    assert exc_info.value.status_code == 403
    assert exc_info.value.error_code == "FORBIDDEN"


def test_verify_internal_token_rejects_when_unconfigured():
    settings = Settings(_env_file=None, internal_api_token="   ")
    with pytest.raises(ServiceUnavailableException) as exc_info:
        verify_internal_token(x_internal_token="any-token", settings=settings)
    assert exc_info.value.status_code == 503
