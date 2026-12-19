package com.toolbox.app.tools.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolbox.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    onBack: () -> Unit,
    viewModel: TimerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tool_timer_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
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
            PrimaryTabRow(
                selectedTabIndex = state.tab.ordinal,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TimerTab.entries.forEach { tab ->
                    Tab(
                        selected = state.tab == tab,
                        onClick = { viewModel.onSelectTab(tab) },
                        text = {
                            Text(
                                stringResource(
                                    when (tab) {
                                        TimerTab.STOPWATCH -> R.string.timer_tab_stopwatch
                                        TimerTab.COUNTDOWN -> R.string.timer_tab_countdown
                                    },
                                ),
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            when (state.tab) {
                TimerTab.STOPWATCH -> StopwatchPane(state = state, viewModel = viewModel)
                TimerTab.COUNTDOWN -> CountdownPane(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun StopwatchPane(state: TimerUiState, viewModel: TimerViewModel) {
    val running = state.stopwatch.running
    val paused = !running && state.stopwatchElapsedMs > 0L
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = formatStopwatch(state.stopwatchElapsedMs),
            style = MaterialTheme.typography.displayMedium,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = viewModel::onToggleStopwatch,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    stringResource(
                        when {
                            running -> R.string.timer_pause
                            paused -> R.string.timer_resume
                            else -> R.string.timer_start
                        },
                    ),
                )
            }
            OutlinedButton(
                onClick = viewModel::onLap,
                enabled = running,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.timer_lap))
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = viewModel::onResetStopwatch,
            enabled = state.stopwatchElapsedMs > 0L || state.stopwatch.laps.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.timer_reset))
        }
        val laps = state.stopwatch.laps
        if (laps.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            val durations = state.stopwatch.lapDurations()
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                itemsIndexed(laps.indices.reversed().toList()) { _, index ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.timer_lap_number, index + 1),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "+" + formatStopwatch(durations[index]),
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = formatStopwatch(laps[index]),
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun CountdownPane(state: TimerUiState, viewModel: TimerViewModel) {
    val countdown = state.countdown
    val idle = countdown.status == CountdownStatus.IDLE
    val running = countdown.status == CountdownStatus.RUNNING
    val finished = countdown.status == CountdownStatus.FINISHED
    val canAddMinute = countdown.status == CountdownStatus.RUNNING ||
        countdown.status == CountdownStatus.PAUSED
    val canReset = countdown.status != CountdownStatus.IDLE ||
        countdown.remainingMs != countdown.selectedDurationMs

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        if (finished) {
            Text(
                text = stringResource(R.string.timer_finished),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = formatCountdown(state.countdownRemainingMs),
            style = MaterialTheme.typography.displayMedium,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (finished && state.ringing) {
                Button(
                    onClick = viewModel::onStopRinging,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.timer_stop_ringing))
                }
            } else {
                Button(
                    onClick = viewModel::onToggleCountdown,
                    enabled = !idle || countdown.remainingMs > 0L,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(
                            when (countdown.status) {
                                CountdownStatus.RUNNING -> R.string.timer_pause
                                CountdownStatus.PAUSED -> R.string.timer_resume
                                else -> R.string.timer_start
                            },
                        ),
                    )
                }
            }
            if (canAddMinute) {
                OutlinedButton(
                    onClick = viewModel::onAddMinute,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.timer_add_one_minute))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = viewModel::onResetCountdown,
            enabled = canReset,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.timer_reset))
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.timer_presets_label),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        PRESET_MINUTES.chunked(3).forEach { rowMinutes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowMinutes.forEach { minutes ->
                    FilterChip(
                        selected = countdown.selectedDurationMs == minutes * MINUTE_MS,
                        onClick = { viewModel.onSelectPreset(minutes) },
                        enabled = idle,
                        label = { Text(stringResource(R.string.timer_preset_minutes, minutes)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.timer_custom_label),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.customMinutes,
                onValueChange = viewModel::onCustomMinutesChange,
                enabled = idle,
                label = { Text(stringResource(R.string.timer_minutes)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = state.customSeconds,
                onValueChange = viewModel::onCustomSecondsChange,
                enabled = idle,
                label = { Text(stringResource(R.string.timer_seconds)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
