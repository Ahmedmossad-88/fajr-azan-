package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PrayerDayLog
import com.example.data.PrayerName
import com.example.data.PrayerStatus
import com.example.data.SunnahHabit
import com.example.ui.MainUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalHeroPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PrayerTrackerScreen(
    state: MainUiState,
    todayDateKey: String = PrayerDayLog.dateKeyFor(),
    locale: Locale,
    listState: LazyListState = rememberLazyListState(),
    onSetPrayerStatus: (String, PrayerName, PrayerStatus) -> Unit,
    onToggleSunnah: (String, SunnahHabit) -> Unit,
    onUpdateQuranWird: (String, Boolean, Int) -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val hero = LocalHeroPalette.current
    var selectedDaysAgo by remember { mutableIntStateOf(0) }

    val selectedDateKey = remember(selectedDaysAgo, todayDateKey) { PrayerDayLog.dateKeyDaysAgo(selectedDaysAgo) }
    val selectedLog = state.prayerLogFor(selectedDateKey)

    val formattedDate = remember(selectedDaysAgo, locale, todayDateKey) {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -selectedDaysAgo) }
        SimpleDateFormat("EEEE, MMM d", locale).format(cal.time)
    }

    val totalFajrLogged = remember(state.prayerLogsByDate) {
        state.prayerLogsByDate.values.count {
            it.fajrStatus == PrayerStatus.ON_TIME || it.fajrStatus == PrayerStatus.LATE
        }
    }

    val prayerTimesMap = remember(state.dawnTimes) {
        val d = state.dawnTimes
        mapOf(
            PrayerName.FAJR to String.format(Locale.US, "%02d:%02d", d.fajrHour, d.fajrMinute),
            PrayerName.DHUHR to String.format(Locale.US, "%02d:%02d", d.dhuhrHour, d.dhuhrMinute),
            PrayerName.ASR to String.format(Locale.US, "%02d:%02d", d.asrHour, d.asrMinute),
            PrayerName.MAGHRIB to String.format(Locale.US, "%02d:%02d", d.maghribHour, d.maghribMinute),
            PrayerName.ISHA to String.format(Locale.US, "%02d:%02d", d.ishaHour, d.ishaMinute)
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Summary Banner (Fajr Streak, Today Progress, Leaderboard Link)
        item(key = "tracker_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.tracker_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = hero.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.tracker_today_progress, state.todayPrayerLog.prayedCount),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            onClick = onOpenLeaderboard,
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.testTag("tracker_leaderboard_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    AppIcons.EmojiEvents,
                                    contentDescription = null,
                                    tint = hero.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.leaderboard_chip_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { state.todayPrayerLog.prayedCount / 5f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = hero.accent,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TrackerHeroStatPill(
                            label = stringResource(R.string.insights_streak_label),
                            value = "${state.prefs.currentStreak} ${stringResource(R.string.insights_days_suffix)}",
                            icon = AppIcons.LocalFireDepartment,
                            accent = hero.accent,
                            modifier = Modifier.weight(1f)
                        )
                        TrackerHeroStatPill(
                            label = stringResource(R.string.tracker_fajr_total),
                            value = "${maxOf(totalFajrLogged, state.prefs.totalFajrWakes)}",
                            icon = Icons.Filled.CheckCircle,
                            accent = hero.accent,
                            modifier = Modifier.weight(1f)
                        )
                        TrackerHeroStatPill(
                            label = stringResource(R.string.insights_best_streak),
                            value = "${state.prefs.bestStreak}",
                            icon = AppIcons.AutoAwesome,
                            accent = hero.accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Date Selector Row
        item(key = "date_nav") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (selectedDaysAgo < 29) selectedDaysAgo++ },
                        enabled = selectedDaysAgo < 29,
                        modifier = Modifier.testTag("tracker_prev_day_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedDaysAgo > 0) {
                            TextButton(
                                onClick = { selectedDaysAgo = 0 },
                                modifier = Modifier.testTag("tracker_jump_today_btn")
                            ) {
                                Text(stringResource(R.string.tracker_today_btn))
                            }
                        }
                    }
                    IconButton(
                        onClick = { if (selectedDaysAgo > 0) selectedDaysAgo-- },
                        enabled = selectedDaysAgo > 0,
                        modifier = Modifier.testTag("tracker_next_day_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }
        }

        // 5 Daily Prayers Detailed Checklist
        item(key = "five_prayers") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrayerName.entries.forEach { prayer ->
                        val status = selectedLog.statusFor(prayer)
                        PrayerStatusRow(
                            prayerName = stringResource(prayerLabelRes(prayer)),
                            timeText = prayerTimesMap[prayer].orEmpty(),
                            status = status,
                            onSelectStatus = { newStatus ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val resolved = if (status == newStatus) PrayerStatus.PENDING else newStatus
                                onSetPrayerStatus(selectedDateKey, prayer, resolved)
                            },
                            testTagPrefix = "tracker_${prayer.name.lowercase()}"
                        )
                    }
                }
            }
        }

        // Sunnah & Witr Prayers Card
        item(key = "sunnah_card") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(AppIcons.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = stringResource(R.string.tracker_sunnah_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${selectedLog.sunnahCount} / ${SunnahHabit.entries.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SunnahHabit.entries.forEach { habit ->
                            val checked = selectedLog.hasSunnah(habit)
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSunnah(selectedDateKey, habit)
                                },
                                leadingIcon = if (checked) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(stringResource(sunnahLabelRes(habit))) },
                                modifier = Modifier.testTag("sunnah_chip_${habit.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Daily Quran Wird Card
        item(key = "quran_wird") {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                AppIcons.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.tracker_wird_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.tracker_wird_pages, selectedLog.quranPagesRead),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = selectedLog.quranWirdDone,
                            onCheckedChange = { done ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val pages = if (done && selectedLog.quranPagesRead == 0) 2 else selectedLog.quranPagesRead
                                onUpdateQuranWird(selectedDateKey, done, pages)
                            },
                            modifier = Modifier.testTag("tracker_wird_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (selectedLog.quranWirdDone) stringResource(R.string.tracker_wird_done)
                            else stringResource(R.string.tracker_status_pending),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedLog.quranWirdDone) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val next = (selectedLog.quranPagesRead - 1).coerceAtLeast(0)
                                    onUpdateQuranWird(selectedDateKey, next > 0 && selectedLog.quranWirdDone, next)
                                },
                                modifier = Modifier.testTag("wird_pages_minus")
                            ) {
                                Icon(AppIcons.Remove, contentDescription = "Decrease pages")
                            }
                            Text(
                                text = "${selectedLog.quranPagesRead}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    val next = (selectedLog.quranPagesRead + 1).coerceAtMost(604)
                                    onUpdateQuranWird(selectedDateKey, true, next)
                                },
                                modifier = Modifier.testTag("wird_pages_plus")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase pages")
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Consistency Chart
        item(key = "weekly_prayer_chart") {
            WeeklyPrayerBarChartCard(
                prayerLogsByDate = state.prayerLogsByDate,
                locale = locale
            )
        }

        // 30-Day Monthly Calendar Heatmap
        item(key = "monthly_heatmap") {
            MonthlyPrayerHeatmapCard(
                prayerLogsByDate = state.prayerLogsByDate,
                selectedDaysAgo = selectedDaysAgo,
                onSelectDay = { daysAgo -> selectedDaysAgo = daysAgo }
            )
        }
    }
}

@Composable
private fun TrackerHeroStatPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PrayerStatusRow(
    prayerName: String,
    timeText: String,
    status: PrayerStatus,
    onSelectStatus: (PrayerStatus) -> Unit,
    testTagPrefix: String
) {
    val rowBg by animateColorAsState(
        targetValue = when (status) {
            PrayerStatus.ON_TIME -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            PrayerStatus.LATE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            PrayerStatus.MISSED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            PrayerStatus.PENDING -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
        },
        label = "prayer_row_bg"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prayerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusIconPill(
                    icon = Icons.Filled.Check,
                    contentDesc = stringResource(R.string.tracker_status_on_time),
                    active = status == PrayerStatus.ON_TIME,
                    activeContainer = MaterialTheme.colorScheme.primary,
                    activeContent = MaterialTheme.colorScheme.onPrimary,
                    onClick = { onSelectStatus(PrayerStatus.ON_TIME) },
                    testTag = "${testTagPrefix}_on_time"
                )
                StatusIconPill(
                    icon = AppIcons.Schedule,
                    contentDesc = stringResource(R.string.tracker_status_late),
                    active = status == PrayerStatus.LATE,
                    activeContainer = MaterialTheme.colorScheme.secondary,
                    activeContent = MaterialTheme.colorScheme.onSecondary,
                    onClick = { onSelectStatus(PrayerStatus.LATE) },
                    testTag = "${testTagPrefix}_late"
                )
                StatusIconPill(
                    icon = Icons.Filled.Close,
                    contentDesc = stringResource(R.string.tracker_status_missed),
                    active = status == PrayerStatus.MISSED,
                    activeContainer = MaterialTheme.colorScheme.error,
                    activeContent = Color.White,
                    onClick = { onSelectStatus(PrayerStatus.MISSED) },
                    testTag = "${testTagPrefix}_missed"
                )
            }
        }
    }
}

@Composable
private fun StatusIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    active: Boolean,
    activeContainer: Color,
    activeContent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) activeContainer else MaterialTheme.colorScheme.surface,
        border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) activeContent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun WeeklyPrayerBarChartCard(
    prayerLogsByDate: Map<String, PrayerDayLog>,
    locale: Locale
) {
    val stats = remember(prayerLogsByDate, locale) {
        val dayFmt = SimpleDateFormat("EEE", locale)
        (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = PrayerDayLog.dateKeyFor(cal)
            val log = prayerLogsByDate[key]
            Triple(dayFmt.format(cal.time).take(3), log?.prayedCount ?: 0, daysAgo == 0)
        }
    }
    val weeklyTotal = remember(stats) { stats.sumOf { it.second } }
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tracker_weekly_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(AppIcons.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = stringResource(R.string.tracker_weekly_chart),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "$weeklyTotal / 35",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                val slotW = size.width / stats.size
                val barW = (slotW * 0.44f).coerceAtMost(28.dp.toPx())
                val radius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                stats.forEachIndexed { idx, (_, count, isToday) ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = radius
                    )
                    if (count > 0) {
                        val h = size.height * (count / 5f).coerceIn(0.18f, 1f)
                        drawRoundRect(
                            color = if (isToday) accentColor else primaryColor,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = radius
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                stats.forEach { (label, count, isToday) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "$count/5",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (count == 5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyPrayerHeatmapCard(
    prayerLogsByDate: Map<String, PrayerDayLog>,
    selectedDaysAgo: Int,
    onSelectDay: (Int) -> Unit
) {
    val cells = remember(prayerLogsByDate) {
        (29 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = PrayerDayLog.dateKeyFor(cal)
            val log = prayerLogsByDate[key]
            Triple(daysAgo, cal.get(Calendar.DAY_OF_MONTH), log)
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tracker_monthly_heatmap_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(AppIcons.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.tracker_monthly_heatmap),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            cells.chunked(6).forEach { rowCells ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowCells.forEach { (daysAgo, dayOfMonth, log) ->
                        val count = log?.prayedCount ?: 0
                        val fajrDone = log?.fajrStatus == PrayerStatus.ON_TIME || log?.fajrStatus == PrayerStatus.LATE
                        val isSelected = daysAgo == selectedDaysAgo
                        val bgColor = when {
                            count >= 5 -> MaterialTheme.colorScheme.primary
                            count >= 3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            count >= 1 -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val textColor = when {
                            count >= 3 -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            onClick = { onSelectDay(daysAgo) },
                            shape = RoundedCornerShape(10.dp),
                            color = bgColor,
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.secondary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$dayOfMonth",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    textAlign = TextAlign.Center
                                )
                                if (fajrDone) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun prayerLabelRes(prayer: PrayerName): Int = when (prayer) {
    PrayerName.FAJR -> R.string.prayer_fajr
    PrayerName.DHUHR -> R.string.prayer_dhuhr
    PrayerName.ASR -> R.string.prayer_asr
    PrayerName.MAGHRIB -> R.string.prayer_maghrib
    PrayerName.ISHA -> R.string.prayer_isha
}

private fun sunnahLabelRes(habit: SunnahHabit): Int = when (habit) {
    SunnahHabit.FAJR_SUNNAH -> R.string.sunnah_fajr
    SunnahHabit.DUHA -> R.string.sunnah_duha
    SunnahHabit.DHUHR_SUNNAH -> R.string.sunnah_dhuhr
    SunnahHabit.MAGHRIB_SUNNAH -> R.string.sunnah_maghrib
    SunnahHabit.ISHA_SUNNAH -> R.string.sunnah_isha
    SunnahHabit.WITR -> R.string.sunnah_witr
}
