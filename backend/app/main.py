"""FastAPI application entry point for ASTRAVA backend."""

from __future__ import annotations

import logging
import uuid
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from sqlalchemy import text

from app.api import ai_assistant, astronomy, auth, favorites, planets, satellites, stars, users
from app.core.config import get_settings
from app.core.errors import register_exception_handlers
from app.core.logging_config import configure_logging
from app.core.rate_limit import RateLimitMiddleware
from app.database.base import Base
from app.database.connection import SessionLocal, engine
from app.database.seed import seed_catalog

logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(_app: FastAPI):
    settings = get_settings()
    configure_logging(settings.debug)
    logger.info("Starting %s v%s (env=%s)", settings.app_name, settings.app_version, settings.environment)
    try:
        # Ensure tables exist in SQLite dev setups; production uses Alembic migrations
        if settings.database_url.startswith("sqlite"):
            Base.metadata.create_all(bind=engine)
        with SessionLocal() as db:
            seed_catalog(db)
    except Exception:
        logger.exception("Database initialization or seeding failed during startup")
    yield
    logger.info("Shutting down %s", settings.app_name)


def create_app() -> FastAPI:
    settings = get_settings()
    app = FastAPI(
        title=settings.app_name,
        version=settings.app_version,
        description=(
            "ASTRAVA — Explore Beyond Earth. Production REST API providing real astronomical "
            "ephemeris calculations, Hipparcos/Messier catalogs, satellite TLE tracking, "
            "JWT authentication, favorites sync, and grounded AI Space Assistant."
        ),
        lifespan=lifespan,
    )

    @app.middleware("http")
    async def attach_request_id(request: Request, call_next):
        request_id = request.headers.get("X-Request-ID") or str(uuid.uuid4())
        request.state.request_id = request_id
        response = await call_next(request)
        response.headers["X-Request-ID"] = request_id
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
        return response

    app.add_middleware(RateLimitMiddleware)
    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origin_list,
        allow_credentials=True,
        allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
        allow_headers=["Authorization", "Content-Type", "X-Request-ID"],
    )

    register_exception_handlers(app)

    @app.get("/health", tags=["System"])
    def health_check() -> dict:
        db_ok = True
        try:
            with engine.connect() as conn:
                conn.execute(text("SELECT 1"))
        except Exception:
            db_ok = False
        return {
            "status": "ok" if db_ok else "degraded",
            "service": settings.app_name,
            "version": settings.app_version,
            "database": "connected" if db_ok else "unavailable",
        }

    app.include_router(auth.router)
    app.include_router(users.router)
    app.include_router(astronomy.router)
    app.include_router(planets.router)
    app.include_router(stars.router)
    app.include_router(satellites.router)
    app.include_router(favorites.router)
    app.include_router(ai_assistant.router)

    return app


app = create_app()
