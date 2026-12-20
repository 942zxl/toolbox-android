package com.toolbox.app.tools.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.toolbox.app.MainActivity
import java.time.ZoneId

object AlarmScheduler {
    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return manager.canScheduleExactAlarms()
    }

    fun schedule(
        context: Context,
        alarm: Alarm,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        cancel(context, alarm.id)
        val triggerAt = nextTriggerAt(alarm, nowMs, zone) ?: return
        scheduleAt(context, manager, alarm.id, triggerAt)
    }

    fun cancel(context: Context, alarmId: Long) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        manager.cancel(pendingIntent(context, alarmId))
    }

    fun rescheduleAll(context: Context, alarms: List<Alarm>) {
        alarms.forEach { alarm ->
            if (alarm.enabled) schedule(context, alarm) else cancel(context, alarm.id)
        }
    }

    private fun scheduleAt(
        context: Context,
        manager: AlarmManager,
        alarmId: Long,
        triggerAtMs: Long,
    ) {
        val pi = pendingIntent(context, alarmId)
        if (canScheduleExact(context)) {
            // Like AOSP DeskClock / Fossify Clock: user-visible alarm scheduling so OEM
            // battery/frozen-process policies still deliver it and show the alarm icon.
            val showIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMs, showIntent), pi)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        }
    }

    private fun pendingIntent(context: Context, alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_FIRE)
            .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
