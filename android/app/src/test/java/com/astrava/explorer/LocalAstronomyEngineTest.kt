package com.astrava.explorer

import com.astrava.explorer.core.astronomy.LocalAstronomyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAstronomyEngineTest {

    @Test
    fun polarisAltitudeMatchesObserverLatitude() {
        val epoch = 1797652800000L // 2026-12-19T04:00:00Z
        val sfLat = 37.7749
        val sfLon = -122.4194
        val sky = LocalAstronomyEngine.computeSkySnapshot(sfLat, sfLon, epoch)
        val polaris = sky.first { it.id == "polaris" }

        assertTrue("Expected Polaris altitude near $sfLat°, got ${polaris.altitudeDeg}", polaris.altitudeDeg in 35.0..41.0)
        assertTrue("Expected Polaris near North azimuth, got ${polaris.azimuthDeg}", polaris.azimuthDeg < 6.0 || polaris.azimuthDeg > 354.0)
    }

    @Test
    fun skyProjectionCentersTargetWhenPhonePointsAtIt() {
        val pt = LocalAstronomyEngine.projectToScreen(
            objAltDeg = 40.0,
            objAzDeg = 180.0,
            viewAltDeg = 40.0,
            viewAzDeg = 180.0,
            horizontalFovDeg = 60.0,
            screenWidthPx = 1080f,
            screenHeightPx = 1920f,
        )
        assertNotNull(pt)
        assertEquals(540f, pt!!.first, 2f)
        assertEquals(960f, pt.second, 2f)
    }

    @Test
    fun objectBehindObserverReturnsNullProjection() {
        val pt = LocalAstronomyEngine.projectToScreen(
            objAltDeg = 20.0,
            objAzDeg = 0.0,
            viewAltDeg = 20.0,
            viewAzDeg = 180.0,
            horizontalFovDeg = 60.0,
            screenWidthPx = 1080f,
            screenHeightPx = 1920f,
        )
        assertNull(pt)
    }

    @Test
    fun compassDirectionsMapCorrectly() {
        assertEquals("N", LocalAstronomyEngine.azimuthToCompass(0.0))
        assertEquals("E", LocalAstronomyEngine.azimuthToCompass(90.0))
        assertEquals("S", LocalAstronomyEngine.azimuthToCompass(180.0))
        assertEquals("W", LocalAstronomyEngine.azimuthToCompass(270.0))
        assertEquals("SW", LocalAstronomyEngine.azimuthToCompass(224.0))
    }

    @Test
    fun matchesBackendVsop87ReferenceEphemeris() {
        // Cross-checked directly against Python astronomy-engine (VSOP87/ELP2000) for 2026-12-19T04:00:00Z, SF
        val epoch = 1797652800000L
        val sky = LocalAstronomyEngine.computeSkySnapshot(37.7749, -122.4194, epoch).associateBy { it.id }

        val sun = sky.getValue("sun")
        assertEquals(-35.61, sun.altitudeDeg, 1.0)
        assertEquals(266.66, sun.azimuthDeg, 1.0)

        val moon = sky.getValue("moon")
        assertEquals(62.88, moon.altitudeDeg, 2.0)
        assertEquals(197.72, moon.azimuthDeg, 3.0)

        val saturn = sky.getValue("saturn")
        assertEquals(49.91, saturn.altitudeDeg, 1.5)
        assertEquals(207.04, saturn.azimuthDeg, 1.5)

        val jupiter = sky.getValue("jupiter")
        assertEquals(-16.33, jupiter.altitudeDeg, 1.5)
        assertEquals(57.31, jupiter.azimuthDeg, 1.5)

        val mars = sky.getValue("mars")
        assertEquals(-24.80, mars.altitudeDeg, 1.5)
        assertEquals(50.08, mars.azimuthDeg, 1.5)

        val venus = sky.getValue("venus")
        assertEquals(-61.23, venus.altitudeDeg, 1.5)

        val sirius = sky.getValue("sirius")
        assertEquals(0.87, sirius.altitudeDeg, 0.5)
        assertEquals(111.71, sirius.azimuthDeg, 0.5)

        val betelgeuse = sky.getValue("betelgeuse")
        assertEquals(25.47, betelgeuse.altitudeDeg, 0.5)
        assertEquals(100.83, betelgeuse.azimuthDeg, 0.5)
    }
}
