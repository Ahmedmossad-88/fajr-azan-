package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import com.example.data.AlarmItem
import com.example.fajr.FajrCalcMethod

object AlarmScheduler {
    private const val TAG = "AlarmScheduler"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_SNOOZE_REMAINING = "extra_snooze_remaining"

    fun scheduleOrCancel(
        context: Context,
        alarm: AlarmItem,
        latitude: Double,
        longitude: Double,
        method: FajrCalcMethod
    ) {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return
        }
        val triggerAtMillis = alarm.resolveNextTriggerMillis(latitude, longitude, method)
        scheduleExact(context, alarm.id, triggerAtMillis, isSnooze = false, snoozeRemaining = alarm.snoozeLimit)
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: String,
        snoozeMinutes: Int,
        snoozeRemaining: Int
    ) {
        val triggerAtMillis = System.currentTimeMillis() + snoozeMinutes.coerceIn(1, 30) * 60_000L
        scheduleExact(context, alarmId, triggerAtMillis, isSnooze = true, snoozeRemaining = snoozeRemaining)
    }

    private fun scheduleExact(
        context: Context,
        alarmId: String,
        triggerAtMillis: Long,
        isSnooze: Boolean,
        snoozeRemaining: Int
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_TRIGGER_ALARM"
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
            putExtra(EXTRA_SNOOZE_REMAINING, snoozeRemaining)
        }
        val reqCode = (alarmId + if (isSnooze) "_snz" else "").hashCode()
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = Intent(context, MainActivity::class.java)
        val showPi = PendingIntent.getActivity(
            context,
            reqCode + 1,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                Log.w(TAG, "Exact alarm permission missing; scheduled inexact alarm for $alarmId")
            } else {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPi)
                am.setAlarmClock(clockInfo, pi)
                Log.d(TAG, "Scheduled alarm clock $alarmId at $triggerAtMillis")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException scheduling alarm $alarmId", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun cancel(context: Context, alarmId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(false, true).forEach { isSnooze ->
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = "com.example.ACTION_TRIGGER_ALARM"
            }
            val reqCode = (alarmId + if (isSnooze) "_snz" else "").hashCode()
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }
}
