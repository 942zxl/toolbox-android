package com.toolbox.app.tools.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolbox.app.R
import kotlinx.serialization.Serializable

@Serializable
data object CalculatorRoute

private const val KEY_BACKSPACE = "⌫"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    onBack: () -> Unit,
    viewModel: CalculatorViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tool_calculator_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::onToggleAngleMode) {
                        Text(if (state.angleMode == AngleMode.DEG) "DEG" else "RAD")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = state.input.ifEmpty { "0" },
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.End,
                )
                Spacer(Modifier.height(8.dp))
                when (val result = state.result) {
                    is EvalResult.Success -> Text(
                        text = "= " + ExpressionEvaluator.format(result.value),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                    )
                    is EvalResult.Failure -> Text(
                        text = when (result.error) {
                            EvalError.DIVISION_BY_ZERO -> stringResource(R.string.calculator_error_divzero)
                            EvalError.INVALID_EXPRESSION -> stringResource(R.string.calculator_error_invalid)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.End,
                    )
                    null -> Unit
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = state.scientific,
                    onClick = viewModel::onToggleScientific,
                    label = { Text(stringResource(R.string.calculator_scientific)) },
                )
                if (state.scientific) {
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = viewModel::onClear) {
                        Text(stringResource(R.string.calculator_clear))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (state.scientific) {
                ScientificKeypad(
                    onKey = viewModel::onKey,
                    onBackspace = viewModel::onBackspace,
                )
            } else {
                BasicKeypad(
                    onKey = viewModel::onKey,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClear,
                )
            }
        }
    }
}

@Composable
private fun BasicKeypad(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
) {
    val clearLabel = stringResource(R.string.calculator_clear)
    KeyRow(
        labels = listOf(clearLabel, "(", ")", KEY_BACKSPACE),
        compact = false,
        outlined = { true },
        onClick = { label ->
            when (label) {
                clearLabel -> onClear()
                KEY_BACKSPACE -> onBackspace()
                else -> onKey(label)
            }
        },
    )
    Spacer(Modifier.height(8.dp))
    listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("0", ".", "%", "+"),
    ).forEach { row ->
        KeyRow(
            labels = row,
            compact = false,
            outlined = { false },
            onClick = onKey,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ScientificKeypad(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    listOf(
        listOf("sin", "cos", "tan", "ln", "log"),
        listOf("√", "x²", "x^y", "π", "e"),
        listOf("n!", "%", "(", ")", KEY_BACKSPACE),
        listOf("7", "8", "9", "÷", "×"),
        listOf("4", "5", "6", "-", "+"),
        listOf("1", "2", "3", "0", "."),
    ).forEach { row ->
        KeyRow(
            labels = row,
            compact = true,
            outlined = { it == KEY_BACKSPACE },
            onClick = { label ->
                if (label == KEY_BACKSPACE) onBackspace() else onKey(keyInput(label))
            },
        )
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun KeyRow(
    labels: List<String>,
    compact: Boolean,
    outlined: (String) -> Boolean,
    onClick: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEach { label ->
            KeyButton(
                label = label,
                modifier = Modifier.weight(1f),
                outlined = outlined(label),
                compact = compact,
            ) {
                onClick(label)
            }
        }
    }
}

private fun keyInput(label: String): String = when (label) {
    "sin", "cos", "tan", "ln", "log" -> "$label("
    "√" -> "√("
    "x²" -> "^2"
    "x^y" -> "^"
    "n!" -> "!"
    else -> label
}

@Composable
private fun KeyButton(
    label: String,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val height = if (compact) 52.dp else 64.dp
    val textStyle = if (compact || label.length > 2) {
        MaterialTheme.typography.titleMedium
    } else {
        MaterialTheme.typography.titleLarge
    }
    val contentPadding = PaddingValues(horizontal = 4.dp)
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(height),
            contentPadding = contentPadding,
        ) { Text(label, style = textStyle, maxLines = 1) }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.height(height),
            contentPadding = contentPadding,
        ) { Text(label, style = textStyle, maxLines = 1) }
    }
}
