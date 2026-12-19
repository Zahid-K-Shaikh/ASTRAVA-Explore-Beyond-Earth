package com.astrava.explorer.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterBody(
    @SerialName("full_name") val fullName: String,
    val email: String,
    val password: String,
)

@Serializable
data class LoginBody(
    val email: String,
    val password: String,
)

@Serializable
data class RefreshBody(
    @SerialName("refresh_token") val refreshToken: String,
)

@Serializable
data class ForgotPasswordBody(
    val email: String,
)

@Serializable
data class MessageDto(
    val message: String,
)

@Serializable
data class UserSummaryDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("explorer_title") val explorerTitle: String = "Stargazer",
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("favorites_count") val favoritesCount: Int = 0,
    @SerialName("explored_count") val exploredCount: Int = 0,
)

@Serializable
data class AuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String = "bearer",
    @SerialName("expires_at") val expiresAt: String,
    val user: UserSummaryDto,
)

@Serializable
data class CelestialObjectDto(
    val id: String,
    val name: String,
    @SerialName("catalog_designation") val catalogDesignation: String? = null,
    val category: String,
    @SerialName("sub_type") val subType: String? = null,
    val description: String = "",
    val constellation: String? = null,
    @SerialName("ra_hours") val raHours: Double? = null,
    @SerialName("dec_degrees") val decDegrees: Double? = null,
    val magnitude: Double? = null,
    @SerialName("distance_label") val distanceLabel: String? = null,
    @SerialName("diameter_km") val diameterKm: Double? = null,
    @SerialName("mass_label") val massLabel: String? = null,
    @SerialName("temperature_label") val temperatureLabel: String? = null,
    @SerialName("orbital_period_label") val orbitalPeriodLabel: String? = null,
    @SerialName("discovery_info") val discoveryInfo: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("facts_json") val factsJson: List<String> = emptyList(),
    val source: String = "ASTRAVA Catalog",
)

@Serializable
data class PaginatedObjectsDto(
    val total: Int,
    val limit: Int,
    val offset: Int,
    val items: List<CelestialObjectDto>,
)

@Serializable
data class PlanetDto(
    val id: String,
    @SerialName("order_from_sun") val orderFromSun: Int,
    val name: String,
    @SerialName("planet_type") val planetType: String,
    val description: String,
    @SerialName("semi_major_axis_au") val semiMajorAxisAu: Double,
    @SerialName("distance_from_sun_km") val distanceFromSunKm: Double,
    @SerialName("diameter_km") val diameterKm: Double? = null,
    @SerialName("mass_kg_label") val massKgLabel: String,
    @SerialName("gravity_m_s2") val gravityMs2: Double,
    @SerialName("orbital_period_days") val orbitalPeriodDays: Double,
    @SerialName("rotation_period_hours") val rotationPeriodHours: Double,
    @SerialName("mean_temperature_c") val meanTemperatureC: Double,
    @SerialName("confirmed_moons") val confirmedMoons: Int,
    @SerialName("atmosphere_summary") val atmosphereSummary: String,
    @SerialName("has_rings") val hasRings: Boolean,
    val facts: List<String> = emptyList(),
)

@Serializable
data class AstronomyEventDto(
    val id: String,
    val title: String,
    @SerialName("event_type") val eventType: String,
    val summary: String,
    @SerialName("event_date") val eventDate: String,
    @SerialName("visibility_notes") val visibilityNotes: String,
    @SerialName("peak_metric") val peakMetric: String? = null,
    @SerialName("related_object_id") val relatedObjectId: String? = null,
)

@Serializable
data class SkyObjectDto(
    val id: String,
    val name: String,
    val category: String,
    @SerialName("sub_type") val subType: String? = null,
    val constellation: String? = null,
    @SerialName("distance_label") val distanceLabel: String? = null,
    val magnitude: Double? = null,
    val description: String = "",
    @SerialName("ra_hours") val raHours: Double,
    @SerialName("dec_degrees") val decDegrees: Double,
    @SerialName("altitude_deg") val altitudeDeg: Double,
    @SerialName("azimuth_deg") val azimuthDeg: Double,
    @SerialName("is_visible") val isVisible: Boolean,
)

@Serializable
data class SkySnapshotDto(
    @SerialName("timestamp_utc") val timestampUtc: String,
    val source: String,
    @SerialName("sunrise_utc") val sunriseUtc: String? = null,
    @SerialName("sunset_utc") val sunsetUtc: String? = null,
    @SerialName("total_objects") val totalObjects: Int,
    @SerialName("visible_count") val visibleCount: Int,
    val objects: List<SkyObjectDto>,
)

@Serializable
data class FavoriteCreateBody(
    @SerialName("object_id") val objectId: String,
    val note: String? = null,
)

@Serializable
data class FavoriteItemDto(
    val id: String,
    @SerialName("object_id") val objectId: String,
    val note: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("celestial_object") val celestialObject: CelestialObjectDto,
)

@Serializable
data class AIChatBody(
    val message: String,
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("context_object_id") val contextObjectId: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

@Serializable
data class AIChatResponseDto(
    @SerialName("session_id") val sessionId: String,
    val reply: String,
    @SerialName("telemetry_badge") val telemetryBadge: String? = null,
    val provider: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class SatelliteDto(
    val id: String,
    val name: String,
    val designation: String,
    @SerialName("live_tracking_available") val liveTrackingAvailable: Boolean,
    val source: String,
    @SerialName("altitude_km") val altitudeKm: Double? = null,
    @SerialName("velocity_km_s") val velocityKmS: Double? = null,
    @SerialName("observer_altitude_deg") val observerAltitudeDeg: Double? = null,
    @SerialName("observer_azimuth_deg") val observerAzimuthDeg: Double? = null,
    @SerialName("status_message") val statusMessage: String? = null,
)

@Serializable
data class ExplorationLogBody(
    @SerialName("object_id") val objectId: String,
    @SerialName("source_mode") val sourceMode: String = "details",
)
