"""Celestial objects, planets, and astronomy events ORM models."""

from __future__ import annotations

import uuid
from datetime import datetime

from sqlalchemy import JSON, DateTime, Float, ForeignKey, Index, Integer, String, Text
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database.base import Base, TimestampMixin


def _uuid_str() -> str:
    return str(uuid.uuid4())


class CelestialObject(Base, TimestampMixin):
    __tablename__ = "celestial_objects"
    __table_args__ = (
        Index("ix_celestial_category_name", "category", "name"),
        Index("ix_celestial_constellation", "constellation"),
    )

    id: Mapped[str] = mapped_column(String(64), primary_key=True)  # e.g., "jupiter", "sirius", "m31"
    name: Mapped[str] = mapped_column(String(120), index=True, nullable=False)
    catalog_designation: Mapped[str | None] = mapped_column(String(80), nullable=True)
    category: Mapped[str] = mapped_column(String(32), index=True, nullable=False)  # planet, star, galaxy, nebula, constellation, satellite
    sub_type: Mapped[str | None] = mapped_column(String(80), nullable=True)
    description: Mapped[str] = mapped_column(Text, nullable=False)
    constellation: Mapped[str | None] = mapped_column(String(64), nullable=True)

    # J2000 equatorial coordinates for fixed catalog objects (null for moving bodies)
    ra_hours: Mapped[float | None] = mapped_column(Float, nullable=True)
    dec_degrees: Mapped[float | None] = mapped_column(Float, nullable=True)

    # Scientific properties (nullable when not applicable — never invented)
    magnitude: Mapped[float | None] = mapped_column(Float, nullable=True)
    distance_label: Mapped[str | None] = mapped_column(String(80), nullable=True)
    distance_light_years: Mapped[float | None] = mapped_column(Float, nullable=True)
    diameter_km: Mapped[float | None] = mapped_column(Float, nullable=True)
    mass_label: Mapped[str | None] = mapped_column(String(80), nullable=True)
    temperature_label: Mapped[str | None] = mapped_column(String(80), nullable=True)
    orbital_period_label: Mapped[str | None] = mapped_column(String(80), nullable=True)
    discovery_info: Mapped[str | None] = mapped_column(String(200), nullable=True)
    image_url: Mapped[str | None] = mapped_column(Text, nullable=True)
    facts_json: Mapped[list[str]] = mapped_column(JSON, default=list, nullable=False)
    source: Mapped[str] = mapped_column(String(100), default="ASTRAVA Curated Catalog", nullable=False)
    popularity_score: Mapped[int] = mapped_column(Integer, default=50, nullable=False)

    planet_detail: Mapped[Planet | None] = relationship(
        back_populates="celestial_object",
        uselist=False,
        cascade="all, delete-orphan",
    )


class Planet(Base, TimestampMixin):
    __tablename__ = "planets"

    id: Mapped[str] = mapped_column(String(32), primary_key=True)  # mercury..neptune
    object_id: Mapped[str] = mapped_column(
        String(64),
        ForeignKey("celestial_objects.id", ondelete="CASCADE"),
        unique=True,
        nullable=False,
    )
    order_from_sun: Mapped[int] = mapped_column(Integer, unique=True, nullable=False)
    planet_type: Mapped[str] = mapped_column(String(40), nullable=False)
    semi_major_axis_au: Mapped[float] = mapped_column(Float, nullable=False)
    distance_from_sun_km: Mapped[float] = mapped_column(Float, nullable=False)
    equatorial_radius_km: Mapped[float] = mapped_column(Float, nullable=False)
    mass_kg_label: Mapped[str] = mapped_column(String(64), nullable=False)
    gravity_m_s2: Mapped[float] = mapped_column(Float, nullable=False)
    orbital_period_days: Mapped[float] = mapped_column(Float, nullable=False)
    rotation_period_hours: Mapped[float] = mapped_column(Float, nullable=False)
    mean_temperature_c: Mapped[float] = mapped_column(Float, nullable=False)
    axial_tilt_deg: Mapped[float] = mapped_column(Float, nullable=False)
    eccentricity: Mapped[float] = mapped_column(Float, nullable=False)
    confirmed_moons: Mapped[int] = mapped_column(Integer, nullable=False)
    atmosphere_summary: Mapped[str] = mapped_column(String(200), nullable=False)
    color_hex: Mapped[str] = mapped_column(String(10), nullable=False)
    has_rings: Mapped[bool] = mapped_column(default=False, nullable=False)

    celestial_object: Mapped[CelestialObject] = relationship(back_populates="planet_detail")


class AstronomyEvent(Base, TimestampMixin):
    __tablename__ = "astronomy_events"
    __table_args__ = (Index("ix_events_start_time", "event_date"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid_str)
    title: Mapped[str] = mapped_column(String(140), nullable=False)
    event_type: Mapped[str] = mapped_column(String(40), nullable=False)  # meteor_shower, opposition, eclipse, conjunction
    summary: Mapped[str] = mapped_column(Text, nullable=False)
    event_date: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    visibility_notes: Mapped[str] = mapped_column(String(200), nullable=False)
    peak_metric: Mapped[str | None] = mapped_column(String(80), nullable=True)
    related_object_id: Mapped[str | None] = mapped_column(
        String(64),
        ForeignKey("celestial_objects.id", ondelete="SET NULL"),
        nullable=True,
    )
    source: Mapped[str] = mapped_column(String(100), default="ASTRAVA Ephemeris Calendar", nullable=False)
