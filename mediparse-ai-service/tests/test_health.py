import asyncio
import httpx
from main import app


def test_health_endpoint_returns_up():
    async def _call():
        transport = httpx.ASGITransport(app=app)
        async with httpx.AsyncClient(
            transport=transport, base_url="http://test", trust_env=False
        ) as client:
            return await client.get("/health")

    response = asyncio.run(_call())
    assert response.status_code == 200
    payload = response.json()
    assert payload["service"] == "mediparse-ai-service"
    assert payload["status"] == "UP"
