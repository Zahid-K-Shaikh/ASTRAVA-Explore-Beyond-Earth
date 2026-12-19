# ASTRAVA REST API Reference

Base URL: `http://localhost:8000` (local) / `http://10.0.2.2:8000` (Android Emulator)  
Interactive OpenAPI / Swagger UI: `GET /docs`

---

## System
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/health` | Public | Database connectivity and service version |

## Authentication (`/api/auth`)
| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Create user account + preferences, return JWT access & refresh tokens |
| `POST` | `/api/auth/login` | Public | Verify bcrypt password, issue JWT token pair |
| `POST` | `/api/auth/refresh` | Public | Rotate refresh token (old token revoked) |
| `POST` | `/api/auth/logout` | Bearer | Revoke refresh token |
| `POST` | `/api/auth/forgot-password` | Public | Create hashed reset token (does not leak account existence) |
| `POST` | `/api/auth/reset-password` | Public | Consume reset token, update password, revoke active sessions |
| `GET` | `/api/auth/me` | Bearer | Return authenticated user profile & exploration counts |

## Users (`/api/users`)
| Method | Path | Auth | Description |
|---|---|---|---|
| `PATCH` | `/api/users/me` | Bearer | Update full name or explorer title |
| `GET` | `/api/users/me/preferences` | Bearer | Get persisted user settings |
| `PUT` | `/api/users/me/preferences` | Bearer | Replace user settings |
| `GET` | `/api/users/me/history` | Bearer | Recent exploration history |
| `POST` | `/api/users/me/history` | Bearer | Record object view (`ar`, `3d`, `search`, `details`, `solar`) |

## Astronomy (`/api/astronomy`)
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/astronomy/sky?lat=&lon=&elevation_m=&timestamp=` | Public | Full live sky snapshot (Sun, Moon, 7 planets, bright stars, DSOs, constellation segments, sunrise/sunset) |
| `GET` | `/api/astronomy/visible?lat=&lon=` | Public | Only objects currently above the horizon (`altitude > 0°`) |
| `GET` | `/api/astronomy/search?q=&category=&limit=&offset=` | Optional Bearer | Paginated search across planets, stars, galaxies, nebulae, constellations, satellites |
| `GET` | `/api/astronomy/object/{id}` | Public | Full scientific catalog record |
| `GET` | `/api/astronomy/position/{id}?lat=&lon=` | Public | Live RA/Dec, Alt/Az, distance, constellation, rise/set UTC |
| `GET` | `/api/astronomy/events?limit=` | Public | Upcoming meteor showers and computed Full Moon dates |
| `GET` | `/api/astronomy/apod` | Public | Cached NASA APOD with graceful offline fallback |
| `GET` | `/api/astronomy/horizons/{id}` | Public | Cached JPL Horizons summary lookup |

## Planets, Stars & Satellites
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/planets` | Public | All 8 planets ordered from Sun (NASA Planetary Fact Sheet) |
| `GET` | `/api/planets/{id}` | Public | Detailed planetary record |
| `GET` | `/api/stars?constellation=&limit=&offset=` | Public | Paginated J2000 star catalog |
| `GET` | `/api/stars/{id}` | Public | Star details |
| `GET` | `/api/satellites?lat=&lon=` | Public | Live SGP4/CelesTrak positions for ISS & Hubble (marks unavailable if unreachable) |
| `GET` | `/api/satellites/{id}?lat=&lon=` | Public | Single satellite orbital state & observer look angles |

## Favorites (`/api/favorites`)
| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/favorites` | Bearer | List user's saved celestial objects |
| `POST` | `/api/favorites` | Bearer | Save object (idempotent upsert with optional note) |
| `DELETE` | `/api/favorites/{id_or_object_id}` | Bearer | Remove favorite |

## AI Space Assistant (`/api/ai`)
| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/ai/chat` | Optional Bearer | Context-aware Q&A grounded in live ephemeris & catalog data |
| `GET` | `/api/ai/history?session_id=&limit=` | Bearer | Retrieve persisted chat history |

## Consistent Error Format
```json
{
  "error": {
    "code": "EMAIL_ALREADY_EXISTS",
    "message": "An account with this email address already exists.",
    "request_id": "..."
  }
}
```
