package com.toolbox.app.tools.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CompassDirectionTest {

    @Test
    fun boundariesMapToNearestOfEightDirections() {
        assertEquals(CompassDirection.N, compassDirection(0.0))
        assertEquals(CompassDirection.N, compassDirection(22.49))
        assertEquals(CompassDirection.NE, compassDirection(22.5))
        assertEquals(CompassDirection.NE, compassDirection(45.0))
        assertEquals(CompassDirection.E, compassDirection(90.0))
        assertEquals(CompassDirection.SE, compassDirection(135.0))
        assertEquals(CompassDirection.S, compassDirection(180.0))
        assertEquals(CompassDirection.SW, compassDirection(225.0))
        assertEquals(CompassDirection.W, compassDirection(270.0))
        assertEquals(CompassDirection.NW, compassDirection(315.0))
        assertEquals(CompassDirection.NW, compassDirection(337.49))
        assertEquals(CompassDirection.N, compassDirection(337.5))
        assertEquals(CompassDirection.N, compassDirection(359.9))
    }

    @Test
    fun outOfRangeAzimuthsAreNormalized() {
        assertEquals(CompassDirection.N, compassDirection(-10.0))
        assertEquals(CompassDirection.W, compassDirection(-90.0))
        assertEquals(CompassDirection.NE, compassDirection(765.0))
    }

    @Test
    fun beijingSummerSolsticeSunriseAndSunsetDirections() {
        val zone = ZoneId.of("Asia/Shanghai")
        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 6, 21), 39.9042, 116.4074, zone)
        val sunriseAzimuth = SunMoonCalculator.sunPosition(day.sunrise!!, 39.9042, 116.4074).azimuthDegrees
        val sunsetAzimuth = SunMoonCalculator.sunPosition(day.sunset!!, 39.9042, 116.4074).azimuthDegrees
        assertEquals(CompassDirection.NE, compassDirection(sunriseAzimuth))
        assertEquals(CompassDirection.NW, compassDirection(sunsetAzimuth))
    }

    @Test
    fun equatorialEquinoxSunriseIsEastAndSunsetIsWest() {
        val zone = ZoneId.of("UTC")
        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 3, 20), 0.0, 0.0, zone)
        val sunriseAzimuth = SunMoonCalculator.sunPosition(day.sunrise!!, 0.0, 0.0).azimuthDegrees
        val sunsetAzimuth = SunMoonCalculator.sunPosition(day.sunset!!, 0.0, 0.0).azimuthDegrees
        assertEquals("sunrise azimuth $sunriseAzimuth", 90.0, sunriseAzimuth, 3.0)
        assertEquals("sunset azimuth $sunsetAzimuth", 270.0, sunsetAzimuth, 3.0)
        assertEquals(CompassDirection.E, compassDirection(sunriseAzimuth))
        assertEquals(CompassDirection.W, compassDirection(sunsetAzimuth))
    }

    @Test
    fun moonriseAndMoonsetDirectionsUseMoonPositionAtEvent() {
        val zone = ZoneId.of("Asia/Shanghai")
        val day = SunMoonCalculator.moonDay(LocalDate.of(2026, 12, 19), 39.9042, 116.4074, zone)
        assertNotNull(day.moonrise)
        assertNotNull(day.moonset)

        val risePosition = SunMoonCalculator.moonPosition(day.moonrise!!, 39.9042, 116.4074)
        val setPosition = SunMoonCalculator.moonPosition(day.moonset!!, 39.9042, 116.4074)
        assertEquals(0.133, risePosition.altitudeDegrees, 1.0)
        assertEquals(0.133, setPosition.altitudeDegrees, 1.0)
        assertTrue("moonrise azimuth ${risePosition.azimuthDegrees}", risePosition.azimuthDegrees in 0.0..180.0)
        assertTrue("moonset azimuth ${setPosition.azimuthDegrees}", setPosition.azimuthDegrees in 180.0..360.0)
    }
}
