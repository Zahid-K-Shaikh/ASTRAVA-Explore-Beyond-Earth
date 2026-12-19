"""Favorites, search history, exploration history, and AI chat ORM models."""

from __future__ import annotations

import uuid

from sqlalchemy import JSON, ForeignKey, Index, String, Text, UniqueConstraint
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database.base import Base, TimestampMixin


def _uuid_str() -> str:
    return str(uuid.uuid4())


class Favorite(Base, TimestampMixin):
    __tablename__ = "favorites"
    __table_args__ = (
        UniqueConstraint("user_id", "object_id", name="uq_favorites_user_object"),
        Index("ix_favorites_user_created", "user_id", "created_at"),
    )

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid_str)
    user_id: Mapped[str] = mapped_column(
        String(36),
        ForeignKey("users.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    object_id: Mapped[str] = mapped_column(
        String(64),
        ForeignKey("celestial_objects.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    note: Mapped[str | None] = mapped_column(String(280), nullable=True)

    user: Mapped[User] = relationship(back_populates="favorites")  # noqa: F821
    celestial_object: Mapped[CelestialObject] = relationship()  # noqa: F821


class SearchHistory(Base, TimestampMixin):
    __tablename__ = "search_history"
    __table_args__ = (Index("ix_search_history_user_created", "user_id", "created_at"),)

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid_str)
    user_id: Mapped[str] = mapped_column(
        String(36),
        ForeignKey("users.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    query: Mapped[str] = mapped_column(String(120), nullable=False)
    category_filter: Mapped[str | None] = mapped_column(String(32), nullable=True)

    user: Mapped[User] = relationship(back_populates="search_history")  # noqa: F821


class ExplorationHistory(Base, TimestampMixin):
    __tablename__ = "exploration_history"
    __table_args__ = (Index("ix_exploration_history_user_created", "user_id", "created_at"),)

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid_str)
    user_id: Mapped[str] = mapped_column(
        String(36),
        ForeignKey("users.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    object_id: Mapped[str] = mapped_column(
        String(64),
        ForeignKey("celestial_objects.id", ondelete="CASCADE"),
        nullable=False,
    )
    source_mode: Mapped[str] = mapped_column(String(32), default="details", nullable=False)  # ar, 3d, search, details

    user: Mapped[User] = relationship(back_populates="exploration_history")  # noqa: F821
    celestial_object: Mapped[CelestialObject] = relationship()  # noqa: F821


class AIChatSession(Base, TimestampMixin):
    __tablename__ = "ai_chat_sessions"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid_str)
    user_id: Mapped[str | None] = mapped_column(
        String(36),
        ForeignKey("users.id", ondelete="CASCADE"),
        index=True,
        nullable=True,
    )
    title: Mapped[str] = mapped_column(String(120), default="Cosmic Conversation", nullable=False)
    context_object_id: Mapped[str | None] = mapped_column(
        String(64),
        ForeignKey("celestial_objects.id", ondelete="SET NULL"),
        nullable=True,
    )

    user: Mapped[User | None] = relationship(back_populates="chat_sessions")  # noqa: F821
    messages: Mapped[list[AIChatMessage]] = relationship(
        back_populates="session",
        cascade="all, delete-orphan",
        order_by="AIChatMessage.created_at",
    )


class AIChatMessage(Base, TimestampMixin):
    __tablename__ = "ai_chat_messages"
    __table_args__ = (Index("ix_ai_messages_session_created", "session_id", "created_at"),)

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uuid_str)
    session_id: Mapped[str] = mapped_column(
        String(36),
        ForeignKey("ai_chat_sessions.id", ondelete="CASCADE"),
        index=True,
        nullable=False,
    )
    role: Mapped[str] = mapped_column(String(16), nullable=False)  # user, assistant, system
    content: Mapped[str] = mapped_column(Text, nullable=False)
    telemetry_badge: Mapped[str | None] = mapped_column(String(80), nullable=True)
    metadata_json: Mapped[dict | None] = mapped_column(JSON, nullable=True)

    session: Mapped[AIChatSession] = relationship(back_populates="messages")
