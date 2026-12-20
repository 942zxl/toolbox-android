package com.toolbox.app.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbTwilight
import com.toolbox.app.R
import com.toolbox.app.tools.alarm.AlarmRoute
import com.toolbox.app.tools.astronomy.AstronomyRoute
import com.toolbox.app.tools.calculator.CalculatorRoute
import com.toolbox.app.tools.converter.ConverterRoute
import com.toolbox.app.tools.qrcode.QrCodeRoute
import com.toolbox.app.tools.timer.TimerRoute

object ToolRegistry {
    val tools: List<ToolDescriptor> = listOf(
        ToolDescriptor(
            id = "converter",
            titleRes = R.string.tool_converter_title,
            descriptionRes = R.string.tool_converter_desc,
            icon = Icons.Outlined.SwapHoriz,
            route = ConverterRoute,
        ),
        ToolDescriptor(
            id = "calculator",
            titleRes = R.string.tool_calculator_title,
            descriptionRes = R.string.tool_calculator_desc,
            icon = Icons.Outlined.Calculate,
            route = CalculatorRoute,
        ),
        ToolDescriptor(
            id = "timer",
            titleRes = R.string.tool_timer_title,
            descriptionRes = R.string.tool_timer_desc,
            icon = Icons.Outlined.Timer,
            route = TimerRoute,
        ),
        ToolDescriptor(
            id = "alarm",
            titleRes = R.string.tool_alarm_title,
            descriptionRes = R.string.tool_alarm_desc,
            icon = Icons.Outlined.Alarm,
            route = AlarmRoute,
        ),
        ToolDescriptor(
            id = "qrcode",
            titleRes = R.string.tool_qrcode_title,
            descriptionRes = R.string.tool_qrcode_desc,
            icon = Icons.Outlined.QrCode2,
            route = QrCodeRoute,
        ),
        ToolDescriptor(
            id = "astronomy",
            titleRes = R.string.tool_astronomy_title,
            descriptionRes = R.string.tool_astronomy_desc,
            icon = Icons.Outlined.WbTwilight,
            route = AstronomyRoute,
        ),
    )
}
