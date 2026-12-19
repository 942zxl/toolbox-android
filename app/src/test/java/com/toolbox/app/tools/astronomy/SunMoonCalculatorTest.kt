package com.toolbox.app.tools.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reference times come from timeanddate.com sun/moon almanac pages
 * (Beijing, London, Sydney, Tromsø) and moon phase pages for 2026.
 */
class SunMoonCalculatorTest {

    private val beijing = Geo(39.9042, 116.4074, "Asia/Shanghai")
    private val london = Geo(51.5074, -0.1278, "Europe/London")
    private val sydney = Geo(-33.8688, 151.2093, "Australia/Sydney")
    private val tromso = Geo(69.6492, 18.9553, "Europe/Oslo")

    private data class Geo(val latitude: Double, val longitude: Double, val zoneId: String) {
        val zone: ZoneId get() = ZoneId.of(zoneId)
    }

    @Test
    fun beijingSummerSolstice() {
        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 6, 21), beijing.latitude, beijing.longitude, beijing.zone)
        assertEquals(PolarState.NORMAL, day.polarState)
        assertLocalTime("04:45", day.sunrise, beijing.zone, 3, "sunrise")
        assertLocalTime("19:46", day.sunset, beijing.zone, 3, "sunset")
        assertLocalTime("12:16", day.solarNoon, beijing.zone, 3, "solar noon")
        assertLocalTime("04:13", day.civilDawn, beijing.zone, 3, "civil dawn")
        assertLocalTime("20:19", day.civilDusk, beijing.zone, 3, "civil dusk")
        assertLocalTime("03:31", day.nauticalDawn, beijing.zone, 3, "nautical dawn")
        assertLocalTime("21:00", day.nauticalDusk, beijing.zone, 3, "nautical dusk")
        assertLocalTime("02:42", day.astronomicalDawn, beijing.zone, 3, "astronomical dawn")
        assertLocalTime("21:49", day.astronomicalDusk, beijing.zone, 3, "astronomical dusk")
        val dayLength = day.dayLengthSeconds
        assertNotNull(dayLength)
        assertEquals(15 * 3600 + 22.0, dayLength!!.toDouble(), 120.0)
    }

    @Test
    fun londonSummerSolstice() {
        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 6, 21), london.latitude, london.longitude, london.zone)
        assertEquals(PolarState.NORMAL, day.polarState)
        assertLocalTime("04:43", day.sunrise, london.zone, 3, "sunrise")
        assertLocalTime("21:21", day.sunset, london.zone, 3, "sunset")
        assertLocalTime("13:02", day.solarNoon, london.zone, 3, "solar noon")
        assertLocalTime("03:55", day.civilDawn, london.zone, 3, "civil dawn")
        assertLocalTime("22:09", day.civilDusk, london.zone, 3, "civil dusk")
        assertLocalTime("02:40", day.nauticalDawn, london.zone, 3, "nautical dawn")
        assertLocalTime("23:23", day.nauticalDusk, london.zone, 3, "nautical dusk")
        assertNull("astronomical dawn should not occur", day.astronomicalDawn)
        assertNull("astronomical dusk should not occur", day.astronomicalDusk)
    }

    @Test
    fun sydneySummerSolstice() {
        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 12, 21), sydney.latitude, sydney.longitude, sydney.zone)
        assertEquals(PolarState.NORMAL, day.polarState)
        assertLocalTime("05:40", day.sunrise, sydney.zone, 3, "sunrise")
        assertLocalTime("20:05", day.sunset, sydney.zone, 3, "sunset")
        assertLocalTime("12:53", day.solarNoon, sydney.zone, 3, "solar noon")
        assertLocalTime("05:11", day.civilDawn, sydney.zone, 3, "civil dawn")
        assertLocalTime("20:34", day.civilDusk, sydney.zone, 3, "civil dusk")
        assertLocalTime("04:35", day.nauticalDawn, sydney.zone, 3, "nautical dawn")
        assertLocalTime("21:10", day.nauticalDusk, sydney.zone, 3, "nautical dusk")
        assertLocalTime("03:56", day.astronomicalDawn, sydney.zone, 3, "astronomical dawn")
        assertLocalTime("21:49", day.astronomicalDusk, sydney.zone, 3, "astronomical dusk")
    }

    @Test
    fun tromsoPolarDayAndNight() {
        val midsummer = SunMoonCalculator.sunDay(LocalDate.of(2026, 6, 21), tromso.latitude, tromso.longitude, tromso.zone)
        assertEquals(PolarState.POLAR_DAY, midsummer.polarState)
        assertNull(midsummer.sunrise)
        assertNull(midsummer.sunset)
        assertNull(midsummer.civilDawn)
        assertNull(midsummer.dayLengthSeconds)

        val midwinter = SunMoonCalculator.sunDay(LocalDate.of(2026, 12, 21), tromso.latitude, tromso.longitude, tromso.zone)
        assertEquals(PolarState.POLAR_NIGHT, midwinter.polarState)
        assertNull(midwinter.sunrise)
        assertNull(midwinter.sunset)
        assertNull(midwinter.dayLengthSeconds)
    }

    @Test
    fun moonPhaseAtKnownPhases() {
        val newMoon = SunMoonCalculator.moonPhase(Instant.parse("2026-12-09T00:51:00Z"))
        assertEquals(MoonPhaseName.NEW_MOON, newMoon.name)
        assertTrue("new moon illumination ${newMoon.illuminationFraction}", newMoon.illuminationFraction < 0.03)

        val firstQuarter = SunMoonCalculator.moonPhase(Instant.parse("2026-12-17T05:42:00Z"))
        assertEquals(MoonPhaseName.FIRST_QUARTER, firstQuarter.name)
        assertEquals(0.5, firstQuarter.illuminationFraction, 0.03)

        val fullMoon = SunMoonCalculator.moonPhase(Instant.parse("2026-12-24T01:28:00Z"))
        assertEquals(MoonPhaseName.FULL_MOON, fullMoon.name)
        assertTrue("full moon illumination ${fullMoon.illuminationFraction}", fullMoon.illuminationFraction > 0.97)

        val lastQuarter = SunMoonCalculator.moonPhase(Instant.parse("2026-12-30T18:59:00Z"))
        assertEquals(MoonPhaseName.LAST_QUARTER, lastQuarter.name)
        assertEquals(0.5, lastQuarter.illuminationFraction, 0.03)
    }

    @Test
    fun beijingMoonTimes() {
        val day = SunMoonCalculator.moonDay(LocalDate.of(2026, 12, 19), beijing.latitude, beijing.longitude, beijing.zone)
        assertLocalTime("12:53", day.moonrise, beijing.zone, 8, "moonrise")
        assertLocalTime("01:45", day.moonset, beijing.zone, 8, "moonset")
        assertTrue(!day.alwaysUp && !day.alwaysDown)
        assertEquals(MoonPhaseName.WAXING_GIBBOUS, day.phase.name)
        assertEquals(73.0, day.phase.illuminationFraction * 100.0, 6.0)
    }

    @Test
    fun sunPositionMatchesAlmanac() {
        val noon = Instant.parse("2026-06-21T04:16:00Z")
        val noonPosition = SunMoonCalculator.sunPosition(noon, beijing.latitude, beijing.longitude)
        assertEquals(73.5, noonPosition.altitudeDegrees, 1.0)
        assertEquals(180.0, noonPosition.azimuthDegrees, 3.0)

        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 6, 21), beijing.latitude, beijing.longitude, beijing.zone)
        val sunrise = day.sunrise!!
        val sunrisePosition = SunMoonCalculator.sunPosition(sunrise, beijing.latitude, beijing.longitude)
        assertEquals(-0.833, sunrisePosition.altitudeDegrees, 1.0)
        assertEquals(58.0, sunrisePosition.azimuthDegrees, 3.0)
    }

    @Test
    fun dayLengthMatchesSunsetMinusSunrise() {
        val day = SunMoonCalculator.sunDay(LocalDate.of(2026, 6, 21), beijing.latitude, beijing.longitude, beijing.zone)
        val expected = Duration.between(day.sunrise, day.sunset).seconds
        assertEquals(expected, day.dayLengthSeconds)
    }

    @Test
    fun coordinateValidation() {
        assertEquals(39.9, SunMoonCalculator.validateLatitude("39.9")!!, 0.0)
        assertEquals(-90.0, SunMoonCalculator.validateLatitude(" -90 ")!!, 0.0)
        assertEquals(39.9, SunMoonCalculator.validateLatitude("39,9")!!, 0.0)
        assertNull(SunMoonCalculator.validateLatitude("90.1"))
        assertNull(SunMoonCalculator.validateLatitude("-90.1"))
        assertNull(SunMoonCalculator.validateLatitude(""))
        assertNull(SunMoonCalculator.validateLatitude("abc"))

        assertEquals(-180.0, SunMoonCalculator.validateLongitude("-180")!!, 0.0)
        assertEquals(180.0, SunMoonCalculator.validateLongitude("180")!!, 0.0)
        assertNull(SunMoonCalculator.validateLongitude("180.01"))
        assertNull(SunMoonCalculator.validateLongitude("-181"))
        assertNull(SunMoonCalculator.validateLongitude("x"))
    }

    @Test
    fun builtinCitiesHaveValidCoordinatesAndZones() {
        assertTrue(BuiltinCities.all.size >= 20)
        assertEquals(BuiltinCities.all.size, BuiltinCities.all.map { it.id }.distinct().size)
        BuiltinCities.all.forEach { city ->
            assertTrue("${city.id} latitude", city.latitude in -90.0..90.0)
            assertTrue("${city.id} longitude", city.longitude in -180.0..180.0)
            assertNotNull("${city.id} zone", city.zone)
        }
        assertEquals("beijing", BuiltinCities.find("beijing")?.id)
        assertNull(BuiltinCities.find("missing"))
    }

    private fun assertLocalTime(
        expected: String,
        actual: Instant?,
        zone: ZoneId,
        toleranceMinutes: Int,
        message: String,
    ) {
        assertNotNull("$message should not be null", actual)
        val (hour, minute) = expected.split(":").map { it.toInt() }
        val expectedMinutes = hour * 60 + minute
        val local = actual!!.atZone(zone).toLocalTime()
        val actualMinutes = local.hour * 60 + local.minute + local.second / 60.0
        assertEquals(message, expectedMinutes.toDouble(), actualMinutes, toleranceMinutes.toDouble())
    }
}
