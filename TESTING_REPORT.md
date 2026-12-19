# ASTRAVA — Testing & Error-Fixing Report

Date: 2026-12-19  
Environment: Windows 10 (`D:\App development`), Python `3.12.10`, Portable Temurin JDK `17.0.21.1+2` (existing Java `25.0.4.1` preserved), Gradle `8.10.2` wrapper, Android SDK `35` (`build-tools;35.0.0`, `34.0.0`, `platform-tools` `37.0.3`).

---

## 1. Backend Verification (Executed)

- **Alembic migrations:** `upgrade head` → `downgrade base` → `upgrade head` — **PASSED** (exit code `0`).
- **Ruff lint:** `ruff check app tests --ignore E501` — **All checks passed** (`84` line-length `E501` style notices remain).
- **Pytest suite:** **13 passed, 0 failed** (`2.54s`, 1 upstream Starlette/`httpx2` notice).
- **PostgreSQL config check:** Verified `Settings` accepts `postgresql+psycopg2://...` in production mode (`is_production=True`).
- **Live external integration probes (FastAPI `TestClient`):**
  - `GET /health` → `200 OK` (`database: connected`)
  - `GET /api/astronomy/horizons/jupiter` → `200` (**NASA JPL Horizons System**)
  - `GET /api/satellites?lat=19.076&lon=72.8777` → ISS `live=True` (`422.6 km`, **CelesTrak Live TLE SGP4**), Hubble `live=True` (`464.1 km`, **CelesTrak Live TLE SGP4**)
  - `GET /api/astronomy/sky?lat=19.076&lon=72.8777` → `35` objects (`22` visible), real sunrise/sunset UTC and lunar phase (`109.6°`)
  - `GET /api/astronomy/apod` → gracefully returned `available: false` after upstream `ReadTimeout` on `DEMO_KEY` (no crash, no fabricated data).

---

## 2. Android Compilation, Unit Tests & APK Verification (Executed)

Command executed: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon`  
Result: **`BUILD SUCCESSFUL in 2m 16s`** (`50` actionable tasks).

### Unit Tests (`testDebugUnitTest`)
| Suite | Tests | Failures | Errors | Time |
|---|---:|---:|---:|---:|
| `com.astrava.explorer.AuthValidationTest` | 3 | 0 | 0 | 0.016s |
| `com.astrava.explorer.LocalAstronomyEngineTest` | 5 | 0 | 0 | 0.061s |

Verified assertions:
- `AuthValidationTest`: `validEmailPasses`, `invalidEmailFails`, `registrationPasswordRequiresLengthLetterAndDigit`
- `LocalAstronomyEngineTest`:
  - `polarisAltitudeMatchesObserverLatitude` (San Francisco `37.77°N` → Polaris altitude `35–41°`, azimuth near North)
  - `matchesBackendVsop87ReferenceEphemeris` (offline Kotlin Meeus ephemeris cross-validated against Python `astronomy-engine` VSOP87/ELP2000 for **Sun, Moon, Saturn, Jupiter, Mars, Venus, Sirius, and Betelgeuse**)
  - `skyProjectionCentersTargetWhenPhonePointsAtIt`
  - `objectBehindObserverReturnsNullProjection`
  - `compassDirectionsMapCorrectly`

### APK Integrity & Badging (Executed)
- **File:** `D:\App development\android\app\build\outputs\apk\debug\app-debug.apk`
- **Size:** `36,549,312` bytes (`34.86 MB`)
- **SHA-256:** `5C684E028D3A30B6C8F0AFC6E1CD135CD9562E359AD601561D838377F657FD7A`
- **`apksigner verify --print-certs`:** **PASSED** (`CN=Android Debug`, SHA-256 `c7dc548197bdac0ce588b52261e1b0c24411950e6f8327a0a8fbda43a77b7ca8`)
- **`aapt2 dump badging`:** `package='com.astrava.explorer'`, `versionCode='1'`, `versionName='2.4.0'`, `minSdkVersion='26'`, `targetSdkVersion='35'`, `compileSdkVersion='35'`, `application-label='ASTRAVA'`, `launchable-activity='com.astrava.explorer.MainActivity'`
- **Declared permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `CAMERA`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`

---

## 3. Bugs Found & Fixed (All Phases)

1. **`app/api/astronomy.py`:** Removed stray conditional import line.
2. **`app/services/astronomy_service.py`:** Normalized offset-naive datetimes from `astronomy-engine`'s `.Utc()` to timezone-aware UTC.
3. **`app/database/seed.py`:** Added `db.flush()` before inserting `AstronomyEvent` rows referencing `CelestialObject` FKs under SQLite `PRAGMA foreign_keys=ON`.
4. **`app/core/errors.py`:** Updated deprecated `HTTP_422_UNPROCESSABLE_ENTITY` to `HTTP_422_UNPROCESSABLE_CONTENT`.
5. **`app/services/nasa_service.py`:** Added exception type logging (`type(exc).__name__`) for timeouts with empty messages.
6. **`AuthScreen.kt`:** Wrapped `onSuccess()` navigation inside `LaunchedEffect(state.authenticated)` to avoid navigating during composition.
7. **`ArSkyExplorerScreen.kt`:** Updated `LocalLifecycleOwner` import to `androidx.lifecycle.compose.LocalLifecycleOwner` and removed empty `DisposableEffect`.
8. **`SpaceExplorer3DScreen.kt`:** Removed duplicate `glClear`, removed unused `pow` import, added `GLSurfaceView` lifecycle `onPause`/`onResume` observer, precomputed orbit/ring buffers (zero per-frame allocations), and added planetary axial spin.
9. **`LocalAstronomyEngine.kt`:** Added offline Meeus Chapter 47 geocentric lunar calculation (Sun, Moon, 7 planets, stars, DSOs all work offline).
10. **`ArSkyExplorerScreen.kt`, `ObjectDetailsScreen.kt`, `HomeScreen.kt`:** Fixed Compose Material Extended icon name `Icons.Default.ThreeDRotation` → `Icons.Default._3dRotation` (resolved the sole compile error across all 43 Kotlin files).

---

## 4. Security & Hygiene Checks (Executed)
- No `.env` files committed or present.
- Zero hardcoded API keys (`sk-*`, `AIza*`, `DEMO_KEY`) found in Kotlin sources.
- Zero `TODO`/`FIXME`/`NotImplementedError` placeholders.
- Refresh tokens rotated & stored as SHA-256 digests; Android JWTs stored in `EncryptedSharedPreferences`.

---

## 5. Honest Remaining Limitations (Not Executed Here)
- **No physical Android device or emulator attached** (`adb devices -l` returned empty list). Therefore, live hardware/runtime testing of **CameraX preview, GPS lock, magnetometer/gyroscope tracking, OpenGL ES GPU frame rendering, touch/pinch gestures, voice recognition, screenshot saving, and responsive screen layouts** was **not** executed on a device in this session and must be verified when installing `app-debug.apk`.
- **Android Studio GUI IDE is not installed** on this machine (build was executed via official Gradle `8.10.2` wrapper + Android SDK `35` + portable Temurin JDK `17`). Install Android Studio optionally via `winget install --id Google.AndroidStudio`.
- **NASA APOD (`DEMO_KEY`)** timed out upstream during live testing; supply a personal `NASA_API_KEY` and optional `AI_PROVIDER`/`AI_API_KEY` in `backend\.env` for live APOD and LLM replies.
- **PostgreSQL container** was verified by config validation (`Settings` with `postgresql+psycopg2://...`), not launched locally because Docker is not installed on this machine.
