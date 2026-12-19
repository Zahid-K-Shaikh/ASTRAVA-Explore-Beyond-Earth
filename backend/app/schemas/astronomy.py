"""Pydantic schemas for celestial catalog, planets, and astronomy events."""

from __future__ import annotations

from datetime import datetime
from typing import Any

from pydantic import BaseModel, Field


class CelestialObjectDetail(BaseModel):
    id: str
    name: str
    catalog_designation: str | None = None
    category: str
    sub_type: str | None = None
    description: str
    constellation: str | None = None
    ra_hours: float | None = None
    dec_degrees: float | None = None
    magnitude: float | None = None
    distance_label: str | None = None
    distance_light_years: float | None = None
    diameter_km: float | None = None
    mass_label: str | None = None
    temperature_label: str | None = None
    orbital_period_label: str | None = None
    discovery_info: str | None = None
    image_url: str | None = None
    facts_json: list[str] = Field(default_factory=list)
    source: str
    popularity_score: int = 50

    model_config = {"from_attributes": True}


class PlanetDetail(BaseModel):
    id: str
    order_from_sun: int
    name: str
    planet_type: str
    sub_type: str | None = None
    description: str
    semi_major_axis_au: float
    distance_from_sun_km: float
    equatorial_radius_km: float
    diameter_km: float | None = None
    mass_kg_label: str
    gravity_m_s2: float
    orbital_period_days: float
    rotation_period_hours: float
    mean_temperature_c: float
    axial_tilt_deg: float
    eccentricity: float
    confirmed_moons: int
    atmosphere_summary: str
    color_hex: str
    has_rings: bool
    discovery_info: str | None = None
    facts: list[str] = Field(default_factory=list)
    source: str = "NASA Planetary Fact Sheet"


class AstronomyEventItem(BaseModel):
    id: str
    title: str
    event_type: str
    summary: str
    event_date: datetime
    visibility_notes: str
    peak_metric: str | None = None
    related_object_id: str | None = None
    source: str

    model_config = {"from_attributes": True}


class PaginatedObjectsResponse(BaseModel):
    total: int
    limit: int
    offset: int
    items: list[CelestialObjectDetail]


class SkySnapshotResponse(BaseModel):
    observer: dict[str, float]
    timestamp_utc: str
    source: str
    sunrise_utc: str | None = None
    sunset_utc: str | None = None
    moon_phase_deg: float | None = None
    total_objects: int
    visible_count: int
    objects: list[dict[str, Any]]
    constellation_lines: list[dict[str, Any]]
