package com.toolbox.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.toolbox.app.tools.calculator.AngleMode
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

    suspend fun setConverterSelection(context: Context, selection: ConverterSelection) {
        context.dataStore.edit {
            it[CONVERTER_CATEGORY] = selection.categoryId
            it[CONVERTER_FROM] = selection.fromUnitId
            it[CONVERTER_TO] = selection.toUnitId
        }
    }
}
