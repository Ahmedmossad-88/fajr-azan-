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
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.DailyVerseUiState
import com.example.ui.MainUiState
import com.example.ui.theme.IslamicHeroDeepEmerald
import com.example.ui.theme.IslamicHeroMidEmerald
import com.example.ui.theme.IslamicHeroNightTeal
import com.example.ui.theme.IslamicMakkahGold
import com.example.util.ReliabilityStatus
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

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
    dailyVerse: DailyVerseUiState,
    reliability: ReliabilityStatus,
    isDarkTheme: Boolean,
    isArabic: Boolean,
    listState: LazyListState = rememberLazyListState(),
    onToggleTheme: () -> Unit,
    onToggleVersePlay: () -> Unit,
    onNextVerse: () -> Unit,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onCreateCustomAlarm: () -> Unit,
    onQuickPreset: (AlarmMode, Int, String, Int, Int) -> Unit,
    onQuickNap: (Int, String, MissionType?) -> Unit,
    onRefreshPrayers: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    var showQuickNapSheet by remember { mutableStateOf(false) }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Ultra-fast GPU Islamic Emerald & Makkah Gold Hero Card (zero bitmap decode cost!)
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                IslamicHeroDeepEmerald,
                                IslamicHeroMidEmerald,
                                IslamicHeroNightTeal
                            )
                        )
                    )
                    .drawBehind {
                        // Subtle golden Islamic geometric halo & crescent accent
                        val haloCenter = Offset(size.width * 0.86f, size.height * 0.22f)
                        val r = size.minDimension * 0.42f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(IslamicMakkahGold.copy(alpha = 0.22f), Color.Transparent),
                                center = haloCenter,
                                radius = r * 1.45f
                            ),
                            radius = r * 1.45f,
                            center = haloCenter
                        )
                        drawCircle(
                            color = IslamicMakkahGold.copy(alpha = 0.14f),
                            radius = r,
                            center = haloCenter,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                        drawCircle(
                            color = IslamicMakkahGold.copy(alpha = 0.08f),
                            radius = r * 0.68f,
                            center = haloCenter,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        for (k in 0 until 8) {
                            val rad = Math.toRadians(k * 45.0)
                            drawLine(
                                color = IslamicMakkahGold.copy(alpha = 0.10f),
                                start = haloCenter,
                                end = Offset(
                                    haloCenter.x + (r * cos(rad)).toFloat(),
                                    haloCenter.y + (r * sin(rad)).toFloat()
                                ),
                                strokeWidth = 1.dp.toPx()
                            )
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
                                color = Color(0xFFFFE4A8)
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
                                    color = Color.White.copy(alpha = 0.82f)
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
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("quick_theme_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = stringResource(R.string.toggle_theme_desc),
                                    tint = Color(0xFFFFE4A8)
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
                                color = if (isNext) Color(0xFFF5B041).copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.10f),
                                border = if (isNext) BorderStroke(1.dp, Color(0xFFF5B041)) else null,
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
                                        color = if (isNext) Color(0xFFFFE4A8) else Color.White.copy(alpha = 0.78f),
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
                            Icons.Default.WarningAmber,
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
                        Icons.Default.Shield,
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

        // Quick Companion & Alarm Presets (Adhkar, Leaderboard, Quick Nap, Prayers)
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
                    onClick = onOpenAdhkar,
                    label = { Text(stringResource(R.string.adhkar_chip_label)) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.AutoAwesome,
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
                            Icons.Default.EmojiEvents,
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
                    leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.testTag("preset_quick_nap_chip")
                )
                AssistChip(
                    onClick = onCreateCustomAlarm,
                    label = { Text(stringResource(R.string.preset_normal_custom)) },
                    leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_custom_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FIXED, 0, morningPresetLabel, 9, 0) },
                    label = { Text(morningPresetLabel) },
                    leadingIcon = { Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_9am_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FAJR, -45, tahajjudPresetLabel, 4, 0) },
                    label = { Text(tahajjudPresetLabel) },
                    leadingIcon = { Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_tahajjud_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FAJR, 0, fajrPresetLabel, 5, 0) },
                    label = { Text(stringResource(R.string.preset_fajr)) },
                    leadingIcon = { Icon(Icons.Default.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                                    Icons.Default.Alarm,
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
            items(state.alarms, key = { it.id }) { alarm ->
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
                Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
                Icon(Icons.Default.Alarm, contentDescription = null)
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
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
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
                        imageVector = Icons.Filled.SkipNext,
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
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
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
                                imageVector = if (dailyVerse.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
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
                            Icons.AutoMirrored.Filled.VolumeUp,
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
                                    Icons.Default.VerifiedUser,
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
                        Icons.Default.MusicNote,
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
    MissionType.MATH -> Icons.Default.Calculate
    MissionType.SHAKE -> Icons.Default.PhoneAndroid
    MissionType.MEMORY -> Icons.Default.GridView
    MissionType.TYPING -> Icons.Default.Keyboard
    MissionType.SQUAT -> Icons.Default.FitnessCenter
    MissionType.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
    MissionType.BARCODE -> Icons.Default.QrCodeScanner
    MissionType.PHOTO -> Icons.Default.PhotoCamera
}

private fun formatCountdown(targetMillis: Long): String {
    val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
