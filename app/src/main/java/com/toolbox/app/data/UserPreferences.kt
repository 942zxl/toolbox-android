package com.toolbox.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.toolbox.app.tools.calculator.AngleMode
import com.toolbox.app.tools.timer.MINUTE_MS
import com.toolbox.app.tools.timer.TimerTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

object UserPreferences {
    private val THEME_MODE = stringPreferencesKey("theme_mode")
    private val CONVERTER_CATEGORY = stringPreferencesKey("converter_category")
    private val CONVERTER_FROM = stringPreferencesKey("converter_from")
    private val CONVERTER_TO = stringPreferencesKey("converter_to")
    private val CALCULATOR_ANGLE_MODE = stringPreferencesKey("calculator_angle_mode")
    private val ASTRONOMY_LOCATION_MODE = stringPreferencesKey("astronomy_location_mode")
    private val ASTRONOMY_CITY_ID = stringPreferencesKey("astronomy_city_id")
    private val ASTRONOMY_LATITUDE = stringPreferencesKey("astronomy_latitude")
    private val ASTRONOMY_LONGITUDE = stringPreferencesKey("astronomy_longitude")
    private val TIMER_TAB = stringPreferencesKey("timer_tab")
    private val TIMER_LAST_DURATION_MS = longPreferencesKey("timer_last_duration_ms")
    private val TIMER_DEADLINE_MS = longPreferencesKey("timer_deadline_ms")

    fun themeMode(context: Context): Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        ThemeMode.entries.firstOrNull { it.name == prefs[THEME_MODE] } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(context: Context, mode: ThemeMode) {
        context.dataStore.edit { it[THEME_MODE] = mode.name }
    }

    fun calculatorAngleMode(context: Context): Flow<AngleMode> = context.dataStore.data.map { prefs ->
        AngleMode.entries.firstOrNull { it.name == prefs[CALCULATOR_ANGLE_MODE] } ?: AngleMode.DEG
    }

    suspend fun setCalculatorAngleMode(context: Context, mode: AngleMode) {
        context.dataStore.edit { it[CALCULATOR_ANGLE_MODE] = mode.name }
    }

    data class ConverterSelection(val categoryId: String, val fromUnitId: String, val toUnitId: String)

    fun converterSelection(context: Context): Flow<ConverterSelection?> = context.dataStore.data.map { prefs ->
        val category = prefs[CONVERTER_CATEGORY] ?: return@map null
        val from = prefs[CONVERTER_FROM] ?: return@map null
        val to = prefs[CONVERTER_TO] ?: return@map null
        ConverterSelection(category, from, to)
    }

    data class AstronomyLocation(
        val manual: Boolean,
        val cityId: String?,
        val latitude: Double?,
        val longitude: Double?,
    )

    fun astronomyLocation(context: Context): Flow<AstronomyLocation?> = context.dataStore.data.map { prefs ->
        val manual = prefs[ASTRONOMY_LOCATION_MODE] == "manual"
        AstronomyLocation(
            manual = manual,
            cityId = prefs[ASTRONOMY_CITY_ID],
            latitude = prefs[ASTRONOMY_LATITUDE]?.toDoubleOrNull(),
            longitude = prefs[ASTRONOMY_LONGITUDE]?.toDoubleOrNull(),
        )
    }

    suspend fun setAstronomyLocation(context: Context, location: AstronomyLocation) {
        context.dataStore.edit {
            it[ASTRONOMY_LOCATION_MODE] = if (location.manual) "manual" else "city"
            it[ASTRONOMY_CITY_ID] = location.cityId.orEmpty()
            it[ASTRONOMY_LATITUDE] = location.latitude?.toString().orEmpty()
            it[ASTRONOMY_LONGITUDE] = location.longitude?.toString().orEmpty()
        }
    }

    suspend fun setConverterSelection(context: Context, selection: ConverterSelection) {
        context.dataStore.edit {
            it[CONVERTER_CATEGORY] = selection.categoryId
            it[CONVERTER_FROM] = selection.fromUnitId
            it[CONVERTER_TO] = selection.toUnitId
        }
    }

    data class TimerPrefs(
        val tab: String,
        val lastDurationMs: Long,
        val deadlineWallMs: Long?,
    )

    fun timerPrefs(context: Context): Flow<TimerPrefs> = context.dataStore.data.map { prefs ->
        TimerPrefs(
            tab = prefs[TIMER_TAB] ?: TimerTab.STOPWATCH.name,
            lastDurationMs = prefs[TIMER_LAST_DURATION_MS] ?: DEFAULT_TIMER_DURATION_MS,
            deadlineWallMs = prefs[TIMER_DEADLINE_MS],
        )
    }

    suspend fun setTimerTab(context: Context, tab: TimerTab) {
        context.dataStore.edit { it[TIMER_TAB] = tab.name }
    }

    suspend fun setTimerDuration(context: Context, durationMs: Long) {
        context.dataStore.edit { it[TIMER_LAST_DURATION_MS] = durationMs.coerceAtLeast(0L) }
    }

    suspend fun setTimerDeadline(context: Context, deadlineWallMs: Long?) {
        context.dataStore.edit {
            if (deadlineWallMs == null) {
                it.remove(TIMER_DEADLINE_MS)
            } else {
                it[TIMER_DEADLINE_MS] = deadlineWallMs
            }
        }
    }

    private const val DEFAULT_TIMER_DURATION_MS = 5 * MINUTE_MS
}
