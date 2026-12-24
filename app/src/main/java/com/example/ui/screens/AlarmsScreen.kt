package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AlarmItem
import com.example.data.AlarmMode
import com.example.data.MissionType
import com.example.data.PrayerDayLog
import com.example.data.PrayerName
import com.example.data.PrayerStatus
import com.example.ui.DailyVerseUiState
import com.example.ui.MainUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.IslamicMakkahGold
import com.example.ui.theme.LocalHeroPalette
import com.example.util.ReliabilityStatus
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

private val HOME_PRAYER_ITEMS = listOf(
    PrayerName.FAJR to R.string.prayer_fajr,
    PrayerName.DHUHR to R.string.prayer_dhuhr,
    PrayerName.ASR to R.string.prayer_asr,
    PrayerName.MAGHRIB to R.string.prayer_maghrib,
    PrayerName.ISHA to R.string.prayer_isha
)

private data class PrayerSlot(
    val mode: AlarmMode,
    val labelRes: Int,
    val hour: Int,
    val minute: Int,
    val timeMillis: Long
)

@Composable
fun AlarmsScreen(
    state: MainUiState,
    todayDateKey: String = PrayerDayLog.dateKeyFor(),
    dailyVerse: DailyVerseUiState,
    reliability: ReliabilityStatus,
    isDarkTheme: Boolean,
    isArabic: Boolean,
    listState: LazyListState = rememberLazyListState(),
    onToggleTheme: () -> Unit,
    onToggleVersePlay: () -> Unit,
    onNextVerse: () -> Unit,
    onCyclePrayerStatus: (String, PrayerName) -> Unit,
    onOpenTracker: () -> Unit,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onCreateCustomAlarm: () -> Unit,
    onQuickPreset: (AlarmMode, Int, String, Int, Int) -> Unit,
    onQuickNap: (Int, String, MissionType?) -> Unit,
    onRefreshPrayers: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    var showQuickNapSheet by remember { mutableStateOf(false) }
    val hero = LocalHeroPalette.current
    val todayPrayerLog = state.prayerLogFor(todayDateKey)

    val prayerSlots = remember(state.dawnTimes) {
        val d = state.dawnTimes
        listOf(
            PrayerSlot(AlarmMode.FAJR, R.string.prayer_fajr, d.fajrHour, d.fajrMinute, d.fajrTimeMillis),
            PrayerSlot(AlarmMode.DHUHR, R.string.prayer_dhuhr, d.dhuhrHour, d.dhuhrMinute, d.dhuhrTimeMillis),
            PrayerSlot(AlarmMode.ASR, R.string.prayer_asr, d.asrHour, d.asrMinute, d.asrTimeMillis),
            PrayerSlot(AlarmMode.MAGHRIB, R.string.prayer_maghrib, d.maghribHour, d.maghribMinute, d.maghribTimeMillis),
            PrayerSlot(AlarmMode.ISHA, R.string.prayer_isha, d.ishaHour, d.ishaMinute, d.ishaTimeMillis)
        )
    }

    val nextPrayer = remember(prayerSlots) {
        val now = System.currentTimeMillis()
        prayerSlots.firstOrNull { it.timeMillis > now } ?: prayerSlots.first()
    }

    val resolvedTimes = state.resolvedTimeByAlarmId
    val nextAlarmMillis = state.nextAlarmMillis

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dynamic GPU Islamic Hero Card adapting to Custom & Per-Page Theme
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(hero.start, hero.mid, hero.end)
                        )
                    )
                    .drawWithCache {
                        val haloCenter = Offset(size.width * 0.86f, size.height * 0.22f)
                        val r = size.minDimension * 0.42f
                        val haloBrush = Brush.radialGradient(
                            colors = listOf(hero.accent.copy(alpha = 0.24f), Color.Transparent),
                            center = haloCenter,
                            radius = r * 1.45f
                        )
                        val outerColor = hero.accent.copy(alpha = 0.16f)
                        val innerColor = hero.accent.copy(alpha = 0.09f)
                        val rayColor = hero.accent.copy(alpha = 0.11f)
                        val outerStroke = Stroke(width = 1.2.dp.toPx())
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
                            drawCircle(brush = haloBrush, radius = r * 1.45f, center = haloCenter)
                            drawCircle(color = outerColor, radius = r, center = haloCenter, style = outerStroke)
                            drawCircle(color = innerColor, radius = r * 0.68f, center = haloCenter, style = innerStroke)
                            rays.forEach { end ->
                                drawLine(color = rayColor, start = haloCenter, end = end, strokeWidth = rayStrokeWidth)
                            }
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${stringResource(R.string.next_prayer_label)}: ${stringResource(nextPrayer.labelRes)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = hero.accent
                            )
                            Text(
                                text = String.format(Locale.US, "%02d:%02d", nextPrayer.hour, nextPrayer.minute),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (nextAlarmMillis != null) {
                                Text(
                                    text = "${stringResource(R.string.next_alarm_label)}: ${formatCountdown(nextAlarmMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (state.dawnTimes.fromApi) stringResource(R.string.prayer_source_api)
                                    else stringResource(R.string.prayer_source_offline),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(
                                onClick = onRefreshPrayers,
                                modifier = Modifier.testTag("refresh_prayers_btn")
                            ) {
                                if (state.isRefreshingPrayers) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Refresh,
                                        contentDescription = "Refresh prayer times",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // All 5 Daily Prayers Strip (tap any to create an alarm for that prayer)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        prayerSlots.forEach { slot ->
                            val isNext = slot.mode == nextPrayer.mode
                            val label = stringResource(slot.labelRes)
                            Surface(
                                onClick = { onQuickPreset(slot.mode, 0, label, 5, 0) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isNext) hero.accent.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.10f),
                                border = if (isNext) BorderStroke(1.dp, hero.accent) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prayer_slot_${slot.mode.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isNext) hero.accent else Color.White.copy(alpha = 0.80f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%02d:%02d", slot.hour, slot.minute),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prominent Landing-Page Prayer Tracker Widget (1-tap daily prayer log + streak + full tracker link)
        item(key = "home_prayer_tracker") {
            HomePrayerTrackerCard(
                todayLog = todayPrayerLog,
                fajrStreak = state.prefs.currentStreak,
                onCyclePrayer = { prayer -> onCyclePrayerStatus(todayDateKey, prayer) },
                onOpenFullTracker = onOpenTracker
            )
        }

        // Daily Quran Verse Morning Widget with Audio Recitation
        item(key = "daily_quran_verse") {
            DailyQuranVerseCard(
                dailyVerse = dailyVerse,
                isArabic = isArabic,
                onTogglePlay = onToggleVersePlay,
                onNextVerse = onNextVerse
            )
        }

        // Compact Reliability Indicator
        item(key = "reliability") {
            if (!reliability.allCriticalReady) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenReliability() }
                        .testTag("reliability_warning_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            AppIcons.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.reliability_check_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.action_grant),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenReliability() }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        AppIcons.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.reliability_check_title)}: ${stringResource(R.string.status_granted)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Quick Companion & Alarm Presets (Quran & Adhkar, Leaderboard, Quick Nap, Prayers)
        item(key = "presets") {
            val morningPresetLabel = stringResource(R.string.preset_normal_9am)
            val tahajjudPresetLabel = stringResource(R.string.preset_tahajjud)
            val fajrPresetLabel = stringResource(R.string.prayer_fajr)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenQuran,
                    label = { Text(stringResource(R.string.adhkar_chip_label)) },
                    leadingIcon = {
                        Icon(
                            AppIcons.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    modifier = Modifier.testTag("dashboard_adhkar_chip")
                )
                AssistChip(
                    onClick = onOpenLeaderboard,
                    label = { Text(stringResource(R.string.leaderboard_chip_label)) },
                    leadingIcon = {
                        Icon(
                            AppIcons.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = IslamicMakkahGold
                        )
                    },
                    modifier = Modifier.testTag("dashboard_leaderboard_chip")
                )
                AssistChip(
                    onClick = { showQuickNapSheet = true },
                    label = { Text(stringResource(R.string.quick_nap_chip)) },
                    leadingIcon = { Icon(AppIcons.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.testTag("preset_quick_nap_chip")
                )
                AssistChip(
                    onClick = onCreateCustomAlarm,
                    label = { Text(stringResource(R.string.preset_normal_custom)) },
                    leadingIcon = { Icon(AppIcons.Alarm, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_custom_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FIXED, 0, morningPresetLabel, 9, 0) },
                    label = { Text(morningPresetLabel) },
                    leadingIcon = { Icon(AppIcons.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_9am_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FAJR, -45, tahajjudPresetLabel, 4, 0) },
                    label = { Text(tahajjudPresetLabel) },
                    leadingIcon = { Icon(AppIcons.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_tahajjud_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FAJR, 0, fajrPresetLabel, 5, 0) },
                    label = { Text(stringResource(R.string.preset_fajr)) },
                    leadingIcon = { Icon(AppIcons.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_fajr_chip")
                )
            }
        }

        // Alarms List or Empty State
        if (state.alarms.isEmpty()) {
            item(key = "empty") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    AppIcons.Alarm,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.empty_alarms_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.empty_alarms_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onCreateCustomAlarm,
                            modifier = Modifier.height(48.dp).testTag("empty_create_alarm_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_add_alarm))
                        }
                    }
                }
            }
        } else {
            items(state.alarms, key = { it.id }, contentType = { "alarm_card" }) { alarm ->
                AlarmCard(
                    alarm = alarm,
                    resolvedTime = resolvedTimes[alarm.id].orEmpty(),
                    onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                    onClick = { onEditAlarm(alarm) }
                )
            }
        }
    }

    if (showQuickNapSheet) {
        QuickNapBottomSheet(
            onDismiss = { showQuickNapSheet = false },
            onConfirm = { mins, label, mission ->
                onQuickNap(mins, label, mission)
                showQuickNapSheet = false
            }
        )
    }
}

@Composable
private fun HomePrayerTrackerCard(
    todayLog: PrayerDayLog,
    fajrStreak: Int,
    onCyclePrayer: (PrayerName) -> Unit,
    onOpenFullTracker: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val completedCount = todayLog.prayedCount
    val progress = (completedCount / 5f).coerceIn(0f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_prayer_tracker_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tracker_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    AppIcons.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = IslamicMakkahGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$fajrStreak",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.tracker_today_progress, completedCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    onClick = onOpenFullTracker,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("home_open_full_tracker_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.tracker_view_details),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HOME_PRAYER_ITEMS.forEach { (prayer, labelRes) ->
                    val status = todayLog.statusFor(prayer)
                    val bgColor by animateColorAsState(
                        targetValue = when (status) {
                            PrayerStatus.ON_TIME -> MaterialTheme.colorScheme.primaryContainer
                            PrayerStatus.LATE -> MaterialTheme.colorScheme.tertiaryContainer
                            PrayerStatus.MISSED -> MaterialTheme.colorScheme.errorContainer
                            PrayerStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        label = "home_prayer_bg_${prayer.name}"
                    )
                    val contentColor = when (status) {
                        PrayerStatus.ON_TIME -> MaterialTheme.colorScheme.onPrimaryContainer
                        PrayerStatus.LATE -> MaterialTheme.colorScheme.onTertiaryContainer
                        PrayerStatus.MISSED -> MaterialTheme.colorScheme.onErrorContainer
                        PrayerStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val icon = when (status) {
                        PrayerStatus.ON_TIME -> Icons.Filled.CheckCircle
                        PrayerStatus.LATE -> AppIcons.Schedule
                        PrayerStatus.MISSED -> Icons.Filled.Close
                        PrayerStatus.PENDING -> AppIcons.RadioButtonUnchecked
                    }

                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCyclePrayer(prayer)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = if (status == PrayerStatus.ON_TIME) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_prayer_pill_${prayer.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = stringResource(labelRes),
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (status != PrayerStatus.PENDING) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.tracker_tap_cycle_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickNapBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (Int, String, MissionType?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMinutes by remember { mutableIntStateOf(20) }
    var selectedMission by remember { mutableStateOf<MissionType?>(MissionType.SHAKE) }
    val defaultNapLabel = stringResource(R.string.quick_nap_default_label)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(AppIcons.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.quick_nap_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.quick_nap_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Duration pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10, 15, 20, 30, 45, 60).forEach { mins ->
                    FilterChip(
                        selected = selectedMinutes == mins,
                        onClick = { selectedMinutes = mins },
                        label = { Text("+${mins}m") },
                        modifier = Modifier.testTag("quick_nap_${mins}m")
                    )
                }
            }

            // Optional mission selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.quick_nap_mission_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedMission == null,
                        onClick = { selectedMission = null },
                        label = { Text(stringResource(R.string.quick_nap_none)) }
                    )
                    FilterChip(
                        selected = selectedMission == MissionType.SHAKE,
                        onClick = { selectedMission = MissionType.SHAKE },
                        label = { Text(stringResource(R.string.mission_shake)) }
                    )
                    FilterChip(
                        selected = selectedMission == MissionType.MATH,
                        onClick = { selectedMission = MissionType.MATH },
                        label = { Text(stringResource(R.string.mission_math)) }
                    )
                    FilterChip(
                        selected = selectedMission == MissionType.PHOTO,
                        onClick = { selectedMission = MissionType.PHOTO },
                        label = { Text(stringResource(R.string.mission_photo)) }
                    )
                }
            }

            Button(
                onClick = { onConfirm(selectedMinutes, defaultNapLabel, selectedMission) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("quick_nap_confirm_btn")
            ) {
                Icon(AppIcons.Alarm, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.quick_nap_set_action)} (+${selectedMinutes}m)",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun DailyQuranVerseCard(
    dailyVerse: DailyVerseUiState,
    isArabic: Boolean,
    onTogglePlay: () -> Unit,
    onNextVerse: () -> Unit
) {
    val verse = dailyVerse.verse
    val isActive = dailyVerse.isPlaying || dailyVerse.isLoadingAudio
    val borderColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "daily_verse_border"
    )
    val buttonContainer by animateColorAsState(
        targetValue = if (dailyVerse.isPlaying) {
            MaterialTheme.colorScheme.secondary
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "daily_verse_btn_bg"
    )
    val buttonContent = if (dailyVerse.isPlaying) {
        MaterialTheme.colorScheme.onSecondary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_quran_verse_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.daily_verse_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = verse.referenceLabel(isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onNextVerse,
                    modifier = Modifier.testTag("daily_verse_next_button")
                ) {
                    Icon(
                        imageVector = AppIcons.SkipNext,
                        contentDescription = stringResource(R.string.daily_verse_next),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Authentic Quranic Arabic text always rendered RTL with generous line height
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "﴿ ${verse.arabicText} ﴾",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("daily_verse_arabic_text")
                    )
                }
            }

            if (!isArabic) {
                Text(
                    text = "“${verse.englishTranslation}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isArabic) verse.reciterAr else verse.reciterEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    onClick = onTogglePlay,
                    shape = RoundedCornerShape(14.dp),
                    color = buttonContainer,
                    modifier = Modifier.testTag("daily_verse_play_button")
                ) {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (dailyVerse.isLoadingAudio) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = buttonContent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (dailyVerse.isPlaying) AppIcons.Stop else Icons.Filled.PlayArrow,
                                contentDescription = if (dailyVerse.isPlaying) {
                                    stringResource(R.string.daily_verse_stop)
                                } else {
                                    stringResource(R.string.daily_verse_listen)
                                },
                                tint = buttonContent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = when {
                                dailyVerse.isLoadingAudio -> stringResource(R.string.daily_verse_loading)
                                dailyVerse.isPlaying -> stringResource(R.string.daily_verse_stop)
                                else -> stringResource(R.string.daily_verse_listen)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = buttonContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmItem,
    resolvedTime: String,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.enabled) MaterialTheme.colorScheme.surfaceContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            if (alarm.enabled) MaterialTheme.colorScheme.outlineVariant
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("alarm_card_${alarm.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = alarm.label.ifBlank { stringResource(R.string.app_name) },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (alarm.mode != AlarmMode.FIXED) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                val targetName = stringResource(alarmModeLabelRes(alarm.mode))
                                val offsetText = when {
                                    alarm.offsetMinutes < 0 -> stringResource(R.string.alarm_offset_before, -alarm.offsetMinutes, targetName)
                                    alarm.offsetMinutes > 0 -> stringResource(R.string.alarm_offset_after, alarm.offsetMinutes, targetName)
                                    else -> targetName
                                }
                                Text(
                                    text = offsetText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = resolvedTime,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.enabled) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("alarm_toggle_${alarm.id}")
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    alarm.missions.forEach { m ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = missionIcon(m.type),
                                contentDescription = m.type.name,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(15.dp)
                            )
                        }
                    }
                    if (alarm.volumeLock) {
                        Icon(
                            AppIcons.VolumeUp,
                            contentDescription = "Volume locked",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (alarm.wakeUpCheckMinutes > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    AppIcons.VerifiedUser,
                                    contentDescription = stringResource(R.string.wake_check_title),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${alarm.wakeUpCheckMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        AppIcons.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = alarm.soundTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

fun alarmModeLabelRes(mode: AlarmMode): Int = when (mode) {
    AlarmMode.FIXED -> R.string.alarm_mode_fixed
    AlarmMode.FAJR -> R.string.prayer_fajr
    AlarmMode.SUNRISE -> R.string.prayer_sunrise
    AlarmMode.DHUHR -> R.string.prayer_dhuhr
    AlarmMode.ASR -> R.string.prayer_asr
    AlarmMode.MAGHRIB -> R.string.prayer_maghrib
    AlarmMode.ISHA -> R.string.prayer_isha
}

fun missionIcon(type: MissionType): ImageVector = when (type) {
    MissionType.MATH -> AppIcons.Calculate
    MissionType.SHAKE -> AppIcons.PhoneAndroid
    MissionType.MEMORY -> AppIcons.GridView
    MissionType.TYPING -> AppIcons.Keyboard
    MissionType.SQUAT -> AppIcons.FitnessCenter
    MissionType.WALK -> AppIcons.DirectionsWalk
    MissionType.BARCODE -> AppIcons.QrCodeScanner
    MissionType.PHOTO -> AppIcons.PhotoCamera
}

private fun formatCountdown(targetMillis: Long): String {
    val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
