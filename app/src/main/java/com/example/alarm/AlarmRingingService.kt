package com.example.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.audio.AlarmAudioPlayer
import com.example.audio.AlarmVoiceAnnouncer
import com.example.audio.BuiltInSounds
import com.example.data.FajrDatabase
import com.example.data.LanguagePref
import com.example.data.PreferencesStore
import com.example.data.SoundSource
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveRingingState(
    val alarmId: String,
    val snoozeRemaining: Int,
    val isWakeUpCheck: Boolean = false
)

class AlarmRingingService : Service() {

    companion object {
        const val CHANNEL_ID = "fajr_alarm_ringing_channel_v2"
        const val NOTIFICATION_ID = 4001
        const val ACTION_START_RINGING = "com.example.ACTION_START_RINGING"
        const val ACTION_STOP_RINGING = "com.example.ACTION_STOP_RINGING"
        private const val PREFS_NAME = "fajr_ringing_guard"
        private const val KEY_ACTIVE_ID = "active_alarm_id"
        private const val KEY_ACTIVE_SNOOZE = "active_snooze_remaining"
        private const val KEY_ACTIVE_WAKE_CHECK = "active_wake_check"

        private val _activeState = MutableStateFlow<ActiveRingingState?>(null)
        val activeState: StateFlow<ActiveRingingState?> = _activeState.asStateFlow()

        @Volatile
        var isRinging: Boolean = false
            private set

        @Volatile
        var isDismissedProperly: Boolean = false
            private set

        fun getPersistedActiveState(context: Context): ActiveRingingState? {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val id = sp.getString(KEY_ACTIVE_ID, null).orEmpty()
            if (id.isBlank()) return null
            val snz = sp.getInt(KEY_ACTIVE_SNOOZE, 0)
            val wakeCheck = sp.getBoolean(KEY_ACTIVE_WAKE_CHECK, false)
            return ActiveRingingState(id, snz, wakeCheck)
        }

        private fun persistActiveState(context: Context, state: ActiveRingingState?) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            sp.edit().apply {
                if (state == null) {
                    remove(KEY_ACTIVE_ID)
                    remove(KEY_ACTIVE_SNOOZE)
                    remove(KEY_ACTIVE_WAKE_CHECK)
                } else {
                    putString(KEY_ACTIVE_ID, state.alarmId)
                    putInt(KEY_ACTIVE_SNOOZE, state.snoozeRemaining)
                    putBoolean(KEY_ACTIVE_WAKE_CHECK, state.isWakeUpCheck)
                }
            }.apply()
        }

        fun buildFullScreenIntent(
            context: Context,
            alarmId: String,
            snoozeRemaining: Int,
            isWakeUpCheck: Boolean = false
        ): Intent =
            Intent(context, RingingAlarmActivity::class.java).apply {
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

        fun escalateFromWakeUpCheck(context: Context, alarmId: String) {
            val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                action = ACTION_START_RINGING
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
                putExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, 0)
                putExtra(AlarmScheduler.EXTRA_IS_WAKE_UP_CHECK, false)
            }
            androidx.core.content.ContextCompat.startForegroundService(context, serviceIntent)
        }

        fun bringAlarmToFront(context: Context) {
            val current = _activeState.value ?: getPersistedActiveState(context) ?: return
            if (isDismissedProperly) return
            try {
                context.startActivity(
                    buildFullScreenIntent(context, current.alarmId, current.snoozeRemaining, current.isWakeUpCheck)
                )
            } catch (_: Exception) {}
        }

        fun stop(context: Context) {
            isDismissedProperly = true
            isRinging = false
            _activeState.value = null
            persistActiveState(context, null)
            AlarmScheduler.cancelRelock(context.applicationContext)
            val i = Intent(context, AlarmRingingService::class.java).apply {
                action = ACTION_STOP_RINGING
            }
            try {
                context.startService(i)
            } catch (_: Exception) {
                AlarmAudioPlayer.stop()
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null
    private var volumeJob: Job? = null
    private var currentAlarmId: String = ""
    private var currentSnoozeRemaining: Int = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_RINGING) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val persisted = getPersistedActiveState(applicationContext)
        val alarmId = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)?.takeIf { it.isNotBlank() }
            ?: persisted?.alarmId
            ?: ""
        val snoozeRemaining = intent?.getIntExtra(
            AlarmScheduler.EXTRA_SNOOZE_REMAINING,
            persisted?.snoozeRemaining ?: 0
        ) ?: (persisted?.snoozeRemaining ?: 0)
        val isWakeUpCheck = intent?.getBooleanExtra(
            AlarmScheduler.EXTRA_IS_WAKE_UP_CHECK,
            persisted?.isWakeUpCheck ?: false
        ) ?: (persisted?.isWakeUpCheck ?: false)

        currentAlarmId = alarmId
        currentSnoozeRemaining = snoozeRemaining
        isDismissedProperly = false
        isRinging = true
        val active = ActiveRingingState(alarmId, snoozeRemaining, isWakeUpCheck)
        _activeState.value = active
        persistActiveState(applicationContext, active)
        AlarmScheduler.cancelRelock(applicationContext)

        createChannel()
        val fullScreenIntent = buildFullScreenIntent(this, alarmId, snoozeRemaining, isWakeUpCheck)
        val notifTitle = if (isWakeUpCheck) getString(R.string.wake_check_title) else getString(R.string.app_name)
        val notification = buildAlarmNotification(fullScreenIntent, notifTitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        acquireWakeLock()

        // Launch the full-screen alarm activity immediately on the main thread (never wait for DB I/O!)
        try {
            startActivity(fullScreenIntent)
        } catch (_: Exception) {}

        if (isWakeUpCheck) {
            // Wake-Up Check starts with gentle vibration only; if user doesn't confirm in 60s,
            // RingingAlarmActivity escalates to full ringing alarm + missions.
            volumeJob?.cancel()
            AlarmAudioPlayer.stop()
            startVibration(gentle = true)
            return START_REDELIVER_INTENT
        }

        scope.launch(Dispatchers.IO) {
            val entity = if (alarmId.isNotBlank()) {
                FajrDatabase.getInstance(applicationContext).fajrDao().getAlarmById(alarmId)
            } else null
            val prefs = PreferencesStore(applicationContext).getSnapshot()
            val isArabic = when (prefs.language) {
                LanguagePref.AR -> true
                LanguagePref.EN -> false
                LanguagePref.SYSTEM -> Locale.getDefault().language == "ar"
            }
            val source = SoundSource.safeValueOf(entity?.soundSource)
            val soundId = entity?.soundId ?: BuiltInSounds.DEFAULT_SOUND_ID
            val soundUri = entity?.soundUri ?: BuiltInSounds.DEFAULT_SOUND_URL
            val volumeRamp = entity?.volumeRamp ?: true
            val volumeLock = entity?.volumeLock ?: true
            val label = entity?.label?.takeIf { it.isNotBlank() } ?: getString(R.string.app_name)

            launch(Dispatchers.Main) {
                if (isDismissedProperly) return@launch

                // Refresh notification title with exact alarm label while preserving fullScreenIntent
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIFICATION_ID, buildAlarmNotification(fullScreenIntent, label))

                startVibration(gentle = false)
                if (volumeLock) {
                    AlarmAudioPlayer.enforceAlarmVolume(applicationContext, if (prefs.extraLoudBoost) 1.0f else 0.85f)
                }
                val startVol = if (volumeRamp) 0.30f else 1.0f
                AlarmAudioPlayer.playAlarm(
                    context = applicationContext,
                    source = source,
                    soundId = soundId,
                    uriOrUrl = soundUri,
                    initialVolume = startVol,
                    extraLoud = prefs.extraLoudBoost
                )
                if (prefs.spokenGreeting) {
                    AlarmVoiceAnnouncer.announceAlarm(applicationContext, label, isArabic)
                }
                volumeJob?.cancel()
                volumeJob = launch {
                    var currentVol = startVol
                    while (isActive && !isDismissedProperly) {
                        delay(750L)
                        if (volumeRamp && currentVol < 1.0f) {
                            currentVol = (currentVol + 0.08f).coerceAtMost(1.0f)
                            AlarmAudioPlayer.setVolume(currentVol)
                        }
                        if (volumeLock) {
                            AlarmAudioPlayer.enforceAlarmVolume(applicationContext, if (prefs.extraLoudBoost) 1.0f else 0.85f)
                        }
                    }
                }
            }
        }
        return START_REDELIVER_INTENT
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Anti-kill protection: if the user swipes the app from Recents without completing the mission,
        // immediately schedule a 1.5s exact alarm relock and re-open the alarm screen.
        if (!isDismissedProperly && currentAlarmId.isNotBlank()) {
            AlarmScheduler.scheduleImmediateRelock(
                context = applicationContext,
                alarmId = currentAlarmId,
                snoozeRemaining = currentSnoozeRemaining,
                delayMillis = 1500L
            )
            bringAlarmToFront(applicationContext)
        }
    }

    private fun buildAlarmNotification(fullScreenIntent: Intent, title: String): Notification {
        val fullScreenPi = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(getString(R.string.ringing_start_mission))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .addAction(R.mipmap.ic_launcher, getString(R.string.ringing_start_mission), fullScreenPi)
            .build()
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (wakeLock?.isHeld != true) {
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "FajrAlarm::RingingWakeLock"
            ).apply {
                acquire(15 * 60_000L)
            }
        }
    }

    private fun startVibration(gentle: Boolean = false) {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        val pattern = if (gentle) {
            longArrayOf(0, 220, 1400, 220, 2000)
        } else {
            longArrayOf(0, 500, 400, 500, 800)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun stopAlarmAndSelf() {
        isDismissedProperly = true
        isRinging = false
        _activeState.value = null
        persistActiveState(applicationContext, null)
        AlarmScheduler.cancelRelock(applicationContext)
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
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        volumeJob?.cancel()
        if (!isDismissedProperly && currentAlarmId.isNotBlank()) {
            // Service killed unexpectedly while alarm still active -> schedule immediate recovery
            AlarmScheduler.scheduleImmediateRelock(
                context = applicationContext,
                alarmId = currentAlarmId,
                snoozeRemaining = currentSnoozeRemaining,
                delayMillis = 1500L
            )
        } else {
            AlarmAudioPlayer.stop()
            try { vibrator?.cancel() } catch (_: Exception) {}
        }
        try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (_: Exception) {}
        scope.cancel()
        super.onDestroy()
    }
}
