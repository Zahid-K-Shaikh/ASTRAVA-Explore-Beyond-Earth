"""Export all ORM models so Alembic and SQLAlchemy metadata discover them."""

from app.models.astronomy import AstronomyEvent, CelestialObject, Planet
from app.models.engagement import (
    AIChatMessage,
    AIChatSession,
    ExplorationHistory,
    Favorite,
    SearchHistory,
)
from app.models.user import PasswordResetToken, RefreshToken, User, UserPreference

__all__ = [
    "AIChatMessage",
    "AIChatSession",
    "AstronomyEvent",
    "CelestialObject",
    "ExplorationHistory",
    "Favorite",
    "PasswordResetToken",
    "Planet",
    "RefreshToken",
    "SearchHistory",
    "User",
    "UserPreference",
]
