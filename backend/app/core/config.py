"""Centralized environment-driven configuration for ASTRAVA backend."""

from __future__ import annotations

import secrets
from functools import lru_cache

from pydantic import Field, field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Application settings loaded from environment variables and optional .env file."""

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    app_name: str = "ASTRAVA API"
    app_version: str = "2.4.0"
    environment: str = "development"
    debug: bool = False

    # Database: PostgreSQL in production; sqlite supported cleanly for local/dev fallback
    database_url: str = "sqlite:///./astrava_dev.db"

    # Security
    jwt_secret_key: str = Field(default_factory=lambda: secrets.token_urlsafe(48))
    jwt_algorithm: str = "HS256"
    access_token_expire_minutes: int = 30
    refresh_token_expire_days: int = 14
    password_reset_expire_minutes: int = 30

    # CORS
    cors_origins: str = "http://localhost:3000,http://10.0.2.2:8000"

    # Rate limiting
    rate_limit_per_minute: int = 120
    auth_rate_limit_per_minute: int = 20

    # External astronomy APIs
    nasa_api_key: str = "DEMO_KEY"
    nasa_api_base_url: str = "https://api.nasa.gov"
    nasa_image_api_url: str = "https://images-api.nasa.gov"
    jpl_horizons_url: str = "https://ssd.jpl.nasa.gov/api/horizons.api"
    celestrak_tle_url: str = "https://celestrak.org/NORAD/elements/gp.php"

    # Modular AI service (keys remain strictly server-side)
    ai_provider: str = "disabled"  # "openai", "gemini", or "disabled"
    ai_api_key: str = ""
    ai_model: str = "gpt-4o-mini"
    ai_api_base_url: str = "https://api.openai.com/v1"
    ai_timeout_seconds: float = 20.0

    # Cache TTLs (seconds)
    nasa_cache_ttl_seconds: int = 3600
    horizons_cache_ttl_seconds: int = 900
    satellite_cache_ttl_seconds: int = 1800

    @field_validator("ai_provider")
    @classmethod
    def validate_ai_provider(cls, value: str) -> str:
        normalized = value.strip().lower()
        if normalized not in {"disabled", "openai", "gemini"}:
            raise ValueError("AI_PROVIDER must be one of: disabled, openai, gemini")
        return normalized

    @property
    def cors_origin_list(self) -> list[str]:
        return [origin.strip() for origin in self.cors_origins.split(",") if origin.strip()]

    @property
    def is_production(self) -> bool:
        return self.environment.strip().lower() == "production"


@lru_cache
def get_settings() -> Settings:
    return Settings()
