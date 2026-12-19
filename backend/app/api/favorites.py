"""Favorites CRUD API endpoints (authenticated users)."""

from __future__ import annotations

from fastapi import APIRouter, Depends, Response, status
from sqlalchemy import desc, select
from sqlalchemy.orm import Session, joinedload

from app.api.deps import get_current_user
from app.core.errors import AppError
from app.database.connection import get_db
from app.models import CelestialObject, Favorite, User
from app.schemas.engagement import FavoriteCreateRequest, FavoriteItem

router = APIRouter(prefix="/api/favorites", tags=["Favorites"])


@router.get("", response_model=list[FavoriteItem])
def list_favorites(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> list[FavoriteItem]:
    rows = db.scalars(
        select(Favorite)
        .options(joinedload(Favorite.celestial_object))
        .where(Favorite.user_id == current_user.id)
        .order_by(desc(Favorite.created_at))
    ).all()
    return [FavoriteItem.model_validate(r) for r in rows]


@router.post("", response_model=FavoriteItem, status_code=status.HTTP_201_CREATED)
def add_favorite(
    payload: FavoriteCreateRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> FavoriteItem:
    obj_id = payload.object_id.strip().lower()
    obj = db.get(CelestialObject, obj_id)
    if obj is None:
        raise AppError(
            code="OBJECT_NOT_FOUND",
            message=f"Celestial object '{payload.object_id}' was not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    existing = db.scalar(
        select(Favorite).where(
            Favorite.user_id == current_user.id,
            Favorite.object_id == obj_id,
        )
    )
    if existing is not None:
        existing.note = payload.note if payload.note is not None else existing.note
        db.commit()
        db.refresh(existing)
        existing.celestial_object = obj
        return FavoriteItem.model_validate(existing)

    fav = Favorite(user_id=current_user.id, object_id=obj_id, note=payload.note)
    db.add(fav)
    db.commit()
    db.refresh(fav)
    fav.celestial_object = obj
    return FavoriteItem.model_validate(fav)


@router.delete("/{favorite_or_object_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_favorite(
    favorite_or_object_id: str,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> Response:
    fav = db.scalar(
        select(Favorite).where(
            Favorite.user_id == current_user.id,
            (Favorite.id == favorite_or_object_id) | (Favorite.object_id == favorite_or_object_id.lower()),
        )
    )
    if fav is None:
        raise AppError(
            code="FAVORITE_NOT_FOUND",
            message="Favorite item was not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    db.delete(fav)
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)
