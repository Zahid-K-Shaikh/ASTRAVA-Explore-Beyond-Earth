"""AI Space Assistant chat and history API endpoints."""

from __future__ import annotations

from fastapi import APIRouter, Depends, Query
from sqlalchemy import desc, select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user, get_optional_user
from app.database.connection import get_db
from app.models import AIChatMessage, AIChatSession, CelestialObject, User
from app.schemas.engagement import AIChatMessageItem, AIChatRequest, AIChatResponse
from app.services.ai_service import ai_service

router = APIRouter(prefix="/api/ai", tags=["AI Assistant"])


@router.post("/chat", response_model=AIChatResponse)
async def chat_with_assistant(
    payload: AIChatRequest,
    current_user: User | None = Depends(get_optional_user),
    db: Session = Depends(get_db),
) -> AIChatResponse:
    session: AIChatSession | None = None
    if payload.session_id:
        existing = db.get(AIChatSession, payload.session_id)
        if existing and (existing.user_id is None or (current_user and existing.user_id == current_user.id)):
            session = existing

    valid_context_id: str | None = None
    if payload.context_object_id:
        obj = db.get(CelestialObject, payload.context_object_id.strip().lower())
        if obj:
            valid_context_id = obj.id

    if session is None:
        session = AIChatSession(
            user_id=current_user.id if current_user else None,
            title=payload.message[:60].strip() or "Cosmic Conversation",
            context_object_id=valid_context_id,
        )
        db.add(session)
        db.flush()

    # Load brief recent history for continuity
    recent_msgs = db.scalars(
        select(AIChatMessage)
        .where(AIChatMessage.session_id == session.id)
        .order_by(AIChatMessage.created_at.asc())
    ).all()
    history_payload = [{"role": m.role, "content": m.content} for m in recent_msgs[-8:]]

    user_msg = AIChatMessage(
        session_id=session.id,
        role="user",
        content=payload.message.strip(),
    )
    db.add(user_msg)
    db.flush()

    result = await ai_service.answer(
        message=payload.message.strip(),
        context_object_id=valid_context_id or session.context_object_id,
        lat=payload.latitude,
        lon=payload.longitude,
        history=history_payload,
    )

    assistant_msg = AIChatMessage(
        session_id=session.id,
        role="assistant",
        content=result["reply"],
        telemetry_badge=result.get("telemetry_badge"),
        metadata_json=result.get("metadata"),
    )
    db.add(assistant_msg)
    db.commit()
    db.refresh(assistant_msg)

    return AIChatResponse(
        session_id=session.id,
        reply=assistant_msg.content,
        telemetry_badge=assistant_msg.telemetry_badge,
        provider=str((result.get("metadata") or {}).get("provider", "astrava-grounded-engine")),
        created_at=assistant_msg.created_at,
        metadata=result.get("metadata") or {},
    )


@router.get("/history", response_model=list[AIChatMessageItem])
def get_chat_history(
    session_id: str | None = Query(default=None),
    limit: int = Query(default=40, ge=1, le=200),
    current_user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> list[AIChatMessageItem]:
    stmt = (
        select(AIChatMessage)
        .join(AIChatSession, AIChatMessage.session_id == AIChatSession.id)
        .where(AIChatSession.user_id == current_user.id)
    )
    if session_id:
        stmt = stmt.where(AIChatMessage.session_id == session_id)
    rows = db.scalars(stmt.order_by(desc(AIChatMessage.created_at)).limit(limit)).all()
    rows.reverse()
    return [AIChatMessageItem.model_validate(r) for r in rows]
