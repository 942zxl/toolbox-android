package com.toolbox.app.tools.qrcode

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class QrCodeViewModel : ViewModel() {
    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _bitmap = MutableStateFlow<Bitmap?>(null)
    val bitmap: StateFlow<Bitmap?> = _bitmap.asStateFlow()

    private val _error = MutableStateFlow(false)
    val error: StateFlow<Boolean> = _error.asStateFlow()

    fun onInputChange(value: String) {
        _input.value = value
        _bitmap.value = null
        _error.value = false
    }

    fun generate() {
        if (_input.value.isEmpty()) return
        val result = encodeQr(_input.value)
        _bitmap.value = result
        _error.value = result == null
    }
}
