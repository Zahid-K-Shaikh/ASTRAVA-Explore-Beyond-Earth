"""AI Space Assistant, astronomy events, and external API failure resilience tests."""

from __future__ import annotations

from unittest.mock import AsyncMock, patch

from fastapi.testclient import TestClient


def test_ai_chat_grounded_and_history(client: TestClient, auth_headers: dict[str, str]) -> None:
    # Guest chat about visible planets with real observer coordinates
    chat = client.post(
        "/api/ai/chat",
        json={
            "message": "Which planets are visible tonight?",
            "latitude": 37.7749,
            "longitude": -122.4194,
        },
    )
    assert chat.status_code == 200
    body = chat.json()
    assert body["provider"] == "astrava-grounded-engine"
    assert len(body["reply"]) > 20

    # Authenticated contextual chat about Saturn's rings
    auth_chat = client.post(
        "/api/ai/chat",
        json={
            "message": "Explain Saturn's rings",
            "context_object_id": "saturn",
        },
        headers=auth_headers,
    )
    assert auth_chat.status_code == 200
    assert "282,000" in auth_chat.json()["reply"]
    session_id = auth_chat.json()["session_id"]

    hist = client.get("/api/ai/history", params={"session_id": session_id}, headers=auth_headers)
    assert hist.status_code == 200
    assert len(hist.json()) == 2
    assert hist.json()[0]["role"] == "user"
    assert hist.json()[1]["role"] == "assistant"


def test_events_endpoint_returns_upcoming_events(client: TestClient) -> None:
    resp = client.get("/api/astronomy/events", params={"limit": 5})
    assert resp.status_code == 200
    events = resp.json()
    assert len(events) >= 1
    assert all("title" in e and "event_date" in e for e in events)


def test_external_api_failures_degrade_gracefully(client: TestClient) -> None:
    with patch("app.services.nasa_service.httpx.AsyncClient") as mock_http:
        mock_instance = AsyncMock()
        mock_instance.get.side_effect = RuntimeError("Network down")
        mock_http.return_value.__aenter__.return_value = mock_instance

        apod = client.get("/api/astronomy/apod")
        assert apod.status_code == 200
        assert apod.json()["available"] is False

    with patch("app.services.satellite_service.httpx.AsyncClient") as mock_sat_http:
        mock_instance = AsyncMock()
        mock_instance.get.side_effect = RuntimeError("CelesTrak timeout")
        mock_sat_http.return_value.__aenter__.return_value = mock_instance

        iss = client.get("/api/satellites/iss", params={"lat": 19.07, "lon": 72.87})
        assert iss.status_code == 200
        body = iss.json()
        assert body["live_tracking_available"] is False
        assert "unavailable" in body["source"].lower()
