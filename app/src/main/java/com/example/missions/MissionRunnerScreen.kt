package com.example.missions

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.example.R
import com.example.data.MissionConfig
import com.example.data.MissionDifficulty
import com.example.data.MissionType
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun MissionRunnerScreen(
    missions: List<MissionConfig>,
    typingPhrases: List<String>,
    emergencyShutdownMinutes: Int = 5,
    barcodeValue: String = "",
    photoRefPath: String = "",
    isPreview: Boolean = false,
    onInactivityEscalation: (() -> Unit)? = null,
    onCancelPreview: (() -> Unit)? = null,
    onAllComplete: (usedEmergencyEscape: Boolean) -> Unit
) {
    val activeMissions = remember(missions) {
        if (missions.isEmpty()) listOf(MissionConfig(MissionType.MATH, MissionDifficulty.EASY, 3))
        else missions
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var showEmergencyEscape by remember { mutableStateOf(false) }
    var emergencyUnlocked by remember { mutableStateOf(false) }
    var showTimedShutdownInput by remember { mutableStateOf(false) }
    val shutdownTotalSec = (emergencyShutdownMinutes.coerceIn(5, 10)) * 60
    var elapsedSec by remember { mutableIntStateOf(0) }
    val timedShutdownUnlocked = elapsedSec >= shutdownTotalSec

    // Mission Inactivity Guard: if user stops touching for 25s mid-mission, boost loud ringing!
    var idleSeconds by remember { mutableIntStateOf(0) }
    var inactivityTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(currentIndex) {
        idleSeconds = 0
        inactivityTriggered = false
    }

    LaunchedEffect(isPreview) {
        if (!isPreview) {
            while (true) {
                delay(1000L)
                if (elapsedSec < shutdownTotalSec) {
                    elapsedSec++
                }
                idleSeconds++
                if (idleSeconds >= 25 && !inactivityTriggered) {
                    inactivityTriggered = true
                    onInactivityEscalation?.invoke()
                }
            }
        }
    }

    val currentMission = activeMissions.getOrElse(currentIndex) { activeMissions.last() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        idleSeconds = 0
                        inactivityTriggered = false
                    }
                }
            }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (inactivityTriggered && !isPreview) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(bottom = 10.dp)
                    .testTag("mission_inactivity_warning")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.mission_inactivity_alert),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        // Header step indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (emergencyUnlocked) stringResource(R.string.emergency_escape_label)
                    else stringResource(R.string.mission_step_progress, currentIndex + 1, activeMissions.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (emergencyUnlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = missionTitle(currentMission.type),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (isPreview && onCancelPreview != null) {
                TextButton(
                    onClick = onCancelPreview,
                    modifier = Modifier.testTag("mission_preview_close")
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { ((currentIndex.toFloat()) / activeMissions.size.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            strokeCap = StrokeCap.Round
        )

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            contentAlignment = Alignment.Center
        ) {
            if (showTimedShutdownInput && timedShutdownUnlocked) {
                EmergencyShutdownPhraseView(
                    onShutdownConfirmed = { onAllComplete(true) },
                    onCancel = { showTimedShutdownInput = false }
                )
            } else if (emergencyUnlocked) {
                MathMissionView(
                    difficulty = MissionDifficulty.HARD,
                    totalCount = 3,
                    titleOverride = stringResource(R.string.emergency_escape_unlock_title),
                    onComplete = { onAllComplete(true) }
                )
            } else {
                val advance: () -> Unit = {
                    if (currentIndex + 1 < activeMissions.size) {
                        currentIndex++
                    } else {
                        onAllComplete(false)
                    }
                }
                when (currentMission.type) {
                    MissionType.MATH -> MathMissionView(
                        difficulty = currentMission.difficulty,
                        totalCount = currentMission.targetCount,
                        onComplete = advance
                    )
                    MissionType.SHAKE -> ShakeMissionView(
                        targetCount = currentMission.targetCount,
                        isPreview = isPreview,
                        onComplete = advance
                    )
                    MissionType.MEMORY -> MemoryMissionView(
                        difficulty = currentMission.difficulty,
                        rounds = currentMission.targetCount,
                        onComplete = advance
                    )
                    MissionType.TYPING -> TypingMissionView(
                        phrases = typingPhrases,
                        onComplete = advance
                    )
                    MissionType.SQUAT -> SquatMissionView(
                        targetCount = currentMission.targetCount,
                        isPreview = isPreview,
                        onComplete = advance
                    )
                    MissionType.WALK -> WalkMissionView(
                        targetCount = currentMission.targetCount,
                        isPreview = isPreview,
                        onComplete = advance
                    )
                    MissionType.BARCODE -> BarcodeMissionView(
                        targetBarcodeValue = barcodeValue,
                        isPreview = isPreview,
                        onDetected = { advance() }
                    )
                    MissionType.PHOTO -> PhotoMissionView(
                        referencePhotoPath = photoRefPath,
                        isPreview = isPreview,
                        onMatched = advance
                    )
                }
            }
        }

        // Timed Emergency Shut Down (5 or 10 min) + Sensor-stuck Hold Escape
        if (!isPreview && !emergencyUnlocked && !showTimedShutdownInput) {
            val remaining = (shutdownTotalSec - elapsedSec).coerceAtLeast(0)
            val remFormatted = "${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}"

            if (timedShutdownUnlocked) {
                Button(
                    onClick = { showTimedShutdownInput = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .testTag("timed_emergency_shutdown_open_btn")
                ) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.emergency_shutdown_ready))
                }
                Spacer(Modifier.height(6.dp))
            } else {
                Text(
                    text = stringResource(R.string.emergency_shutdown_countdown, remFormatted),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!showEmergencyEscape) {
                TextButton(
                    onClick = { showEmergencyEscape = true },
                    modifier = Modifier.testTag("emergency_escape_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.emergency_escape_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                EmergencyEscapeHoldBar(
                    onUnlocked = { emergencyUnlocked = true },
                    onCancel = { showEmergencyEscape = false }
                )
            }
        }
    }
}

@Composable
private fun EmergencyShutdownPhraseView(
    onShutdownConfirmed: () -> Unit,
    onCancel: () -> Unit
) {
    val phraseEn = "STOP ALARM NOW"
    val phraseAr = "أوقف المنبه الآن للطوارئ"
    val displayedPhrase = stringResource(R.string.emergency_shutdown_phrase)
    var typed by remember { mutableStateOf("") }
    val matched = typed.trim().equals(phraseEn, ignoreCase = true) ||
        typed.trim() == phraseAr ||
        typed.trim() == displayedPhrase.trim()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            Icons.Default.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = stringResource(R.string.emergency_shutdown_phrase_hint),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = displayedPhrase,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp)
            )
        }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            label = { Text(displayedPhrase) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("emergency_shutdown_phrase_input")
        )
        Button(
            onClick = { if (matched) onShutdownConfirmed() },
            enabled = matched,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("emergency_shutdown_confirm_btn")
        ) {
            Text(stringResource(R.string.emergency_shutdown_button))
        }
        TextButton(onClick = onCancel) {
            Text(stringResource(R.string.action_cancel))
        }
    }
}

@Composable
private fun EmergencyEscapeHoldBar(
    onUnlocked: () -> Unit,
    onCancel: () -> Unit
) {
    var holding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(holding) {
        if (holding) {
            val steps = 100
            for (i in 1..steps) {
                delay(100L) // 10 seconds total
                progress = i / steps.toFloat()
            }
            onUnlocked()
        } else {
            progress = 0f
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.emergency_escape_hold_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                holding = true
                                tryAwaitRelease()
                                holding = false
                            }
                        )
                    }
                    .testTag("emergency_escape_hold_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(52.dp)
                        .align(Alignment.CenterStart)
                        .background(MaterialTheme.colorScheme.error)
                )
                Text(
                    text = if (holding) "${(10 - (progress * 10)).toInt().coerceAtLeast(1)}s"
                    else stringResource(R.string.emergency_escape_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (progress > 0.5f) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer
                )
            }
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    }
}

@Composable
private fun MathMissionView(
    difficulty: MissionDifficulty,
    totalCount: Int,
    titleOverride: String? = null,
    onComplete: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val problems = remember(difficulty, totalCount) { MathProblemGenerator.generateBatch(difficulty, totalCount) }
    var idx by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var wrongFlash by remember { mutableStateOf(false) }

    val problem = problems[idx]
    val bgColor by animateColorAsState(
        targetValue = if (wrongFlash) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "math_flash"
    )

    LaunchedEffect(wrongFlash) {
        if (wrongFlash) {
            delay(320L)
            wrongFlash = false
        }
    }

    val submit: () -> Unit = {
        val guessed = input.toIntOrNull()
        if (guessed == problem.answer) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            input = ""
            if (idx + 1 >= problems.size) {
                onComplete()
            } else {
                idx++
            }
        } else {
            wrongFlash = true
            input = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = titleOverride ?: stringResource(R.string.mission_math_instruction, idx + 1, problems.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "${problem.expression} = ?",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = input.ifEmpty { "—" },
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (input.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("math_answer_display")
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Crisp 3x4 alarm keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "⌫")
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (key) {
                                        "C" -> input = ""
                                        "⌫" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                        else -> if (input.length < 6) input += key
                                    }
                                }
                                .testTag("math_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                                } else {
                                    Text(key, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = submit,
            enabled = input.isNotEmpty(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("math_submit_button")
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_done))
        }
    }
}

@Composable
private fun ShakeMissionView(
    targetCount: Int,
    isPreview: Boolean,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var count by remember { mutableIntStateOf(0) }
    var intensity by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        MotionSensorTracker.observeShakes(context).collect { pulse ->
            intensity = pulse.magnitude
            if (pulse.countDelta > 0) {
                count += pulse.countDelta
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (count >= targetCount) onComplete()
            }
        }
    }

    MotionProgressCard(
        icon = Icons.Default.PhoneAndroid,
        instruction = stringResource(R.string.mission_shake_instruction),
        current = count,
        target = targetCount,
        subtitle = if (intensity > 1.3f) "Keep going!" else "",
        isPreview = isPreview,
        onPreviewStep = {
            count++
            if (count >= targetCount) onComplete()
        }
    )
}

@Composable
private fun SquatMissionView(
    targetCount: Int,
    isPreview: Boolean,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var count by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf("DOWN") }

    LaunchedEffect(Unit) {
        MotionSensorTracker.observeSquats(context).collect { pulse ->
            if (pulse.phaseLabel.isNotBlank()) phase = pulse.phaseLabel
            if (pulse.countDelta > 0) {
                count += pulse.countDelta
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                if (count >= targetCount) onComplete()
            }
        }
    }

    MotionProgressCard(
        icon = Icons.Default.FitnessCenter,
        instruction = stringResource(R.string.mission_squat_instruction),
        current = count,
        target = targetCount,
        subtitle = if (phase == "UP") "↑ Stand up" else "↓ Squat down",
        isPreview = isPreview,
        onPreviewStep = {
            count++
            if (count >= targetCount) onComplete()
        }
    )
}

@Composable
private fun WalkMissionView(
    targetCount: Int,
    isPreview: Boolean,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var count by remember { mutableIntStateOf(0) }
    var hwSensor by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        MotionSensorTracker.observeSteps(context).collect { pulse ->
            hwSensor = pulse.usingHardwareStepSensor
            if (pulse.countDelta > 0) {
                count += pulse.countDelta
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (count >= targetCount) onComplete()
            }
        }
    }

    MotionProgressCard(
        icon = Icons.Default.DirectionsWalk,
        instruction = stringResource(R.string.mission_walk_instruction),
        current = count,
        target = targetCount,
        subtitle = if (hwSensor) "Step Counter Sensor" else "Accelerometer Mode",
        isPreview = isPreview,
        onPreviewStep = {
            count += 3
            if (count >= targetCount) onComplete()
        }
    )
}

@Composable
private fun MotionProgressCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    instruction: String,
    current: Int,
    target: Int,
    subtitle: String,
    isPreview: Boolean,
    onPreviewStep: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (current.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        label = "motion_progress"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 14.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 14.dp,
                color = MaterialTheme.colorScheme.primary,
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$current / $target",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = instruction,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        if (isPreview) {
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onPreviewStep, modifier = Modifier.testTag("mission_preview_simulate_btn")) {
                Text("Simulate Rep (Preview Only)")
            }
        }
    }
}

@Composable
private fun MemoryMissionView(
    difficulty: MissionDifficulty,
    rounds: Int,
    onComplete: () -> Unit
) {
    val gridSize = if (difficulty == MissionDifficulty.HARD) 4 else 3
    val totalTiles = gridSize * gridSize
    var round by remember { mutableIntStateOf(0) }
    var showingPattern by remember { mutableStateOf(true) }
    var litTile by remember { mutableIntStateOf(-1) }
    var errorFlash by remember { mutableStateOf(false) }
    val pattern = remember { mutableStateListOf<Int>() }
    val userTaps = remember { mutableStateListOf<Int>() }
    val haptics = LocalHapticFeedback.current

    fun startRound(newRound: Int) {
        round = newRound
        userTaps.clear()
        val seqLen = (3 + newRound).coerceAtMost(8)
        pattern.clear()
        val chosen = mutableSetOf<Int>()
        while (pattern.size < seqLen) {
            val next = Random.nextInt(totalTiles)
            if (chosen.size < totalTiles && next in chosen) continue
            chosen.add(next)
            pattern.add(next)
        }
        showingPattern = true
    }

    LaunchedEffect(Unit) { startRound(0) }

    LaunchedEffect(showingPattern, round) {
        if (showingPattern && pattern.isNotEmpty()) {
            delay(500L)
            pattern.forEach { tile ->
                litTile = tile
                delay(480L)
                litTile = -1
                delay(200L)
            }
            showingPattern = false
        }
    }

    LaunchedEffect(errorFlash) {
        if (errorFlash) {
            delay(380L)
            errorFlash = false
            showingPattern = true
            userTaps.clear()
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (showingPattern) stringResource(R.string.mission_memory_watch)
            else stringResource(R.string.mission_memory_repeat),
            style = MaterialTheme.typography.titleMedium,
            color = if (errorFlash) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Round ${round + 1} / $rounds",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(max = 320.dp)) {
            for (r in 0 until gridSize) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until gridSize) {
                        val idx = r * gridSize + c
                        val isLit = idx == litTile
                        val isDone = idx in userTaps
                        val tileColor by animateColorAsState(
                            targetValue = when {
                                errorFlash -> MaterialTheme.colorScheme.errorContainer
                                isLit -> MaterialTheme.colorScheme.primary
                                isDone -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            label = "tile_$idx"
                        )
                        Surface(
                            color = tileColor,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clickable(enabled = !showingPattern && !errorFlash) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val expected = pattern.getOrNull(userTaps.size)
                                    if (expected == idx) {
                                        userTaps.add(idx)
                                        if (userTaps.size == pattern.size) {
                                            if (round + 1 >= rounds) onComplete()
                                            else startRound(round + 1)
                                        }
                                    } else {
                                        errorFlash = true
                                    }
                                }
                                .testTag("memory_tile_$idx")
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingMissionView(
    phrases: List<String>,
    onComplete: () -> Unit
) {
    val targetPhrase = remember(phrases) {
        phrases.ifEmpty { listOf("Prayer is better than sleep") }.random()
    }
    var typed by remember { mutableStateOf("") }
    val matched = typed.trim().equals(targetPhrase.trim(), ignoreCase = false)

    LaunchedEffect(matched) {
        if (matched) {
            delay(250L)
            onComplete()
        }
    }

    val highlighted = buildAnnotatedString {
        targetPhrase.forEachIndexed { index, ch ->
            val userCh = typed.getOrNull(index)
            val color = when {
                userCh == null -> MaterialTheme.colorScheme.onSurfaceVariant
                userCh == ch -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.error
            }
            withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold)) {
                append(ch)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.mission_typing_instruction),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(16.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = highlighted,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            label = { Text(stringResource(R.string.mission_typing_instruction)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("typing_mission_input"),
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { if (matched) onComplete() },
            enabled = matched,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("typing_mission_submit")
        ) {
            Text(stringResource(R.string.ringing_dismiss_unlocked))
        }
    }
}

@Composable
fun missionTitle(type: MissionType): String = when (type) {
    MissionType.MATH -> stringResource(R.string.mission_math)
    MissionType.SHAKE -> stringResource(R.string.mission_shake)
    MissionType.MEMORY -> stringResource(R.string.mission_memory)
    MissionType.TYPING -> stringResource(R.string.mission_typing)
    MissionType.SQUAT -> stringResource(R.string.mission_squat)
    MissionType.WALK -> stringResource(R.string.mission_walk)
    MissionType.BARCODE -> stringResource(R.string.mission_barcode)
    MissionType.PHOTO -> stringResource(R.string.mission_photo)
}
