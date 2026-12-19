"""Authentication endpoints: register, login, refresh, logout, forgot/reset password, me."""

from __future__ import annotations

from datetime import UTC, datetime, timedelta

from fastapi import APIRouter, Depends, status
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.api.deps import get_current_user
from app.core.config import get_settings
from app.core.errors import AppError
from app.core.security import (
    TokenValidationError,
    create_access_token,
    create_refresh_token,
    decode_token,
    generate_opaque_token,
    hash_password,
    hash_token,
    verify_password,
)
from app.database.connection import get_db
from app.models import (
    ExplorationHistory,
    Favorite,
    PasswordResetToken,
    RefreshToken,
    User,
    UserPreference,
)
from app.schemas.auth import (
    AuthResponse,
    ForgotPasswordRequest,
    LoginRequest,
    MessageResponse,
    RefreshTokenRequest,
    RegisterRequest,
    ResetPasswordRequest,
    UserSummary,
)

router = APIRouter(prefix="/api/auth", tags=["Authentication"])


def _build_user_summary(db: Session, user: User) -> UserSummary:
    fav_count = db.scalar(select(func.count()).select_from(Favorite).where(Favorite.user_id == user.id)) or 0
    exp_count = (
        db.scalar(
            select(func.count(func.distinct(ExplorationHistory.object_id))).where(
                ExplorationHistory.user_id == user.id
            )
        )
        or 0
    )
    return UserSummary(
        id=user.id,
        full_name=user.full_name,
        email=user.email,
        avatar_url=user.avatar_url,
        explorer_title=user.explorer_title,
        is_verified=user.is_verified,
        created_at=user.created_at,
        favorites_count=int(fav_count),
        explored_count=int(exp_count),
    )


def _issue_session_tokens(db: Session, user: User) -> AuthResponse:
    access_token, access_exp = create_access_token(user.id, {"email": user.email})
    refresh_token, refresh_exp = create_refresh_token(user.id)
    db.add(
        RefreshToken(
            user_id=user.id,
            token_hash=hash_token(refresh_token),
            expires_at=refresh_exp,
            revoked=False,
        )
    )
    db.commit()
    return AuthResponse(
        access_token=access_token,
        refresh_token=refresh_token,
        expires_at=access_exp,
        user=_build_user_summary(db, user),
    )


@router.post("/register", response_model=AuthResponse, status_code=status.HTTP_201_CREATED)
def register(payload: RegisterRequest, db: Session = Depends(get_db)) -> AuthResponse:
    normalized_email = payload.email.lower().strip()
    existing = db.scalar(select(User).where(User.email == normalized_email))
    if existing is not None:
        raise AppError(
            code="EMAIL_ALREADY_EXISTS",
            message="An account with this email address already exists.",
            status_code=status.HTTP_409_CONFLICT,
        )

    user = User(
        full_name=payload.full_name,
        email=normalized_email,
        hashed_password=hash_password(payload.password),
        explorer_title="Amateur Astronomer",
    )
    db.add(user)
    db.flush()
    db.add(UserPreference(user_id=user.id))
    db.commit()
    db.refresh(user)
    return _issue_session_tokens(db, user)


@router.post("/login", response_model=AuthResponse)
def login(payload: LoginRequest, db: Session = Depends(get_db)) -> AuthResponse:
    normalized_email = payload.email.lower().strip()
    user = db.scalar(select(User).where(User.email == normalized_email))
    if user is None or not verify_password(payload.password, user.hashed_password):
        raise AppError(
            code="INVALID_CREDENTIALS",
            message="Incorrect email address or password.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )
    if not user.is_active:
        raise AppError(
            code="ACCOUNT_DISABLED",
            message="This account has been disabled.",
            status_code=status.HTTP_403_FORBIDDEN,
        )
    return _issue_session_tokens(db, user)


@router.post("/refresh", response_model=AuthResponse)
def refresh_session(payload: RefreshTokenRequest, db: Session = Depends(get_db)) -> AuthResponse:
    try:
        decoded = decode_token(payload.refresh_token, expected_type="refresh")
    except TokenValidationError as exc:
        raise AppError(
            code="INVALID_REFRESH_TOKEN",
            message=str(exc),
            status_code=status.HTTP_401_UNAUTHORIZED,
        ) from exc

    digest = hash_token(payload.refresh_token)
    stored = db.scalar(select(RefreshToken).where(RefreshToken.token_hash == digest))
    if stored is None or stored.revoked:
        raise AppError(
            code="REFRESH_TOKEN_REVOKED",
            message="Session expired. Please sign in again.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )

    now = datetime.now(UTC)
    exp = stored.expires_at if stored.expires_at.tzinfo else stored.expires_at.replace(tzinfo=UTC)
    if exp < now:
        stored.revoked = True
        db.commit()
        raise AppError(
            code="REFRESH_TOKEN_EXPIRED",
            message="Session expired. Please sign in again.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )

    user = db.get(User, decoded["sub"])
    if user is None or not user.is_active:
        raise AppError(
            code="USER_NOT_FOUND",
            message="Account not found.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )

    # Rotate refresh token on every use
    stored.revoked = True
    return _issue_session_tokens(db, user)


@router.post("/logout", response_model=MessageResponse)
def logout(
    payload: RefreshTokenRequest | None = None,
    _user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
) -> MessageResponse:
    if payload and payload.refresh_token:
        digest = hash_token(payload.refresh_token)
        stored = db.scalar(select(RefreshToken).where(RefreshToken.token_hash == digest))
        if stored:
            stored.revoked = True
            db.commit()
    return MessageResponse(message="Signed out successfully.")


@router.post("/forgot-password", response_model=MessageResponse)
def forgot_password(payload: ForgotPasswordRequest, db: Session = Depends(get_db)) -> MessageResponse:
    settings = get_settings()
    user = db.scalar(select(User).where(User.email == payload.email.lower().strip()))
    if user is not None:
        raw_token = generate_opaque_token()
        db.add(
            PasswordResetToken(
                user_id=user.id,
                token_hash=hash_token(raw_token),
                expires_at=datetime.now(UTC) + timedelta(minutes=settings.password_reset_expire_minutes),
                used=False,
            )
        )
        db.commit()
        # In production, deliver `raw_token` via transactional email provider (never log or return raw token).
    return MessageResponse(
        message="If an account exists for that email, a password reset link has been sent."
    )


@router.post("/reset-password", response_model=MessageResponse)
def reset_password(payload: ResetPasswordRequest, db: Session = Depends(get_db)) -> MessageResponse:
    digest = hash_token(payload.token)
    reset = db.scalar(select(PasswordResetToken).where(PasswordResetToken.token_hash == digest))
    now = datetime.now(UTC)
    if reset is None or reset.used:
        raise AppError(
            code="INVALID_RESET_TOKEN",
            message="This password reset link is invalid or has already been used.",
            status_code=status.HTTP_400_BAD_REQUEST,
        )
    exp = reset.expires_at if reset.expires_at.tzinfo else reset.expires_at.replace(tzinfo=UTC)
    if exp < now:
        raise AppError(
            code="RESET_TOKEN_EXPIRED",
            message="This password reset link has expired.",
            status_code=status.HTTP_400_BAD_REQUEST,
        )

    user = db.get(User, reset.user_id)
    if user is None:
        raise AppError(
            code="USER_NOT_FOUND",
            message="Account not found.",
            status_code=status.HTTP_404_NOT_FOUND,
        )
    user.hashed_password = hash_password(payload.new_password)
    reset.used = True
    # Revoke active refresh tokens after password reset
    for rt in db.scalars(select(RefreshToken).where(RefreshToken.user_id == user.id, RefreshToken.revoked.is_(False))):
        rt.revoked = True
    db.commit()
    return MessageResponse(message="Password updated successfully. Please sign in with your new password.")


@router.get("/me", response_model=UserSummary)
def get_me(current_user: User = Depends(get_current_user), db: Session = Depends(get_db)) -> UserSummary:
    return _build_user_summary(db, current_user)
