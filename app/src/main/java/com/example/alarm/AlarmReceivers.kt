package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.FajrAlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: return
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
        val snoozeRemaining = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, 0)
        val isWakeUpCheck = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_WAKE_UP_CHECK, false)

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START_RINGING
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, snoozeRemaining)
            putExtra(AlarmScheduler.EXTRA_IS_WAKE_UP_CHECK, isWakeUpCheck)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Launch full-screen alarm immediately inside the privileged AlarmClock broadcast window
        try {
            val activityIntent = Intent(context, RingingAlarmActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NO_USER_ACTION
                )
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, snoozeRemaining)
                putExtra(AlarmScheduler.EXTRA_IS_WAKE_UP_CHECK, isWakeUpCheck)
            }
            context.startActivity(activityIntent)
        } catch (_: Exception) {
            // Handled by AlarmRingingService fullScreenIntent notification fallback
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (intent.action !in validActions) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                FajrAlarmRepository(context.applicationContext).rescheduleAllAlarms()
            } finally {
                pending.finish()
            }
        }
    }
}
