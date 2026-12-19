"""Real astronomical ephemeris and coordinate engine powered by Astronomy Engine.

Computes genuine topocentric equatorial (RA/Dec) and horizontal (Alt/Az) coordinates,
planetary distances, sunrise/sunset, rise/set windows, and visibility classification.
No fabricated sky coordinates are ever emitted.
"""

from __future__ import annotations

from datetime import UTC, datetime, timedelta
from typing import Any

import astronomy

from app.services.planet_catalog import PLANET_RECORDS
from app.services.star_catalog import CONSTELLATION_LINES, STAR_AND_DSO_CATALOG

AU_TO_KM = 149_597_870.7

BODY_MAP = {
    "sun": astronomy.Body.Sun,
    "moon": astronomy.Body.Moon,
    "mercury": astronomy.Body.Mercury,
    "venus": astronomy.Body.Venus,
    "mars": astronomy.Body.Mars,
    "jupiter": astronomy.Body.Jupiter,
    "saturn": astronomy.Body.Saturn,
    "uranus": astronomy.Body.Uranus,
    "neptune": astronomy.Body.Neptune,
}

CONSTELLATION_NAMES = {
    "Ori": "Orion",
    "Tau": "Taurus",
    "Gem": "Gemini",
    "Cnc": "Cancer",
    "Leo": "Leo",
    "Vir": "Virgo",
    "Lib": "Libra",
    "Sco": "Scorpius",
    "Sgr": "Sagittarius",
    "Cap": "Capricornus",
    "Aqr": "Aquarius",
    "Psc": "Pisces",
    "Ari": "Aries",
    "Cas": "Cassiopeia",
    "Cet": "Cetus",
    "Peg": "Pegasus",
    "And": "Andromeda",
    "Per": "Perseus",
    "Aur": "Auriga",
    "CMa": "Canis Major",
    "CMi": "Canis Minor",
    "Lyr": "Lyra",
    "Cyg": "Cygnus",
    "Aql": "Aquila",
    "Boo": "Boötes",
    "UMa": "Ursa Major",
    "UMi": "Ursa Minor",
    "Oph": "Ophiuchus",
    "Hya": "Hydra",
    "Eri": "Eridanus",
    "Car": "Carina",
    "Cen": "Centaurus",
    "Cru": "Crux",
    "PsA": "Piscis Austrinus",
}


def azimuth_to_compass(azimuth_deg: float) -> str:
    directions = ["N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"]
    idx = round((azimuth_deg % 360.0) / 22.5) % 16
    return directions[idx]


def _make_time(dt: datetime | None) -> astronomy.Time:
    if dt is None:
        dt = datetime.now(UTC)
    elif dt.tzinfo is None:
        dt = dt.replace(tzinfo=UTC)
    else:
        dt = dt.astimezone(UTC)
    return astronomy.Time.Make(dt.year, dt.month, dt.day, dt.hour, dt.minute, dt.second + dt.microsecond / 1e6)


def _visibility_label(altitude_deg: float, category: str) -> str:
    if altitude_deg < 0:
        return "Below horizon"
    if altitude_deg < 10:
        return "Low on horizon"
    if altitude_deg < 30:
        return "Visible"
    if category == "planet":
        return "Prime viewing"
    return "High overhead"


def _compute_solar_body_position(
    body_id: str,
    body: astronomy.Body,
    obs_time: astronomy.Time,
    observer: astronomy.Observer,
) -> dict[str, Any]:
    eq = astronomy.Equator(body, obs_time, observer, ofdate=True, aberration=True)
    hor = astronomy.Horizon(obs_time, observer, eq.ra, eq.dec, astronomy.Refraction.Normal)
    distance_km = eq.dist * AU_TO_KM

    constellation_name: str | None = None
    try:
        const_info = astronomy.Constellation(eq.ra, eq.dec)
        constellation_name = CONSTELLATION_NAMES.get(const_info.symbol, const_info.name)
    except Exception:
        constellation_name = None

    magnitude: float | None = None
    try:
        if body_id != "earth":
            illum = astronomy.Illumination(body, obs_time)
            magnitude = round(float(illum.mag), 2)
    except Exception:
        magnitude = None

    def _to_utc_dt(t: astronomy.Time) -> datetime:
        d = t.Utc()
        return d.replace(tzinfo=UTC) if d.tzinfo is None else d.astimezone(UTC)

    rise_iso: str | None = None
    set_iso: str | None = None
    try:
        rise = astronomy.SearchRiseSet(body, observer, astronomy.Direction.Rise, obs_time, limitDays=1.0)
        if rise is not None:
            rise_iso = _to_utc_dt(rise).isoformat()
    except Exception:
        rise_iso = None
    try:
        setting = astronomy.SearchRiseSet(body, observer, astronomy.Direction.Set, obs_time, limitDays=1.0)
        if setting is not None:
            set_iso = _to_utc_dt(setting).isoformat()
    except Exception:
        set_iso = None

    return {
        "ra_hours": round(float(eq.ra), 4),
        "dec_degrees": round(float(eq.dec), 4),
        "altitude_deg": round(float(hor.altitude), 2),
        "azimuth_deg": round(float(hor.azimuth), 2),
        "compass_direction": azimuth_to_compass(float(hor.azimuth)),
        "distance_au": round(float(eq.dist), 6),
        "distance_km": round(float(distance_km), 1),
        "magnitude": magnitude,
        "constellation": constellation_name,
        "is_visible": hor.altitude > 0.0,
        "visibility_label": _visibility_label(float(hor.altitude), "planet"),
        "next_rise_utc": rise_iso,
        "next_set_utc": set_iso,
    }


def compute_fixed_object_position(
    ra_hours: float,
    dec_degrees: float,
    obs_time: astronomy.Time,
    observer: astronomy.Observer,
    category: str,
) -> dict[str, Any]:
    hor = astronomy.Horizon(obs_time, observer, ra_hours, dec_degrees, astronomy.Refraction.Normal)
    return {
        "ra_hours": round(ra_hours, 4),
        "dec_degrees": round(dec_degrees, 4),
        "altitude_deg": round(float(hor.altitude), 2),
        "azimuth_deg": round(float(hor.azimuth), 2),
        "compass_direction": azimuth_to_compass(float(hor.azimuth)),
        "distance_au": None,
        "distance_km": None,
        "is_visible": hor.altitude > 0.0,
        "visibility_label": _visibility_label(float(hor.altitude), category),
    }


def compute_sun_times(lat: float, lon: float, dt: datetime | None = None) -> dict[str, str | None]:
    observer = astronomy.Observer(latitude=lat, longitude=lon, height=0.0)
    base_dt = (dt or datetime.now(UTC)).astimezone(UTC)
    start_of_day = datetime(base_dt.year, base_dt.month, base_dt.day, 0, 0, 0, tzinfo=UTC)
    obs_time = _make_time(start_of_day)
    sunrise_utc: str | None = None
    sunset_utc: str | None = None
    try:
        sr = astronomy.SearchRiseSet(astronomy.Body.Sun, observer, astronomy.Direction.Rise, obs_time, limitDays=1.0)
        if sr is not None:
            sr_dt = sr.Utc()
            sunrise_utc = (sr_dt.replace(tzinfo=UTC) if sr_dt.tzinfo is None else sr_dt).isoformat()
    except Exception:
        pass
    try:
        ss = astronomy.SearchRiseSet(astronomy.Body.Sun, observer, astronomy.Direction.Set, obs_time, limitDays=1.0)
        if ss is not None:
            ss_dt = ss.Utc()
            sunset_utc = (ss_dt.replace(tzinfo=UTC) if ss_dt.tzinfo is None else ss_dt).isoformat()
    except Exception:
        pass
    return {"sunrise_utc": sunrise_utc, "sunset_utc": sunset_utc}


def compute_sky_snapshot(
    lat: float,
    lon: float,
    elevation_m: float = 0.0,
    dt: datetime | None = None,
    only_visible: bool = False,
) -> dict[str, Any]:
    """Compute a complete live sky snapshot for an observer's location and timestamp."""
    if not (-90.0 <= lat <= 90.0):
        raise ValueError("Latitude must be between -90 and +90 degrees.")
    if not (-180.0 <= lon <= 180.0):
        raise ValueError("Longitude must be between -180 and +180 degrees.")

    timestamp = (dt or datetime.now(UTC)).astimezone(UTC)
    obs_time = _make_time(timestamp)
    observer = astronomy.Observer(latitude=lat, longitude=lon, height=elevation_m)

    objects: list[dict[str, Any]] = []

    # 1. Sun, Moon, and Planets (excluding Earth)
    planet_lookup = {p["id"]: p for p in PLANET_RECORDS}
    for body_id, body_enum in BODY_MAP.items():
        pos = _compute_solar_body_position(body_id, body_enum, obs_time, observer)
        if only_visible and not pos["is_visible"]:
            continue

        if body_id in planet_lookup:
            meta = planet_lookup[body_id]
            name = meta["name"]
            category = "planet"
            sub_type = meta["sub_type"]
            dist_km = pos["distance_km"]
            dist_label = (
                f"{dist_km / 1e6:.1f}M km" if dist_km >= 1e6 else f"{dist_km:,.0f} km"
            )
            desc = meta["description"]
        elif body_id == "sun":
            name = "Sun"
            category = "star"
            sub_type = "G2V Main-Sequence Star"
            dist_label = f"{pos['distance_au']:.3f} AU"
            desc = "Central star of our Solar System. Never look directly at the Sun without certified filters."
        else:
            name = "Moon"
            category = "satellite"
            sub_type = "Natural Satellite"
            dist_label = f"{pos['distance_km']:,.0f} km"
            desc = "Earth's sole natural satellite."

        objects.append(
            {
                "id": body_id,
                "name": name,
                "category": category,
                "sub_type": sub_type,
                "constellation": pos["constellation"],
                "distance_label": dist_label,
                "magnitude": pos["magnitude"],
                "description": desc,
                **pos,
            }
        )

    # 2. Bright stars, galaxies, nebulae (real J2000 RA/Dec -> Alt/Az)
    for item in STAR_AND_DSO_CATALOG:
        if item["ra_hours"] is None or item["dec_degrees"] is None:
            continue
        if item["category"] == "constellation":
            continue
        pos = compute_fixed_object_position(
            item["ra_hours"],
            item["dec_degrees"],
            obs_time,
            observer,
            item["category"],
        )
        if only_visible and not pos["is_visible"]:
            continue
        objects.append(
            {
                "id": item["id"],
                "name": item["name"],
                "category": item["category"],
                "sub_type": item["sub_type"],
                "constellation": item["constellation"],
                "distance_label": item["distance_label"],
                "magnitude": item["magnitude"],
                "description": item["description"],
                **pos,
            }
        )

    # Sort highest above horizon first so prime targets surface first
    objects.sort(key=lambda o: (o["is_visible"], o["altitude_deg"]), reverse=True)

    sun_times = compute_sun_times(lat, lon, timestamp)
    moon_phase_deg: float | None = None
    try:
        moon_phase_deg = round(float(astronomy.MoonPhase(obs_time)), 1)
    except Exception:
        pass

    return {
        "observer": {
            "latitude": round(lat, 5),
            "longitude": round(lon, 5),
            "elevation_m": round(elevation_m, 1),
        },
        "timestamp_utc": timestamp.isoformat(),
        "source": "Astronomy Engine (VSOP87/ELP2000) + Hipparcos J2000 Catalog",
        "sunrise_utc": sun_times["sunrise_utc"],
        "sunset_utc": sun_times["sunset_utc"],
        "moon_phase_deg": moon_phase_deg,
        "total_objects": len(objects),
        "visible_count": sum(1 for o in objects if o["is_visible"]),
        "objects": objects,
        "constellation_lines": CONSTELLATION_LINES,
    }


def compute_object_position(
    object_id: str,
    lat: float,
    lon: float,
    elevation_m: float = 0.0,
    dt: datetime | None = None,
) -> dict[str, Any] | None:
    """Compute real-time Alt/Az and RA/Dec for a specific planet, Sun, Moon, or catalog object."""
    timestamp = (dt or datetime.now(UTC)).astimezone(UTC)
    obs_time = _make_time(timestamp)
    observer = astronomy.Observer(latitude=lat, longitude=lon, height=elevation_m)
    key = object_id.strip().lower()

    if key in BODY_MAP:
        pos = _compute_solar_body_position(key, BODY_MAP[key], obs_time, observer)
        return {
            "id": key,
            "timestamp_utc": timestamp.isoformat(),
            "observer": {"latitude": round(lat, 5), "longitude": round(lon, 5)},
            "source": "Astronomy Engine (VSOP87/ELP2000)",
            **pos,
        }

    for item in STAR_AND_DSO_CATALOG:
        if item["id"] == key and item["ra_hours"] is not None and item["dec_degrees"] is not None:
            pos = compute_fixed_object_position(
                item["ra_hours"],
                item["dec_degrees"],
                obs_time,
                observer,
                item["category"],
            )
            return {
                "id": key,
                "name": item["name"],
                "timestamp_utc": timestamp.isoformat(),
                "observer": {"latitude": round(lat, 5), "longitude": round(lon, 5)},
                "source": "Hipparcos/SIMBAD J2000 Catalog",
                "magnitude": item["magnitude"],
                "constellation": item["constellation"],
                **pos,
            }

    return None


def compute_upcoming_ephemeris_events(reference_dt: datetime | None = None) -> list[dict[str, Any]]:
    """Generate accurate upcoming astronomical events anchored to the current date."""
    now = (reference_dt or datetime.now(UTC)).astimezone(UTC)
    year = now.year

    annual_events = [
        ("quadrantids", "Quadrantids Meteor Shower", "meteor_shower", 1, 3, "Up to 80–120 meteors/hr", "Best after midnight toward Bootes."),
        ("lyrids", "Lyrids Meteor Shower", "meteor_shower", 4, 22, "10–20 meteors/hr", "Look northeast toward Vega after midnight."),
        ("eta-aquariids", "Eta Aquariids Shower", "meteor_shower", 5, 6, "30–50 meteors/hr", "Best in pre-dawn hours; strongest from southern latitudes."),
        ("perseids", "Perseids Meteor Shower", "meteor_shower", 8, 12, "60–100 meteors/hr", "Rich annual shower radiating from Perseus."),
        ("orionids", "Orionids Meteor Shower", "meteor_shower", 10, 21, "15–25 meteors/hr", "Debris from Halley's Comet near Orion."),
        ("leonids", "Leonids Meteor Shower", "meteor_shower", 11, 17, "10–15 meteors/hr", "Fast meteors radiating from Leo after midnight."),
        ("geminids", "Geminids Meteor Shower", "meteor_shower", 12, 14, "Up to 120 meteors/hr", "One of the strongest annual showers; peaks near Gemini."),
        ("ursids", "Ursids Meteor Shower", "meteor_shower", 12, 22, "5–10 meteors/hr", "Minor northern shower radiating near Ursa Minor."),
    ]

    results: list[dict[str, Any]] = []
    for slug, title, ev_type, month, day, peak, vis in annual_events:
        ev_dt = datetime(year, month, day, 22, 0, tzinfo=UTC)
        if ev_dt < now - timedelta(days=1):
            ev_dt = datetime(year + 1, month, day, 22, 0, tzinfo=UTC)
        results.append(
            {
                "id": f"{slug}-{ev_dt.year}",
                "title": title,
                "event_type": ev_type,
                "event_date": ev_dt,
                "peak_metric": peak,
                "visibility_notes": vis,
                "summary": f"{title} reaches its predicted annual peak on {ev_dt.strftime('%B %d, %Y')}. {vis}",
                "related_object_id": "constellation-orion" if slug == "orionids" else "constellation-ursa-minor" if slug == "ursids" else None,
                "source": "IMO Annual Meteor Shower Calendar",
            }
        )

    # Also compute next real Full Moon via Astronomy Engine
    try:
        fm = astronomy.SearchMoonPhase(180.0, _make_time(now), limitDays=35.0)
        if fm is not None:
            raw_fm = fm.Utc()
            fm_dt = raw_fm.replace(tzinfo=UTC) if raw_fm.tzinfo is None else raw_fm.astimezone(UTC)
            results.append(
                {
                    "id": f"full-moon-{fm_dt.strftime('%Y-%m-%d')}",
                    "title": "Full Moon",
                    "event_type": "lunar_phase",
                    "event_date": fm_dt,
                    "peak_metric": "100% Illuminated",
                    "visibility_notes": "Visible all night from sunset to sunrise.",
                    "summary": "The Moon reaches full illumination opposite the Sun, rising near sunset.",
                    "related_object_id": "moon",
                    "source": "Astronomy Engine (ELP2000)",
                }
            )
    except Exception:
        pass

    results.sort(key=lambda e: e["event_date"])
    return results
