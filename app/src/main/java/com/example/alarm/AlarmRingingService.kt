package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.audio.AlarmAudioPlayer
import com.example.data.FajrDatabase
import com.example.data.SoundSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmRingingService : Service() {

    companion object {
        const val CHANNEL_ID = "fajr_alarm_ringing_channel"
        const val NOTIFICATION_ID = 4001
        const val ACTION_START_RINGING = "com.example.ACTION_START_RINGING"
        const val ACTION_STOP_RINGING = "com.example.ACTION_STOP_RINGING"

        fun stop(context: Context) {
            val i = Intent(context, AlarmRingingService::class.java).apply {
                action = ACTION_STOP_RINGING
            }
            context.startService(i)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null
    private var volumeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_RINGING) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: ""
        val snoozeRemaining = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, 0) ?: 0

        createChannel()
        val fullScreenIntent = Intent(this, RingingAlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, snoozeRemaining)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.ringing_start_mission))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        acquireWakeLock()

        scope.launch(Dispatchers.IO) {
            val entity = if (alarmId.isNotBlank()) FajrDatabase.getInstance(applicationContext).fajrDao().getAlarmById(alarmId) else null
            val source = SoundSource.safeValueOf(entity?.soundSource)
            val soundId = entity?.soundId ?: "builtin_dawn_chime"
            val soundUri = entity?.soundUri ?: ""
            val volumeRamp = entity?.volumeRamp ?: true
            val volumeLock = entity?.volumeLock ?: true

            launch(Dispatchers.Main) {
                startVibration()
                if (volumeLock) {
                    AlarmAudioPlayer.enforceAlarmVolume(applicationContext, 0.85f)
                }
                val startVol = if (volumeRamp) 0.25f else 1.0f
                AlarmAudioPlayer.playAlarm(
                    context = applicationContext,
                    source = source,
                    soundId = soundId,
                    uriOrUrl = soundUri,
                    initialVolume = startVol
                )
                volumeJob?.cancel()
                volumeJob = launch {
                    var currentVol = startVol
                    while (isActive) {
                        delay(750L)
                        if (volumeRamp && currentVol < 1.0f) {
                            currentVol = (currentVol + 0.08f).coerceAtMost(1.0f)
                            AlarmAudioPlayer.setVolume(currentVol)
                        }
                        if (volumeLock) {
                            AlarmAudioPlayer.enforceAlarmVolume(applicationContext, 0.85f)
                        }
                    }
                }
                try {
                    startActivity(fullScreenIntent)
                } catch (_: Exception) {}
            }
        }
        return START_STICKY
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (wakeLock?.isHeld != true) {
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "FajrAlarm::RingingWakeLock"
            ).apply {
                acquire(10 * 60_000L)
            }
        }
    }

    private fun startVibration() {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        val pattern = longArrayOf(0, 500, 400, 500, 800)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun stopAlarmAndSelf() {
        volumeJob?.cancel()
        volumeJob = null
        AlarmAudioPlayer.stop()
        try {
            vibrator?.cancel()
        } catch (_: Exception) {}
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Active Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen mission alarm alerts"
                setSound(null, null)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        volumeJob?.cancel()
        AlarmAudioPlayer.stop()
        try { vibrator?.cancel() } catch (_: Exception) {}
        try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (_: Exception) {}
        scope.cancel()
        super.onDestroy()
    }
}
