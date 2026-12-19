"""Authentication, validation, token rotation, and password-reset tests."""

from __future__ import annotations

from fastapi.testclient import TestClient


def test_register_login_and_me(client: TestClient) -> None:
    reg = client.post(
        "/api/auth/register",
        json={
            "full_name": "Elena Vance",
            "email": "elena@astrava.space",
            "password": "CosmosPassword9",
        },
    )
    assert reg.status_code == 201
    data = reg.json()
    assert data["token_type"] == "bearer"
    assert data["user"]["email"] == "elena@astrava.space"

    # Duplicate email must return 409
    dup = client.post(
        "/api/auth/register",
        json={
            "full_name": "Elena Clone",
            "email": "ELENA@astrava.space",
            "password": "CosmosPassword9",
        },
    )
    assert dup.status_code == 409
    assert dup.json()["error"]["code"] == "EMAIL_ALREADY_EXISTS"

    # Login with valid credentials
    login = client.post(
        "/api/auth/login",
        json={"email": "elena@astrava.space", "password": "CosmosPassword9"},
    )
    assert login.status_code == 200
    access = login.json()["access_token"]
    refresh = login.json()["refresh_token"]

    me = client.get("/api/auth/me", headers={"Authorization": f"Bearer {access}"})
    assert me.status_code == 200
    assert me.json()["full_name"] == "Elena Vance"

    # Refresh rotation invalidates old refresh token
    rotated = client.post("/api/auth/refresh", json={"refresh_token": refresh})
    assert rotated.status_code == 200
    assert rotated.json()["refresh_token"] != refresh

    reuse_old = client.post("/api/auth/refresh", json={"refresh_token": refresh})
    assert reuse_old.status_code == 401
    assert reuse_old.json()["error"]["code"] == "REFRESH_TOKEN_REVOKED"


def test_auth_validation_and_bad_credentials(client: TestClient) -> None:
    weak_pw = client.post(
        "/api/auth/register",
        json={"full_name": "No Digit", "email": "nodigit@astrava.space", "password": "onlyletters"},
    )
    assert weak_pw.status_code == 422
    assert weak_pw.json()["error"]["code"] == "VALIDATION_ERROR"

    bad_email = client.post(
        "/api/auth/register",
        json={"full_name": "Bad Email", "email": "not-an-email", "password": "Password123"},
    )
    assert bad_email.status_code == 422

    wrong = client.post(
        "/api/auth/login",
        json={"email": "nobody@astrava.space", "password": "WrongPassword1"},
    )
    assert wrong.status_code == 401
    assert wrong.json()["error"]["code"] == "INVALID_CREDENTIALS"

    unauth = client.get("/api/auth/me")
    assert unauth.status_code == 401


def test_forgot_password_does_not_leak_account_existence(client: TestClient) -> None:
    resp = client.post("/api/auth/forgot-password", json={"email": "unknown@astrava.space"})
    assert resp.status_code == 200
    assert "password reset link" in resp.json()["message"].lower()
