"""Live satellite tracking API endpoints (ISS, Hubble)."""

from __future__ import annotations

from fastapi import APIRouter, Query, status

from app.core.errors import AppError
from app.services.satellite_service import satellite_service

router = APIRouter(prefix="/api/satellites", tags=["Satellites"])


@router.get("")
async def list_satellites(
    lat: float | None = Query(default=None, ge=-90.0, le=90.0),
    lon: float | None = Query(default=None, ge=-180.0, le=180.0),
) -> list[dict]:
    return await satellite_service.list_satellites(obs_lat=lat, obs_lon=lon)


@router.get("/{satellite_id}")
async def get_satellite(
    satellite_id: str,
    lat: float | None = Query(default=None, ge=-90.0, le=90.0),
    lon: float | None = Query(default=None, ge=-180.0, le=180.0),
) -> dict:
    sat = await satellite_service.get_satellite_state(satellite_id, obs_lat=lat, obs_lon=lon)
    if sat is None:
        raise AppError(
            code="SATELLITE_NOT_FOUND",
            message=f"Satellite '{satellite_id}' is not tracked by ASTRAVA.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    return sat
