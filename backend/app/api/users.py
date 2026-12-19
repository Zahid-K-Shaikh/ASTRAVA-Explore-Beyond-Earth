"""User profile, preferences, and exploration history endpoints."""

from __future__ import annotations

from fastapi import APIRouter, Depends, Query, status
from sqlalchemy import desc, select
from sqlalchemy.orm import Session, joinedload

from app.api.auth import _build_user_summary
from app.api.deps import get_current_user
from app.core.errors import AppError
from app.database.connection import get_db
from app.models import CelestialObject, ExplorationHistory, User, UserPreference
from app.schemas.auth import UserSummary
from app.schemas.engagement import (
    ExplorationHistoryItem,
    ExplorationLogRequest,
    UpdateProfileRequest,
    UserPreferencesSchema,
)

router = APIRouter(prefix="/api/users", tags=["Users"])


@router.patch("/me", response_model=UserSummary)
def update_profile(
    payload: UpdateProfileRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> UserSummary:
    if payload.full_name is not None:
        current_user.full_name = payload.full_name.strip()
    if payload.explorer_title is not None:
        current_user.explorer_title = payload.explorer_title.strip()
    db.commit()
    db.refresh(current_user)
    return _build_user_summary(db, current_user)


@router.get("/me/preferences", response_model=UserPreferencesSchema)
def get_preferences(
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> UserPreferencesSchema:
    prefs = db.scalar(select(UserPreference).where(UserPreference.user_id == current_user.id))
    if prefs is None:
        prefs = UserPreference(user_id=current_user.id)
        db.add(prefs)
        db.commit()
        db.refresh(prefs)
    return UserPreferencesSchema.model_validate(prefs)


@router.put("/me/preferences", response_model=UserPreferencesSchema)
def update_preferences(
    payload: UserPreferencesSchema,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> UserPreferencesSchema:
    prefs = db.scalar(select(UserPreference).where(UserPreference.user_id == current_user.id))
    if prefs is None:
        prefs = UserPreference(user_id=current_user.id)
        db.add(prefs)
    for field, value in payload.model_dump().items():
        setattr(prefs, field, value)
    db.commit()
    db.refresh(prefs)
    return UserPreferencesSchema.model_validate(prefs)


@router.get("/me/history", response_model=list[ExplorationHistoryItem])
def get_exploration_history(
    limit: int = Query(default=20, ge=1, le=100),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> list[ExplorationHistoryItem]:
    rows = db.scalars(
        select(ExplorationHistory)
        .options(joinedload(ExplorationHistory.celestial_object))
        .where(ExplorationHistory.user_id == current_user.id)
        .order_by(desc(ExplorationHistory.created_at))
        .limit(limit)
    ).all()
    return [ExplorationHistoryItem.model_validate(r) for r in rows]


@router.post("/me/history", response_model=ExplorationHistoryItem, status_code=status.HTTP_201_CREATED)
def log_exploration(
    payload: ExplorationLogRequest,
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> ExplorationHistoryItem:
    obj = db.get(CelestialObject, payload.object_id)
    if obj is None:
        raise AppError(
            code="OBJECT_NOT_FOUND",
            message=f"Celestial object '{payload.object_id}' was not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    entry = ExplorationHistory(
        user_id=current_user.id,
        object_id=obj.id,
        source_mode=payload.source_mode,
    )
    db.add(entry)
    db.commit()
    db.refresh(entry)
    entry.celestial_object = obj
    return ExplorationHistoryItem.model_validate(entry)
