package com.toolbox.app.tools.timer

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

const val SECOND_MS = 1_000L
const val MINUTE_MS = 60 * SECOND_MS
const val HOUR_MS = 60 * MINUTE_MS

val PRESET_MINUTES = listOf(1, 3, 5, 10, 15, 30)

enum class TimerTab { STOPWATCH, COUNTDOWN }

enum class CountdownStatus { IDLE, RUNNING, PAUSED, FINISHED }

data class StopwatchState(
    val accumulatedMs: Long = 0L,
    val startedAtElapsedMs: Long? = null,
    val laps: List<Long> = emptyList(),
) {
    val running: Boolean get() = startedAtElapsedMs != null

    fun elapsedMs(nowElapsedMs: Long): Long {
        val startedAt = startedAtElapsedMs ?: return accumulatedMs
        return accumulatedMs + (nowElapsedMs - startedAt).coerceAtLeast(0L)
    }

    fun start(nowElapsedMs: Long): StopwatchState =
        if (running) this else copy(startedAtElapsedMs = nowElapsedMs)

    fun pause(nowElapsedMs: Long): StopwatchState =
        if (!running) this
        else copy(accumulatedMs = elapsedMs(nowElapsedMs), startedAtElapsedMs = null)

    fun lap(nowElapsedMs: Long): StopwatchState =
        if (!running) this else copy(laps = laps + elapsedMs(nowElapsedMs))

    fun reset(): StopwatchState = StopwatchState()

    fun lapDurations(): List<Long> =
        laps.mapIndexed { index, total -> total - if (index == 0) 0L else laps[index - 1] }
}

data class CountdownState(
    val selectedDurationMs: Long = 5 * MINUTE_MS,
    val remainingMs: Long = selectedDurationMs,
    val deadlineWallMs: Long? = null,
    val status: CountdownStatus = CountdownStatus.IDLE,
) {
    fun remainingMsAt(nowWallMs: Long): Long {
        val deadline = deadlineWallMs
        return if (status == CountdownStatus.RUNNING && deadline != null) {
            (deadline - nowWallMs).coerceAtLeast(0L)
        } else {
            remainingMs.coerceAtLeast(0L)
        }
    }

    fun start(nowWallMs: Long): CountdownState {
        val base = if (status == CountdownStatus.FINISHED) reset() else this
        if (base.status == CountdownStatus.RUNNING || base.remainingMs <= 0L) return base
        return base.copy(
            deadlineWallMs = nowWallMs + base.remainingMs,
            status = CountdownStatus.RUNNING,
        )
    }

    fun pause(nowWallMs: Long): CountdownState {
        if (status != CountdownStatus.RUNNING) return this
        val remaining = remainingMsAt(nowWallMs)
        return copy(
            remainingMs = remaining,
            deadlineWallMs = null,
            status = if (remaining == 0L) CountdownStatus.FINISHED else CountdownStatus.PAUSED,
        )
    }

    fun reset(): CountdownState = CountdownState(
        selectedDurationMs = selectedDurationMs,
        remainingMs = selectedDurationMs,
    )

    fun selectDuration(durationMs: Long): CountdownState {
        if (status == CountdownStatus.RUNNING) return this
        val safe = durationMs.coerceAtLeast(0L)
        return CountdownState(selectedDurationMs = safe, remainingMs = safe)
    }

    fun addOneMinute(): CountdownState = when (status) {
        CountdownStatus.RUNNING ->
            deadlineWallMs?.let { copy(deadlineWallMs = it + MINUTE_MS) } ?: this
        CountdownStatus.PAUSED -> copy(remainingMs = remainingMs + MINUTE_MS)
        CountdownStatus.IDLE, CountdownStatus.FINISHED -> this
    }

    fun finishIfDue(nowWallMs: Long): CountdownState =
        if (status == CountdownStatus.RUNNING && remainingMsAt(nowWallMs) == 0L) {
            copy(remainingMs = 0L, deadlineWallMs = null, status = CountdownStatus.FINISHED)
        } else {
            this
        }

    companion object {
        fun running(selectedDurationMs: Long, deadlineWallMs: Long): CountdownState = CountdownState(
            selectedDurationMs = selectedDurationMs,
            remainingMs = 0L,
            deadlineWallMs = deadlineWallMs,
            status = CountdownStatus.RUNNING,
        )
    }
}

fun formatStopwatch(elapsedMs: Long): String {
    val totalCentis = elapsedMs.coerceAtLeast(0L) / 10
    val centis = totalCentis % 100
    val totalSeconds = totalCentis / 100
    val seconds = totalSeconds % 60
    val totalMinutes = totalSeconds / 60
    val minutes = totalMinutes % 60
    val hours = totalMinutes / 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
    } else {
        String.format(Locale.ROOT, "%02d:%02d.%02d", minutes, seconds, centis)
    }
}

fun formatCountdown(remainingMs: Long): String {
    val ms = remainingMs.coerceAtLeast(0L)
    // Round up so the display only hits 00:00 when the countdown is actually over.
    val totalSeconds = if (ms == 0L) 0L else (ms + SECOND_MS - 1) / SECOND_MS
    val seconds = totalSeconds % 60
    val totalMinutes = totalSeconds / 60
    val minutes = totalMinutes % 60
    val hours = totalMinutes / 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}

fun parseDuration(minutesText: String, secondsText: String): Long {
    val minutes = minutesText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val seconds = secondsText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    return minutes * MINUTE_MS + seconds * SECOND_MS
}

fun splitDuration(durationMs: Long): Pair<Long, Long> {
    val safe = durationMs.coerceAtLeast(0L)
    return (safe / MINUTE_MS) to ((safe % MINUTE_MS) / SECOND_MS)
}

data class CountdownTimer(
    val id: Long,
    val label: String,
    val state: CountdownState,
)

data class SettleResult(
    val timers: List<CountdownTimer>,
    val finishedAny: Boolean,
)

fun addTimer(
    timers: List<CountdownTimer>,
    durationMs: Long,
    label: String,
    nowWallMs: Long,
): List<CountdownTimer> {
    if (durationMs <= 0L) return timers
    val nextId = (timers.maxOfOrNull { it.id } ?: 0L) + 1L
    val state = CountdownState(selectedDurationMs = durationMs, remainingMs = durationMs).start(nowWallMs)
    return timers + CountdownTimer(id = nextId, label = label.trim(), state = state)
}

fun toggleTimer(timers: List<CountdownTimer>, id: Long, nowWallMs: Long): List<CountdownTimer> =
    timers.map { timer ->
        if (timer.id != id) return@map timer
        val next = when (timer.state.status) {
            CountdownStatus.RUNNING -> timer.state.pause(nowWallMs)
            else -> timer.state.start(nowWallMs)
        }
        timer.copy(state = next)
    }

fun resetTimer(timers: List<CountdownTimer>, id: Long): List<CountdownTimer> =
    timers.map { timer ->
        if (timer.id == id) timer.copy(state = timer.state.reset()) else timer
    }

fun addOneMinuteToTimer(timers: List<CountdownTimer>, id: Long): List<CountdownTimer> =
    timers.map { timer ->
        if (timer.id == id) timer.copy(state = timer.state.addOneMinute()) else timer
    }

fun deleteTimer(timers: List<CountdownTimer>, id: Long): List<CountdownTimer> =
    timers.filterNot { it.id == id }

fun moveTimer(timers: List<CountdownTimer>, fromIndex: Int, toIndex: Int): List<CountdownTimer> {
    if (fromIndex !in timers.indices || toIndex !in timers.indices || fromIndex == toIndex) return timers
    val mutable = timers.toMutableList()
    val moved = mutable.removeAt(fromIndex)
    mutable.add(toIndex, moved)
    return mutable
}

fun settleDueTimers(timers: List<CountdownTimer>, nowWallMs: Long): SettleResult {
    var finishedAny = false
    val settled = timers.map { timer ->
        val next = timer.state.finishIfDue(nowWallMs)
        if (timer.state.status == CountdownStatus.RUNNING && next.status == CountdownStatus.FINISHED) {
            finishedAny = true
        }
        if (next == timer.state) timer else timer.copy(state = next)
    }
    return SettleResult(settled, finishedAny)
}

@Serializable
private data class PersistedTimer(
    val id: Long,
    val label: String,
    val selectedDurationMs: Long,
    val remainingMs: Long,
    val deadlineWallMs: Long?,
    val status: String,
)

private val timerJson = Json { ignoreUnknownKeys = true }

fun encodeTimers(timers: List<CountdownTimer>): String = timerJson.encodeToString(
    timers.map { timer ->
        PersistedTimer(
            id = timer.id,
            label = timer.label,
            selectedDurationMs = timer.state.selectedDurationMs,
            remainingMs = timer.state.remainingMs,
            deadlineWallMs = timer.state.deadlineWallMs,
            status = timer.state.status.name,
        )
    },
)

fun decodeTimers(json: String?): List<CountdownTimer> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        timerJson.decodeFromString<List<PersistedTimer>>(json).mapNotNull { persisted ->
            val status = CountdownStatus.entries.firstOrNull { it.name == persisted.status }
                ?: return@mapNotNull null
            CountdownTimer(
                id = persisted.id,
                label = persisted.label,
                state = CountdownState(
                    selectedDurationMs = persisted.selectedDurationMs,
                    remainingMs = persisted.remainingMs,
                    deadlineWallMs = persisted.deadlineWallMs,
                    status = status,
                ),
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
