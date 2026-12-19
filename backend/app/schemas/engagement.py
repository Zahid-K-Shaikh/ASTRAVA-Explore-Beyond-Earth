"""Pydantic schemas for user preferences, favorites, history, and AI chat."""

from __future__ import annotations

from datetime import datetime
from typing import Any

from pydantic import BaseModel, Field


class UserPreferencesSchema(BaseModel):
    night_vision_enabled: bool = True
    notifications_enabled: bool = True
    event_alerts_enabled: bool = True
    measurement_units: str = "metric"
    language: str = "en"
    ar_constellation_lines: bool = True
    ar_compass_hud: bool = True
    share_approximate_location: bool = False

    model_config = {"from_attributes": True}


class UpdateProfileRequest(BaseModel):
    full_name: str | None = Field(default=None, min_length=2, max_length=120)
    explorer_title: str | None = Field(default=None, min_length=2, max_length=80)


class FavoriteCreateRequest(BaseModel):
    object_id: str = Field(min_length=1, max_length=64)
    note: str | None = Field(default=None, max_length=280)


class CelestialObjectBrief(BaseModel):
    id: str
    name: str
    catalog_designation: str | None = None
    category: str
    sub_type: str | None = None
    constellation: str | None = None
    distance_label: str | None = None
    magnitude: float | None = None
    image_url: str | None = None

    model_config = {"from_attributes": True}


class FavoriteItem(BaseModel):
    id: str
    object_id: str
    note: str | None = None
    created_at: datetime
    celestial_object: CelestialObjectBrief

    model_config = {"from_attributes": True}


class ExplorationLogRequest(BaseModel):
    object_id: str = Field(min_length=1, max_length=64)
    source_mode: str = Field(default="details", pattern="^(ar|3d|search|details|solar)$")


class ExplorationHistoryItem(BaseModel):
    id: str
    object_id: str
    source_mode: str
    created_at: datetime
    celestial_object: CelestialObjectBrief

    model_config = {"from_attributes": True}


class AIChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=1000)
    session_id: str | None = None
    context_object_id: str | None = None
    latitude: float | None = Field(default=None, ge=-90.0, le=90.0)
    longitude: float | None = Field(default=None, ge=-180.0, le=180.0)


class AIChatMessageItem(BaseModel):
    id: str
    session_id: str
    role: str
    content: str
    telemetry_badge: str | None = None
    metadata_json: dict[str, Any] | None = None
    created_at: datetime

    model_config = {"from_attributes": True}


class AIChatResponse(BaseModel):
    session_id: str
    reply: str
    telemetry_badge: str | None = None
    provider: str
    created_at: datetime
    metadata: dict[str, Any] = Field(default_factory=dict)
