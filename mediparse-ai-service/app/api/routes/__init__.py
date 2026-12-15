from app.api.routes.extractions import router as extractions_router
from app.api.routes.health import internal_router as internal_health_router
from app.api.routes.health import router as health_router

__all__ = ["extractions_router", "health_router", "internal_health_router"]
