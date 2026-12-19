package com.toolbox.app.tools.astronomy

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class PolarState { NORMAL, POLAR_DAY, POLAR_NIGHT }

enum class MoonPhaseName {
    NEW_MOON,
    WAXING_CRESCENT,
    FIRST_QUARTER,
    WAXING_GIBBOUS,
    FULL_MOON,
    WANING_GIBBOUS,
    LAST_QUARTER,
    WANING_CRESCENT,
}

data class MoonPhase(
    val name: MoonPhaseName,
    val illuminationFraction: Double,
)

data class CelestialPosition(
    val altitudeDegrees: Double,
    val azimuthDegrees: Double,
)

data class SolarDay(
    val solarNoon: Instant,
    val nadir: Instant,
    val sunrise: Instant?,
    val sunset: Instant?,
    val civilDawn: Instant?,
    val civilDusk: Instant?,
    val nauticalDawn: Instant?,
    val nauticalDusk: Instant?,
    val astronomicalDawn: Instant?,
    val astronomicalDusk: Instant?,
    val dayLengthSeconds: Long?,
    val polarState: PolarState,
)

data class MoonDay(
    val moonrise: Instant?,
    val moonset: Instant?,
    val alwaysUp: Boolean,
    val alwaysDown: Boolean,
    val phase: MoonPhase,
)

/**
 * Sun and Moon calculations adapted from mourner/suncalc (BSD-2-Clause) and
 * kylecorry31/sol (MIT). Pure Kotlin, no Android dependencies.
 */
object SunMoonCalculator {
    private const val RAD = PI / 180.0
    private const val DAY_MS = 86_400_000.0
    private const val HOUR_MS = 3_600_000.0
    private const val J1970 = 2440588.0
    private const val J2000 = 2451545.0
    private const val J0 = 0.0009
    private const val OBLIQUITY = RAD * 23.4397
    private const val SUNRISE_ANGLE = -0.833
    private const val CIVIL_ANGLE = -6.0
    private const val NAUTICAL_ANGLE = -12.0
    private const val ASTRONOMICAL_ANGLE = -18.0
    private const val MOONRISE_ANGLE = 0.133
    private const val SUN_DISTANCE_KM = 149_598_000.0

    fun validateLatitude(text: String): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return value.takeIf { it in -90.0..90.0 }
    }

    fun validateLongitude(text: String): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return value.takeIf { it in -180.0..180.0 }
    }

    fun sunDay(date: LocalDate, latitude: Double, longitude: Double, zone: ZoneId): SolarDay {
        val noonInstant = date.atTime(12, 0).atZone(zone).toInstant()
        val d = toDays(noonInstant)
        val lw = RAD * -longitude
        val phi = RAD * latitude
        val n = julianCycle(d, lw)
        val ds = approxTransit(0.0, lw, n)
        val m = solarMeanAnomaly(ds)
        val l = eclipticLongitude(m)
        val dec = declination(l, 0.0)
        val jNoon = solarTransitJ(ds, m, l)
        val jNadir = jNoon - 0.5

        fun riseSet(angle: Double): Pair<Instant?, Instant?> {
            val w = hourAngle(angle * RAD, phi, dec) ?: return null to null
            val a = approxTransit(w, lw, n)
            val jSet = solarTransitJ(a, m, l)
            val jRise = jNoon - (jSet - jNoon)
            return fromJulian(jRise) to fromJulian(jSet)
        }

        val (sunrise, sunset) = riseSet(SUNRISE_ANGLE)
        val (civilDawn, civilDusk) = riseSet(CIVIL_ANGLE)
        val (nauticalDawn, nauticalDusk) = riseSet(NAUTICAL_ANGLE)
        val (astronomicalDawn, astronomicalDusk) = riseSet(ASTRONOMICAL_ANGLE)
        val solarNoon = fromJulian(jNoon)
        val polarState = when {
            sunrise != null -> PolarState.NORMAL
            sunPosition(solarNoon, latitude, longitude).altitudeDegrees > SUNRISE_ANGLE -> PolarState.POLAR_DAY
            else -> PolarState.POLAR_NIGHT
        }
        val dayLengthSeconds = if (sunrise != null && sunset != null) {
            (sunset.toEpochMilli() - sunrise.toEpochMilli()) / 1000
        } else {
            null
        }
        return SolarDay(
            solarNoon = solarNoon,
            nadir = fromJulian(jNadir),
            sunrise = sunrise,
            sunset = sunset,
            civilDawn = civilDawn,
            civilDusk = civilDusk,
            nauticalDawn = nauticalDawn,
            nauticalDusk = nauticalDusk,
            astronomicalDawn = astronomicalDawn,
            astronomicalDusk = astronomicalDusk,
            dayLengthSeconds = dayLengthSeconds,
            polarState = polarState,
        )
    }

    fun moonDay(date: LocalDate, latitude: Double, longitude: Double, zone: ZoneId): MoonDay {
        val startMillis = date.atStartOfDay(zone).toInstant().toEpochMilli().toDouble()
        val hc = MOONRISE_ANGLE * RAD
        var h0 = moonAltitude(startMillis, latitude, longitude) - hc
        var rise: Double? = null
        var set: Double? = null
        var i = 1
        while (i <= 24 && (rise == null || set == null)) {
            val h1 = moonAltitude(startMillis + i * HOUR_MS, latitude, longitude) - hc
            val h2 = moonAltitude(startMillis + (i + 1) * HOUR_MS, latitude, longitude) - hc
            val a = (h0 + h2) / 2.0 - h1
            val b = (h2 - h0) / 2.0
            val xe = -b / (2.0 * a)
            val ye = (a * xe + b) * xe + h1
            val discriminant = b * b - 4.0 * a * h1
            var roots = 0
            var x1 = 0.0
            var x2 = 0.0
            if (discriminant >= 0.0) {
                val dx = kotlin.math.sqrt(discriminant) / (abs(a) * 2.0)
                x1 = xe - dx
                x2 = xe + dx
                if (abs(x1) <= 1.0) roots++
                if (abs(x2) <= 1.0) roots++
                if (x1 < -1.0) x1 = x2
            }
            if (roots == 1) {
                if (h0 < 0.0) rise = i + x1 else set = i + x1
            } else if (roots == 2) {
                rise = i + if (ye < 0.0) x2 else x1
                set = i + if (ye < 0.0) x1 else x2
            }
            h0 = h2
            i += 2
        }
        val moonrise = rise?.let { Instant.ofEpochMilli((startMillis + it * HOUR_MS).toLong()) }
        val moonset = set?.let { Instant.ofEpochMilli((startMillis + it * HOUR_MS).toLong()) }
        val alwaysUp = moonrise == null && moonset == null && h0 > 0.0
        val alwaysDown = moonrise == null && moonset == null && h0 <= 0.0
        val noonInstant = date.atTime(12, 0).atZone(zone).toInstant()
        return MoonDay(
            moonrise = moonrise,
            moonset = moonset,
            alwaysUp = alwaysUp,
            alwaysDown = alwaysDown,
            phase = moonPhase(noonInstant),
        )
    }

    fun sunPosition(instant: Instant, latitude: Double, longitude: Double): CelestialPosition {
        val d = toDays(instant)
        val lw = RAD * -longitude
        val phi = RAD * latitude
        val coords = sunCoords(d)
        val h = siderealTime(d, lw) - coords.ra
        return position(h, phi, coords.dec)
    }

    fun moonPosition(instant: Instant, latitude: Double, longitude: Double): CelestialPosition {
        val d = toDays(instant)
        val lw = RAD * -longitude
        val phi = RAD * latitude
        val coords = moonCoords(d)
        val h = siderealTime(d, lw) - coords.ra
        return position(h, phi, coords.dec)
    }

    fun moonPhase(instant: Instant): MoonPhase {
        val d = toDays(instant)
        val sun = sunCoords(d)
        val moon = moonCoords(d)
        val phi = acos(
            clamp(sin(sun.dec) * sin(moon.dec) + cos(sun.dec) * cos(moon.dec) * cos(sun.ra - moon.ra)),
        )
        val inc = atan2(SUN_DISTANCE_KM * sin(phi), moon.dist - SUN_DISTANCE_KM * cos(phi))
        val angle = atan2(
            cos(sun.dec) * sin(sun.ra - moon.ra),
            sin(sun.dec) * cos(moon.dec) - cos(sun.dec) * sin(moon.dec) * cos(sun.ra - moon.ra),
        )
        val fraction = (1.0 + cos(inc)) / 2.0
        val phase = 0.5 + 0.5 * inc * (if (angle < 0.0) -1.0 else 1.0) / PI
        return MoonPhase(phaseName(phase), fraction)
    }

    private fun phaseName(phase: Double): MoonPhaseName {
        val normalized = ((phase % 1.0) + 1.0) % 1.0
        val index = (floor(normalized * 8.0 + 0.5).toInt() % 8 + 8) % 8
        return MoonPhaseName.entries[index]
    }

    private fun position(hourAngle: Double, phi: Double, dec: Double): CelestialPosition {
        val altitude = asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(hourAngle))
        val azimuth = atan2(
            sin(hourAngle),
            cos(hourAngle) * sin(phi) - tan(dec) * cos(phi),
        )
        return CelestialPosition(
            altitudeDegrees = altitude / RAD,
            azimuthDegrees = normalizeDegrees(azimuth / RAD + 180.0),
        )
    }

    private fun moonAltitude(millis: Double, latitude: Double, longitude: Double): Double {
        val d = toDays(millis)
        val lw = RAD * -longitude
        val phi = RAD * latitude
        val coords = moonCoords(d)
        val h = siderealTime(d, lw) - coords.ra
        return asin(sin(phi) * sin(coords.dec) + cos(phi) * cos(coords.dec) * cos(h))
    }

    private data class EquatorialCoords(val ra: Double, val dec: Double)

    private data class MoonCoords(val ra: Double, val dec: Double, val dist: Double)

    private fun sunCoords(d: Double): EquatorialCoords {
        val m = solarMeanAnomaly(d)
        val l = eclipticLongitude(m)
        return EquatorialCoords(
            ra = rightAscension(l, 0.0),
            dec = declination(l, 0.0),
        )
    }

    private fun moonCoords(d: Double): MoonCoords {
        // Meeus, Astronomical Algorithms ch. 47 (low-precision lunar series).
        val lPrime = RAD * (218.316 + 13.176396 * d)
        val mPrime = RAD * (134.963 + 13.064993 * d)
        val f = RAD * (93.272 + 13.229350 * d)
        val dArg = RAD * (297.850 + 12.190749 * d)
        val m = RAD * (357.529 + 0.985600 * d)
        val twoD = 2.0 * dArg
        val twoF = 2.0 * f
        val twoMPrime = 2.0 * mPrime

        val longitude = lPrime + RAD * (
            6.289 * sin(mPrime) +
                1.274 * sin(twoD - mPrime) +
                0.658 * sin(twoD) +
                0.214 * sin(twoMPrime) -
                0.186 * sin(m) -
                0.114 * sin(twoF) +
                0.059 * sin(twoD - twoMPrime) +
                0.057 * sin(twoD - m - mPrime) +
                0.053 * sin(twoD + mPrime) +
                0.046 * sin(twoD - m) -
                0.041 * sin(m - mPrime) -
                0.035 * sin(dArg) -
                0.031 * sin(m + mPrime) -
                0.015 * sin(twoD - twoF) -
                0.013 * sin(mPrime + twoF) +
                0.011 * sin(mPrime - twoF) +
                0.011 * sin(4.0 * dArg - mPrime) +
                0.010 * sin(3.0 * mPrime)
            )
        val latitude = RAD * (
            5.12812 * sin(f) +
                0.280602 * sin(mPrime + f) +
                0.277693 * sin(mPrime - f) +
                0.173237 * sin(twoD - f) +
                0.055413 * sin(twoD - mPrime + f) +
                0.046271 * sin(twoD - mPrime - f) +
                0.032573 * sin(twoD + f) +
                0.017198 * sin(twoMPrime + f) +
                0.009266 * sin(twoD + mPrime - f) +
                0.008822 * sin(twoMPrime - f)
            )
        val distance = 385000.56 -
            20905.355 * cos(mPrime) -
            3699.111 * cos(twoD - mPrime) -
            2955.968 * cos(twoD) -
            569.925 * cos(twoMPrime) +
            48.888 * cos(m) -
            3.149 * cos(twoF) +
            246.158 * cos(twoD - twoMPrime) -
            152.138 * cos(twoD - m - mPrime) -
            170.733 * cos(twoD + mPrime) -
            204.586 * cos(twoD - m) -
            129.620 * cos(m - mPrime) +
            108.743 * cos(dArg) +
            104.755 * cos(m + mPrime) +
            10.321 * cos(twoD - twoF)
        return MoonCoords(
            ra = rightAscension(longitude, latitude),
            dec = declination(longitude, latitude),
            dist = distance,
        )
    }

    private fun rightAscension(l: Double, b: Double): Double =
        atan2(sin(l) * cos(OBLIQUITY) - tan(b) * sin(OBLIQUITY), cos(l))

    private fun declination(l: Double, b: Double): Double =
        asin(clamp(sin(b) * cos(OBLIQUITY) + cos(b) * sin(OBLIQUITY) * sin(l)))

    private fun siderealTime(d: Double, lw: Double): Double =
        RAD * (280.16 + 360.9856235 * d) - lw

    private fun solarMeanAnomaly(d: Double): Double =
        RAD * (357.5291 + 0.98560028 * d)

    private fun eclipticLongitude(m: Double): Double {
        val c = RAD * (1.9148 * sin(m) + 0.02 * sin(2.0 * m) + 0.0003 * sin(3.0 * m))
        val p = RAD * 102.9372
        return m + c + p + PI
    }

    private fun julianCycle(d: Double, lw: Double): Double =
        floor(d - J0 - lw / (2.0 * PI) + 0.5)

    private fun approxTransit(ht: Double, lw: Double, n: Double): Double =
        J0 + (ht + lw) / (2.0 * PI) + n

    private fun solarTransitJ(ds: Double, m: Double, l: Double): Double =
        J2000 + ds + 0.0053 * sin(m) - 0.0069 * sin(2.0 * l)

    private fun hourAngle(h: Double, phi: Double, dec: Double): Double? {
        val cosH = (sin(h) - sin(phi) * sin(dec)) / (cos(phi) * cos(dec))
        if (!cosH.isFinite() || cosH < -1.0 || cosH > 1.0) return null
        return acos(cosH)
    }

    private fun toDays(instant: Instant): Double = toDays(instant.toEpochMilli().toDouble())

    private fun toDays(millis: Double): Double =
        millis / DAY_MS - 0.5 + J1970 - J2000

    private fun fromJulian(julian: Double): Instant =
        Instant.ofEpochMilli(Math.round((julian + 0.5 - J1970) * DAY_MS))

    private fun clamp(value: Double): Double = value.coerceIn(-1.0, 1.0)

    private fun normalizeDegrees(degrees: Double): Double =
        ((degrees % 360.0) + 360.0) % 360.0
}
