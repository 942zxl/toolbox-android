package com.toolbox.app.tools.timer

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolbox.app.R
import kotlin.math.roundToInt

private val TIMER_CARD_HEIGHT = 112.dp
private val TIMER_CARD_SPACING = 8.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    onBack: () -> Unit,
    viewModel: TimerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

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
        floatingActionButton = {
            if (state.tab == TimerTab.COUNTDOWN) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.timer_add),
                    )
                }
            }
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

    if (showAddDialog) {
        AddTimerDialog(
            defaultDurationMs = state.defaultDurationMs,
            onDismiss = { showAddDialog = false },
            onStart = { durationMs, label ->
                viewModel.onAddTimer(durationMs, label)
                showAddDialog = false
            },
        )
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
    val timers = state.timers
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) {
        (TIMER_CARD_HEIGHT + TIMER_CARD_SPACING).toPx()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.ringing) {
            Button(
                onClick = viewModel::onStopRinging,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.timer_stop_ringing))
            }
            Spacer(Modifier.height(12.dp))
        }
        if (timers.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.timer_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(TIMER_CARD_SPACING),
            ) {
                itemsIndexed(timers, key = { _, timer -> timer.id }) { index, timer ->
                    val dragging = draggingId == timer.id
                    TimerCard(
                        timer = timer,
                        remainingMs = state.remainingByTimerId[timer.id] ?: timer.state.remainingMs,
                        onToggle = { viewModel.onToggleTimer(timer.id) },
                        onReset = { viewModel.onResetTimer(timer.id) },
                        onAddMinute = { viewModel.onAddMinute(timer.id) },
                        onDelete = { viewModel.onDeleteTimer(timer.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TIMER_CARD_HEIGHT)
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer { translationY = if (dragging) dragOffsetY else 0f }
                            .pointerInput(timer.id, index) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingId = timer.id
                                        draggingIndex = index
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                    },
                                    onDragEnd = {
                                        val from = draggingIndex
                                        val to = (from + (dragOffsetY / itemHeightPx).roundToInt())
                                            .coerceIn(0, timers.lastIndex)
                                        if (from >= 0 && from != to) viewModel.onMoveTimer(from, to)
                                        draggingId = null
                                        draggingIndex = -1
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        draggingIndex = -1
                                        dragOffsetY = 0f
                                    },
                                )
                            },
                    )
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun TimerCard(
    timer: CountdownTimer,
    remainingMs: Long,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onAddMinute: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = timer.state.status
    val running = status == CountdownStatus.RUNNING
    val finished = status == CountdownStatus.FINISHED
    val canAddMinute = running || status == CountdownStatus.PAUSED
    val canReset = status != CountdownStatus.IDLE ||
        timer.state.remainingMs != timer.state.selectedDurationMs
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = timer.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                if (finished) {
                    Text(
                        text = stringResource(R.string.timer_finished),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(
                        text = formatCountdown(remainingMs),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canAddMinute) {
                    TextButton(onClick = onAddMinute) {
                        Text(stringResource(R.string.timer_add_one_minute))
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (running) R.string.timer_pause else R.string.timer_start,
                        ),
                    )
                }
                IconButton(onClick = onReset, enabled = canReset) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.timer_reset),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.timer_delete),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddTimerDialog(
    defaultDurationMs: Long,
    onDismiss: () -> Unit,
    onStart: (durationMs: Long, label: String) -> Unit,
) {
    val (initialMinutes, initialSeconds) = splitDuration(defaultDurationMs)
    var label by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf(initialMinutes.toString()) }
    var secondsText by remember { mutableStateOf(initialSeconds.toString()) }
    val durationMs = parseDuration(minutesText, secondsText)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.timer_add)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.timer_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.timer_presets_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                PRESET_MINUTES.chunked(3).forEach { rowMinutes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowMinutes.forEach { minutes ->
                            FilterChip(
                                selected = durationMs == minutes * MINUTE_MS,
                                onClick = {
                                    minutesText = minutes.toString()
                                    secondsText = "0"
                                },
                                label = { Text(stringResource(R.string.timer_preset_minutes, minutes)) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = stringResource(R.string.timer_custom_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(stringResource(R.string.timer_minutes)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = secondsText,
                        onValueChange = { secondsText = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(stringResource(R.string.timer_seconds)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(durationMs, label) },
                enabled = durationMs > 0L,
            ) {
                Text(stringResource(R.string.timer_start))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.timer_cancel))
            }
        },
    )
}
