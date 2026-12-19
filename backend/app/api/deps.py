"""Shared FastAPI dependencies for authentication and database sessions."""

from __future__ import annotations

from fastapi import Depends, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from app.core.errors import AppError
from app.core.security import TokenValidationError, decode_token
from app.database.connection import get_db
from app.models import User

bearer_scheme = HTTPBearer(auto_error=False)


def get_optional_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User | None:
    if credentials is None or not credentials.credentials:
        return None
    try:
        payload = decode_token(credentials.credentials, expected_type="access")
    except TokenValidationError:
        return None
    user = db.get(User, payload["sub"])
    if user is None or not user.is_active:
        return None
    return user


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer_scheme),
    db: Session = Depends(get_db),
) -> User:
    if credentials is None or not credentials.credentials:
        raise AppError(
            code="AUTHENTICATION_REQUIRED",
            message="Authentication is required to access this resource.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )
    try:
        payload = decode_token(credentials.credentials, expected_type="access")
    except TokenValidationError as exc:
        raise AppError(
            code="INVALID_TOKEN",
            message=str(exc),
            status_code=status.HTTP_401_UNAUTHORIZED,
        ) from exc

    user = db.get(User, payload["sub"])
    if user is None or not user.is_active:
        raise AppError(
            code="USER_NOT_FOUND",
            message="Account no longer exists or is inactive.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )
    return user
