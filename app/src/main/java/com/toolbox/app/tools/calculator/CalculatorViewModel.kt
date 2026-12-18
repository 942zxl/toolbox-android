package com.toolbox.app.tools.calculator

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CalculatorUiState(
    val input: String = "",
    val result: EvalResult? = null,
)

class CalculatorViewModel : ViewModel() {
    private val _state = MutableStateFlow(CalculatorUiState())
    val state: StateFlow<CalculatorUiState> = _state.asStateFlow()

    fun onKey(key: String) = setInput(_state.value.input + key)

    fun onBackspace() = setInput(_state.value.input.dropLast(1))

    fun onClear() = setInput("")

    private fun setInput(value: String) {
        _state.value = CalculatorUiState(
            input = value,
            result = if (value.isBlank()) null else ExpressionEvaluator.evaluate(value),
        )
    }
}
