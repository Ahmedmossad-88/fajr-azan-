package com.example.alarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Snooze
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AlarmItem
import com.example.data.FajrAlarmRepository
import com.example.data.FajrDatabase
import com.example.data.LanguagePref
import com.example.data.ThemeModePref
import com.example.missions.MissionRunnerScreen
import com.example.ui.theme.FajrAlarmTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RingingAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: ""
        val snoozeRemaining = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_REMAINING, 0)
        val startedAtMs = System.currentTimeMillis()
        val repo = FajrAlarmRepository(applicationContext)

        setContent {
            var alarm by remember { mutableStateOf<AlarmItem?>(null) }
            var phrases by remember { mutableStateOf<List<String>>(emptyList()) }
            var startedMission by remember { mutableStateOf(false) }
            var isArabic by remember { mutableStateOf(Locale.getDefault().language == "ar") }
            var darkTheme by remember { mutableStateOf(true) }
            var wallpaperPath by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(alarmId) {
                val prefs = repo.prefs.getSnapshot()
                isArabic = when (prefs.language) {
                    LanguagePref.AR -> true
                    LanguagePref.EN -> false
                    LanguagePref.SYSTEM -> Locale.getDefault().language == "ar"
                }
                darkTheme = when (prefs.themeMode) {
                    ThemeModePref.DARK -> true
                    ThemeModePref.LIGHT -> false
                    ThemeModePref.SYSTEM -> true
                }
                val loaded = if (alarmId.isNotBlank()) {
                    FajrDatabase.getInstance(applicationContext).fajrDao().getAlarmById(alarmId)?.toDomain()
                } else null
                alarm = loaded
                wallpaperPath = loaded?.wallpaperPath ?: prefs.activeWallpaperPath
                phrases = repo.getTypingPhrases(isArabic)
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                FajrAlarmTheme(darkTheme = darkTheme, isArabic = isArabic) {
                    Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        if (startedMission) {
                            MissionRunnerScreen(
                                missions = alarm?.missions.orEmpty(),
                                typingPhrases = phrases,
                                emergencyShutdownMinutes = alarm?.emergencyShutdownMinutes ?: 5,
                                barcodeValue = alarm?.barcodeValue.orEmpty(),
                                isPreview = false,
                                onAllComplete = { usedEscape ->
                                    val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
                                    val active = alarm
                                    lifecycleScope.launch {
                                        repo.recordWakeCompletion(
                                            alarmLabel = active?.label ?: "Fajr Alarm",
                                            scheduledTimeLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
                                            dismissDurationSeconds = elapsedSec,
                                            snoozeCount = (active?.snoozeLimit ?: 0) - snoozeRemaining,
                                            missionsSummary = active?.missions?.joinToString(", ") { it.type.name } ?: "MATH",
                                            usedEmergencyEscape = usedEscape
                                        )
                                        if (active != null && active.repeatDays.isNotEmpty()) {
                                            val p = repo.prefs.getSnapshot()
                                            AlarmScheduler.scheduleOrCancel(applicationContext, active, p.latitude, p.longitude, p.calcMethod)
                                        }
                                        AlarmRingingService.stop(applicationContext)
                                        finish()
                                    }
                                }
                            )
                        } else {
                            RingingHeroView(
                                alarmLabel = alarm?.label?.ifBlank { getString(R.string.app_name) } ?: getString(R.string.app_name),
                                snoozeRemaining = snoozeRemaining,
                                wallpaperPath = wallpaperPath,
                                onStartMission = { startedMission = true },
                                onSnooze = {
                                    if (alarm != null && snoozeRemaining > 0) {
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
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            tick++
            delay(1000L)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val localFile = wallpaperPath?.let { File(it) }?.takeIf { it.exists() }
        if (localFile != null) {
            AsyncImage(
                model = localFile,
                contentDescription = "Alarm Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(R.drawable.dawn_horizon_art_1798117746387),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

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
                    Icon(Icons.Default.AlarmOn, contentDescription = null, modifier = Modifier.size(22.dp))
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
                        Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ringing_snooze, snoozeRemaining))
                    }
                }
            }
        }
    }
}
