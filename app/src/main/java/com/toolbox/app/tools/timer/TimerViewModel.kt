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
private const val DEFAULT_DURATION_MS = 5 * MINUTE_MS

data class TimerUiState(
    val tab: TimerTab = TimerTab.STOPWATCH,
    val stopwatch: StopwatchState = StopwatchState(),
    val stopwatchElapsedMs: Long = 0L,
    val timers: List<CountdownTimer> = emptyList(),
    val remainingByTimerId: Map<Long, Long> = emptyMap(),
    val defaultDurationMs: Long = DEFAULT_DURATION_MS,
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
            _state.value = _state.value.copy(
                tab = tab,
                timers = prefs.timers,
                defaultDurationMs = prefs.lastDurationMs,
            ).withRemaining(System.currentTimeMillis())
            UserPreferences.setTimers(application, prefs.timers)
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
        val settled = settleDueTimers(current.timers, nowWall)
        val next = current.copy(
            stopwatchElapsedMs = current.stopwatch.elapsedMs(nowElapsed),
            timers = settled.timers,
        ).withRemaining(nowWall)
        if (next != current) _state.value = next
        if (settled.finishedAny) {
            viewModelScope.launch { UserPreferences.setTimers(getApplication(), settled.timers) }
            startRinging()
        }
    }

    private fun TimerUiState.withRemaining(nowWallMs: Long): TimerUiState = copy(
        remainingByTimerId = timers.associate { it.id to it.state.remainingMsAt(nowWallMs) },
    )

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

    fun onAddTimer(durationMs: Long, label: String) {
        if (durationMs <= 0L) return
        val now = System.currentTimeMillis()
        val timers = addTimer(_state.value.timers, durationMs, label, now)
        updateTimers(timers, now)
        _state.value = _state.value.copy(defaultDurationMs = durationMs)
        viewModelScope.launch { UserPreferences.setTimerDuration(getApplication(), durationMs) }
    }

    fun onToggleTimer(id: Long) {
        val now = System.currentTimeMillis()
        val timers = toggleTimer(_state.value.timers, id, now)
        updateTimers(timers, now)
        val toggled = timers.firstOrNull { it.id == id }
        if (toggled?.state?.status == CountdownStatus.FINISHED) startRinging()
    }

    fun onResetTimer(id: Long) {
        val now = System.currentTimeMillis()
        val timers = resetTimer(_state.value.timers, id)
        updateTimers(timers, now)
        stopRingingIfNothingFinished(timers)
    }

    fun onAddMinute(id: Long) {
        val now = System.currentTimeMillis()
        val timers = addOneMinuteToTimer(_state.value.timers, id)
        if (timers != _state.value.timers) updateTimers(timers, now)
    }

    fun onDeleteTimer(id: Long) {
        val now = System.currentTimeMillis()
        val timers = deleteTimer(_state.value.timers, id)
        updateTimers(timers, now)
        stopRingingIfNothingFinished(timers)
    }

    fun onMoveTimer(fromIndex: Int, toIndex: Int) {
        val timers = moveTimer(_state.value.timers, fromIndex, toIndex)
        if (timers != _state.value.timers) updateTimers(timers)
    }

    private fun updateTimers(timers: List<CountdownTimer>, nowWallMs: Long = System.currentTimeMillis()) {
        _state.value = _state.value.copy(timers = timers).withRemaining(nowWallMs)
        viewModelScope.launch { UserPreferences.setTimers(getApplication(), timers) }
    }

    private fun stopRingingIfNothingFinished(timers: List<CountdownTimer>) {
        if (timers.none { it.state.status == CountdownStatus.FINISHED }) stopRinging()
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
