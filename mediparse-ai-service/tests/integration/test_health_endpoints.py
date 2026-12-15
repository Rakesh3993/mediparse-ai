import asyncio

from app.core.config import get_settings
from app.main import create_app
from tests.conftest import request_app


def test_public_health_endpoint(test_app):
    response = asyncio.run(request_app(test_app, "GET", "/health"))
    assert response.status_code == 200
    assert "X-Request-ID" in response.headers

    payload = response.json()
    assert payload["service"] == "mediparse-ai-service"
    assert payload["status"] == "UP"
    assert "components" in payload
    assert payload["components"]["fastapi"]["status"] == "UP"
    assert payload["components"]["jobProcessor"]["status"] == "UP"


def test_internal_health_requires_token(test_app):
    response = asyncio.run(request_app(test_app, "GET", "/internal/v1/health"))
    assert response.status_code == 401
    payload = response.json()
    assert payload == {
        "success": False,
        "errorCode": "UNAUTHORIZED",
        "message": "Missing X-Internal-Token header",
        "details": [],
    }


def test_internal_health_rejects_invalid_token(test_app):
    response = asyncio.run(
        request_app(
            test_app,
            "GET",
            "/internal/v1/health",
            headers={"X-Internal-Token": "invalid-secret"},
        )
    )
    assert response.status_code == 403
    payload = response.json()
    assert payload["success"] is False
    assert payload["errorCode"] == "FORBIDDEN"


def test_internal_health_succeeds_with_valid_token(monkeypatch):
    monkeypatch.setenv("INTERNAL_API_TOKEN", "test-internal-secret")
    get_settings.cache_clear()
    app = create_app()

    response = asyncio.run(
        request_app(
            app,
            "GET",
            "/internal/v1/health",
            headers={"X-Internal-Token": "test-internal-secret"},
        )
    )
    assert response.status_code == 200
    payload = response.json()
    assert payload["service"] == "mediparse-ai-service"
    assert payload["status"] == "UP"
    assert "ocr" in payload["components"]
    assert "llm" in payload["components"]
    assert "test-internal-secret" not in response.text
