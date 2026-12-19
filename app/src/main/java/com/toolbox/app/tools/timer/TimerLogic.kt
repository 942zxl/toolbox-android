package com.toolbox.app.tools.timer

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
