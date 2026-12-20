package com.toolbox.app.tools.astronomy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolbox.app.data.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

enum class LocationMode { CITY, MANUAL }

data class AstronomyUiState(
    val date: LocalDate,
    val locationMode: LocationMode,
    val city: BuiltinCity,
    val latitudeText: String,
    val longitudeText: String,
    val latitudeInvalid: Boolean,
    val longitudeInvalid: Boolean,
    val latitude: Double,
    val longitude: Double,
    val zone: ZoneId,
    val sun: SolarDay,
    val moon: MoonDay,
    val sunPosition: CelestialPosition,
    val moonPosition: CelestialPosition,
    val sunriseAzimuth: Double?,
    val sunsetAzimuth: Double?,
    val moonriseAzimuth: Double?,
    val moonsetAzimuth: Double?,
)

class AstronomyViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<AstronomyUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = UserPreferences.astronomyLocation(application).first() ?: return@launch
            val current = _state.value
            if (saved.manual) {
                val latitude = saved.latitude ?: return@launch
                val longitude = saved.longitude ?: return@launch
                if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return@launch
                _state.value = buildState(
                    date = LocalDate.now(ZoneId.systemDefault()),
                    mode = LocationMode.MANUAL,
                    city = current.city,
                    latitudeText = formatCoordinate(latitude),
                    longitudeText = formatCoordinate(longitude),
                    latitude = latitude,
                    longitude = longitude,
                )
            } else {
                val city = BuiltinCities.find(saved.cityId) ?: return@launch
                _state.value = buildState(
                    date = LocalDate.now(city.zone),
                    mode = LocationMode.CITY,
                    city = city,
                    latitudeText = formatCoordinate(city.latitude),
                    longitudeText = formatCoordinate(city.longitude),
                    latitude = city.latitude,
                    longitude = city.longitude,
                )
            }
        }
    }

    fun onPreviousDay() = changeDate(_state.value.date.minusDays(1))

    fun onNextDay() = changeDate(_state.value.date.plusDays(1))

    fun onToday() = changeDate(LocalDate.now(_state.value.zone))

    fun onDateSelected(date: LocalDate) = changeDate(date)

    fun onCitySelected(city: BuiltinCity) {
        val current = _state.value
        _state.value = buildState(
            date = current.date,
            mode = LocationMode.CITY,
            city = city,
            latitudeText = formatCoordinate(city.latitude),
            longitudeText = formatCoordinate(city.longitude),
            latitude = city.latitude,
            longitude = city.longitude,
        )
        persist()
    }

    fun onCityModeSelected() {
        val current = _state.value
        if (current.locationMode == LocationMode.CITY) return
        onCitySelected(current.city)
    }

    fun onManualModeSelected() {
        val current = _state.value
        if (current.locationMode == LocationMode.MANUAL) return
        _state.value = buildState(
            date = current.date,
            mode = LocationMode.MANUAL,
            city = current.city,
            latitudeText = formatCoordinate(current.latitude),
            longitudeText = formatCoordinate(current.longitude),
            latitude = current.latitude,
            longitude = current.longitude,
        )
        persist()
    }

    fun onLatitudeChange(value: String) {
        val current = _state.value
        val latitude = SunMoonCalculator.validateLatitude(value)
        if (latitude == null) {
            _state.value = current.copy(latitudeText = value, latitudeInvalid = true)
            return
        }
        val longitude = SunMoonCalculator.validateLongitude(current.longitudeText)
        if (longitude == null) {
            _state.value = current.copy(
                latitudeText = value,
                latitudeInvalid = false,
                longitudeInvalid = true,
                locationMode = LocationMode.MANUAL,
            )
            return
        }
        _state.value = buildState(
            date = current.date,
            mode = LocationMode.MANUAL,
            city = current.city,
            latitudeText = value,
            longitudeText = current.longitudeText,
            latitude = latitude,
            longitude = longitude,
        )
        persist()
    }

    fun onLongitudeChange(value: String) {
        val current = _state.value
        val longitude = SunMoonCalculator.validateLongitude(value)
        if (longitude == null) {
            _state.value = current.copy(longitudeText = value, longitudeInvalid = true)
            return
        }
        val latitude = SunMoonCalculator.validateLatitude(current.latitudeText)
        if (latitude == null) {
            _state.value = current.copy(
                latitudeText = current.latitudeText,
                longitudeText = value,
                latitudeInvalid = true,
                longitudeInvalid = false,
                locationMode = LocationMode.MANUAL,
            )
            return
        }
        _state.value = buildState(
            date = current.date,
            mode = LocationMode.MANUAL,
            city = current.city,
            latitudeText = current.latitudeText,
            longitudeText = value,
            latitude = latitude,
            longitude = longitude,
        )
        persist()
    }

    private fun changeDate(date: LocalDate) {
        val current = _state.value
        _state.value = buildState(
            date = date,
            mode = current.locationMode,
            city = current.city,
            latitudeText = current.latitudeText,
            longitudeText = current.longitudeText,
            latitude = current.latitude,
            longitude = current.longitude,
            latitudeInvalid = current.latitudeInvalid,
            longitudeInvalid = current.longitudeInvalid,
        )
    }

    private fun buildState(
        date: LocalDate,
        mode: LocationMode,
        city: BuiltinCity,
        latitudeText: String,
        longitudeText: String,
        latitude: Double,
        longitude: Double,
        latitudeInvalid: Boolean = false,
        longitudeInvalid: Boolean = false,
    ): AstronomyUiState {
        val zone = if (mode == LocationMode.CITY) city.zone else ZoneId.systemDefault()
        val now = Instant.now()
        val sun = SunMoonCalculator.sunDay(date, latitude, longitude, zone)
        val moon = SunMoonCalculator.moonDay(date, latitude, longitude, zone)
        return AstronomyUiState(
            date = date,
            locationMode = mode,
            city = city,
            latitudeText = latitudeText,
            longitudeText = longitudeText,
            latitudeInvalid = latitudeInvalid,
            longitudeInvalid = longitudeInvalid,
            latitude = latitude,
            longitude = longitude,
            zone = zone,
            sun = sun,
            moon = moon,
            sunPosition = SunMoonCalculator.sunPosition(now, latitude, longitude),
            moonPosition = SunMoonCalculator.moonPosition(now, latitude, longitude),
            sunriseAzimuth = sun.sunrise?.let {
                SunMoonCalculator.sunPosition(it, latitude, longitude).azimuthDegrees
            },
            sunsetAzimuth = sun.sunset?.let {
                SunMoonCalculator.sunPosition(it, latitude, longitude).azimuthDegrees
            },
            moonriseAzimuth = moon.moonrise?.let {
                SunMoonCalculator.moonPosition(it, latitude, longitude).azimuthDegrees
            },
            moonsetAzimuth = moon.moonset?.let {
                SunMoonCalculator.moonPosition(it, latitude, longitude).azimuthDegrees
            },
        )
    }

    private fun persist() {
        val current = _state.value
        viewModelScope.launch {
            UserPreferences.setAstronomyLocation(
                getApplication(),
                UserPreferences.AstronomyLocation(
                    manual = current.locationMode == LocationMode.MANUAL,
                    cityId = current.city.id,
                    latitude = current.latitude,
                    longitude = current.longitude,
                ),
            )
        }
    }

    private fun initialState(): AstronomyUiState {
        val city = BuiltinCities.all.first()
        return buildState(
            date = LocalDate.now(city.zone),
            mode = LocationMode.CITY,
            city = city,
            latitudeText = formatCoordinate(city.latitude),
            longitudeText = formatCoordinate(city.longitude),
            latitude = city.latitude,
            longitude = city.longitude,
        )
    }
}

private fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.4f", value)
