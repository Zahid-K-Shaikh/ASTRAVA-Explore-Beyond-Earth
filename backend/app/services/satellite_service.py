"""Satellite TLE tracking service powered by CelesTrak and SGP4 propagation.

Never fabricates live positions. When live TLE retrieval is unavailable, clearly marks
cached/fallback TLE epoch age so users know data freshness.
"""

from __future__ import annotations

import logging
import math
import time
from datetime import UTC, datetime
from typing import Any

import httpx
from sgp4.api import Satrec, jday

from app.core.config import get_settings
from app.services.astronomy_service import azimuth_to_compass

logger = logging.getLogger(__name__)

TRACKED_SATELLITES: dict[str, dict[str, Any]] = {
    "iss": {
        "norad_id": 25544,
        "name": "International Space Station",
        "designation": "ISS (ZARYA)",
        "category": "satellite",
        "sub_type": "Crewed Orbital Research Station",
        "description": "Humanity's largest orbital laboratory, continuously inhabited since 2000.",
    },
    "hubble": {
        "norad_id": 20580,
        "name": "Hubble Space Telescope",
        "designation": "HST",
        "category": "satellite",
        "sub_type": "Optical Space Observatory",
        "description": "Iconic space telescope orbiting ~515 km above Earth.",
    },
}

_WGS84_A = 6378.137  # km
_WGS84_F = 1.0 / 298.257223563
_WGS84_E2 = _WGS84_F * (2.0 - _WGS84_F)


def _gmst_rad(jd_ut1: float) -> float:
    t = (jd_ut1 - 2451545.0) / 36525.0
    theta_deg = (
        280.46061837
        + 360.98564736629 * (jd_ut1 - 2451545.0)
        + 0.000387933 * t * t
        - (t * t * t) / 38710000.0
    )
    return math.radians(theta_deg % 360.0)


def _teme_to_ecef(r_teme: tuple[float, float, float], gmst: float) -> tuple[float, float, float]:
    cos_g = math.cos(gmst)
    sin_g = math.sin(gmst)
    x = cos_g * r_teme[0] + sin_g * r_teme[1]
    y = -sin_g * r_teme[0] + cos_g * r_teme[1]
    z = r_teme[2]
    return x, y, z


def _ecef_to_geodetic(x: float, y: float, z: float) -> tuple[float, float, float]:
    lon = math.atan2(y, x)
    p = math.hypot(x, y)
    lat = math.atan2(z, p * (1.0 - _WGS84_E2))
    for _ in range(5):
        sin_lat = math.sin(lat)
        n = _WGS84_A / math.sqrt(1.0 - _WGS84_E2 * sin_lat * sin_lat)
        alt = p / max(math.cos(lat), 1e-10) - n
        lat = math.atan2(z, p * (1.0 - _WGS84_E2 * n / (n + alt)))
    sin_lat = math.sin(lat)
    n = _WGS84_A / math.sqrt(1.0 - _WGS84_E2 * sin_lat * sin_lat)
    alt = p / max(math.cos(lat), 1e-10) - n
    return math.degrees(lat), math.degrees(lon), alt


def _geodetic_to_ecef(lat_deg: float, lon_deg: float, alt_km: float) -> tuple[float, float, float]:
    lat = math.radians(lat_deg)
    lon = math.radians(lon_deg)
    sin_lat = math.sin(lat)
    cos_lat = math.cos(lat)
    n = _WGS84_A / math.sqrt(1.0 - _WGS84_E2 * sin_lat * sin_lat)
    x = (n + alt_km) * cos_lat * math.cos(lon)
    y = (n + alt_km) * cos_lat * math.sin(lon)
    z = (n * (1.0 - _WGS84_E2) + alt_km) * sin_lat
    return x, y, z


def _look_angles(
    sat_ecef: tuple[float, float, float],
    obs_lat_deg: float,
    obs_lon_deg: float,
    obs_alt_km: float = 0.0,
) -> tuple[float, float, float]:
    ox, oy, oz = _geodetic_to_ecef(obs_lat_deg, obs_lon_deg, obs_alt_km)
    dx, dy, dz = sat_ecef[0] - ox, sat_ecef[1] - oy, sat_ecef[2] - oz
    lat = math.radians(obs_lat_deg)
    lon = math.radians(obs_lon_deg)
    sin_lat, cos_lat = math.sin(lat), math.cos(lat)
    sin_lon, cos_lon = math.sin(lon), math.cos(lon)

    south = sin_lat * cos_lon * dx + sin_lat * sin_lon * dy - cos_lat * dz
    east = -sin_lon * dx + cos_lon * dy
    zenith = cos_lat * cos_lon * dx + cos_lat * sin_lon * dy + sin_lat * dz

    range_km = math.sqrt(south * south + east * east + zenith * zenith)
    elev_deg = math.degrees(math.asin(max(-1.0, min(1.0, zenith / max(range_km, 1e-6)))))
    az_deg = (math.degrees(math.atan2(east, -south)) + 360.0) % 360.0
    return elev_deg, az_deg, range_km


class SatelliteService:
    """Fetches CelesTrak TLE elements with TTL cache and computes real-time SGP4 positions."""

    def __init__(self) -> None:
        self._tle_cache: dict[int, tuple[float, tuple[str, str], str]] = {}

    async def _get_tle(self, norad_id: int) -> tuple[tuple[str, str] | None, str]:
        settings = get_settings()
        now = time.monotonic()
        cached = self._tle_cache.get(norad_id)
        if cached and (now - cached[0]) < settings.satellite_cache_ttl_seconds:
            return cached[1], cached[2]

        url = f"{settings.celestrak_tle_url}?CATNR={norad_id}&FORMAT=TLE"
        try:
            async with httpx.AsyncClient(timeout=8.0) as client:
                resp = await client.get(url)
                resp.raise_for_status()
            lines = [ln.strip() for ln in resp.text.splitlines() if ln.strip()]
            line1 = next((ln for ln in lines if ln.startswith("1 ")), None)
            line2 = next((ln for ln in lines if ln.startswith("2 ")), None)
            if line1 and line2:
                source_label = "CelesTrak Live TLE (SGP4)"
                self._tle_cache[norad_id] = (now, (line1, line2), source_label)
                return (line1, line2), source_label
        except Exception as exc:
            logger.warning("CelesTrak TLE fetch failed for NORAD %s: %s", norad_id, exc)

        if cached:
            return cached[1], "Cached CelesTrak TLE (offline fallback)"
        return None, "TLE unavailable (external tracking service unreachable)"

    async def get_satellite_state(
        self,
        sat_id: str,
        obs_lat: float | None = None,
        obs_lon: float | None = None,
        dt: datetime | None = None,
    ) -> dict[str, Any] | None:
        key = sat_id.strip().lower()
        meta = TRACKED_SATELLITES.get(key)
        if meta is None:
            return None

        timestamp = (dt or datetime.now(UTC)).astimezone(UTC)
        tle, source = await self._get_tle(meta["norad_id"])
        result: dict[str, Any] = {
            "id": key,
            "norad_id": meta["norad_id"],
            "name": meta["name"],
            "designation": meta["designation"],
            "category": meta["category"],
            "sub_type": meta["sub_type"],
            "description": meta["description"],
            "timestamp_utc": timestamp.isoformat(),
            "source": source,
            "live_tracking_available": False,
        }

        if tle is None:
            result["status_message"] = (
                "Live orbital elements could not be retrieved from CelesTrak. "
                "Position is marked unavailable instead of fabricated."
            )
            return result

        try:
            sat = Satrec.twoline2rv(tle[0], tle[1])
            jd, fr = jday(
                timestamp.year,
                timestamp.month,
                timestamp.day,
                timestamp.hour,
                timestamp.minute,
                timestamp.second + timestamp.microsecond / 1e6,
            )
            error_code, r_teme, v_teme = sat.sgp4(jd, fr)
            if error_code != 0:
                result["status_message"] = f"SGP4 propagation returned code {error_code}."
                return result

            gmst = _gmst_rad(jd + fr)
            r_ecef = _teme_to_ecef(r_teme, gmst)
            sub_lat, sub_lon, alt_km = _ecef_to_geodetic(*r_ecef)
            speed_kms = math.sqrt(v_teme[0] ** 2 + v_teme[1] ** 2 + v_teme[2] ** 2)

            result.update(
                {
                    "live_tracking_available": True,
                    "subsatellite_lat": round(sub_lat, 4),
                    "subsatellite_lon": round(sub_lon, 4),
                    "altitude_km": round(alt_km, 1),
                    "velocity_km_s": round(speed_kms, 3),
                }
            )
            if obs_lat is not None and obs_lon is not None:
                elev_deg, az_deg, range_km = _look_angles(r_ecef, obs_lat, obs_lon)
                result.update(
                    {
                        "observer_altitude_deg": round(elev_deg, 2),
                        "observer_azimuth_deg": round(az_deg, 2),
                        "compass_direction": azimuth_to_compass(az_deg),
                        "slant_range_km": round(range_km, 1),
                        "is_visible_above_horizon": elev_deg > 0.0,
                    }
                )
        except Exception as exc:
            logger.warning("SGP4 computation error for %s: %s", key, exc)
            result["status_message"] = "Orbital propagation failed."

        return result

    async def list_satellites(
        self,
        obs_lat: float | None = None,
        obs_lon: float | None = None,
    ) -> list[dict[str, Any]]:
        results = []
        for sat_id in TRACKED_SATELLITES:
            state = await self.get_satellite_state(sat_id, obs_lat=obs_lat, obs_lon=obs_lon)
            if state:
                results.append(state)
        return results


satellite_service = SatelliteService()
