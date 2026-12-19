package com.astrava.explorer.core.astronomy

import kotlin.math.*

/**
 * Pure-Kotlin astronomical coordinate & ephemeris engine implementing Meeus algorithms:
 * - Julian Date & Greenwich/Local Mean Sidereal Time (GMST/LMST)
 * - Keplerian heliocentric orbital propagation for Sun and major planets (J2000 elements + secular rates)
 * - Topocentric Equatorial (RA/Dec) -> Horizontal (Alt/Az) conversion with atmospheric refraction
 * - Angular sky projection mapping for AR camera overlays
 *
 * Works 100% offline with zero network dependency.
 */
data class SkyObjectPosition(
    val id: String,
    val name: String,
    val category: String,
    val subType: String,
    val constellation: String?,
    val distanceLabel: String,
    val magnitude: Double?,
    val description: String,
    val raHours: Double,
    val decDegrees: Double,
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val isVisible: Boolean,
)

private data class OrbitalElements(
    val id: String,
    val name: String,
    val a0: Double, val aDot: Double,
    val e0: Double, val eDot: Double,
    val i0: Double, val iDot: Double,
    val l0: Double, val lDot: Double,
    val lp0: Double, val lpDot: Double,
    val o0: Double, val oDot: Double,
)

object LocalAstronomyEngine {
    private const val AU_KM = 149_597_870.7
    private const val DEG2RAD = PI / 180.0
    private const val RAD2DEG = 180.0 / PI

    // JPL Standish J2000 Keplerian elements (centuries since J2000.0)
    private val planetElements = listOf(
        OrbitalElements("mercury", "Mercury", 0.38709927, 0.00000037, 0.20563593, 0.00001906, 7.00497902, -0.00594749, 252.25032350, 149472.67411175, 77.45779628, 0.16047689, 48.33076593, -0.12534081),
        OrbitalElements("venus", "Venus", 0.72333566, 0.00000390, 0.00677672, -0.00004107, 3.39467605, -0.00078890, 181.97909950, 58517.81538729, 131.60246718, 0.00268329, 76.67984255, -0.27769418),
        OrbitalElements("earth", "Earth", 1.00000261, 0.00000562, 0.01671123, -0.00004392, -0.00001531, -0.01294668, 100.46457166, 35999.37244981, 102.93768193, 0.32327364, 0.0, 0.0),
        OrbitalElements("mars", "Mars", 1.52371034, 0.00001847, 0.09339410, 0.00007882, 1.84969142, -0.00813131, -4.55343205, 19140.30268499, -23.94362959, 0.44441088, 49.55953891, -0.29257343),
        OrbitalElements("jupiter", "Jupiter", 5.20288700, -0.00011607, 0.04838624, -0.00013253, 1.30439695, -0.00183714, 34.39644051, 3034.74612775, 14.72847983, 0.21252668, 100.47390909, 0.20469106),
        OrbitalElements("saturn", "Saturn", 9.53667594, -0.00125060, 0.05386179, -0.00050991, 2.48599187, 0.00193609, 49.95424423, 1222.49362201, 92.59887831, -0.41897216, 113.66242448, -0.28867794),
        OrbitalElements("uranus", "Uranus", 19.18916464, -0.00196176, 0.04725744, -0.00004397, 0.77263783, -0.00242939, 313.23810451, 428.48202785, 170.95427630, 0.40805281, 74.01692503, 0.04240589),
        OrbitalElements("neptune", "Neptune", 30.06992276, 0.00026291, 0.00859048, 0.00005105, 1.77004347, 0.00035372, -55.12002969, 218.45945325, 44.96476227, -0.32241464, 131.78422574, -0.00508664),
    )

    fun unixMillisToJulianDate(epochMillis: Long): Double = epochMillis / 86_400_000.0 + 2440587.5

    fun gmstDegrees(jd: Double): Double {
        val d = jd - 2451545.0
        val t = d / 36525.0
        val theta = 280.46061837 + 360.98564736629 * d + 0.000387933 * t * t - (t * t * t) / 38710000.0
        return normalizeDegrees(theta)
    }

    fun normalizeDegrees(deg: Double): Double {
        val m = deg % 360.0
        return if (m < 0.0) m + 360.0 else m
    }

    fun equatorialToHorizontal(
        raHours: Double,
        decDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        jd: Double,
    ): Pair<Double, Double> {
        val lstDeg = normalizeDegrees(gmstDegrees(jd) + lonDeg)
        val haRad = normalizeDegrees(lstDeg - raHours * 15.0) * DEG2RAD
        val decRad = decDeg * DEG2RAD
        val latRad = latDeg * DEG2RAD

        val sinAlt = sin(decRad) * sin(latRad) + cos(decRad) * cos(latRad) * cos(haRad)
        val altDeg = asin(sinAlt.coerceIn(-1.0, 1.0)) * RAD2DEG

        val cosAzNum = sin(decRad) - sin(altDeg * DEG2RAD) * sin(latRad)
        val cosAzDen = (cos(altDeg * DEG2RAD) * cos(latRad)).let { if (abs(it) < 1e-8) 1e-8 else it }
        var azDeg = acos((cosAzNum / cosAzDen).coerceIn(-1.0, 1.0)) * RAD2DEG
        if (sin(haRad) > 0.0) azDeg = 360.0 - azDeg

        // Approximate Bennett atmospheric refraction near horizon
        val refractedAlt = if (altDeg > -1.0) {
            val arcmin = 1.02 / tan((altDeg + 10.3 / (altDeg + 5.11)) * DEG2RAD)
            altDeg + (arcmin / 60.0).coerceIn(0.0, 0.6)
        } else altDeg

        return refractedAlt to normalizeDegrees(azDeg)
    }

    private fun heliocentricXYZ(el: OrbitalElements, tCenturies: Double): Triple<Double, Double, Double> {
        val a = el.a0 + el.aDot * tCenturies
        val e = el.e0 + el.eDot * tCenturies
        val inc = (el.i0 + el.iDot * tCenturies) * DEG2RAD
        val l = el.l0 + el.lDot * tCenturies
        val lp = el.lp0 + el.lpDot * tCenturies
        val omega = (el.o0 + el.oDot * tCenturies) * DEG2RAD
        val w = (lp - (el.o0 + el.oDot * tCenturies)) * DEG2RAD

        var m = normalizeDegrees(l - lp)
        if (m > 180.0) m -= 360.0
        val mRad = m * DEG2RAD

        // Solve Kepler's equation E - e*sin(E) = M via Newton-Raphson
        var ecc = mRad + e * sin(mRad)
        repeat(6) {
            val delta = (ecc - e * sin(ecc) - mRad) / (1.0 - e * cos(ecc))
            ecc -= delta
        }

        val xp = a * (cos(ecc) - e)
        val yp = a * sqrt(1.0 - e * e) * sin(ecc)

        val cosW = cos(w); val sinW = sin(w)
        val cosO = cos(omega); val sinO = sin(omega)
        val cosI = cos(inc); val sinI = sin(inc)

        val x = (cosW * cosO - sinW * sinO * cosI) * xp + (-sinW * cosO - cosW * sinO * cosI) * yp
        val y = (cosW * sinO + sinW * cosO * cosI) * xp + (-sinW * sinO + cosW * cosO * cosI) * yp
        val z = (sinW * sinI) * xp + (cosW * sinI) * yp
        return Triple(x, y, z)
    }

    fun computeSkySnapshot(
        latDeg: Double,
        lonDeg: Double,
        epochMillis: Long = System.currentTimeMillis(),
    ): List<SkyObjectPosition> {
        val jd = unixMillisToJulianDate(epochMillis)
        val t = (jd - 2451545.0) / 36525.0
        val oblRad = (23.439291 - 0.0130042 * t) * DEG2RAD

        val earthEl = planetElements.first { it.id == "earth" }
        val (ex, ey, ez) = heliocentricXYZ(earthEl, t)
        val result = mutableListOf<SkyObjectPosition>()

        // Sun & Planets
        for (el in planetElements) {
            if (el.id == "earth") continue
            val (px, py, pz) = heliocentricXYZ(el, t)
            val dx = px - ex
            val dy = py - ey
            val dz = pz - ez
            val distAu = sqrt(dx * dx + dy * dy + dz * dz)
            val eqX = dx
            val eqY = dy * cos(oblRad) - dz * sin(oblRad)
            val eqZ = dy * sin(oblRad) + dz * cos(oblRad)
            val raHours = normalizeDegrees(atan2(eqY, eqX) * RAD2DEG) / 15.0
            val decDeg = atan2(eqZ, hypot(eqX, eqY)) * RAD2DEG
            val (alt, az) = equatorialToHorizontal(raHours, decDeg, latDeg, lonDeg, jd)
            val info = PlanetData.byId(el.id)
            val distKm = distAu * AU_KM
            result += SkyObjectPosition(
                id = el.id,
                name = el.name,
                category = "planet",
                subType = info?.subType ?: "Planet",
                constellation = null,
                distanceLabel = "${"%.1f".format(distKm / 1_000_000.0)}M km",
                magnitude = null,
                description = info?.description ?: "",
                raHours = raHours,
                decDegrees = decDeg,
                altitudeDeg = alt,
                azimuthDeg = az,
                isVisible = alt > 0.0,
            )
        }

        // Sun geocentric vector (-earth)
        val sunEqX = -ex
        val sunEqY = -ey * cos(oblRad) + ez * sin(oblRad)
        val sunEqZ = -ey * sin(oblRad) - ez * cos(oblRad)
        val sunRa = normalizeDegrees(atan2(sunEqY, sunEqX) * RAD2DEG) / 15.0
        val sunDec = atan2(sunEqZ, hypot(sunEqX, sunEqY)) * RAD2DEG
        val (sunAlt, sunAz) = equatorialToHorizontal(sunRa, sunDec, latDeg, lonDeg, jd)
        result += SkyObjectPosition(
            id = "sun",
            name = "Sun",
            category = "star",
            subType = "G2V Star",
            constellation = null,
            distanceLabel = "${"%.3f".format(sqrt(ex * ex + ey * ey + ez * ez))} AU",
            magnitude = -26.74,
            description = "Central star of the Solar System. Never look directly at the Sun without solar filters.",
            raHours = sunRa,
            decDegrees = sunDec,
            altitudeDeg = sunAlt,
            azimuthDeg = sunAz,
            isVisible = sunAlt > 0.0,
        )

        // Moon geocentric position (Meeus Ch. 47 truncated series, ~0.2° accuracy offline)
        val moonLP = normalizeDegrees(218.3164477 + 481267.88123421 * t)
        val moonD = normalizeDegrees(297.8501921 + 445267.1114034 * t) * DEG2RAD
        val moonM = normalizeDegrees(357.5291092 + 35999.0502909 * t) * DEG2RAD
        val moonMP = normalizeDegrees(134.9633964 + 477198.8675055 * t) * DEG2RAD
        val moonF = normalizeDegrees(93.2720950 + 483202.0175233 * t) * DEG2RAD

        val moonLonDeg = normalizeDegrees(
            moonLP +
                6.288774 * sin(moonMP) +
                1.274027 * sin(2 * moonD - moonMP) +
                0.658314 * sin(2 * moonD) +
                0.213618 * sin(2 * moonMP) -
                0.185116 * sin(moonM) -
                0.114332 * sin(2 * moonF)
        )
        val moonLatDeg = 5.128122 * sin(moonF) +
            0.280602 * sin(moonMP + moonF) +
            0.277693 * sin(moonMP - moonF) +
            0.173237 * sin(2 * moonD - moonF)
        val moonDistKm = 385000.56 -
            20905.355 * cos(moonMP) -
            3699.111 * cos(2 * moonD - moonMP) -
            2955.968 * cos(2 * moonD) -
            569.925 * cos(2 * moonMP)

        val lam = moonLonDeg * DEG2RAD
        val bet = moonLatDeg * DEG2RAD
        val moonRa = normalizeDegrees(
            atan2(sin(lam) * cos(oblRad) - tan(bet) * sin(oblRad), cos(lam)) * RAD2DEG
        ) / 15.0
        val moonDec = asin(
            (sin(bet) * cos(oblRad) + cos(bet) * sin(oblRad) * sin(lam)).coerceIn(-1.0, 1.0)
        ) * RAD2DEG
        val (moonAlt, moonAz) = equatorialToHorizontal(moonRa, moonDec, latDeg, lonDeg, jd)
        result += SkyObjectPosition(
            id = "moon",
            name = "Moon",
            category = "satellite",
            subType = "Natural Satellite",
            constellation = null,
            distanceLabel = "${"%,.0f".format(moonDistKm)} km",
            magnitude = -12.7,
            description = "Earth's sole natural satellite, driving ocean tides and stabilizing our axial tilt.",
            raHours = moonRa,
            decDegrees = moonDec,
            altitudeDeg = moonAlt,
            azimuthDeg = moonAz,
            isVisible = moonAlt > 0.0,
        )

        // Bright stars, galaxies, nebulae from Hipparcos J2000 catalog
        for (item in StarCatalogData.deepSkyAndStars) {
            val ra = item.raHours ?: continue
            val dec = item.decDegrees ?: continue
            val (alt, az) = equatorialToHorizontal(ra, dec, latDeg, lonDeg, jd)
            result += SkyObjectPosition(
                id = item.id,
                name = item.name,
                category = item.category,
                subType = item.subType,
                constellation = item.constellation,
                distanceLabel = item.distanceLabel,
                magnitude = item.magnitude,
                description = item.description,
                raHours = ra,
                decDegrees = dec,
                altitudeDeg = alt,
                azimuthDeg = az,
                isVisible = alt > 0.0,
            )
        }

        return result.sortedWith(compareByDescending<SkyObjectPosition> { it.isVisible }.thenByDescending { it.altitudeDeg })
    }

    /**
     * Projects an object's sky Alt/Az onto screen pixels relative to the phone's pointing direction
     * and field of view (zoom changes actual FOV!). Returns null if behind camera / outside frustum.
     */
    fun projectToScreen(
        objAltDeg: Double,
        objAzDeg: Double,
        viewAltDeg: Double,
        viewAzDeg: Double,
        horizontalFovDeg: Double,
        screenWidthPx: Float,
        screenHeightPx: Float,
    ): Pair<Float, Float>? {
        val objAlt = objAltDeg * DEG2RAD
        val objAz = objAzDeg * DEG2RAD
        val viewAlt = viewAltDeg * DEG2RAD
        val viewAz = viewAzDeg * DEG2RAD

        // Unit vectors in local ENU (East, North, Up)
        val ox = cos(objAlt) * sin(objAz)
        val oy = cos(objAlt) * cos(objAz)
        val oz = sin(objAlt)

        val fx = cos(viewAlt) * sin(viewAz)
        val fy = cos(viewAlt) * cos(viewAz)
        val fz = sin(viewAlt)

        val dotForward = ox * fx + oy * fy + oz * fz
        if (dotForward <= 0.12) return null // behind observer

        // Right vector = normalize(forward x up)
        var rx = fy
        var ry = -fx
        val rLen = hypot(rx, ry).let { if (it < 1e-6) 1.0 else it }
        rx /= rLen; ry /= rLen

        // Camera Up = right x forward
        val ux = ry * fz
        val uy = -rx * fz
        val uz = rx * fy - ry * fx

        val rightDot = ox * rx + oy * ry
        val upDot = ox * ux + oy * uy + oz * uz

        val tanHalfH = tan((horizontalFovDeg * 0.5) * DEG2RAD)
        val aspect = if (screenWidthPx > 0f) screenHeightPx / screenWidthPx else 1.8f
        val tanHalfV = tanHalfH * aspect

        val ndcX = (rightDot / dotForward) / tanHalfH
        val ndcY = (upDot / dotForward) / tanHalfV
        if (abs(ndcX) > 1.35 || abs(ndcY) > 1.35) return null

        val sx = (screenWidthPx * 0.5f) * (1f + ndcX.toFloat())
        val sy = (screenHeightPx * 0.5f) * (1f - ndcY.toFloat())
        return sx to sy
    }

    fun azimuthToCompass(azDeg: Double): String {
        val dirs = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val idx = ((normalizeDegrees(azDeg) + 11.25) / 22.5).toInt() % 16
        return dirs[idx]
    }
}
