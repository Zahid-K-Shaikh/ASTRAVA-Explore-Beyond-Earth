"""Astronomy sky calculation, object catalog search, NASA APOD, and events endpoints."""

from __future__ import annotations

from datetime import datetime

from fastapi import APIRouter, Depends, Query, status
from sqlalchemy import desc, func, or_, select
from sqlalchemy.orm import Session

from app.api.deps import get_optional_user
from app.core.errors import AppError
from app.database.connection import get_db
from app.models import AstronomyEvent, CelestialObject, SearchHistory, User
from app.schemas.astronomy import (
    AstronomyEventItem,
    CelestialObjectDetail,
    PaginatedObjectsResponse,
    SkySnapshotResponse,
)
from app.services.astronomy_service import (
    compute_object_position,
    compute_sky_snapshot,
    compute_upcoming_ephemeris_events,
)
from app.services.nasa_service import jpl_service as horizons_service
from app.services.nasa_service import nasa_service

router = APIRouter(prefix="/api/astronomy", tags=["Astronomy"])


@router.get("/sky", response_model=SkySnapshotResponse)
def get_sky_map(
    lat: float = Query(..., ge=-90.0, le=90.0, description="Observer latitude in degrees"),
    lon: float = Query(..., ge=-180.0, le=180.0, description="Observer longitude in degrees"),
    elevation_m: float = Query(default=0.0, ge=-500.0, le=9000.0),
    timestamp: datetime | None = Query(default=None, description="Optional ISO-8601 UTC timestamp"),
) -> SkySnapshotResponse:
    snapshot = compute_sky_snapshot(lat=lat, lon=lon, elevation_m=elevation_m, dt=timestamp, only_visible=False)
    return SkySnapshotResponse(**snapshot)


@router.get("/visible", response_model=SkySnapshotResponse)
def get_visible_objects(
    lat: float = Query(..., ge=-90.0, le=90.0),
    lon: float = Query(..., ge=-180.0, le=180.0),
    elevation_m: float = Query(default=0.0, ge=-500.0, le=9000.0),
    timestamp: datetime | None = Query(default=None),
) -> SkySnapshotResponse:
    snapshot = compute_sky_snapshot(lat=lat, lon=lon, elevation_m=elevation_m, dt=timestamp, only_visible=True)
    return SkySnapshotResponse(**snapshot)


@router.get("/search", response_model=PaginatedObjectsResponse)
def search_objects(
    q: str = Query(default="", max_length=120),
    category: str | None = Query(default=None, max_length=32),
    limit: int = Query(default=20, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    current_user: User | None = Depends(get_optional_user),
    db: Session = Depends(get_db),
) -> PaginatedObjectsResponse:
    stmt = select(CelestialObject)
    count_stmt = select(func.count()).select_from(CelestialObject)

    if category and category.lower() != "all":
        cat = category.strip().lower()
        # Handle plural UI chips gracefully
        cat_map = {
            "planets": "planet",
            "stars": "star",
            "galaxies": "galaxy",
            "nebulae": "nebula",
            "constellations": "constellation",
            "satellites": "satellite",
        }
        normalized_cat = cat_map.get(cat, cat)
        stmt = stmt.where(CelestialObject.category == normalized_cat)
        count_stmt = count_stmt.where(CelestialObject.category == normalized_cat)

    cleaned_q = q.strip()
    if cleaned_q:
        pattern = f"%{cleaned_q}%"
        predicate = or_(
            CelestialObject.name.ilike(pattern),
            CelestialObject.catalog_designation.ilike(pattern),
            CelestialObject.constellation.ilike(pattern),
            CelestialObject.sub_type.ilike(pattern),
        )
        stmt = stmt.where(predicate)
        count_stmt = count_stmt.where(predicate)

        if current_user is not None:
            db.add(
                SearchHistory(
                    user_id=current_user.id,
                    query=cleaned_q,
                    category_filter=category,
                )
            )
            db.commit()

    total = int(db.scalar(count_stmt) or 0)
    rows = db.scalars(
        stmt.order_by(desc(CelestialObject.popularity_score), CelestialObject.name)
        .limit(limit)
        .offset(offset)
    ).all()
    return PaginatedObjectsResponse(
        total=total,
        limit=limit,
        offset=offset,
        items=[CelestialObjectDetail.model_validate(r) for r in rows],
    )


@router.get("/object/{object_id}", response_model=CelestialObjectDetail)
def get_object_details(object_id: str, db: Session = Depends(get_db)) -> CelestialObjectDetail:
    obj = db.get(CelestialObject, object_id.strip().lower())
    if obj is None:
        raise AppError(
            code="OBJECT_NOT_FOUND",
            message=f"Celestial object '{object_id}' was not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    return CelestialObjectDetail.model_validate(obj)


@router.get("/position/{object_id}")
def get_object_position(
    object_id: str,
    lat: float = Query(..., ge=-90.0, le=90.0),
    lon: float = Query(..., ge=-180.0, le=180.0),
    elevation_m: float = Query(default=0.0, ge=-500.0, le=9000.0),
    timestamp: datetime | None = Query(default=None),
) -> dict:
    pos = compute_object_position(object_id, lat=lat, lon=lon, elevation_m=elevation_m, dt=timestamp)
    if pos is None:
        raise AppError(
            code="POSITION_UNAVAILABLE",
            message=f"Real-time coordinates are not available for '{object_id}'.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    return pos


@router.get("/events", response_model=list[AstronomyEventItem])
def get_astronomy_events(
    limit: int = Query(default=10, ge=1, le=50),
    db: Session = Depends(get_db),
) -> list[AstronomyEventItem]:
    rows = db.scalars(
        select(AstronomyEvent).order_by(AstronomyEvent.event_date.asc()).limit(limit)
    ).all()
    if rows:
        return [AstronomyEventItem.model_validate(r) for r in rows]
    computed = compute_upcoming_ephemeris_events()[:limit]
    return [AstronomyEventItem(**ev) for ev in computed]


@router.get("/apod")
async def get_nasa_apod() -> dict:
    return await nasa_service.get_apod()


@router.get("/horizons/{object_id}")
async def get_jpl_horizons_summary(object_id: str) -> dict:
    summary = await horizons_service.get_summary(object_id)
    if summary is None:
        raise AppError(
            code="HORIZONS_UNAVAILABLE",
            message=f"JPL Horizons summary is currently unavailable for '{object_id}'.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    return summary
