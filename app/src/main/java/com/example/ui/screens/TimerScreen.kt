package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SleepSoundCatalog
import com.example.audio.SleepTrackKind
import com.example.data.SoundEntry
import com.example.ui.SleepSoundsUiState
import com.example.ui.TimerUiState
import java.util.Locale

@Composable
fun TimerScreen(
    timer: TimerUiState,
    sleepState: SleepSoundsUiState,
    builtInSounds: List<SoundEntry>,
    isArabic: Boolean,
    onSetDuration: (Int) -> Unit,
    onSetSound: (String, String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onStopRinging: () -> Unit,
    onSelectSleepTrack: (String) -> Unit,
    onSetSleepDuration: (Int) -> Unit,
    onToggleSleepSound: () -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(if (sleepState.isPlaying) 1 else 0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth()
        ) {
            SegmentedButton(
                selected = selectedSegment == 0,
                onClick = { selectedSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("timer_segment_countdown")
            ) {
                Text(stringResource(R.string.tab_mode_timer))
            }
            SegmentedButton(
                selected = selectedSegment == 1,
                onClick = { selectedSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("timer_segment_sleep_sounds")
            ) {
                Text(stringResource(R.string.tab_mode_sleep))
            }
        }

        if (selectedSegment == 0) {
            CountdownTimerPane(
                timer = timer,
                builtInSounds = builtInSounds,
                isArabic = isArabic,
                onSetDuration = onSetDuration,
                onSetSound = onSetSound,
                onStart = onStart,
                onPause = onPause,
                onReset = onReset,
                onStopRinging = onStopRinging
            )
        } else {
            SleepSoundsPane(
                sleepState = sleepState,
                isArabic = isArabic,
                onSelectTrack = onSelectSleepTrack,
                onSetDuration = onSetSleepDuration,
                onTogglePlay = onToggleSleepSound
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun CountdownTimerPane(
    timer: TimerUiState,
    builtInSounds: List<SoundEntry>,
    isArabic: Boolean,
    onSetDuration: (Int) -> Unit,
    onSetSound: (String, String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onStopRinging: () -> Unit
) {
    val rawProgress = if (timer.totalSeconds > 0) {
        (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "timer_ring_progress"
    )

    val hours = timer.remainingSeconds / 3600
    val mins = (timer.remainingSeconds % 3600) / 60
    val secs = timer.remainingSeconds % 60
    val formatted = if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val activeColor = if (timer.isRinging) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .size(220.dp)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (timer.isRinging) {
                Text(
                    text = stringResource(R.string.timer_ringing_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = formatted,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = activeColor
            )
        }
    }

    if (!timer.isRunning && !timer.isRinging) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onSetDuration((timer.totalSeconds - 60).coerceAtLeast(10)) },
                modifier = Modifier.height(48.dp).testTag("timer_minus_1m")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("1m")
            }
            OutlinedButton(
                onClick = { onSetDuration((timer.totalSeconds + 60).coerceAtMost(24 * 3600)) },
                modifier = Modifier.height(48.dp).testTag("timer_plus_1m")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("1m")
            }
            OutlinedButton(
                onClick = { onSetDuration((timer.totalSeconds + 300).coerceAtMost(24 * 3600)) },
                modifier = Modifier.height(48.dp).testTag("timer_plus_5m")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("5m")
            }
        }
    }

    if (timer.isRinging) {
        Button(
            onClick = onStopRinging,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("timer_stop_ringing_btn")
        ) {
            Icon(Icons.Filled.Stop, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.timer_ringing_stop), style = MaterialTheme.typography.titleMedium)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("timer_reset_btn")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.timer_reset))
            }
            Button(
                onClick = { if (timer.isRunning) onPause() else onStart() },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .testTag("timer_start_pause_btn")
            ) {
                Icon(
                    imageVector = if (timer.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.width(6.dp))
                Text(if (timer.isRunning) stringResource(R.string.timer_pause) else stringResource(R.string.timer_start))
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.timer_presets_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val presets = listOf(
                180 to "3m",
                300 to "5m",
                600 to "10m",
                900 to "15m",
                1200 to "20m",
                1800 to "30m",
                2700 to "45m",
                3600 to "60m"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { (sec, label) ->
                    FilterChip(
                        selected = timer.totalSeconds == sec,
                        onClick = { onSetDuration(sec) },
                        enabled = !timer.isRunning && !timer.isRinging,
                        label = { Text(label) },
                        modifier = Modifier.testTag("timer_preset_$label")
                    )
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.timer_sound_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                builtInSounds.forEach { s ->
                    val title = if (isArabic && s.titleAr.isNotBlank()) s.titleAr else s.title
                    FilterChip(
                        selected = timer.soundId == s.id,
                        onClick = { onSetSound(s.id, s.title) },
                        label = { Text(title) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepSoundsPane(
    sleepState: SleepSoundsUiState,
    isArabic: Boolean,
    onSelectTrack: (String) -> Unit,
    onSetDuration: (Int) -> Unit,
    onTogglePlay: () -> Unit
) {
    val activeTrack = SleepSoundCatalog.findById(sleepState.selectedTrackId)
    val minsLeft = sleepState.remainingSeconds / 60
    val secsLeft = sleepState.remainingSeconds % 60
    val formattedLeft = String.format(Locale.US, "%02d:%02d", minsLeft, secsLeft)

    Text(
        text = stringResource(R.string.sleep_sounds_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )

    // Active Player Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (sleepState.isPlaying) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isArabic) activeTrack.titleAr else activeTrack.titleEn,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (sleepState.isPlaying) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = formattedLeft,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Button(
                onClick = onTogglePlay,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (sleepState.isPlaying) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sleep_sound_play_stop_btn")
            ) {
                if (sleepState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (sleepState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (sleepState.isPlaying) {
                        stringResource(R.string.sleep_stop_action)
                    } else {
                        stringResource(R.string.sleep_play_action)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    // Auto-Stop Sleep Duration Selector
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.sleep_timer_duration_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60).forEach { mins ->
                    FilterChip(
                        selected = sleepState.durationMinutes == mins,
                        onClick = { onSetDuration(mins) },
                        label = { Text("${mins}m") },
                        modifier = Modifier.testTag("sleep_duration_${mins}m")
                    )
                }
            }
        }
    }

    // Soundscape & Bedtime Quran Cards
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SleepSoundCatalog.all.forEach { track ->
            val selected = sleepState.selectedTrackId == track.id
            val isQuran = track.kind == SleepTrackKind.QURAN_AYAT_AL_KURSI ||
                track.kind == SleepTrackKind.QURAN_SURAH_AL_MULK
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTrack(track.id) }
                    .testTag("sleep_track_${track.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ),
                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = sleepTrackIcon(track.kind),
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) track.titleAr else track.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabic) track.subtitleAr else track.subtitleEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = if (isQuran) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (isQuran) stringResource(R.string.sleep_quran_badge) else stringResource(R.string.sleep_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isQuran) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun sleepTrackIcon(kind: SleepTrackKind): ImageVector = when (kind) {
    SleepTrackKind.AMBIENT_RAIN -> Icons.Filled.WaterDrop
    SleepTrackKind.AMBIENT_NIGHT_WIND -> Icons.Filled.Air
    SleepTrackKind.AMBIENT_OCEAN_WAVES -> Icons.Filled.Waves
    SleepTrackKind.AMBIENT_DAWN_HUSH -> Icons.Filled.Nightlight
    SleepTrackKind.QURAN_AYAT_AL_KURSI,
    SleepTrackKind.QURAN_SURAH_AL_MULK -> Icons.AutoMirrored.Filled.MenuBook
}
