package com.toolbox.app.tools.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.toolbox.app.R
import com.toolbox.app.data.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "AlarmService"
private const val CHANNEL_ID = "alarm_ringing"
private const val NOTIFICATION_ID = 9001
private const val BEEP_DURATION_MS = 900
private const val BEEP_INTERVAL_MS = 1_200L

class AlarmService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timeoutJob: Job? = null
    private var toneJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentAlarmId = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_RING -> {
                val alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1L)
                if (alarmId < 0L) {
                    stopSelf()
                } else {
                    handleRing(alarmId)
                }
            }
            ACTION_DISMISS -> {
                val alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, currentAlarmId)
                if (alarmId >= 0L) handleDismiss(alarmId) else stopSelf()
            }
            ACTION_SNOOZE -> {
                val alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, currentAlarmId)
                if (alarmId >= 0L) handleSnooze(alarmId) else stopSelf()
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopRinging()
        scope.cancel()
        super.onDestroy()
    }

    private fun handleRing(alarmId: Long) {
        currentAlarmId = alarmId
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(alarmId, null), type)
        stopRinging()
        scope.launch {
            val alarms = UserPreferences.alarms(this@AlarmService).first()
            if (currentAlarmId != alarmId) return@launch
            val alarm = alarms.firstOrNull { it.id == alarmId }
            startRinging(alarm?.soundUri)
            notifySafely(buildNotification(alarmId, alarm))
            timeoutJob?.cancel()
            timeoutJob = scope.launch {
                delay(MAX_RING_MS)
                handleDismiss(alarmId)
            }
        }
    }

    private fun handleDismiss(alarmId: Long) {
        stopRinging()
        scope.launch {
            val alarms = UserPreferences.alarms(this@AlarmService).first()
            val updated = dismissAlarm(alarms, alarmId)
            if (updated != alarms) {
                UserPreferences.setAlarms(this@AlarmService, updated)
                AlarmScheduler.rescheduleAll(this@AlarmService, updated)
            }
            finishService()
        }
    }

    private fun handleSnooze(alarmId: Long) {
        stopRinging()
        scope.launch {
            val alarms = UserPreferences.alarms(this@AlarmService).first()
            val updated = snoozeAlarm(alarms, alarmId, System.currentTimeMillis())
            if (updated != alarms) {
                UserPreferences.setAlarms(this@AlarmService, updated)
                AlarmScheduler.rescheduleAll(this@AlarmService, updated)
            }
            finishService()
        }
    }

    private fun finishService() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.alarm_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.alarm_channel_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(alarmId: Long, alarm: Alarm?): Notification {
        val ringIntent = AlarmRingActivity.intent(this, alarmId)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val ringPendingIntent = PendingIntent.getActivity(this, alarmId.toInt(), ringIntent, flags)
        val title = if (alarm != null) {
            listOfNotNull(formatTime(alarm.hour, alarm.minute), alarm.label.ifBlank { null }).joinToString(" ")
        } else {
            getString(R.string.alarm_ringing_title)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(getString(R.string.alarm_ringing_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(ringPendingIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                0,
                getString(R.string.alarm_dismiss),
                PendingIntent.getService(this, alarmId.toInt() + 1_000, actionIntent(ACTION_DISMISS, alarmId), flags),
            )
            .addAction(
                0,
                getString(R.string.alarm_snooze),
                PendingIntent.getService(this, alarmId.toInt() + 2_000, actionIntent(ACTION_SNOOZE, alarmId), flags),
            )
        if (canUseFullScreenIntent()) {
            builder.setFullScreenIntent(ringPendingIntent, true)
        }
        return builder.build()
    }

    private fun canUseFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val manager = getSystemService(NotificationManager::class.java)
            return manager?.canUseFullScreenIntent() == true
        }
        return true
    }

    private fun notifySafely(notification: Notification) {
        try {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to post alarm notification", e)
        }
    }

    private fun startRinging(soundUri: String?) {
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "toolbox:alarm")?.apply {
            setReferenceCounted(false)
            acquire(MAX_RING_MS)
        }
        val uri = soundUri?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        if (!tryPlayRingtone(uri)) startToneLoop()
        startVibration()
    }

    private fun tryPlayRingtone(uri: Uri?): Boolean {
        if (uri == null) return false
        val player = MediaPlayer()
        return try {
            // USAGE_ALARM keeps the alarm sounding when the phone is in silent/vibrate mode.
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            player.setDataSource(this, uri)
            player.isLooping = true
            player.prepare()
            player.start()
            mediaPlayer = player
            true
        } catch (e: Exception) {
            Log.w(TAG, "Alarm ringtone unavailable, falling back to tone", e)
            player.release()
            false
        }
    }

    private fun startToneLoop() {
        val audioManager = getSystemService(AudioManager::class.java)
        val generator = try {
            val volume = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 100).coerceIn(1, 100)
            ToneGenerator(AudioManager.STREAM_ALARM, volume)
        } catch (e: Exception) {
            Log.w(TAG, "ToneGenerator unavailable", e)
            null
        }
        toneGenerator = generator
        toneJob = scope.launch {
            while (isActive) {
                generator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, BEEP_DURATION_MS)
                delay(BEEP_INTERVAL_MS)
            }
        }
    }

    private fun startVibration() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        this.vibrator = vibrator
        try {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 800), 0))
        } catch (e: Exception) {
            Log.w(TAG, "Vibration unavailable", e)
        }
    }

    private fun stopRinging() {
        timeoutJob?.cancel()
        timeoutJob = null
        toneJob?.cancel()
        toneJob = null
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
        vibrator?.cancel()
        vibrator = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun actionIntent(action: String, alarmId: Long): Intent =
        Intent(this, AlarmService::class.java)
            .setAction(action)
            .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)

    companion object {
        const val ACTION_RING = "com.toolbox.app.tools.alarm.ACTION_RING"
        const val ACTION_DISMISS = "com.toolbox.app.tools.alarm.ACTION_DISMISS"
        const val ACTION_SNOOZE = "com.toolbox.app.tools.alarm.ACTION_SNOOZE"

        fun ringIntent(context: Context, alarmId: Long): Intent =
            Intent(context, AlarmService::class.java)
                .setAction(ACTION_RING)
                .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)

        fun actionIntent(context: Context, action: String, alarmId: Long): Intent =
            Intent(context, AlarmService::class.java)
                .setAction(action)
                .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
    }
}
