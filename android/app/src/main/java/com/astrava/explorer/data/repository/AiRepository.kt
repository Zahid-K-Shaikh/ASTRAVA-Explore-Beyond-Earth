package com.astrava.explorer.data.repository

import com.astrava.explorer.core.astronomy.LocalAstronomyEngine
import com.astrava.explorer.core.astronomy.PlanetData
import com.astrava.explorer.core.network.AIChatBody
import com.astrava.explorer.core.network.AstravaApi
import com.astrava.explorer.core.storage.ChatDao
import com.astrava.explorer.core.storage.ChatMessageEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiRepository @Inject constructor(
    private val api: AstravaApi,
    private val chatDao: ChatDao,
) {
    private var activeSessionId: String? = null

    fun observeMessages(): Flow<List<ChatMessageEntity>> = chatDao.observeMessages()

    suspend fun sendMessage(
        text: String,
        contextObjectId: String? = null,
        lat: Double? = null,
        lon: Double? = null,
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        chatDao.insert(
            ChatMessageEntity(
                sessionId = activeSessionId ?: "local",
                role = "user",
                content = trimmed,
            )
        )

        try {
            val response = api.chat(
                AIChatBody(
                    message = trimmed,
                    sessionId = activeSessionId,
                    contextObjectId = contextObjectId,
                    latitude = lat,
                    longitude = lon,
                )
            )
            activeSessionId = response.sessionId
            chatDao.insert(
                ChatMessageEntity(
                    sessionId = response.sessionId,
                    role = "assistant",
                    content = response.reply,
                    telemetryBadge = response.telemetryBadge,
                )
            )
        } catch (_: Throwable) {
            val (reply, badge) = buildOfflineGroundedReply(trimmed, lat, lon)
            chatDao.insert(
                ChatMessageEntity(
                    sessionId = activeSessionId ?: "offline",
                    role = "assistant",
                    content = reply,
                    telemetryBadge = badge,
                )
            )
        }
    }

    private fun buildOfflineGroundedReply(prompt: String, lat: Double?, lon: Double?): Pair<String, String?> {
        val lower = prompt.lowercase()
        if ("visible" in lower || "tonight" in lower) {
            val sky = LocalAstronomyEngine.computeSkySnapshot(lat ?: 37.7749, lon ?: -122.4194)
            val planets = sky.filter { it.category == "planet" && it.isVisible }
            val text = if (planets.isEmpty()) {
                "Offline calculation shows no major planets above the horizon right now from your active coordinates."
            } else {
                val list = planets.joinToString("; ") {
                    "${it.name} (${LocalAstronomyEngine.azimuthToCompass(it.azimuthDeg)} at ${"%+.0f".format(it.altitudeDeg)}°, ${it.distanceLabel})"
                }
                "Offline ephemeris shows these planets currently above your horizon: $list."
            }
            return text to "Offline Ephemeris"
        }
        if ("ring" in lower && "saturn" in lower) {
            return "Saturn's icy rings span roughly 282,000 km across yet are often under 10 meters thick, sculpted by shepherd moons." to "1.43B km • Saturn"
        }
        if ("black hole" in lower) {
            return "A black hole is a region of spacetime where gravity prevents even light from escaping beyond its event horizon." to "Astrophysics"
        }
        val matchedPlanet = PlanetData.all.firstOrNull { lower.contains(it.name.lowercase()) }
        if (matchedPlanet != null) {
            return "${matchedPlanet.name}: ${matchedPlanet.description} ${matchedPlanet.facts.firstOrNull().orEmpty()}" to matchedPlanet.type
        }
        return "Backend is currently unreachable, so I answered offline. Ask about any planet, Saturn's rings, black holes, or which planets are visible tonight." to "Offline Mode"
    }
}
