package com.toolbox.app.tools.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerLogicTest {
    // --- Stopwatch ---

    @Test
    fun formatStopwatchZero() {
        assertEquals("00:00.00", formatStopwatch(0L))
    }

    @Test
    fun formatStopwatchCentiseconds() {
        assertEquals("00:01.23", formatStopwatch(1_230L))
    }

    @Test
    fun formatStopwatchMinutes() {
        assertEquals("01:01.23", formatStopwatch(61_230L))
    }

    @Test
    fun formatStopwatchHours() {
        assertEquals("1:01:01.23", formatStopwatch(3_661_230L))
    }

    @Test
    fun formatStopwatchNegativeIsClamped() {
        assertEquals("00:00.00", formatStopwatch(-500L))
    }

    @Test
    fun stopwatchStartPauseResume() {
        val started = StopwatchState().start(1_000L)
        assertTrue(started.running)
        assertEquals(500L, started.elapsedMs(1_500L))

        val paused = started.pause(1_500L)
        assertFalse(paused.running)
        assertEquals(500L, paused.elapsedMs(9_999L))

        val resumed = paused.start(2_000L)
        assertTrue(resumed.running)
        assertEquals(1_000L, resumed.elapsedMs(2_500L))
    }

    @Test
    fun stopwatchLapsAndDurations() {
        val running = StopwatchState().start(0L)
        val first = running.lap(1_000L)
        val second = first.lap(3_000L)
        assertEquals(listOf(1_000L, 3_000L), second.laps)
        assertEquals(listOf(1_000L, 2_000L), second.lapDurations())
        assertEquals(3_500L, second.elapsedMs(3_500L))
    }

    @Test
    fun stopwatchLapAndPauseIgnoredWhenNotRunning() {
        val idle = StopwatchState()
        assertEquals(idle, idle.lap(1_000L))
        assertEquals(idle, idle.pause(1_000L))
    }

    @Test
    fun stopwatchStartIgnoredWhenAlreadyRunning() {
        val running = StopwatchState().start(1_000L)
        assertEquals(running, running.start(5_000L))
    }

    @Test
    fun stopwatchResetClearsEverything() {
        val state = StopwatchState().start(0L).lap(1_000L)
        assertEquals(StopwatchState(), state.reset())
    }

    // --- Countdown ---

    @Test
    fun formatCountdownRoundsUp() {
        assertEquals("00:00", formatCountdown(0L))
        assertEquals("00:01", formatCountdown(1L))
        assertEquals("01:00", formatCountdown(59_001L))
        assertEquals("01:00", formatCountdown(60_000L))
        assertEquals("1:00:00", formatCountdown(3_600_000L))
        assertEquals("1:01:01", formatCountdown(3_661_000L))
    }

    @Test
    fun formatCountdownNegativeIsClamped() {
        assertEquals("00:00", formatCountdown(-10L))
    }

    @Test
    fun countdownStartSetsDeadline() {
        val started = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L).start(1_000_000L)
        assertEquals(CountdownStatus.RUNNING, started.status)
        assertEquals(1_060_000L, started.deadlineWallMs)
        assertEquals(50_000L, started.remainingMsAt(1_010_000L))
    }

    @Test
    fun countdownPauseThenResume() {
        val running = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L).start(1_000_000L)
        val paused = running.pause(1_010_000L)
        assertEquals(CountdownStatus.PAUSED, paused.status)
        assertEquals(50_000L, paused.remainingMs)
        assertEquals(50_000L, paused.remainingMsAt(9_999_999L))

        val resumed = paused.start(2_000_000L)
        assertEquals(CountdownStatus.RUNNING, resumed.status)
        assertEquals(2_050_000L, resumed.deadlineWallMs)
    }

    @Test
    fun countdownAddMinuteWhileRunning() {
        val running = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L).start(1_000_000L)
        val extended = running.addOneMinute()
        assertEquals(1_120_000L, extended.deadlineWallMs)
        assertEquals(110_000L, extended.remainingMsAt(1_010_000L))
    }

    @Test
    fun countdownAddMinuteWhilePaused() {
        val paused = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L)
            .start(1_000_000L)
            .pause(1_010_000L)
        val extended = paused.addOneMinute()
        assertEquals(CountdownStatus.PAUSED, extended.status)
        assertEquals(110_000L, extended.remainingMs)
    }

    @Test
    fun countdownAddMinuteIgnoredWhenIdleOrFinished() {
        val idle = CountdownState()
        assertEquals(idle, idle.addOneMinute())
        val finished = idle.start(0L).finishIfDue(5 * MINUTE_MS)
        assertEquals(CountdownStatus.FINISHED, finished.status)
        assertEquals(finished, finished.addOneMinute())
    }

    @Test
    fun countdownFinishesWhenDue() {
        val running = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L).start(1_000L)
        assertEquals(running, running.finishIfDue(60_999L))
        val finished = running.finishIfDue(61_000L)
        assertEquals(CountdownStatus.FINISHED, finished.status)
        assertEquals(0L, finished.remainingMs)
        assertEquals(null, finished.deadlineWallMs)
        assertEquals(0L, finished.remainingMsAt(99_999L))
    }

    @Test
    fun countdownPauseAtDeadlineFinishes() {
        val running = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L).start(0L)
        val paused = running.pause(60_000L)
        assertEquals(CountdownStatus.FINISHED, paused.status)
        assertEquals(0L, paused.remainingMs)
    }

    @Test
    fun countdownSelectDurationUpdatesRemaining() {
        val idle = CountdownState()
        val selected = idle.selectDuration(180_000L)
        assertEquals(180_000L, selected.selectedDurationMs)
        assertEquals(180_000L, selected.remainingMs)
    }

    @Test
    fun countdownSelectDurationIgnoredWhileRunning() {
        val running = CountdownState(selectedDurationMs = 60_000L, remainingMs = 60_000L).start(0L)
        assertEquals(running, running.selectDuration(180_000L))
    }

    @Test
    fun countdownStartIgnoredWithZeroDuration() {
        val zero = CountdownState().selectDuration(0L)
        assertEquals(zero, zero.start(1_000L))
    }

    @Test
    fun countdownRestartAfterFinished() {
        val selected = CountdownState().selectDuration(10_000L)
        val finished = selected.start(0L).finishIfDue(10_000L)
        val restarted = finished.start(20_000L)
        assertEquals(CountdownStatus.RUNNING, restarted.status)
        assertEquals(30_000L, restarted.deadlineWallMs)
    }

    @Test
    fun countdownLoadedFromPersistedDeadline() {
        val restored = CountdownState.running(selectedDurationMs = 60_000L, deadlineWallMs = 1_060_000L)
        assertEquals(CountdownStatus.RUNNING, restored.status)
        assertEquals(60_000L, restored.remainingMsAt(1_000_000L))
        assertEquals(0L, restored.remainingMsAt(1_100_000L))
    }

    // --- Input helpers ---

    @Test
    fun parseDurationFromText() {
        assertEquals(330_000L, parseDuration("5", "30"))
        assertEquals(0L, parseDuration("", ""))
        assertEquals(60_000L, parseDuration("1a", "x"))
    }

    @Test
    fun splitDurationIntoMinutesAndSeconds() {
        assertEquals(5L to 30L, splitDuration(330_000L))
        assertEquals(0L to 0L, splitDuration(0L))
        assertEquals(90L to 0L, splitDuration(90 * MINUTE_MS))
    }

    @Test
    fun presetMinutes() {
        assertEquals(listOf(1, 3, 5, 10, 15, 30), PRESET_MINUTES)
    }
}
