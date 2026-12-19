"""Favorites CRUD, user profile, preferences, and exploration history tests."""

from __future__ import annotations

from fastapi.testclient import TestClient


def test_favorites_full_crud(client: TestClient, auth_headers: dict[str, str]) -> None:
    # Add favorite
    create = client.post(
        "/api/favorites",
        json={"object_id": "saturn", "note": "Rings look crisp tonight"},
        headers=auth_headers,
    )
    assert create.status_code == 201
    fav_id = create.json()["id"]
    assert create.json()["celestial_object"]["name"] == "Saturn"

    # Re-adding updates note instead of duplicating
    dup = client.post(
        "/api/favorites",
        json={"object_id": "saturn", "note": "Updated note"},
        headers=auth_headers,
    )
    assert dup.status_code == 201
    assert dup.json()["id"] == fav_id
    assert dup.json()["note"] == "Updated note"

    # Unknown object fails 404
    bad = client.post("/api/favorites", json={"object_id": "death-star"}, headers=auth_headers)
    assert bad.status_code == 404

    listing = client.get("/api/favorites", headers=auth_headers)
    assert listing.status_code == 200
    assert len(listing.json()) == 1

    # Delete
    deleted = client.delete(f"/api/favorites/{fav_id}", headers=auth_headers)
    assert deleted.status_code == 204
    assert client.get("/api/favorites", headers=auth_headers).json() == []


def test_preferences_and_exploration_history(client: TestClient, auth_headers: dict[str, str]) -> None:
    prefs = client.get("/api/users/me/preferences", headers=auth_headers)
    assert prefs.status_code == 200
    assert prefs.json()["measurement_units"] == "metric"

    updated = client.put(
        "/api/users/me/preferences",
        json={
            "night_vision_enabled": False,
            "notifications_enabled": True,
            "event_alerts_enabled": True,
            "measurement_units": "imperial",
            "language": "en",
            "ar_constellation_lines": True,
            "ar_compass_hud": True,
            "share_approximate_location": False,
        },
        headers=auth_headers,
    )
    assert updated.status_code == 200
    assert updated.json()["measurement_units"] == "imperial"
    assert updated.json()["night_vision_enabled"] is False

    log_resp = client.post(
        "/api/users/me/history",
        json={"object_id": "m42", "source_mode": "ar"},
        headers=auth_headers,
    )
    assert log_resp.status_code == 201

    hist = client.get("/api/users/me/history", headers=auth_headers)
    assert hist.status_code == 200
    assert len(hist.json()) == 1
    assert hist.json()[0]["object_id"] == "m42"

    me = client.get("/api/auth/me", headers=auth_headers)
    assert me.json()["explored_count"] == 1
