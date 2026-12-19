"""Stars catalog API endpoints."""

from __future__ import annotations

from fastapi import APIRouter, Depends, Query, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.database.connection import get_db
from app.models import CelestialObject
from app.schemas.astronomy import CelestialObjectDetail, PaginatedObjectsResponse

router = APIRouter(prefix="/api/stars", tags=["Stars"])


@router.get("", response_model=PaginatedObjectsResponse)
def list_stars(
    constellation: str | None = Query(default=None, max_length=64),
    limit: int = Query(default=30, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    db: Session = Depends(get_db),
) -> PaginatedObjectsResponse:
    stmt = select(CelestialObject).where(CelestialObject.category == "star")
    count_stmt = select(func.count()).select_from(CelestialObject).where(CelestialObject.category == "star")
    if constellation:
        stmt = stmt.where(CelestialObject.constellation.ilike(f"%{constellation.strip()}%"))
        count_stmt = count_stmt.where(CelestialObject.constellation.ilike(f"%{constellation.strip()}%"))

    total = int(db.scalar(count_stmt) or 0)
    rows = db.scalars(
        stmt.order_by(CelestialObject.magnitude.asc().nulls_last(), CelestialObject.name)
        .limit(limit)
        .offset(offset)
    ).all()
    return PaginatedObjectsResponse(
        total=total,
        limit=limit,
        offset=offset,
        items=[CelestialObjectDetail.model_validate(r) for r in rows],
    )


@router.get("/{star_id}", response_model=CelestialObjectDetail)
def get_star(star_id: str, db: Session = Depends(get_db)) -> CelestialObjectDetail:
    star = db.scalar(
        select(CelestialObject).where(
            CelestialObject.id == star_id.strip().lower(),
            CelestialObject.category == "star",
        )
    )
    if star is None:
        raise AppError(
            code="STAR_NOT_FOUND",
            message=f"Star '{star_id}' was not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    return CelestialObjectDetail.model_validate(star)
