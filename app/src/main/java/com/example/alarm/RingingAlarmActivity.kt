package com.example.alarm

import android.app.KeyguardManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.R
import com.example.audio.AlarmAudioPlayer
import com.example.data.AlarmItem
import com.example.data.CustomThemeConfig
import com.example.data.FajrAlarmRepository
import com.example.data.FajrDatabase
import com.example.data.LanguagePref
import com.example.data.ThemeModePref
import com.example.missions.MissionRunnerScreen
import com.example.quran.AdhkarRepository
import com.example.quran.DailyQuranRepository
import com.example.ui.theme.AppIcons
import com.example.ui.theme.FajrAlarmTheme
import com.example.ui.theme.LocalHeroPalette
import com.example.util.LocalizedActivityContextWrapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class RingingAlarmActivity : ComponentActivity() {

    private val currentAlarmIdState = mutableStateOf("")
    private val snoozeRemainingState = mutableIntStateOf(0)
    private val isWakeUpCheckState = mutableStateOf(false)
    @Volatile
    private var allowExit: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWindow()

        applyIntentExtras(intent)
        val startedAtMs = System.currentTimeMillis()
        val repo = FajrAlarmRepository(applicationContext)

        setContent {
            val alarmId = currentAlarmIdState.value
            val snoozeRemaining = snoozeRemainingState.intValue
            val isWakeUpCheck = isWakeUpCheckState.value

            var alarm by remember { mutableStateOf<AlarmItem?>(null) }
            var phrases by remember { mutableStateOf<List<String>>(emptyList()) }
            var startedMission by remember { mutableStateOf(false) }
            var showMorningBriefing by remember { mutableStateOf(false) }
            var completedStreak by remember { mutableIntStateOf(1) }
            var completedBestStreak by remember { mutableIntStateOf(1) }
            var completedSeconds by remember { mutableIntStateOf(0) }
            var languagePref by remember { mutableStateOf(LanguagePref.SYSTEM) }
            var customTheme by remember { mutableStateOf(CustomThemeConfig()) }
            var darkTheme by remember { mutableStateOf(true) }
            var wallpaperPath by remember { mutableStateOf<String?>(null) }

            // Block Back button / swipe-back while alarm is active
            BackHandler(enabled = !allowExit) {
                // Intentionally blocked: user must complete wake-up mission, snooze, or timed emergency shutdown
            }

            LaunchedEffect(alarmId) {
                val (prefs, loaded, loadedPhrases) = withContext(Dispatchers.IO) {
                    val p = repo.prefs.getSnapshot()
                    val ar = p.language.isArabicEffective()
                    val loadedAlarm = if (alarmId.isNotBlank()) {
                        FajrDatabase.getInstance(applicationContext).fajrDao().getAlarmById(alarmId)?.toDomain()
                    } else null
                    val ph = repo.getTypingPhrases(ar)
                    Triple(p, loadedAlarm, ph)
                }
                languagePref = prefs.language
                customTheme = prefs.customTheme
                darkTheme = when (prefs.themeMode) {
                    ThemeModePref.DARK -> true
                    ThemeModePref.LIGHT -> false
                    ThemeModePref.SYSTEM -> true
                }
                alarm = loaded
                wallpaperPath = loaded?.wallpaperPath ?: prefs.activeWallpaperPath
                phrases = loadedPhrases
            }

            val baseContext = LocalContext.current
            val resolvedLocale = remember(languagePref) { languagePref.resolveLocale() }
            val localizedConfig = remember(baseContext, resolvedLocale) {
                Configuration(baseContext.resources.configuration).apply {
                    setLocale(resolvedLocale)
                    setLayoutDirection(resolvedLocale)
                }
            }
            val localizedContext = remember(baseContext, localizedConfig) {
                LocalizedActivityContextWrapper(baseContext, localizedConfig)
            }
            val isArabic = languagePref.isArabicEffective()
            val isRtl = languagePref.isRtlEffective()
            val usesArabicFont = languagePref.usesArabicScriptFont()

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalResources provides localizedContext.resources,
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                FajrAlarmTheme(
                    darkTheme = darkTheme,
                    isArabic = usesArabicFont,
                    customTheme = customTheme
                ) {
                    Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        fun completeAlarmDismissal(usedEscape: Boolean) {
                            allowExit = true
                            val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
                            completedSeconds = elapsedSec
                            val active = alarm
                            AlarmRingingService.stop(applicationContext)
                            lifecycleScope.launch {
                                val updatedPrefs = withContext(Dispatchers.IO) {
                                    repo.recordWakeCompletion(
                                        alarmLabel = active?.label ?: "Fajr Alarm",
                                        scheduledTimeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
                                        dismissDurationSeconds = elapsedSec,
                                        snoozeCount = (active?.snoozeLimit ?: 0) - snoozeRemaining,
                                        missionsSummary = active?.missions?.takeIf { it.isNotEmpty() }
                                            ?.joinToString(", ") { it.type.name } ?: "DIRECT",
                                        usedEmergencyEscape = usedEscape
                                    )
                                    if (active != null) {
                                        if (active.repeatDays.isNotEmpty()) {
                                            val p = repo.prefs.getSnapshot()
                                            AlarmScheduler.scheduleOrCancel(applicationContext, active, p.latitude, p.longitude, p.calcMethod)
                                        } else {
                                            repo.toggleAlarm(active, false)
                                        }
                                        if (active.wakeUpCheckMinutes > 0 && !usedEscape) {
                                            AlarmScheduler.scheduleWakeUpCheck(
                                                applicationContext,
                                                active.id,
                                                active.wakeUpCheckMinutes
                                            )
                                        }
                                    }
                                    repo.prefs.getSnapshot()
                                }
                                completedStreak = updatedPrefs.currentStreak
                                completedBestStreak = updatedPrefs.bestStreak
                                showMorningBriefing = true
                            }
                        }

                        if (showMorningBriefing) {
                            MorningBriefingView(
                                streak = completedStreak,
                                bestStreak = completedBestStreak,
                                dismissSeconds = completedSeconds,
                                isArabic = isArabic,
                                onOpenDashboard = {
                                    val i = Intent(applicationContext, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                    startActivity(i)
                                    finish()
                                },
                                onClose = { finish() }
                            )
                        } else if (isWakeUpCheck) {
                            WakeUpCheckView(
                                alarmLabel = alarm?.label?.ifBlank { getString(R.string.app_name) } ?: getString(R.string.app_name),
                                onConfirmedAwake = {
                                    allowExit = true
                                    AlarmScheduler.cancelWakeUpCheck(applicationContext)
                                    AlarmRingingService.stop(applicationContext)
                                    finish()
                                },
                                onExpiredOverslept = {
                                    isWakeUpCheckState.value = false
                                    startedMission = false
                                    if (alarmId.isNotBlank()) {
                                        AlarmRingingService.escalateFromWakeUpCheck(applicationContext, alarmId)
                                    }
                                }
                            )
                        } else if (startedMission) {
                            MissionRunnerScreen(
                                missions = alarm?.missions.orEmpty(),
                                typingPhrases = phrases,
                                emergencyShutdownMinutes = alarm?.emergencyShutdownMinutes ?: 5,
                                barcodeValue = alarm?.barcodeValue.orEmpty(),
                                photoRefPath = alarm?.photoRefPath.orEmpty(),
                                isPreview = false,
                                onInactivityEscalation = {
                                    AlarmAudioPlayer.boostToMaxUrgency(applicationContext)
                                },
                                onAllComplete = { usedEscape -> completeAlarmDismissal(usedEscape) }
                            )
                        } else {
                            RingingHeroView(
                                alarmLabel = alarm?.label?.ifBlank { getString(R.string.app_name) } ?: getString(R.string.app_name),
                                snoozeRemaining = snoozeRemaining,
                                wallpaperPath = wallpaperPath,
                                onStartMission = {
                                    if (alarm != null && alarm!!.missions.isEmpty()) {
                                        completeAlarmDismissal(usedEscape = false)
                                    } else {
                                        startedMission = true
                                    }
                                },
                                onSnooze = {
                                    if (alarm != null && snoozeRemaining > 0) {
                                        allowExit = true
                                        AlarmScheduler.scheduleSnooze(
                                            applicationContext,
                                            alarm!!.id,
                                            alarm!!.snoozeMinutes,
                                            snoozeRemaining - 1
                                        )
                                        AlarmRingingService.stop(applicationContext)
                                        finish()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntentExtras(intent)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Prevent muting or escaping the ringing alarm with hardware Back / Volume keys
        if (!allowExit) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN,
                KeyEvent.KEYCODE_VOLUME_UP,
                KeyEvent.KEYCODE_VOLUME_MUTE,
                KeyEvent.KEYCODE_BACK -> return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // If user presses Home or Recents while alarm is unresolved, keep audio ringing and bring screen back
        if (!allowExit && AlarmRingingService.isRinging) {
            val alarmId = currentAlarmIdState.value
            val snz = snoozeRemainingState.intValue
            if (alarmId.isNotBlank()) {
                AlarmScheduler.scheduleImmediateRelock(
                    context = applicationContext,
                    alarmId = alarmId,
                    snoozeRemaining = snz,
                    delayMillis = 2000L
                )
            }
            AlarmRingingService.bringAlarmToFront(applicationContext)
        }
    }

    private fun applyIntentExtras(intent: Intent?) {
        val persisted = AlarmRingingService.getPersistedActiveState(applicationContext)
        currentAlarmIdState.value = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)?.takeIf { it.isNotBlank() }
            ?: persisted?.alarmId
            ?: ""
        snoozeRemainingState.intValue = intent?.getIntExtra(
            AlarmScheduler.EXTRA_SNOOZE_REMAINING,
            persisted?.snoozeRemaining ?: 0
        ) ?: (persisted?.snoozeRemaining ?: 0)
        isWakeUpCheckState.value = intent?.getBooleanExtra(
            AlarmScheduler.EXTRA_IS_WAKE_UP_CHECK,
            persisted?.isWakeUpCheck ?: false
        ) ?: (persisted?.isWakeUpCheck ?: false)
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(KeyguardManager::class.java)
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun RingingHeroView(
    alarmLabel: String,
    snoozeRemaining: Int,
    wallpaperPath: String?,
    onStartMission: () -> Unit,
    onSnooze: () -> Unit
) {
    var clockText by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.US).format(Date())) }
    val wallpaperBitmap by produceState<ImageBitmap?>(initialValue = null, wallpaperPath) {
        value = withContext(Dispatchers.IO) {
            val file = wallpaperPath?.let { File(it) }?.takeIf { it.exists() }
            file?.let { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }
        }
    }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        while (true) {
            val formatted = formatter.format(Date())
            if (formatted != clockText) {
                clockText = formatted
            }
            delay(1000L)
        }
    }

    val hero = LocalHeroPalette.current
    Box(modifier = Modifier.fillMaxSize()) {
        val loadedWallpaper = wallpaperBitmap
        if (loadedWallpaper != null) {
            Image(
                bitmap = loadedWallpaper,
                contentDescription = "Alarm Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.65f)
                            )
                        )
                    )
            )
        } else {
            // Instant zero-KB GPU Islamic Dawn gradient adapting to user's custom theme
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(hero.start, hero.mid, hero.end)
                        )
                    )
                    .drawWithCache {
                        val haloCenter = Offset(size.width * 0.5f, size.height * 0.28f)
                        val r = size.minDimension * 0.46f
                        val haloBrush = Brush.radialGradient(
                            colors = listOf(hero.accent.copy(alpha = 0.24f), Color.Transparent),
                            center = haloCenter,
                            radius = r * 1.55f
                        )
                        val outerColor = hero.accent.copy(alpha = 0.16f)
                        val innerColor = hero.accent.copy(alpha = 0.09f)
                        val rayColor = hero.accent.copy(alpha = 0.10f)
                        val outerStroke = Stroke(width = 1.4.dp.toPx())
                        val innerStroke = Stroke(width = 1.dp.toPx())
                        val rayStrokeWidth = 1.dp.toPx()
                        val rays = List(8) { k ->
                            val rad = Math.toRadians(k * 45.0)
                            Offset(
                                haloCenter.x + (r * cos(rad)).toFloat(),
                                haloCenter.y + (r * sin(rad)).toFloat()
                            )
                        }
                        onDrawBehind {
                            drawCircle(brush = haloBrush, radius = r * 1.55f, center = haloCenter)
                            drawCircle(color = outerColor, radius = r, center = haloCenter, style = outerStroke)
                            drawCircle(color = innerColor, radius = r * 0.68f, center = haloCenter, style = innerStroke)
                            rays.forEach { end ->
                                drawLine(color = rayColor, start = haloCenter, end = end, strokeWidth = rayStrokeWidth)
                            }
                        }
                    }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = alarmLabel,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onStartMission,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("ringing_start_mission_button")
                ) {
                    Icon(AppIcons.AlarmOn, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.ringing_start_mission),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (snoozeRemaining > 0) {
                    OutlinedButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ringing_snooze_button")
                    ) {
                        Icon(AppIcons.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ringing_snooze, snoozeRemaining))
                    }
                }
            }
        }
    }
}

@Composable
private fun WakeUpCheckView(
    alarmLabel: String,
    onConfirmedAwake: () -> Unit,
    onExpiredOverslept: () -> Unit
) {
    val totalSeconds = 60
    var secondsLeft by remember { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        onExpiredOverslept()
    }

    val progress = (secondsLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val activeColor = if (secondsLeft <= 15) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.wake_check_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.wake_check_prompt),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = alarmLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                drawArc(color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                drawArc(color = activeColor, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false, style = stroke)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${secondsLeft}s",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = activeColor
                )
                Text(
                    text = stringResource(R.string.wake_check_subtext),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        Button(
            onClick = onConfirmedAwake,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .testTag("wake_check_confirm_awake_btn")
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.wake_check_confirm_btn),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MorningBriefingView(
    streak: Int,
    bestStreak: Int,
    dismissSeconds: Int,
    isArabic: Boolean,
    onOpenDashboard: () -> Unit,
    onClose: () -> Unit
) {
    val todayVerse = remember { DailyQuranRepository.verseAt(DailyQuranRepository.indexForToday()) }
    val morningDhikr = remember { AdhkarRepository.morningAdhkar.first() }
    var recitedDhikr by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Streak Celebration Hero Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            AppIcons.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.morning_briefing_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.morning_briefing_streak, streak, bestStreak, dismissSeconds),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Daily Quran Verse Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.daily_verse_title)} • ${todayVerse.referenceLabel(isArabic)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "﴿ ${todayVerse.arabicText} ﴾",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, lineHeight = 32.sp),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!isArabic) {
                    Text(
                        text = "“${todayVerse.englishTranslation}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Morning Dhikr Card
        Card(
            onClick = { recitedDhikr = true },
            modifier = Modifier.fillMaxWidth().testTag("morning_briefing_dhikr_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (recitedDhikr) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(
                1.dp,
                if (recitedDhikr) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (recitedDhikr) stringResource(R.string.morning_dhikr_done)
                    else stringResource(R.string.morning_dhikr_prompt),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = morningDhikr.arabicText,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = onOpenDashboard,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("morning_briefing_open_app_btn")
        ) {
            Icon(AppIcons.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.morning_briefing_open_app), style = MaterialTheme.typography.titleMedium)
        }

        OutlinedButton(
            onClick = onClose,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("morning_briefing_close_btn")
        ) {
            Text(stringResource(R.string.morning_briefing_done))
        }
    }
}
