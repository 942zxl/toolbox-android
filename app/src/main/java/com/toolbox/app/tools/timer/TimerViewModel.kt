package com.toolbox.app.tools.timer

import android.app.Application
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolbox.app.data.UserPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "TimerViewModel"
private const val TICK_MS = 33L
private const val BEEP_DURATION_MS = 900
private const val BEEP_INTERVAL_MS = 1_200L

data class TimerUiState(
    val tab: TimerTab = TimerTab.STOPWATCH,
    val stopwatch: StopwatchState = StopwatchState(),
    val stopwatchElapsedMs: Long = 0L,
    val countdown: CountdownState = CountdownState(),
    val countdownRemainingMs: Long = CountdownState().remainingMs,
    val customMinutes: String = "5",
    val customSeconds: String = "0",
    val ringing: Boolean = false,
)

class TimerViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(TimerUiState())
    val state: StateFlow<TimerUiState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var beepJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = UserPreferences.timerPrefs(application).first()
            val tab = TimerTab.entries.firstOrNull { it.name == prefs.tab } ?: TimerTab.STOPWATCH
            val duration = prefs.lastDurationMs
            val (minutes, seconds) = splitDuration(duration)
            val deadline = prefs.deadlineWallMs
            val countdown = if (deadline != null) {
                CountdownState.running(duration, deadline)
            } else {
                CountdownState(selectedDurationMs = duration, remainingMs = duration)
            }
            _state.value = _state.value.copy(
                tab = tab,
                countdown = countdown,
                customMinutes = minutes.toString(),
                customSeconds = seconds.toString(),
            )
            tick()
            while (isActive) {
                delay(TICK_MS)
                tick()
            }
        }
    }

    private fun tick() {
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val current = _state.value
        val nextCountdown = current.countdown.finishIfDue(nowWall)
        val justFinished = current.countdown.status == CountdownStatus.RUNNING &&
            nextCountdown.status == CountdownStatus.FINISHED
        val next = current.copy(
            stopwatchElapsedMs = current.stopwatch.elapsedMs(nowElapsed),
            countdown = nextCountdown,
            countdownRemainingMs = nextCountdown.remainingMsAt(nowWall),
        )
        if (next != current) _state.value = next
        if (justFinished) {
            viewModelScope.launch { UserPreferences.setTimerDeadline(getApplication(), null) }
            startRinging()
        }
    }

    fun onSelectTab(tab: TimerTab) {
        if (_state.value.tab == tab) return
        _state.value = _state.value.copy(tab = tab)
        viewModelScope.launch { UserPreferences.setTimerTab(getApplication(), tab) }
    }

    fun onToggleStopwatch() {
        val now = SystemClock.elapsedRealtime()
        val current = _state.value
        val stopwatch = if (current.stopwatch.running) {
            current.stopwatch.pause(now)
        } else {
            current.stopwatch.start(now)
        }
        _state.value = current.copy(
            stopwatch = stopwatch,
            stopwatchElapsedMs = stopwatch.elapsedMs(now),
        )
    }

    fun onLap() {
        val now = SystemClock.elapsedRealtime()
        val current = _state.value
        val stopwatch = current.stopwatch.lap(now)
        _state.value = current.copy(
            stopwatch = stopwatch,
            stopwatchElapsedMs = stopwatch.elapsedMs(now),
        )
    }

    fun onResetStopwatch() {
        _state.value = _state.value.copy(stopwatch = StopwatchState(), stopwatchElapsedMs = 0L)
    }

    fun onSelectPreset(minutes: Int) {
        applyDuration(minutes * MINUTE_MS)
    }

    private fun applyDuration(durationMs: Long) {
        val current = _state.value
        if (current.countdown.status == CountdownStatus.RUNNING) return
        val countdown = current.countdown.selectDuration(durationMs)
        val (minutes, seconds) = splitDuration(durationMs)
        _state.value = current.copy(
            countdown = countdown,
            countdownRemainingMs = countdown.remainingMs,
            customMinutes = minutes.toString(),
            customSeconds = seconds.toString(),
        )
        viewModelScope.launch { UserPreferences.setTimerDuration(getApplication(), durationMs) }
    }

    fun onCustomMinutesChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(4)
        _state.value = _state.value.copy(customMinutes = filtered)
        applyCustomDuration(filtered, _state.value.customSeconds)
    }

    fun onCustomSecondsChange(value: String) {
        val filtered = value.filter { it.isDigit() }.take(4)
        _state.value = _state.value.copy(customSeconds = filtered)
        applyCustomDuration(_state.value.customMinutes, filtered)
    }

    private fun applyCustomDuration(minutesText: String, secondsText: String) {
        val current = _state.value
        if (current.countdown.status == CountdownStatus.RUNNING) return
        val durationMs = parseDuration(minutesText, secondsText)
        val countdown = current.countdown.selectDuration(durationMs)
        _state.value = _state.value.copy(
            countdown = countdown,
            countdownRemainingMs = countdown.remainingMs,
        )
        if (durationMs > 0L) {
            viewModelScope.launch { UserPreferences.setTimerDuration(getApplication(), durationMs) }
        }
    }

    fun onToggleCountdown() {
        val now = System.currentTimeMillis()
        val current = _state.value
        val wasFinished = current.countdown.status == CountdownStatus.FINISHED
        val countdown = when (current.countdown.status) {
            CountdownStatus.RUNNING -> current.countdown.pause(now)
            else -> current.countdown.start(now)
        }
        if (wasFinished && countdown.status == CountdownStatus.RUNNING) stopRinging()
        _state.value = current.copy(
            countdown = countdown,
            countdownRemainingMs = countdown.remainingMsAt(now),
        )
        if (countdown.status == CountdownStatus.RUNNING) {
            viewModelScope.launch {
                UserPreferences.setTimerDeadline(getApplication(), countdown.deadlineWallMs)
            }
        } else {
            viewModelScope.launch { UserPreferences.setTimerDeadline(getApplication(), null) }
            if (countdown.status == CountdownStatus.FINISHED) startRinging()
        }
    }

    fun onResetCountdown() {
        stopRinging()
        val current = _state.value
        val countdown = current.countdown.reset()
        _state.value = current.copy(
            countdown = countdown,
            countdownRemainingMs = countdown.remainingMs,
        )
        viewModelScope.launch { UserPreferences.setTimerDeadline(getApplication(), null) }
    }

    fun onAddMinute() {
        val now = System.currentTimeMillis()
        val current = _state.value
        val countdown = current.countdown.addOneMinute()
        if (countdown == current.countdown) return
        _state.value = current.copy(
            countdown = countdown,
            countdownRemainingMs = countdown.remainingMsAt(now),
        )
        if (countdown.status == CountdownStatus.RUNNING) {
            viewModelScope.launch {
                UserPreferences.setTimerDeadline(getApplication(), countdown.deadlineWallMs)
            }
        }
    }

    fun onStopRinging() {
        stopRinging()
    }

    private fun startRinging() {
        if (_state.value.ringing) return
        _state.value = _state.value.copy(ringing = true)
        val context = getApplication<Application>()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (uri != null) {
            val player = MediaPlayer()
            try {
                // USAGE_ALARM keeps the alarm sounding when the phone is in silent/vibrate mode.
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                player.setDataSource(context, uri)
                player.isLooping = true
                player.prepare()
                player.start()
                mediaPlayer = player
                return
            } catch (e: Exception) {
                Log.w(TAG, "Alarm ringtone unavailable, falling back to tone", e)
                player.release()
            }
        }
        startToneLoop()
    }

    private fun startToneLoop() {
        val audioManager = getApplication<Application>().getSystemService(AudioManager::class.java)
        val generator = try {
            val volume = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 100).coerceIn(1, 100)
            ToneGenerator(AudioManager.STREAM_ALARM, volume)
        } catch (e: Exception) {
            Log.w(TAG, "ToneGenerator unavailable", e)
            null
        }
        toneGenerator = generator
        beepJob = viewModelScope.launch {
            while (isActive) {
                generator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, BEEP_DURATION_MS)
                delay(BEEP_INTERVAL_MS)
            }
        }
    }

    private fun stopRinging() {
        beepJob?.cancel()
        beepJob = null
        mediaPlayer?.let { player ->
            try {
                if (player.isPlaying) player.stop()
            } catch (_: IllegalStateException) {
            }
            player.release()
        }
        mediaPlayer = null
        toneGenerator?.release()
        toneGenerator = null
        if (_state.value.ringing) _state.value = _state.value.copy(ringing = false)
    }

    override fun onCleared() {
        stopRinging()
        super.onCleared()
    }
}
