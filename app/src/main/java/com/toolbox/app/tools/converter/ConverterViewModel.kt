package com.toolbox.app.tools.converter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolbox.app.data.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ConverterUiState(
    val category: UnitCategory,
    val fromUnit: UnitDef,
    val toUnit: UnitDef,
    val input: String = "",
    val result: String? = null,
    val invalidInput: Boolean = false,
)

class ConverterViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(defaultState())
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = UserPreferences.converterSelection(application).first() ?: return@launch
            val category = UnitConverter.findCategory(saved.categoryId) ?: return@launch
            val from = category.units.firstOrNull { it.id == saved.fromUnitId } ?: return@launch
            val to = category.units.firstOrNull { it.id == saved.toUnitId } ?: return@launch
            _uiState.value = _uiState.value.copy(category = category, fromUnit = from, toUnit = to)
                .recalculated()
        }
    }

    fun onInputChange(value: String) {
        _uiState.value = _uiState.value.copy(input = value).recalculated()
    }

    fun onCategorySelected(category: UnitCategory) {
        val from = category.units.first { it.id == category.defaultFromId }
        val to = category.units.first { it.id == category.defaultToId }
        _uiState.value = _uiState.value.copy(category = category, fromUnit = from, toUnit = to).recalculated()
        persist()
    }

    fun onFromUnitSelected(unit: UnitDef) {
        _uiState.value = _uiState.value.copy(fromUnit = unit).recalculated()
        persist()
    }

    fun onToUnitSelected(unit: UnitDef) {
        _uiState.value = _uiState.value.copy(toUnit = unit).recalculated()
        persist()
    }

    fun onSwap() {
        val state = _uiState.value
        _uiState.value = state.copy(fromUnit = state.toUnit, toUnit = state.fromUnit).recalculated()
        persist()
    }

    private fun persist() {
        val state = _uiState.value
        viewModelScope.launch {
            UserPreferences.setConverterSelection(
                getApplication(),
                UserPreferences.ConverterSelection(state.category.id, state.fromUnit.id, state.toUnit.id),
            )
        }
    }

    private fun ConverterUiState.recalculated(): ConverterUiState {
        if (input.isBlank()) return copy(result = null, invalidInput = false)
        val value = input.trim().toDoubleOrNull() ?: return copy(result = null, invalidInput = true)
        val converted = UnitConverter.convert(value, fromUnit, toUnit)
        return copy(result = UnitConverter.formatNumber(converted), invalidInput = false)
    }

    private fun defaultState(): ConverterUiState {
        val category = UnitConverter.categories.first()
        return ConverterUiState(
            category = category,
            fromUnit = category.units.first { it.id == category.defaultFromId },
            toUnit = category.units.first { it.id == category.defaultToId },
        )
    }
}
