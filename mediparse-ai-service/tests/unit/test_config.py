from app.core.config import Settings, get_settings


def test_settings_defaults():
    settings = Settings(_env_file=None)
    assert settings.app_name == "MediParse AI Service"
    assert settings.port == 8000
    assert settings.llm_provider == "gemini"
    assert settings.ocr_provider == "paddleocr"
    assert settings.max_upload_size_bytes == 20 * 1024 * 1024
    assert settings.docs_enabled is True


def test_settings_supports_spring_boot_internal_key_alias(monkeypatch):
    monkeypatch.delenv("INTERNAL_API_TOKEN", raising=False)
    monkeypatch.setenv("AI_SERVICE_INTERNAL_KEY", "spring-shared-secret")

    settings = get_settings()
    assert settings.internal_api_token == "spring-shared-secret"


def test_settings_prefers_internal_api_token(monkeypatch):
    monkeypatch.setenv("INTERNAL_API_TOKEN", "primary-internal-token")
    monkeypatch.setenv("AI_SERVICE_INTERNAL_KEY", "fallback-token")

    settings = get_settings()
    assert settings.internal_api_token == "primary-internal-token"


def test_settings_hides_secrets_in_repr(monkeypatch):
    monkeypatch.setenv("INTERNAL_API_TOKEN", "super-secret-token")
    monkeypatch.setenv("GEMINI_API_KEY", "super-secret-gemini-key")

    settings = get_settings()
    rendered = repr(settings)
    assert "super-secret-token" not in rendered
    assert "super-secret-gemini-key" not in rendered


def test_docs_disabled_in_production(monkeypatch):
    monkeypatch.setenv("APP_ENV", "production")

    settings = get_settings()
    assert settings.is_development is False
    assert settings.docs_enabled is False
