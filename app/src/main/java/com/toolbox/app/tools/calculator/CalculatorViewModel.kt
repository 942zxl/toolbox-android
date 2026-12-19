package com.toolbox.app.tools.calculator

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolbox.app.data.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val input: String = "",
    val result: EvalResult? = null,
    val angleMode: AngleMode = AngleMode.DEG,
    val scientific: Boolean = false,
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(CalculatorUiState())
    val state: StateFlow<CalculatorUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = UserPreferences.calculatorAngleMode(application).first()
            _state.value = _state.value.copy(angleMode = saved).recalculated()
        }
    }

    fun onKey(key: String) = setInput(_state.value.input + key)

    fun onBackspace() = setInput(_state.value.input.dropLast(1))

    fun onClear() = setInput("")

    fun onToggleScientific() {
        _state.value = _state.value.copy(scientific = !_state.value.scientific)
    }

    fun onToggleAngleMode() {
        val next = if (_state.value.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
        _state.value = _state.value.copy(angleMode = next).recalculated()
        viewModelScope.launch {
            UserPreferences.setCalculatorAngleMode(getApplication(), next)
        }
    }

    private fun setInput(value: String) {
        _state.value = _state.value.copy(input = value).recalculated()
    }

    private fun CalculatorUiState.recalculated(): CalculatorUiState = copy(
        result = if (input.isBlank()) null else ExpressionEvaluator.evaluate(input, angleMode),
    )
}
