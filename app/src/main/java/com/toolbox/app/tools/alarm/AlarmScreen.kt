package com.toolbox.app.tools.alarm

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolbox.app.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private const val MILLIS_PER_DAY = 86_400_000L

private enum class AlarmEditorMode { ONCE, REPEAT, DATE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(
    onBack: () -> Unit,
    viewModel: AlarmViewModel = viewModel(),
) {
    val context = LocalContext.current
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    var editorVisible by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<Alarm?>(null) }

    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var exactAllowed by remember { mutableStateOf(AlarmScheduler.canScheduleExact(context)) }
    var fullScreenAllowed by remember { mutableStateOf(canUseFullScreenIntent(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = hasNotificationPermission(context)
                exactAllowed = AlarmScheduler.canScheduleExact(context)
                fullScreenAllowed = canUseFullScreenIntent(context)
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tool_alarm_title)) },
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
            FloatingActionButton(
                onClick = {
                    editorTarget = null
                    editorVisible = true
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.alarm_add),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            if (!notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionBanner(
                    text = stringResource(R.string.alarm_perm_notifications),
                    actionText = stringResource(R.string.alarm_grant),
                    onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
            if (!exactAllowed) {
                PermissionBanner(
                    text = stringResource(R.string.alarm_perm_exact),
                    actionText = stringResource(R.string.alarm_grant),
                    onClick = {
                        openSettings(
                            context,
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                )
            }
            if (!fullScreenAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                PermissionBanner(
                    text = stringResource(R.string.alarm_perm_fullscreen),
                    actionText = stringResource(R.string.alarm_grant),
                    onClick = {
                        openSettings(
                            context,
                            Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                )
            }
            if (alarms.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.alarm_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val dayLabels = listOf(
                    R.string.alarm_day_mon,
                    R.string.alarm_day_tue,
                    R.string.alarm_day_wed,
                    R.string.alarm_day_thu,
                    R.string.alarm_day_fri,
                    R.string.alarm_day_sat,
                    R.string.alarm_day_sun,
                ).map { stringResource(it) }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmCard(
                            alarm = alarm,
                            summary = alarmSummary(alarm, dayLabels),
                            onEdit = {
                                editorTarget = alarm
                                editorVisible = true
                            },
                            onToggle = { viewModel.onToggle(alarm.id) },
                            onDelete = { viewModel.onDelete(alarm.id) },
                            onSkipNext = { viewModel.onSkipNext(alarm.id) },
                        )
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (editorVisible) {
        val target = editorTarget
        AlarmEditorDialog(
            initial = target,
            onDismiss = { editorVisible = false },
            onSave = { hour, minute, label, repeatDays, dateEpochDay, soundUri ->
                if (target == null) {
                    viewModel.onAdd(hour, minute, label, repeatDays, dateEpochDay, soundUri)
                } else {
                    viewModel.onUpdate(
                        target.copy(
                            hour = hour,
                            minute = minute,
                            label = label,
                            repeatDays = repeatDays,
                            dateEpochDay = dateEpochDay,
                            soundUri = soundUri,
                        ),
                    )
                }
                editorVisible = false
            },
        )
    }
}

@Composable
private fun PermissionBanner(
    text: String,
    actionText: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClick) {
                Text(actionText)
            }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    summary: String,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onSkipNext: () -> Unit,
) {
    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatTime(alarm.hour, alarm.minute),
                        style = MaterialTheme.typography.headlineLarge,
                        fontFamily = FontFamily.Monospace,
                        color = if (alarm.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (alarm.label.isNotBlank()) {
                        Text(
                            text = alarm.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (alarm.skipNext) {
                        Text(
                            text = stringResource(R.string.alarm_skip_next_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = alarm.enabled, onCheckedChange = { onToggle() })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                if (alarm.enabled && alarm.isRepeating) {
                    TextButton(onClick = onSkipNext, enabled = !alarm.skipNext) {
                        Text(stringResource(R.string.alarm_skip_next))
                    }
                }
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.alarm_delete))
                }
            }
        }
    }
}

@Composable
private fun alarmSummary(alarm: Alarm, dayLabels: List<String>): String {
    val dateEpochDay = alarm.dateEpochDay
    return when {
        dateEpochDay != null -> stringResource(R.string.alarm_date_summary, formatDate(dateEpochDay))
        alarm.isRepeating -> if (alarm.repeatDays == EVERY_DAY_MASK) {
            stringResource(R.string.alarm_days_every_day)
        } else {
            DayOfWeek.values()
                .filter { isDaySelected(alarm.repeatDays, it) }
                .map { dayLabels[it.ordinal] }
                .joinToString(" ")
        }
        else -> stringResource(R.string.alarm_once_summary)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AlarmEditorDialog(
    initial: Alarm?,
    onDismiss: () -> Unit,
    onSave: (
        hour: Int,
        minute: Int,
        label: String,
        repeatDays: Int,
        dateEpochDay: Long?,
        soundUri: String?,
    ) -> Unit,
) {
    val context = LocalContext.current
    val now = remember { LocalTime.now() }
    val timeState = rememberTimePickerState(
        initialHour = initial?.hour ?: now.hour,
        initialMinute = initial?.minute ?: now.minute,
        is24Hour = true,
    )
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var mode by remember {
        mutableStateOf(
            when {
                initial?.isDated == true -> AlarmEditorMode.DATE
                initial?.isRepeating == true -> AlarmEditorMode.REPEAT
                else -> AlarmEditorMode.ONCE
            },
        )
    }
    var repeatDays by remember { mutableIntStateOf(initial?.repeatDays ?: 0) }
    var dateEpochDay by remember { mutableStateOf(initial?.dateEpochDay ?: LocalDate.now().toEpochDay()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var soundUri by remember { mutableStateOf(initial?.soundUri) }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.let { data ->
                IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            }
            soundUri = uri?.toString()
        }
    }

    val dayLabels = listOf(
        R.string.alarm_day_mon,
        R.string.alarm_day_tue,
        R.string.alarm_day_wed,
        R.string.alarm_day_thu,
        R.string.alarm_day_fri,
        R.string.alarm_day_sat,
        R.string.alarm_day_sun,
    )
    val canSave = mode != AlarmEditorMode.REPEAT || repeatDays != 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initial == null) R.string.alarm_add else R.string.alarm_edit,
                ),
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimeInput(state = timeState)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.alarm_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlarmEditorMode.entries.forEach { option ->
                        FilterChip(
                            selected = mode == option,
                            onClick = {
                                if (mode != option) {
                                    mode = option
                                    repeatDays = 0
                                }
                            },
                            label = {
                                Text(
                                    stringResource(
                                        when (option) {
                                            AlarmEditorMode.ONCE -> R.string.alarm_mode_once
                                            AlarmEditorMode.REPEAT -> R.string.alarm_mode_repeat
                                            AlarmEditorMode.DATE -> R.string.alarm_mode_date
                                        },
                                    ),
                                )
                            },
                        )
                    }
                }
                when (mode) {
                    AlarmEditorMode.ONCE -> Unit
                    AlarmEditorMode.REPEAT -> {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayOfWeek.values().forEach { day ->
                                val bit = dayBit(day)
                                FilterChip(
                                    selected = repeatDays and bit != 0,
                                    onClick = { repeatDays = repeatDays xor bit },
                                    label = { Text(stringResource(dayLabels[day.ordinal])) },
                                )
                            }
                        }
                    }
                    AlarmEditorMode.DATE -> {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    R.string.alarm_date_summary,
                                    formatDate(dateEpochDay),
                                ),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.alarm_ringtone),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val existing = soundUri?.let { Uri.parse(it) }
                                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TITLE,
                                    context.getString(R.string.alarm_ringtone),
                                )
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                            }
                            ringtoneLauncher.launch(intent)
                        },
                    ) {
                        Text(
                            stringResource(
                                if (soundUri == null) {
                                    R.string.alarm_ringtone_default
                                } else {
                                    R.string.alarm_ringtone_custom
                                },
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        timeState.hour,
                        timeState.minute,
                        label,
                        if (mode == AlarmEditorMode.REPEAT) repeatDays else 0,
                        if (mode == AlarmEditorMode.DATE) dateEpochDay else null,
                        soundUri,
                    )
                },
                enabled = canSave,
            ) {
                Text(stringResource(R.string.alarm_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.alarm_cancel))
            }
        },
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateEpochDay * MILLIS_PER_DAY,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { dateEpochDay = it / MILLIS_PER_DAY }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.alarm_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.alarm_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
}

private fun canUseFullScreenIntent(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
    val manager = context.getSystemService(NotificationManager::class.java) ?: return false
    return manager.canUseFullScreenIntent()
}

private fun openSettings(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
