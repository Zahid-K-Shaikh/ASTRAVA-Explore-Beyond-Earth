# ASTRAVA — Explore Beyond Earth

**AI-Powered Augmented Reality Space Explorer**

ASTRAVA is a full-stack Android astronomy application that lets users point their phone toward the real night sky to identify planets, bright stars, constellations, galaxies, nebulae, and orbiting satellites—paired with an interactive OpenGL ES 3.0 3D Solar System, an offline Meeus ephemeris engine, and a telemetry-grounded AI Space Assistant.

---

## Features

- **AR Sky Explorer (CameraX + Sensor Fusion):** Live camera overlay with real-time `Alt/Az` projection, `TYPE_ROTATION_VECTOR` / Accelerometer+Magnetometer fusion, `GeomagneticField` true-north correction, compass calibration alerts, constellation lines, Night Vision red-shift mode, true angular FOV zoom (`70°`–`17.5°`), screenshot capture, and manual touch-pan fallback on sensorless devices.
- **3D Space Explorer (OpenGL ES 3.0):** Interactive lit 3D Solar System featuring the Sun, all 8 planets, axial spin, tilted translucent rings for Saturn & Uranus, elliptical orbits, background starfield dome, drag-to-orbit, pinch-to-zoom, and pause/play controls (clearly labeled not to scale).
- **Accurate Astronomy Engine (Online + Offline):**
  - Backend: `astronomy-engine` (VSOP87/ELP2000), Hipparcos J2000 & Messier catalogs, sunrise/sunset, Full Moon dates, JPL Horizons lookup, and live CelesTrak TLE/`sgp4` tracking for ISS & Hubble.
  - Android: Built-in pure-Kotlin Meeus ephemeris (`LocalAstronomyEngine.kt`) covering the Sun, Moon, planets, bright stars, and deep-sky objects with zero network dependency.
- **Solar System & Planet Comparison:** Dedicated 8-planet catalog with NASA Planetary Fact Sheet metrics and an interactive side-by-side **Compare Planets** dialog.
- **AI Space Assistant:** Context-aware chat backed by a modular server-side OpenAI/Gemini adapter (`AI_PROVIDER`, `AI_API_KEY`) with a live-telemetry grounded responder fallback, Room persistence, suggested prompts, and Android voice input.
- **Search, Discover, Favorites & Offline Cache:** Category-filtered catalog search, recent searches, Room offline caching, DataStore preferences, and exploration history.
- **Authentication & Guest Mode:** Register, login, forgot/reset password, JWT access + rotating SHA-256 refresh tokens, `EncryptedSharedPreferences` token storage, plus full offline guest exploration.
- **14 Complete Compose Screens:** Splash, 3-slide Onboarding, Auth, Permissions Setup, Home Dashboard, AR Sky Explorer, Object Details, 3D Space Explorer, Solar System, AI Space Assistant, Search & Discover, Favorites, Profile, and Settings.

---

## Screenshots

> Add real device or emulator captures inside `docs/screenshots/` once installed on an Android device (none are fabricated here).

| Screen | Preview | Screen | Preview |
|---|---|---|---|
| Splash & Onboarding | `docs/screenshots/splash.png` | AR Sky Explorer | `docs/screenshots/ar_sky.png` |
| Home Dashboard | `docs/screenshots/home.png` | 3D Space Explorer | `docs/screenshots/space_3d.png` |
| Solar System | `docs/screenshots/solar_system.png` | AI Space Assistant | `docs/screenshots/ai_assistant.png` |

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Android Frontend** | Kotlin `2.1.0`, Jetpack Compose (BOM `2024.12.01`), Material 3, Navigation Compose, MVVM, Coroutines & Flow, Hilt `2.53.1` (KSP), Retrofit `2.11.0`, OkHttp `4.12.0`, Kotlinx Serialization, Room `2.6.1`, DataStore, `EncryptedSharedPreferences`, CameraX `1.4.1`, Play Services Location, OpenGL ES 3.0, Coil |
| **Backend API** | Python `3.12`, FastAPI, Pydantic v2, SQLAlchemy `2.0`, Alembic migrations, PostgreSQL `16` (SQLite dev fallback), `bcrypt`, `python-jose` (JWT), `httpx`, `uvicorn` |
| **Astronomy & Tracking** | `astronomy-engine` (VSOP87/ELP2000), `sgp4` + CelesTrak TLE, NASA APOD & Image Library, JPL Horizons, custom Kotlin Meeus engine |
| **AI & DevOps** | Modular server-side OpenAI / Gemini adapter + grounded telemetry fallback, Docker Compose, Ruff, Pytest, JUnit, Gradle `8.10.2` wrapper |

---

## Documentation

- [API_DOCS.md](API_DOCS.md) — Complete REST endpoint reference & error response format
- [TESTING_REPORT.md](TESTING_REPORT.md) — Executed backend/Android test results, bugs fixed, and honest limitations

---

## Project Structure

```text
.
├── android/                  # Kotlin + Jetpack Compose Android application
│   ├── gradlew / gradlew.bat # Official Gradle 8.10.2 wrapper
│   ├── gradle/libs.versions.toml
│   └── app/src/main/
│       ├── res/drawable-nodpi/   # High-res astronomy drawables (incl. Saturn, Mars, Jupiter, Orion, Andromeda)
│       └── java/com/astrava/explorer/
│           ├── core/
│           │   ├── astronomy/    # Pure-Kotlin Meeus ephemeris engine + Hipparcos J2000 catalog
│           │   ├── sensor/       # RotationVector / Accel+Mag fusion + GeomagneticField true-north
│           │   ├── network/      # Retrofit + OkHttp + JWT interceptor + error mapping
│           │   └── storage/      # Room offline DB + DataStore prefs + EncryptedSharedPreferences
│           ├── data/repository/  # Auth, Astronomy, Favorites, AI repositories (offline-first)
│           └── ui/screens/       # All 14 Compose screens + OpenGL ES 3.0 3D solar system
├── backend/                  # FastAPI REST backend
│   ├── app/
│   │   ├── api/              # auth, users, astronomy, planets, stars, satellites, favorites, ai_assistant
│   │   ├── core/             # config, bcrypt/JWT security, rate limiting, logging redaction, errors
│   │   ├── database/         # SQLAlchemy engine, base mixin, idempotent catalog seeder
│   │   ├── models/           # 10 core domain tables + refresh/reset token tables
│   │   ├── schemas/          # Pydantic v2 validation schemas
│   │   └── services/         # Astronomy Engine, SGP4/CelesTrak, NASA APOD, JPL Horizons, AI adapter
│   ├── alembic/              # Database migrations (0001_initial_schema.py)
│   ├── tests/                # Pytest test suite (auth, astronomy, favorites, AI, failure resilience)
│   ├── .env.example
│   ├── Dockerfile
│   └── requirements.txt
├── docker-compose.yml        # PostgreSQL 16 + FastAPI backend stack
├── API_DOCS.md               # REST endpoint reference
├── TESTING_REPORT.md         # Actual executed verification results & environment limitations
└── .gitignore                # Excludes secrets, .env, .venv, local.properties, DBs, and build artifacts
```

---

## Visual Design System (from Stitch Reference)

- **Primary Background:** `#050816`
- **Secondary Background:** `#0B1225`
- **Accent Blue (Primary):** `#4D8DFF`
- **Accent Purple (Secondary):** `#9875FF`
- **Success / Tertiary:** `#38D399`
- **Error:** `#FF6B7A`
- **Primary Text:** `#FFFFFF`
- **Secondary Text:** `#9BA8C7`
- Optional **Night Vision Red Theme** for dark-adapted stargazing.

---

## 1. Starting the Backend

### Option A: Local Python Virtual Environment (Quickest)

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\pip.exe install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Interactive OpenAPI documentation is automatically served at:
- Swagger UI: `http://localhost:8000/docs`
- ReDoc: `http://localhost:8000/redoc`
- Health check: `http://localhost:8000/health`

By default (when `DATABASE_URL` is unset), the backend uses SQLite (`astrava_dev.db`) and automatically seeds the verified NASA Planetary Fact Sheet, Hipparcos J2000 bright stars, Messier deep-sky objects, and upcoming meteor/lunar events.

### Option B: PostgreSQL + Docker Compose

```powershell
Copy-Item backend\.env.example backend\.env
# Edit backend\.env with a strong JWT_SECRET_KEY, POSTGRES_PASSWORD, and optional API keys
docker compose up --build
```

### Running Database Migrations Manually

```powershell
cd backend
.\.venv\Scripts\python.exe -m alembic upgrade head
```

---

## 2. Configuring Environment Variables & API Keys

Copy `backend/.env.example` to `backend/.env` (never commit `.env`):

| Variable | Description | Default |
|---|---|---|
| `DATABASE_URL` | PostgreSQL SQLAlchemy DSN | `sqlite:///./astrava_dev.db` |
| `JWT_SECRET_KEY` | Random secret (>= 32 chars) for HS256 JWT signing | Ephemeral dev secret |
| `NASA_API_KEY` | Free key from https://api.nasa.gov/ | `DEMO_KEY` |
| `AI_PROVIDER` | `disabled`, `openai`, or `gemini` | `disabled` (grounded telemetry engine) |
| `AI_API_KEY` | Server-side LLM key (NEVER placed in Android code) | empty |
| `AI_MODEL` | e.g., `gpt-4o-mini` or `gemini-2.0-flash` | `gpt-4o-mini` |
| `CORS_ORIGINS` | Allowed web origins | `http://localhost:3000,http://10.0.2.2:8000` |

> When `AI_PROVIDER=disabled` or the upstream LLM is unreachable, ASTRAVA AI seamlessly responds using real-time **Astronomy Engine** calculations and verified catalog facts instead of inventing coordinates.

---

## 3. Running, Building & Installing the Android App

### Prerequisites
- **JDK 17** (Temurin 17 recommended; AGP `8.7.3` requires JDK 17)
- **Android SDK 35** (`platforms;android-35`, `build-tools;35.0.0`, `platform-tools`)
- **Android Studio** (optional, recommended for emulator/device debugging) — open the `android/` directory and let Gradle sync.
- `android/local.properties` (auto-created by Android Studio, excluded from Git) pointing `sdk.dir` to your Android SDK.

### Build & Run Tests from CLI

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon   # Windows
./gradlew testDebugUnitTest assembleDebug --no-daemon       # macOS / Linux
```

- **Debug APK output:** `android/app/build/outputs/apk/debug/app-debug.apk` (`com.astrava.explorer` • `v2.4.0` • `minSdk 26` • `targetSdk 35`)
- **Android Emulator backend URL:** Default `http://10.0.2.2:8000/` works automatically.
- **Physical Phone backend URL:** Rebuild with `-PASTRAVA_API_BASE_URL=http://<YOUR_LAN_IP>:8000/` (use HTTPS in production).

### Install on a Device or Emulator

```powershell
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
```

---

## 4. Testing

See [TESTING_REPORT.md](TESTING_REPORT.md) for full details and bug-fix history.

```powershell
# Backend tests, lint & migration checks
cd backend
.\.venv\Scripts\python.exe -m pytest -v
.\.venv\Scripts\python.exe -m ruff check app tests --ignore E501
.\.venv\Scripts\python.exe -m alembic upgrade head

# Android unit tests
cd ..\android
.\gradlew.bat testDebugUnitTest --no-daemon
```

**Latest Verified Results:**
- **Backend (`pytest`):** `13 passed, 0 failed` (auth, JWT refresh rotation, astronomy ephemeris, favorites CRUD, AI grounded responses, external API failure fallback)
- **Alembic Migrations:** `upgrade head` → `downgrade base` → `upgrade head` passed
- **Android (`testDebugUnitTest`):** `8 passed, 0 failed` (`AuthValidationTest` 3/3, `LocalAstronomyEngineTest` 5/5 cross-checked against VSOP87/ELP2000 reference ephemeris)
- **Android Build (`assembleDebug`):** `BUILD SUCCESSFUL` — signed debug APK verified with `apksigner`

---

## 5. Testing the AR Experience

- **Real Device (recommended):** Grant Camera & Location permissions in Permissions Setup. Move the phone in a figure-8 if the low-accuracy compass calibration banner appears. Pinch or tap `+ / −` to change the true angular field of view (70° wide down to 17.5° zoomed).
- **Emulator / Sensorless Devices:** ASTRAVA automatically detects missing orientation hardware and enables **manual touch-drag panning** across the night sky over the backdrop, plus a manual latitude/longitude dialog inside **Settings**.
- **Offline Testing:** Disconnect Wi-Fi/backend — ASTRAVA transparently switches to its built-in pure-Kotlin Meeus ephemeris (`LocalAstronomyEngine.kt`) and Room-cached catalog/favorites.

---

## 6. Security Notes

- Passwords hashed with `bcrypt` (cost factor 12).
- Refresh tokens rotated on every refresh and stored strictly as SHA-256 digests.
- Android JWT tokens stored via `EncryptedSharedPreferences` (AES-256-GCM MasterKey).
- No API keys are embedded inside Android source code.
- Rate limiting enabled on all API routes (stricter limit on `/api/auth/*`).
- Sensitive headers/fields redacted from centralized backend logs.
