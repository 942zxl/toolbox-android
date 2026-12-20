package com.toolbox.app.tools.alarm

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

const val SNOOZE_MS = 10 * 60 * 1000L
const val MAX_RING_MS = 5 * 60 * 1000L
const val EVERY_DAY_MASK = 0b1111111

@Serializable
data class Alarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val repeatDays: Int = 0,
    val dateEpochDay: Long? = null,
    val enabled: Boolean = true,
    val skipNext: Boolean = false,
    val soundUri: String? = null,
    val snoozeUntilMs: Long? = null,
) {
    val isDated: Boolean get() = dateEpochDay != null
    val isRepeating: Boolean get() = !isDated && repeatDays != 0
    val isOneTime: Boolean get() = !isRepeating
}

fun dayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

fun isDaySelected(mask: Int, day: DayOfWeek): Boolean = mask and dayBit(day) != 0

private fun occurrenceAfter(alarm: Alarm, afterMs: Long, zone: ZoneId): Long? {
    val after = Instant.ofEpochMilli(afterMs).atZone(zone)
    val time = LocalTime.of(alarm.hour.coerceIn(0, 23), alarm.minute.coerceIn(0, 59))
    val dateEpochDay = alarm.dateEpochDay
    if (dateEpochDay != null) {
        val candidate = LocalDate.ofEpochDay(dateEpochDay).atTime(time).atZone(zone).toInstant().toEpochMilli()
        return candidate.takeIf { it > afterMs }
    }
    val today = after.toLocalDate()
    if (!alarm.isRepeating) {
        val candidate = today.atTime(time).atZone(zone).toInstant().toEpochMilli()
        if (candidate > afterMs) return candidate
        return today.plusDays(1).atTime(time).atZone(zone).toInstant().toEpochMilli()
    }
    for (offset in 0..7) {
        val date = today.plusDays(offset.toLong())
        if (!isDaySelected(alarm.repeatDays, date.dayOfWeek)) continue
        val candidate = date.atTime(time).atZone(zone).toInstant().toEpochMilli()
        if (candidate > afterMs) return candidate
    }
    return null
}

fun nextTriggerAt(alarm: Alarm, nowEpochMs: Long, zone: ZoneId): Long? {
    if (!alarm.enabled) return null
    val snoozeAt = alarm.snoozeUntilMs?.takeIf { it > nowEpochMs }
    val regular = regularTriggerAt(alarm, nowEpochMs, zone)
    return when {
        snoozeAt != null && regular != null -> minOf(snoozeAt, regular)
        snoozeAt != null -> snoozeAt
        else -> regular
    }
}

private fun regularTriggerAt(alarm: Alarm, nowEpochMs: Long, zone: ZoneId): Long? {
    val first = occurrenceAfter(alarm, nowEpochMs, zone) ?: return null
    if (!alarm.skipNext) return first
    if (!alarm.isRepeating) return null
    return occurrenceAfter(alarm, first, zone)
}

fun addAlarm(
    alarms: List<Alarm>,
    hour: Int,
    minute: Int,
    label: String,
    repeatDays: Int = 0,
    dateEpochDay: Long? = null,
    soundUri: String? = null,
): List<Alarm> {
    val nextId = (alarms.maxOfOrNull { it.id } ?: 0L) + 1L
    return alarms + Alarm(
        id = nextId,
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
        label = label.trim(),
        repeatDays = if (dateEpochDay != null) 0 else repeatDays.coerceIn(0, EVERY_DAY_MASK),
        dateEpochDay = dateEpochDay,
        soundUri = soundUri,
    )
}

fun updateAlarm(alarms: List<Alarm>, alarm: Alarm): List<Alarm> = alarms.map { existing ->
    if (existing.id != alarm.id) {
        existing
    } else {
        alarm.copy(
            label = alarm.label.trim(),
            repeatDays = if (alarm.dateEpochDay != null) 0 else alarm.repeatDays.coerceIn(0, EVERY_DAY_MASK),
            skipNext = false,
            snoozeUntilMs = null,
        )
    }
}

fun deleteAlarm(alarms: List<Alarm>, id: Long): List<Alarm> = alarms.filterNot { it.id == id }

fun toggleAlarm(alarms: List<Alarm>, id: Long): List<Alarm> = alarms.map { alarm ->
    if (alarm.id == id) {
        alarm.copy(enabled = !alarm.enabled, skipNext = false, snoozeUntilMs = null)
    } else {
        alarm
    }
}

fun skipNextAlarm(alarms: List<Alarm>, id: Long): List<Alarm> = alarms.map { alarm ->
    if (alarm.id == id && alarm.enabled && alarm.isRepeating) {
        alarm.copy(skipNext = true, snoozeUntilMs = null)
    } else {
        alarm
    }
}

fun snoozeAlarm(alarms: List<Alarm>, id: Long, nowEpochMs: Long): List<Alarm> = alarms.map { alarm ->
    if (alarm.id == id && alarm.enabled) {
        alarm.copy(snoozeUntilMs = snoozeTriggerAt(nowEpochMs))
    } else {
        alarm
    }
}

fun dismissAlarm(alarms: List<Alarm>, id: Long): List<Alarm> = alarms.map { alarm ->
    if (alarm.id != id) {
        alarm
    } else if (alarm.isRepeating) {
        alarm.copy(skipNext = false, snoozeUntilMs = null)
    } else {
        alarm.copy(enabled = false, skipNext = false, snoozeUntilMs = null)
    }
}

fun snoozeTriggerAt(nowEpochMs: Long): Long = nowEpochMs + SNOOZE_MS

fun formatTime(hour: Int, minute: Int): String = String.format(Locale.ROOT, "%02d:%02d", hour, minute)

fun formatDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()

private val alarmJson = Json { ignoreUnknownKeys = true }

fun encodeAlarms(alarms: List<Alarm>): String = alarmJson.encodeToString(alarms)

fun decodeAlarms(json: String?): List<Alarm> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        alarmJson.decodeFromString<List<Alarm>>(json)
    } catch (_: Exception) {
        emptyList()
    }
}
