"""Modular AI Space Assistant grounded strictly in real astronomy data.

Supports OpenAI-compatible and Google Gemini providers via server-side environment
variables. Never exposes API keys to the client. When AI_PROVIDER=disabled or an
upstream LLM fails, provides accurate telemetry-grounded responses using the live
Astronomy Engine and curated NASA/Hipparcos catalogs (never hallucinated positions).
"""

from __future__ import annotations

import logging
from datetime import UTC, datetime
from typing import Any

import httpx

from app.core.config import get_settings
from app.services.astronomy_service import compute_object_position, compute_sky_snapshot
from app.services.planet_catalog import PLANET_RECORDS
from app.services.star_catalog import STAR_AND_DSO_CATALOG

logger = logging.getLogger(__name__)

_SYSTEM_PROMPT = (
    "You are ASTRAVA AI, a concise, scientifically rigorous astrophysics assistant inside "
    "the ASTRAVA AR Sky Explorer app. Use ONLY the provided live telemetry and verified "
    "catalog data when stating celestial positions, altitudes, azimuths, distances, or "
    "visibility. Never fabricate coordinates or measurements. If a live coordinate is not "
    "provided, clearly say you need the observer's location or state that it is unavailable."
)


class AIService:
    """Routes user questions to an LLM provider or the grounded astronomical responder."""

    def _build_grounding_context(
        self,
        message: str,
        context_object_id: str | None,
        lat: float | None,
        lon: float | None,
    ) -> tuple[str, str | None, dict[str, Any]]:
        lower = message.lower()
        catalog_map: dict[str, dict[str, Any]] = {p["id"]: p for p in PLANET_RECORDS}
        for item in STAR_AND_DSO_CATALOG:
            catalog_map[item["id"]] = item

        mentioned_id = context_object_id.lower() if context_object_id else None
        if not mentioned_id:
            for obj_id, obj_data in catalog_map.items():
                if obj_data["name"].lower() in lower or obj_id in lower.split():
                    mentioned_id = obj_id
                    break

        lines: list[str] = [f"UTC Time: {datetime.now(UTC).isoformat()}"]
        telemetry_badge: str | None = None
        meta: dict[str, Any] = {"source": "ASTRAVA Telemetry Engine"}

        if lat is not None and lon is not None:
            lines.append(f"Observer location: lat={lat:.4f}, lon={lon:.4f}")
            sky = compute_sky_snapshot(lat, lon, only_visible=True)
            visible_planets = [o for o in sky["objects"] if o["category"] == "planet" and o["is_visible"]]
            if visible_planets:
                summary = ", ".join(
                    f"{p['name']} (Alt {p['altitude_deg']:+.1f}°, Az {p['azimuth_deg']:.0f}° {p['compass_direction']}, {p['distance_label']})"
                    for p in visible_planets[:5]
                )
                lines.append(f"Visible planets right now: {summary}")
                meta["visible_planets"] = [p["id"] for p in visible_planets]
            else:
                lines.append("Visible planets right now: none above the horizon.")

            if mentioned_id:
                pos = compute_object_position(mentioned_id, lat, lon)
                if pos:
                    telemetry_badge = (
                        f"ALT {pos['altitude_deg']:+.1f}° • {pos['compass_direction']} {pos['azimuth_deg']:.0f}°"
                    )
                    lines.append(
                        f"Live position for {mentioned_id}: alt={pos['altitude_deg']}°, "
                        f"az={pos['azimuth_deg']}° ({pos['compass_direction']}), "
                        f"visible={pos['is_visible']}, constellation={pos.get('constellation')}, "
                        f"distance_km={pos.get('distance_km')}"
                    )
                    meta["object_position"] = pos

        if mentioned_id and mentioned_id in catalog_map:
            obj = catalog_map[mentioned_id]
            lines.append(
                f"Catalog data for {obj['name']}: {obj.get('description', '')} | "
                f"Distance: {obj.get('distance_label', 'Not Available')} | "
                f"Diameter: {obj.get('diameter_km', 'Not Available')} km | "
                f"Temp: {obj.get('temperature_label', 'Not Available')}"
            )
            if not telemetry_badge and obj.get("distance_label"):
                telemetry_badge = obj["distance_label"]
            meta["object_id"] = mentioned_id

        return "\n".join(lines), telemetry_badge, meta

    async def answer(
        self,
        message: str,
        context_object_id: str | None = None,
        lat: float | None = None,
        lon: float | None = None,
        history: list[dict[str, str]] | None = None,
    ) -> dict[str, Any]:
        settings = get_settings()
        context, badge, meta = self._build_grounding_context(message, context_object_id, lat, lon)

        if settings.ai_provider == "openai" and settings.ai_api_key:
            llm_reply = await self._call_openai(settings, message, context, history or [])
            if llm_reply:
                meta["provider"] = f"openai:{settings.ai_model}"
                return {"reply": llm_reply, "telemetry_badge": badge, "metadata": meta}

        if settings.ai_provider == "gemini" and settings.ai_api_key:
            llm_reply = await self._call_gemini(settings, message, context, history or [])
            if llm_reply:
                meta["provider"] = f"gemini:{settings.ai_model}"
                return {"reply": llm_reply, "telemetry_badge": badge, "metadata": meta}

        # Deterministic, strictly grounded astronomical fallback (zero hallucinated facts)
        meta["provider"] = "astrava-grounded-engine"
        reply = self._grounded_reply(message, context_object_id, lat, lon, meta)
        return {"reply": reply, "telemetry_badge": badge, "metadata": meta}

    async def _call_openai(
        self,
        settings,
        message: str,
        context: str,
        history: list[dict[str, str]],
    ) -> str | None:
        messages = [
            {"role": "system", "content": f"{_SYSTEM_PROMPT}\n\nVerified Telemetry:\n{context}"},
            *history[-6:],
            {"role": "user", "content": message},
        ]
        url = f"{settings.ai_api_base_url.rstrip('/')}/chat/completions"
        try:
            async with httpx.AsyncClient(timeout=settings.ai_timeout_seconds) as client:
                resp = await client.post(
                    url,
                    headers={"Authorization": f"Bearer {settings.ai_api_key}"},
                    json={"model": settings.ai_model, "messages": messages, "temperature": 0.3},
                )
                resp.raise_for_status()
                return resp.json()["choices"][0]["message"]["content"].strip()
        except Exception as exc:
            logger.warning("OpenAI provider failed; falling back to grounded responder: %s", exc)
            return None

    async def _call_gemini(
        self,
        settings,
        message: str,
        context: str,
        history: list[dict[str, str]],
    ) -> str | None:
        url = (
            f"https://generativelanguage.googleapis.com/v1beta/models/"
            f"{settings.ai_model}:generateContent"
        )
        contents = []
        for h in history[-6:]:
            role = "model" if h.get("role") == "assistant" else "user"
            contents.append({"role": role, "parts": [{"text": h.get("content", "")}]})
        contents.append({"role": "user", "parts": [{"text": message}]})
        try:
            async with httpx.AsyncClient(timeout=settings.ai_timeout_seconds) as client:
                resp = await client.post(
                    url,
                    params={"key": settings.ai_api_key},
                    json={
                        "systemInstruction": {
                            "parts": [{"text": f"{_SYSTEM_PROMPT}\n\nVerified Telemetry:\n{context}"}]
                        },
                        "contents": contents,
                        "generationConfig": {"temperature": 0.3},
                    },
                )
                resp.raise_for_status()
                data = resp.json()
                return data["candidates"][0]["content"]["parts"][0]["text"].strip()
        except Exception as exc:
            logger.warning("Gemini provider failed; falling back to grounded responder: %s", exc)
            return None

    def _grounded_reply(
        self,
        message: str,
        context_object_id: str | None,
        lat: float | None,
        lon: float | None,
        meta: dict[str, Any],
    ) -> str:
        lower = message.lower()

        if "black hole" in lower:
            return (
                "A black hole is a region of spacetime where gravity is so intense that nothing—"
                "not even light—can escape beyond its event horizon. Stellar-mass black holes form "
                "when massive stars collapse at the end of their lives, while supermassive black holes "
                "(like Sagittarius A* at the Milky Way's center) weigh millions to billions of solar masses."
            )

        if "ring" in lower and "saturn" in lower:
            return (
                "Saturn's main rings span roughly 282,000 km across yet are remarkably thin—often "
                "only 10 to 100 meters thick. They are composed almost entirely of water-ice particles "
                "ranging in size from tiny dust grains to house-sized boulders, sculpted by gravity "
                "and shepherd moons."
            )

        if any(phrase in lower for phrase in ("visible tonight", "planets tonight", "see tonight", "right now")):
            if lat is not None and lon is not None:
                sky = compute_sky_snapshot(lat, lon, only_visible=True)
                planets = [o for o in sky["objects"] if o["category"] == "planet"]
                if not planets:
                    return (
                        "None of the major planets are currently above the horizon from your provided "
                        "coordinates right now. Check back after sunset or explore bright stars and "
                        "deep-sky objects in AR Sky Explorer."
                    )
                listing = "; ".join(
                    f"{p['name']} ({p['compass_direction']} at {p['altitude_deg']:+.1f}°, {p['distance_label']})"
                    for p in planets
                )
                return (
                    f"Based on live ephemeris calculations for your location, these planets are "
                    f"currently above the horizon: {listing}."
                )
            return (
                "Share or enable your observer location so ASTRAVA can compute exact real-time "
                "planetary altitudes and visibility for tonight's sky."
            )

        obj_id = meta.get("object_id") or context_object_id
        if obj_id:
            catalog_map = {p["id"]: p for p in PLANET_RECORDS}
            catalog_map.update({s["id"]: s for s in STAR_AND_DSO_CATALOG})
            obj = catalog_map.get(obj_id.lower())
            if obj:
                parts = [f"{obj['name']}: {obj['description']}"]
                pos = meta.get("object_position")
                if pos:
                    dist_txt = (
                        f"{pos['distance_km'] / 1e6:.2f}M km"
                        if pos.get("distance_km") and pos["distance_km"] >= 1e6
                        else obj.get("distance_label", "Not Available")
                    )
                    vis_txt = "currently above the horizon" if pos["is_visible"] else "currently below the horizon"
                    parts.append(
                        f"Live telemetry: {dist_txt} away, {vis_txt} at Alt {pos['altitude_deg']:+.1f}°, "
                        f"Az {pos['azimuth_deg']:.1f}° ({pos['compass_direction']})."
                    )
                elif obj.get("distance_label"):
                    parts.append(f"Catalog distance: {obj['distance_label']}.")
                if obj.get("facts"):
                    parts.append(f"Key fact: {obj['facts'][0]}")
                return " ".join(parts)

        return (
            "I'm connected to ASTRAVA's live Astronomy Engine and NASA/Hipparcos catalog. "
            "Try asking 'Which planets are visible tonight?', 'Where is Jupiter?', "
            "'Explain Saturn's rings', or 'What is a black hole?' (To enable full conversational LLM "
            "answers, configure AI_PROVIDER and AI_API_KEY in the backend .env file.)"
        )


ai_service = AIService()
