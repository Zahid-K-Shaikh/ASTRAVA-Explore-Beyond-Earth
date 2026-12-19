"""Planet catalog API endpoints."""

from __future__ import annotations

from fastapi import APIRouter, Depends, status
from sqlalchemy import select
from sqlalchemy.orm import Session, joinedload

from app.core.errors import AppError
from app.database.connection import get_db
from app.models import Planet
from app.schemas.astronomy import PlanetDetail

router = APIRouter(prefix="/api/planets", tags=["Planets"])


def _to_schema(p: Planet) -> PlanetDetail:
    obj = p.celestial_object
    return PlanetDetail(
        id=p.id,
        order_from_sun=p.order_from_sun,
        name=obj.name,
        planet_type=p.planet_type,
        sub_type=obj.sub_type,
        description=obj.description,
        semi_major_axis_au=p.semi_major_axis_au,
        distance_from_sun_km=p.distance_from_sun_km,
        equatorial_radius_km=p.equatorial_radius_km,
        diameter_km=obj.diameter_km,
        mass_kg_label=p.mass_kg_label,
        gravity_m_s2=p.gravity_m_s2,
        orbital_period_days=p.orbital_period_days,
        rotation_period_hours=p.rotation_period_hours,
        mean_temperature_c=p.mean_temperature_c,
        axial_tilt_deg=p.axial_tilt_deg,
        eccentricity=p.eccentricity,
        confirmed_moons=p.confirmed_moons,
        atmosphere_summary=p.atmosphere_summary,
        color_hex=p.color_hex,
        has_rings=p.has_rings,
        discovery_info=obj.discovery_info,
        facts=list(obj.facts_json or []),
        source=obj.source,
    )


@router.get("", response_model=list[PlanetDetail])
def list_planets(db: Session = Depends(get_db)) -> list[PlanetDetail]:
    planets = db.scalars(
        select(Planet)
        .options(joinedload(Planet.celestial_object))
        .order_by(Planet.order_from_sun.asc())
    ).all()
    return [_to_schema(p) for p in planets]


@router.get("/{planet_id}", response_model=PlanetDetail)
def get_planet(planet_id: str, db: Session = Depends(get_db)) -> PlanetDetail:
    planet = db.scalar(
        select(Planet)
        .options(joinedload(Planet.celestial_object))
        .where(Planet.id == planet_id.strip().lower())
    )
    if planet is None:
        raise AppError(
            code="PLANET_NOT_FOUND",
            message=f"Planet '{planet_id}' was not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    return _to_schema(planet)
