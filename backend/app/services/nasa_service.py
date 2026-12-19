"""NASA Open APIs (APOD & Image Library) and JPL Horizons clients with caching & graceful fallback."""

from __future__ import annotations

import logging
import time
from typing import Any

import httpx

from app.core.config import get_settings

logger = logging.getLogger(__name__)


class NasaService:
    """Cached client for NASA APOD and NASA Image & Video Library."""

    def __init__(self) -> None:
        self._apod_cache: tuple[float, dict[str, Any]] | None = None
        self._image_cache: dict[str, tuple[float, list[dict[str, Any]]]] = {}

    async def get_apod(self) -> dict[str, Any]:
        settings = get_settings()
        now = time.monotonic()
        if self._apod_cache and (now - self._apod_cache[0]) < settings.nasa_cache_ttl_seconds:
            return {**self._apod_cache[1], "cached": True}

        url = f"{settings.nasa_api_base_url}/planetary/apod"
        try:
            async with httpx.AsyncClient(timeout=8.0) as client:
                resp = await client.get(url, params={"api_key": settings.nasa_api_key})
                if resp.status_code == 429:
                    logger.warning("NASA APOD rate limit reached")
                    raise RuntimeError("NASA API rate limit reached")
                resp.raise_for_status()
                raw = resp.json()
            data = {
                "title": raw.get("title"),
                "date": raw.get("date"),
                "explanation": raw.get("explanation"),
                "media_type": raw.get("media_type"),
                "url": raw.get("url"),
                "hdurl": raw.get("hdurl"),
                "copyright": raw.get("copyright"),
                "source": "NASA Astronomy Picture of the Day (APOD)",
                "available": True,
                "cached": False,
            }
            self._apod_cache = (now, data)
            return data
        except Exception as exc:
            logger.warning("NASA APOD request failed: %s: %s", type(exc).__name__, exc)
            if self._apod_cache:
                return {**self._apod_cache[1], "cached": True, "stale": True}
            return {
                "title": None,
                "date": None,
                "explanation": "NASA APOD is currently unavailable. Cached astronomy catalog remains accessible.",
                "available": False,
                "cached": False,
                "source": "NASA APOD (unreachable)",
            }

    async def search_images(self, query: str, limit: int = 4) -> list[dict[str, Any]]:
        settings = get_settings()
        key = f"{query.strip().lower()}:{limit}"
        now = time.monotonic()
        cached = self._image_cache.get(key)
        if cached and (now - cached[0]) < settings.nasa_cache_ttl_seconds:
            return cached[1]

        url = f"{settings.nasa_image_api_url}/search"
        try:
            async with httpx.AsyncClient(timeout=8.0) as client:
                resp = await client.get(url, params={"q": query, "media_type": "image"})
                resp.raise_for_status()
                items = resp.json().get("collection", {}).get("items", [])[:limit]
            results = []
            for item in items:
                data = (item.get("data") or [{}])[0]
                links = item.get("links") or []
                thumb = links[0].get("href") if links else None
                if thumb:
                    results.append(
                        {
                            "nasa_id": data.get("nasa_id"),
                            "title": data.get("title"),
                            "description": (data.get("description") or "")[:240],
                            "image_url": thumb,
                            "date_created": data.get("date_created"),
                        }
                    )
            self._image_cache[key] = (now, results)
            return results
        except Exception as exc:
            logger.warning("NASA Image Library search failed for '%s': %s", query, exc)
            return cached[1] if cached else []


class JplHorizonsService:
    """Optional verification client for JPL Horizons ephemeris summaries."""

    HORIZONS_IDS = {
        "mercury": "199",
        "venus": "299",
        "mars": "499",
        "jupiter": "599",
        "saturn": "699",
        "uranus": "799",
        "neptune": "899",
        "sun": "10",
        "moon": "301",
    }

    def __init__(self) -> None:
        self._cache: dict[str, tuple[float, dict[str, Any]]] = {}

    async def get_summary(self, object_id: str) -> dict[str, Any] | None:
        settings = get_settings()
        target = self.HORIZONS_IDS.get(object_id.strip().lower())
        if not target:
            return None

        now = time.monotonic()
        cached = self._cache.get(target)
        if cached and (now - cached[0]) < settings.horizons_cache_ttl_seconds:
            return cached[1]

        params = {
            "format": "json",
            "COMMAND": f"'{target}'",
            "OBJ_DATA": "YES",
            "MAKE_EPHEM": "NO",
        }
        try:
            async with httpx.AsyncClient(timeout=8.0) as client:
                resp = await client.get(settings.jpl_horizons_url, params=params)
                resp.raise_for_status()
                payload = resp.json()
            summary = {
                "target_id": target,
                "source": "NASA JPL Horizons System",
                "available": True,
                "excerpt": str(payload.get("result", ""))[:500],
            }
            self._cache[target] = (now, summary)
            return summary
        except Exception as exc:
            logger.warning("JPL Horizons lookup failed for %s: %s", object_id, exc)
            return cached[1] if cached else None


nasa_service = NasaService()
jpl_service = JplHorizonsService()
