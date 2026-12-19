"""Initial ASTRAVA schema: all 10 core domain tables plus auth token tables.

Revision ID: 0001_initial_schema
Revises:
Create Date: 2026-12-19
"""
from __future__ import annotations

from collections.abc import Sequence

import sqlalchemy as sa
from alembic import op

revision: str = "0001_initial_schema"
down_revision: str | None = None
branch_labels: str | Sequence[str] | None = None
depends_on: str | Sequence[str] | None = None


def upgrade() -> None:
    op.create_table(
        "users",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("full_name", sa.String(120), nullable=False),
        sa.Column("email", sa.String(255), nullable=False),
        sa.Column("hashed_password", sa.String(255), nullable=False),
        sa.Column("avatar_url", sa.Text(), nullable=True),
        sa.Column("explorer_title", sa.String(80), nullable=False, server_default="Stargazer"),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("is_verified", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_users_email", "users", ["email"], unique=True)

    op.create_table(
        "user_preferences",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("night_vision_enabled", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("notifications_enabled", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("event_alerts_enabled", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("measurement_units", sa.String(20), nullable=False, server_default="metric"),
        sa.Column("language", sa.String(16), nullable=False, server_default="en"),
        sa.Column("ar_constellation_lines", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("ar_compass_hud", sa.Boolean(), nullable=False, server_default=sa.true()),
        sa.Column("share_approximate_location", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_user_preferences_user_id", "user_preferences", ["user_id"], unique=True)

    op.create_table(
        "refresh_tokens",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("token_hash", sa.String(64), nullable=False),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("revoked", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_refresh_tokens_token_hash", "refresh_tokens", ["token_hash"], unique=True)
    op.create_index("ix_refresh_tokens_user_id", "refresh_tokens", ["user_id"])
    op.create_index("ix_refresh_tokens_user_revoked", "refresh_tokens", ["user_id", "revoked"])

    op.create_table(
        "password_reset_tokens",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("token_hash", sa.String(64), nullable=False),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("used", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_password_reset_tokens_token_hash", "password_reset_tokens", ["token_hash"], unique=True)
    op.create_index("ix_password_reset_tokens_user_id", "password_reset_tokens", ["user_id"])

    op.create_table(
        "celestial_objects",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("name", sa.String(120), nullable=False),
        sa.Column("catalog_designation", sa.String(80), nullable=True),
        sa.Column("category", sa.String(32), nullable=False),
        sa.Column("sub_type", sa.String(80), nullable=True),
        sa.Column("description", sa.Text(), nullable=False),
        sa.Column("constellation", sa.String(64), nullable=True),
        sa.Column("ra_hours", sa.Float(), nullable=True),
        sa.Column("dec_degrees", sa.Float(), nullable=True),
        sa.Column("magnitude", sa.Float(), nullable=True),
        sa.Column("distance_label", sa.String(80), nullable=True),
        sa.Column("distance_light_years", sa.Float(), nullable=True),
        sa.Column("diameter_km", sa.Float(), nullable=True),
        sa.Column("mass_label", sa.String(80), nullable=True),
        sa.Column("temperature_label", sa.String(80), nullable=True),
        sa.Column("orbital_period_label", sa.String(80), nullable=True),
        sa.Column("discovery_info", sa.String(200), nullable=True),
        sa.Column("image_url", sa.Text(), nullable=True),
        sa.Column("facts_json", sa.JSON(), nullable=False),
        sa.Column("source", sa.String(100), nullable=False),
        sa.Column("popularity_score", sa.Integer(), nullable=False, server_default="50"),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_celestial_objects_name", "celestial_objects", ["name"])
    op.create_index("ix_celestial_objects_category", "celestial_objects", ["category"])
    op.create_index("ix_celestial_category_name", "celestial_objects", ["category", "name"])
    op.create_index("ix_celestial_constellation", "celestial_objects", ["constellation"])

    op.create_table(
        "planets",
        sa.Column("id", sa.String(32), primary_key=True),
        sa.Column("object_id", sa.String(64), sa.ForeignKey("celestial_objects.id", ondelete="CASCADE"), nullable=False, unique=True),
        sa.Column("order_from_sun", sa.Integer(), nullable=False, unique=True),
        sa.Column("planet_type", sa.String(40), nullable=False),
        sa.Column("semi_major_axis_au", sa.Float(), nullable=False),
        sa.Column("distance_from_sun_km", sa.Float(), nullable=False),
        sa.Column("equatorial_radius_km", sa.Float(), nullable=False),
        sa.Column("mass_kg_label", sa.String(64), nullable=False),
        sa.Column("gravity_m_s2", sa.Float(), nullable=False),
        sa.Column("orbital_period_days", sa.Float(), nullable=False),
        sa.Column("rotation_period_hours", sa.Float(), nullable=False),
        sa.Column("mean_temperature_c", sa.Float(), nullable=False),
        sa.Column("axial_tilt_deg", sa.Float(), nullable=False),
        sa.Column("eccentricity", sa.Float(), nullable=False),
        sa.Column("confirmed_moons", sa.Integer(), nullable=False),
        sa.Column("atmosphere_summary", sa.String(200), nullable=False),
        sa.Column("color_hex", sa.String(10), nullable=False),
        sa.Column("has_rings", sa.Boolean(), nullable=False, server_default=sa.false()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )

    op.create_table(
        "favorites",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("object_id", sa.String(64), sa.ForeignKey("celestial_objects.id", ondelete="CASCADE"), nullable=False),
        sa.Column("note", sa.String(280), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("user_id", "object_id", name="uq_favorites_user_object"),
    )
    op.create_index("ix_favorites_user_id", "favorites", ["user_id"])
    op.create_index("ix_favorites_object_id", "favorites", ["object_id"])
    op.create_index("ix_favorites_user_created", "favorites", ["user_id", "created_at"])

    op.create_table(
        "search_history",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("query", sa.String(120), nullable=False),
        sa.Column("category_filter", sa.String(32), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_search_history_user_id", "search_history", ["user_id"])
    op.create_index("ix_search_history_user_created", "search_history", ["user_id", "created_at"])

    op.create_table(
        "exploration_history",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=False),
        sa.Column("object_id", sa.String(64), sa.ForeignKey("celestial_objects.id", ondelete="CASCADE"), nullable=False),
        sa.Column("source_mode", sa.String(32), nullable=False, server_default="details"),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_exploration_history_user_id", "exploration_history", ["user_id"])
    op.create_index("ix_exploration_history_user_created", "exploration_history", ["user_id", "created_at"])

    op.create_table(
        "ai_chat_sessions",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("user_id", sa.String(36), sa.ForeignKey("users.id", ondelete="CASCADE"), nullable=True),
        sa.Column("title", sa.String(120), nullable=False),
        sa.Column("context_object_id", sa.String(64), sa.ForeignKey("celestial_objects.id", ondelete="SET NULL"), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_ai_chat_sessions_user_id", "ai_chat_sessions", ["user_id"])

    op.create_table(
        "ai_chat_messages",
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("session_id", sa.String(36), sa.ForeignKey("ai_chat_sessions.id", ondelete="CASCADE"), nullable=False),
        sa.Column("role", sa.String(16), nullable=False),
        sa.Column("content", sa.Text(), nullable=False),
        sa.Column("telemetry_badge", sa.String(80), nullable=True),
        sa.Column("metadata_json", sa.JSON(), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_ai_chat_messages_session_id", "ai_chat_messages", ["session_id"])
    op.create_index("ix_ai_messages_session_created", "ai_chat_messages", ["session_id", "created_at"])

    op.create_table(
        "astronomy_events",
        sa.Column("id", sa.String(64), primary_key=True),
        sa.Column("title", sa.String(140), nullable=False),
        sa.Column("event_type", sa.String(40), nullable=False),
        sa.Column("summary", sa.Text(), nullable=False),
        sa.Column("event_date", sa.DateTime(timezone=True), nullable=False),
        sa.Column("visibility_notes", sa.String(200), nullable=False),
        sa.Column("peak_metric", sa.String(80), nullable=True),
        sa.Column("related_object_id", sa.String(64), sa.ForeignKey("celestial_objects.id", ondelete="SET NULL"), nullable=True),
        sa.Column("source", sa.String(100), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index("ix_events_start_time", "astronomy_events", ["event_date"])


def downgrade() -> None:
    op.drop_table("astronomy_events")
    op.drop_table("ai_chat_messages")
    op.drop_table("ai_chat_sessions")
    op.drop_table("exploration_history")
    op.drop_table("search_history")
    op.drop_table("favorites")
    op.drop_table("planets")
    op.drop_table("celestial_objects")
    op.drop_table("password_reset_tokens")
    op.drop_table("refresh_tokens")
    op.drop_table("user_preferences")
    op.drop_table("users")
