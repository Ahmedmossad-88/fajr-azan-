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
    const val EXTRA_IS_WAKE_UP_CHECK = "extra_is_wake_up_check"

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
        } catch (e: Exception) {
            Log.e(TAG, "Exception scheduling alarm $alarmId", e)
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } catch (fallbackErr: Exception) {
                Log.e(TAG, "Fallback inexact scheduling also failed for $alarmId", fallbackErr)
            }
        }
    }

    fun scheduleImmediateRelock(
        context: Context,
        alarmId: String,
        snoozeRemaining: Int,
        delayMillis: Long = 1500L
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_TRIGGER_ALARM"
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SNOOZE, false)
            putExtra(EXTRA_SNOOZE_REMAINING, snoozeRemaining)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            RELOCK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = Intent(context, RingingAlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_SNOOZE_REMAINING, snoozeRemaining)
        }
        val showPi = PendingIntent.getActivity(
            context,
            RELOCK_REQUEST_CODE + 1,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + delayMillis
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException scheduling relock for $alarmId", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelRelock(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_TRIGGER_ALARM"
        }
        val pi = PendingIntent.getBroadcast(
            context,
            RELOCK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleWakeUpCheck(
        context: Context,
        alarmId: String,
        delayMinutes: Int
    ) {
        val mins = delayMinutes.coerceIn(1, 15)
        val triggerAt = System.currentTimeMillis() + mins * 60_000L
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_TRIGGER_ALARM"
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SNOOZE, false)
            putExtra(EXTRA_SNOOZE_REMAINING, 0)
            putExtra(EXTRA_IS_WAKE_UP_CHECK, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            WAKE_CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = Intent(context, RingingAlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_WAKE_UP_CHECK, true)
        }
        val showPi = PendingIntent.getActivity(
            context,
            WAKE_CHECK_REQUEST_CODE + 1,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
            }
            Log.d(TAG, "Scheduled Wake-Up Check for $alarmId in $mins min")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException scheduling Wake-Up Check", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelWakeUpCheck(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = "com.example.ACTION_TRIGGER_ALARM"
        }
        val pi = PendingIntent.getBroadcast(
            context,
            WAKE_CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private const val RELOCK_REQUEST_CODE = 99401
    private const val WAKE_CHECK_REQUEST_CODE = 99405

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
