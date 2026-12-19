"""Astronomy calculation, planet, star, search, and satellite endpoint tests."""

from __future__ import annotations

from fastapi.testclient import TestClient


def test_health_endpoint(client: TestClient) -> None:
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "ok"
    assert body["database"] == "connected"


def test_planets_catalog_has_all_eight_planets(client: TestClient) -> None:
    resp = client.get("/api/planets")
    assert resp.status_code == 200
    planets = resp.json()
    assert len(planets) == 8
    assert [p["id"] for p in planets] == [
        "mercury",
        "venus",
        "earth",
        "mars",
        "jupiter",
        "saturn",
        "uranus",
        "neptune",
    ]
    saturn = client.get("/api/planets/saturn")
    assert saturn.status_code == 200
    assert saturn.json()["has_rings"] is True
    assert saturn.json()["confirmed_moons"] == 146

    missing = client.get("/api/planets/krypton")
    assert missing.status_code == 404


def test_real_sky_ephemeris_calculation(client: TestClient) -> None:
    resp = client.get(
        "/api/astronomy/sky",
        params={
            "lat": 37.7749,
            "lon": -122.4194,
            "timestamp": "2026-12-19T04:00:00Z",
        },
    )
    assert resp.status_code == 200
    sky = resp.json()
    assert sky["total_objects"] > 15
    assert "Astronomy Engine" in sky["source"]
    assert sky["sunrise_utc"] is not None
    assert sky["sunset_utc"] is not None
    assert len(sky["constellation_lines"]) >= 1

    # Verify polaris is near North (az ~ 0/360) and altitude ~ observer latitude (37.77 deg)
    polaris = next(o for o in sky["objects"] if o["id"] == "polaris")
    assert 35.0 <= polaris["altitude_deg"] <= 41.0
    assert polaris["azimuth_deg"] <= 5.0 or polaris["azimuth_deg"] >= 355.0

    # Verify invalid coordinates fail cleanly
    invalid = client.get("/api/astronomy/sky", params={"lat": 120.0, "lon": 0.0})
    assert invalid.status_code == 422


def test_object_position_and_visible_filter(client: TestClient) -> None:
    pos = client.get(
        "/api/astronomy/position/jupiter",
        params={"lat": 19.0760, "lon": 72.8777, "timestamp": "2026-12-19T20:00:00Z"},
    )
    assert pos.status_code == 200
    data = pos.json()
    assert -90.0 <= data["altitude_deg"] <= 90.0
    assert 0.0 <= data["azimuth_deg"] <= 360.0
    assert data["distance_au"] > 3.0

    vis = client.get("/api/astronomy/visible", params={"lat": 19.0760, "lon": 72.8777})
    assert vis.status_code == 200
    assert all(obj["is_visible"] for obj in vis.json()["objects"])


def test_search_and_stars_pagination(client: TestClient) -> None:
    search = client.get("/api/astronomy/search", params={"q": "orion"})
    assert search.status_code == 200
    names = [item["name"] for item in search.json()["items"]]
    assert "Orion Nebula" in names

    stars = client.get("/api/stars", params={"limit": 5, "offset": 0})
    assert stars.status_code == 200
    assert len(stars.json()["items"]) == 5
    assert stars.json()["total"] > 10

    sirius = client.get("/api/stars/sirius")
    assert sirius.status_code == 200
    assert sirius.json()["constellation"] == "Canis Major"
