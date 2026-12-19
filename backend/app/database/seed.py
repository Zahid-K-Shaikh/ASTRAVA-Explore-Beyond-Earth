"""Idempotent database seeding for celestial catalog, planets, and astronomy events."""

from __future__ import annotations

import logging

from sqlalchemy.orm import Session

from app.models import AstronomyEvent, CelestialObject, Planet
from app.services.astronomy_service import compute_upcoming_ephemeris_events
from app.services.planet_catalog import PLANET_RECORDS, SPECIAL_SOLAR_OBJECTS
from app.services.star_catalog import STAR_AND_DSO_CATALOG

logger = logging.getLogger(__name__)


def seed_catalog(db: Session) -> dict[str, int]:
    """Populate planets, Sun, Moon, bright stars, DSOs, constellations, satellites, and events."""
    inserted_objects = 0
    inserted_planets = 0
    inserted_events = 0

    for p in PLANET_RECORDS:
        obj = db.get(CelestialObject, p["id"])
        if obj is None:
            obj = CelestialObject(
                id=p["id"],
                name=p["name"],
                catalog_designation=f"Planet #{p['order_from_sun']}",
                category="planet",
                sub_type=p["sub_type"],
                description=p["description"],
                distance_label=p["distance_label"],
                diameter_km=p["diameter_km"],
                mass_label=p["mass_kg_label"],
                temperature_label=p["temperature_label"],
                orbital_period_label=f"{p['orbital_period_days']:,.1f} days",
                discovery_info=p["discovery_info"],
                facts_json=p["facts"],
                source="NASA Planetary Fact Sheet",
                popularity_score=95 if p["id"] in {"saturn", "jupiter", "mars", "earth"} else 85,
            )
            db.add(obj)
            db.flush()
            inserted_objects += 1

        planet = db.get(Planet, p["id"])
        if planet is None:
            planet = Planet(
                id=p["id"],
                object_id=p["id"],
                order_from_sun=p["order_from_sun"],
                planet_type=p["planet_type"],
                semi_major_axis_au=p["semi_major_axis_au"],
                distance_from_sun_km=p["distance_from_sun_km"],
                equatorial_radius_km=p["equatorial_radius_km"],
                mass_kg_label=p["mass_kg_label"],
                gravity_m_s2=p["gravity_m_s2"],
                orbital_period_days=p["orbital_period_days"],
                rotation_period_hours=p["rotation_period_hours"],
                mean_temperature_c=p["mean_temperature_c"],
                axial_tilt_deg=p["axial_tilt_deg"],
                eccentricity=p["eccentricity"],
                confirmed_moons=p["confirmed_moons"],
                atmosphere_summary=p["atmosphere_summary"],
                color_hex=p["color_hex"],
                has_rings=p["has_rings"],
            )
            db.add(planet)
            inserted_planets += 1

    for special in [*SPECIAL_SOLAR_OBJECTS, *STAR_AND_DSO_CATALOG]:
        if db.get(CelestialObject, special["id"]) is None:
            db.add(
                CelestialObject(
                    id=special["id"],
                    name=special["name"],
                    catalog_designation=special.get("catalog_designation"),
                    category=special["category"],
                    sub_type=special.get("sub_type"),
                    description=special["description"],
                    constellation=special.get("constellation"),
                    ra_hours=special.get("ra_hours"),
                    dec_degrees=special.get("dec_degrees"),
                    magnitude=special.get("magnitude"),
                    distance_label=special.get("distance_label"),
                    distance_light_years=special.get("distance_light_years"),
                    diameter_km=special.get("diameter_km"),
                    mass_label=special.get("mass_label"),
                    temperature_label=special.get("temperature_label"),
                    orbital_period_label=special.get("orbital_period_label"),
                    discovery_info=special.get("discovery_info"),
                    facts_json=special.get("facts", []),
                    source="Hipparcos / SIMBAD / NASA Reference Catalog",
                    popularity_score=special.get("popularity_score", 70),
                )
            )
            inserted_objects += 1

    db.flush()

    for ev in compute_upcoming_ephemeris_events():
        if db.get(AstronomyEvent, ev["id"]) is None:
            db.add(AstronomyEvent(**ev))
            inserted_events += 1

    db.commit()
    logger.info(
        "Catalog seed complete: +%d objects, +%d planets, +%d events",
        inserted_objects,
        inserted_planets,
        inserted_events,
    )
    return {
        "objects_added": inserted_objects,
        "planets_added": inserted_planets,
        "events_added": inserted_events,
    }
