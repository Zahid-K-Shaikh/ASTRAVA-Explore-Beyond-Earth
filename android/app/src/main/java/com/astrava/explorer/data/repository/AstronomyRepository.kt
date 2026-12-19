package com.astrava.explorer.data.repository

import com.astrava.explorer.core.astronomy.CatalogEntry
import com.astrava.explorer.core.astronomy.LocalAstronomyEngine
import com.astrava.explorer.core.astronomy.PlanetData
import com.astrava.explorer.core.astronomy.SkyObjectPosition
import com.astrava.explorer.core.astronomy.StarCatalogData
import com.astrava.explorer.core.network.AstravaApi
import com.astrava.explorer.core.network.AstronomyEventDto
import com.astrava.explorer.core.storage.CachedObjectEntity
import com.astrava.explorer.core.storage.CatalogCacheDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class SkyResult(
    val objects: List<SkyObjectPosition>,
    val sourceLabel: String,
    val isOffline: Boolean,
)

@Singleton
class AstronomyRepository @Inject constructor(
    private val api: AstravaApi,
    private val catalogCacheDao: CatalogCacheDao,
) {
    /**
     * Fetches live server ephemeris (Astronomy Engine VSOP87/ELP2000), falling back seamlessly
     * to our offline Meeus-based LocalAstronomyEngine when unreachable.
     */
    suspend fun loadSkyPositions(lat: Double, lon: Double): SkyResult = withContext(Dispatchers.IO) {
        try {
            val remote = api.getSky(lat, lon)
            val mapped = remote.objects.map { dto ->
                SkyObjectPosition(
                    id = dto.id,
                    name = dto.name,
                    category = dto.category,
                    subType = dto.subType ?: dto.category,
                    constellation = dto.constellation,
                    distanceLabel = dto.distanceLabel ?: "Not Available",
                    magnitude = dto.magnitude,
                    description = dto.description,
                    raHours = dto.raHours,
                    decDegrees = dto.decDegrees,
                    altitudeDeg = dto.altitudeDeg,
                    azimuthDeg = dto.azimuthDeg,
                    isVisible = dto.isVisible,
                )
            }
            SkyResult(mapped, sourceLabel = "Live • ${remote.source}", isOffline = false)
        } catch (_: Throwable) {
            val local = LocalAstronomyEngine.computeSkySnapshot(lat, lon)
            SkyResult(local, sourceLabel = "Offline • Local Meeus Ephemeris", isOffline = true)
        }
    }

    suspend fun loadUpcomingEvents(): List<AstronomyEventDto> = withContext(Dispatchers.IO) {
        try {
            api.getEvents(limit = 6)
        } catch (_: Throwable) {
            val fmt = DateTimeFormatter.ISO_LOCAL_DATE
            val year = LocalDate.now().year
            listOf(
                AstronomyEventDto(
                    id = "ursids-$year",
                    title = "Ursids Meteor Shower",
                    eventType = "meteor_shower",
                    summary = "Annual minor meteor shower radiating from Ursa Minor.",
                    eventDate = "$year-12-22T22:00:00Z",
                    visibilityNotes = "Best after midnight toward Polaris.",
                    peakMetric = "5–10 meteors/hr",
                ),
                AstronomyEventDto(
                    id = "quadrantids-${year + 1}",
                    title = "Quadrantids Meteor Shower",
                    eventType = "meteor_shower",
                    summary = "Strong early-January meteor shower with brief sharp peak.",
                    eventDate = LocalDate.of(year + 1, 1, 3).format(fmt),
                    visibilityNotes = "Look northeast after midnight.",
                    peakMetric = "Up to 80–120 meteors/hr",
                ),
            )
        }
    }

    suspend fun searchCatalog(query: String, category: String): List<CatalogEntry> = withContext(Dispatchers.IO) {
        try {
            val remote = api.searchObjects(
                query = query,
                category = if (category == "All") null else category,
                limit = 40,
            )
            val entries = remote.items.map { dto ->
                val localMatch = StarCatalogData.allSearchable().firstOrNull { it.id == dto.id }
                CatalogEntry(
                    id = dto.id,
                    name = dto.name,
                    designation = dto.catalogDesignation ?: dto.category.uppercase(),
                    category = dto.category,
                    subType = dto.subType ?: dto.category,
                    constellation = dto.constellation,
                    raHours = dto.raHours,
                    decDegrees = dto.decDegrees,
                    magnitude = dto.magnitude,
                    distanceLabel = dto.distanceLabel ?: "Not Available",
                    diameterLabel = dto.diameterKm?.let { "${"%,.0f".format(it)} km" },
                    massLabel = dto.massLabel,
                    temperatureLabel = dto.temperatureLabel,
                    orbitalPeriodLabel = dto.orbitalPeriodLabel,
                    discoveryInfo = dto.discoveryInfo ?: "Not Available",
                    description = dto.description,
                    facts = dto.factsJson,
                    drawableRes = localMatch?.drawableRes,
                )
            }
            // Cache for offline use
            catalogCacheDao.upsertAll(
                entries.map {
                    CachedObjectEntity(
                        id = it.id,
                        name = it.name,
                        designation = it.designation,
                        category = it.category,
                        subType = it.subType,
                        constellation = it.constellation,
                        distanceLabel = it.distanceLabel,
                        description = it.description,
                    )
                }
            )
            entries
        } catch (_: Throwable) {
            filterLocalCatalog(query, category)
        }
    }

    fun getLocalObjectById(id: String): CatalogEntry? =
        StarCatalogData.allSearchable().firstOrNull { it.id.equals(id, ignoreCase = true) }
            ?: PlanetData.byId(id)?.let { p ->
                CatalogEntry(
                    p.id, p.name, "Planet #${p.orderFromSun}", "planet", p.subType, null, null, null, null,
                    "${"%.1f".format(p.distanceFromSunKm / 1_000_000.0)}M km (from Sun)",
                    "${"%,.0f".format(p.diameterKm)} km", p.massLabel, p.temperatureLabel,
                    "${"%.1f".format(p.orbitalPeriodDays)} days", p.discoveryInfo, p.description, p.facts, p.drawableRes,
                )
            }

    private fun filterLocalCatalog(query: String, category: String): List<CatalogEntry> {
        val catNorm = when (category.lowercase()) {
            "planets" -> "planet"
            "stars" -> "star"
            "galaxies" -> "galaxy"
            "nebulae" -> "nebula"
            "constellations" -> "constellation"
            "satellites" -> "satellite"
            else -> "all"
        }
        val q = query.trim().lowercase()
        return StarCatalogData.allSearchable().filter { entry ->
            val catOk = catNorm == "all" || entry.category == catNorm
            val qOk = q.isEmpty() ||
                entry.name.lowercase().contains(q) ||
                entry.designation.lowercase().contains(q) ||
                (entry.constellation?.lowercase()?.contains(q) == true)
            catOk && qOk
        }
    }
}
