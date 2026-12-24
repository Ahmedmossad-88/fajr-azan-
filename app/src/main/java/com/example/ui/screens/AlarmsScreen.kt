package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlarmItem
import com.example.data.AlarmMode
import com.example.data.MissionType
import com.example.fajr.DailyDawnTimes
import com.example.ui.MainUiState
import com.example.util.ReliabilityStatus
import java.util.Locale
import java.util.concurrent.TimeUnit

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
    reliability: ReliabilityStatus,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onCreateCustomAlarm: () -> Unit,
    onQuickPreset: (AlarmMode, Int, String, Int, Int) -> Unit,
    onRefreshPrayers: () -> Unit,
    onOpenReliability: () -> Unit
) {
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

    val resolvedTimes = remember(state.alarms, state.prefs.latitude, state.prefs.longitude, state.prefs.calcMethod) {
        state.alarms.associate { alarm ->
            alarm.id to alarm.formatResolvedTime(
                state.prefs.latitude,
                state.prefs.longitude,
                state.prefs.calcMethod
            )
        }
    }

    val nextAlarmMillis = remember(state.alarms, state.prefs.latitude, state.prefs.longitude, state.prefs.calcMethod) {
        state.alarms.filter { it.enabled }
            .minOfOrNull { it.resolveNextTriggerMillis(state.prefs.latitude, state.prefs.longitude, state.prefs.calcMethod) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Serene Athan & Next Prayer Hero Card
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.dawn_horizon_art_1798117746387),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF0C1829).copy(alpha = 0.72f),
                                    Color(0xFF0C1829).copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

        // Quick Alarm Presets (Normal Alarm + Prayers!)
        item(key = "presets") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onCreateCustomAlarm,
                    label = { Text(stringResource(R.string.preset_normal_custom)) },
                    leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_custom_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FIXED, 0, "Morning Alarm", 9, 0) },
                    label = { Text(stringResource(R.string.preset_normal_9am)) },
                    leadingIcon = { Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_9am_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FAJR, -45, "Tahajjud", 4, 0) },
                    label = { Text(stringResource(R.string.preset_tahajjud)) },
                    leadingIcon = { Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("preset_tahajjud_chip")
                )
                AssistChip(
                    onClick = { onQuickPreset(AlarmMode.FAJR, 0, "Fajr", 5, 0) },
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
}

private fun formatCountdown(targetMillis: Long): String {
    val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
