package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.fajr.CityPreset
import com.example.fajr.DEFAULT_CITY_PRESETS
import com.example.qibla.CompassAccuracy
import com.example.qibla.QiblaCompassReading
import com.example.qibla.QiblaMath
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    reading: QiblaCompassReading,
    cityName: String,
    isArabic: Boolean,
    onDetectLocation: () -> Unit,
    onSelectCity: (CityPreset) -> Unit
) {
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }

    // One-shot haptic tick when entering Qibla alignment (±5°)
    val haptic = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(reading.isAligned) {
        if (reading.isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = reading.isAligned
    }

    val localizedCityName = remember(cityName, isArabic) {
        if (!isArabic) cityName
        else DEFAULT_CITY_PRESETS.firstOrNull { it.nameEn == cityName }?.nameAr ?: cityName
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    QiblaDialCanvas(
                        reading = reading,
                        isArabic = isArabic,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .aspectRatio(1f)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QiblaTopHeader(
                        cityName = localizedCityName,
                        accuracy = reading.accuracy,
                        onOpenCityPicker = { showCitySheet = true },
                        onDetectLocation = onDetectLocation,
                        onOpenCalibration = { showCalibrationDialog = true }
                    )
                    QiblaGuidanceBanner(reading = reading)
                    if (!reading.sensorAvailable) {
                        SensorUnavailableCard()
                    }
                    QiblaMetricsRow(reading = reading, isArabic = isArabic)
                    QiblaFooterHint(reading = reading)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                QiblaTopHeader(
                    cityName = localizedCityName,
                    accuracy = reading.accuracy,
                    onOpenCityPicker = { showCitySheet = true },
                    onDetectLocation = onDetectLocation,
                    onOpenCalibration = { showCalibrationDialog = true }
                )

                QiblaGuidanceBanner(reading = reading)

                if (!reading.sensorAvailable) {
                    SensorUnavailableCard()
                }

                QiblaDialCanvas(
                    reading = reading,
                    isArabic = isArabic,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 340.dp)
                        .aspectRatio(1f)
                )

                QiblaMetricsRow(reading = reading, isArabic = isArabic)

                QiblaFooterHint(reading = reading)

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showCalibrationDialog) {
        AlertDialog(
            onDismissRequest = { showCalibrationDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.qibla_calibrate_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.qibla_calibrate_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showCalibrationDialog = false },
                    modifier = Modifier.testTag("close_calibration_dialog_button")
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (showCitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.qibla_choose_city),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(380.dp)
                ) {
                    items(DEFAULT_CITY_PRESETS, key = { it.id }) { preset ->
                        val selected = preset.nameEn == cityName
                        Card(
                            onClick = {
                                onSelectCity(preset)
                                showCitySheet = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qibla_city_${preset.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) preset.nameAr else preset.nameEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    val bearing = QiblaMath.formatDegreeInt(
                                        QiblaMath.calculateQiblaBearing(preset.latitude, preset.longitude)
                                    )
                                    Text(
                                        text = "$bearing° ${QiblaMath.cardinalDirection(bearing.toFloat(), isArabic)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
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

@Composable
private fun QiblaTopHeader(
    cityName: String,
    accuracy: CompassAccuracy,
    onOpenCityPicker: () -> Unit,
    onDetectLocation: () -> Unit,
    onOpenCalibration: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = stringResource(R.string.qibla_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDetectLocation,
                    modifier = Modifier.testTag("qibla_detect_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = stringResource(R.string.qibla_detect_gps),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onOpenCalibration,
                    modifier = Modifier.testTag("qibla_calibrate_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = stringResource(R.string.qibla_calibrate_title),
                        tint = when (accuracy) {
                            CompassAccuracy.HIGH -> MaterialTheme.colorScheme.secondary
                            CompassAccuracy.LOW -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenCityPicker,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .testTag("qibla_city_chip")
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationCity,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = cityName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            val accuracyLabel = when (accuracy) {
                CompassAccuracy.HIGH -> stringResource(R.string.qibla_accuracy_high)
                CompassAccuracy.MEDIUM -> stringResource(R.string.qibla_accuracy_medium)
                CompassAccuracy.LOW -> stringResource(R.string.qibla_accuracy_low)
                CompassAccuracy.UNAVAILABLE -> stringResource(R.string.qibla_no_sensor_title)
            }
            val accuracyBg = when (accuracy) {
                CompassAccuracy.HIGH -> MaterialTheme.colorScheme.secondaryContainer
                CompassAccuracy.LOW -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val accuracyFg = when (accuracy) {
                CompassAccuracy.HIGH -> MaterialTheme.colorScheme.onSecondaryContainer
                CompassAccuracy.LOW -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                onClick = onOpenCalibration,
                shape = RoundedCornerShape(14.dp),
                color = accuracyBg,
                modifier = Modifier.testTag("qibla_accuracy_badge")
            ) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = accuracyLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accuracyFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QiblaGuidanceBanner(reading: QiblaCompassReading) {
    val isAligned = reading.isAligned
    val delta = reading.relativeDeltaDegrees
    val absDelta = abs(delta).roundToInt()

    val containerColor by animateColorAsState(
        targetValue = when {
            !reading.sensorAvailable -> MaterialTheme.colorScheme.surfaceContainerHigh
            isAligned -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "qibla_banner_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "qibla_banner_border"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_guidance_banner"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isAligned) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (!reading.sensorAvailable) {
                val bearingInt = QiblaMath.formatDegreeInt(reading.qiblaBearingDegrees)
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${stringResource(R.string.qibla_bearing_label)}: $bearingInt°",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else if (isAligned) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.qibla_facing),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            } else {
                val turnRight = delta >= 0f
                Icon(
                    imageVector = if (turnRight) Icons.AutoMirrored.Filled.RotateRight else Icons.AutoMirrored.Filled.RotateLeft,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (turnRight) {
                        stringResource(R.string.qibla_turn_right, absDelta)
                    } else {
                        stringResource(R.string.qibla_turn_left, absDelta)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun QiblaDialCanvas(
    reading: QiblaCompassReading,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    // Accumulate continuous unwrapped rotation angle so crossing 359° <-> 0° never whips backwards
    val targetDialDeg = if (reading.sensorAvailable) -reading.azimuthDegrees else 0f
    var continuousDialDeg by remember { mutableFloatStateOf(targetDialDeg) }
    LaunchedEffect(targetDialDeg) {
        val delta = QiblaMath.shortestAngleDelta(
            QiblaMath.normalizeDegrees(continuousDialDeg),
            QiblaMath.normalizeDegrees(targetDialDeg)
        )
        continuousDialDeg += delta
    }
    val animatedDialDeg by animateFloatAsState(
        targetValue = continuousDialDeg,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "qibla_dial_rotation"
    )

    val qiblaPointerDeg = animatedDialDeg + reading.qiblaBearingDegrees
    val isAligned = reading.isAligned

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val errorColor = MaterialTheme.colorScheme.error

    val glowAlpha by animateFloatAsState(
        targetValue = if (isAligned) 0.34f else 0.12f,
        label = "qibla_glow_alpha"
    )
    val textMeasurer = rememberTextMeasurer()
    val cardinalStyle = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = onSurface
    )
    val northStyle = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        color = errorColor
    )
    val compassDesc = stringResource(R.string.qibla_compass_desc)

    val bearingInt = QiblaMath.formatDegreeInt(reading.qiblaBearingDegrees)
    val bearingCardinal = QiblaMath.cardinalDirection(reading.qiblaBearingDegrees, isArabic)

    Box(
        modifier = modifier
            .semantics { contentDescription = compassDesc }
            .testTag("qibla_compass_dial"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val center = Offset(cx, cy)
            val outerRadius = minOf(w, h) * 0.46f
            val dialRadius = outerRadius * 0.86f
            val innerRingRadius = dialRadius * 0.64f

            // Ambient radial glow behind the astrolabe ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isAligned) primaryColor else secondaryColor).copy(alpha = glowAlpha),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerRadius * 1.18f
                ),
                radius = outerRadius * 1.18f,
                center = center
            )

            // Outer bezel disc
            drawCircle(
                color = surfaceLow,
                radius = outerRadius,
                center = center
            )
            drawCircle(
                color = if (isAligned) primaryColor else outlineVariant.copy(alpha = 0.65f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = if (isAligned) 3.5.dp.toPx() else 1.5.dp.toPx())
            )

            // Fixed top phone-heading lubber indicator at 12 o'clock
            val lubberY = cy - outerRadius
            val lubberPath = Path().apply {
                moveTo(cx, lubberY - 7.dp.toPx())
                lineTo(cx - 7.dp.toPx(), lubberY + 5.dp.toPx())
                lineTo(cx + 7.dp.toPx(), lubberY + 5.dp.toPx())
                close()
            }
            drawPath(
                path = lubberPath,
                color = if (isAligned) primaryColor else onSurface
            )

            // Rotating compass rose (aligned to True North)
            rotate(degrees = animatedDialDeg, pivot = center) {
                // Subtle inner geometric astrolabe octagon ring
                drawCircle(
                    color = surfaceHigh.copy(alpha = 0.7f),
                    radius = innerRingRadius,
                    center = center
                )
                drawCircle(
                    color = outlineVariant.copy(alpha = 0.45f),
                    radius = innerRingRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // 8-point subtle Islamic star lines inside center ring
                val starOuter = innerRingRadius * 0.92f
                for (k in 0 until 8) {
                    val angleRad = Math.toRadians(k * 45.0)
                    val end = Offset(
                        x = cx + (starOuter * sin(angleRad)).toFloat(),
                        y = cy - (starOuter * cos(angleRad)).toFloat()
                    )
                    drawLine(
                        color = outlineVariant.copy(alpha = 0.22f),
                        start = center,
                        end = end,
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // 72 degree ticks around the dial (every 5°)
                for (deg in 0 until 360 step 5) {
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 30 == 0
                    val tickLen = when {
                        isCardinal -> 12.dp.toPx()
                        isMajor -> 8.dp.toPx()
                        else -> 4.dp.toPx()
                    }
                    val strokeW = when {
                        isCardinal -> 2.5.dp.toPx()
                        isMajor -> 1.6.dp.toPx()
                        else -> 1.dp.toPx()
                    }
                    val tickColor = when {
                        deg == 0 -> errorColor
                        isCardinal -> onSurface
                        isMajor -> onSurfaceVariant
                        else -> outlineVariant
                    }
                    val rad = Math.toRadians(deg.toDouble())
                    val rOuter = outerRadius - 6.dp.toPx()
                    val rInner = rOuter - tickLen
                    drawLine(
                        color = tickColor,
                        start = Offset(cx + (rInner * sin(rad)).toFloat(), cy - (rInner * cos(rad)).toFloat()),
                        end = Offset(cx + (rOuter * sin(rad)).toFloat(), cy - (rOuter * cos(rad)).toFloat()),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                // Cardinal labels (N, E, S, W / ش, ق, ج, غ)
                val labels = if (isArabic) listOf("ش", "ق", "ج", "غ") else listOf("N", "E", "S", "W")
                val labelRadius = outerRadius - 29.dp.toPx()
                labels.forEachIndexed { idx, label ->
                    val deg = idx * 90.0
                    val rad = Math.toRadians(deg)
                    val lx = cx + (labelRadius * sin(rad)).toFloat()
                    val ly = cy - (labelRadius * cos(rad)).toFloat()
                    val measured = textMeasurer.measure(
                        text = label,
                        style = if (idx == 0) northStyle else cardinalStyle
                    )
                    rotate(degrees = -animatedDialDeg, pivot = Offset(lx, ly)) {
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = lx - measured.size.width / 2f,
                                y = ly - measured.size.height / 2f
                            )
                        )
                    }
                }
            }

            // Rotating Qibla ray, needle, and Kaaba emblem pointing straight to Makkah
            rotate(degrees = qiblaPointerDeg, pivot = center) {
                val kaabaCenterY = cy - outerRadius + 16.dp.toPx()

                // Dashed directional guide beam from center toward the Kaaba
                drawLine(
                    color = primaryColor.copy(alpha = if (isAligned) 0.9f else 0.55f),
                    start = Offset(cx, cy - innerRingRadius * 0.52f),
                    end = Offset(cx, kaabaCenterY + 18.dp.toPx()),
                    strokeWidth = if (isAligned) 3.dp.toPx() else 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                // Golden/primary spearhead pointer right below the Kaaba emblem
                val arrowTipY = kaabaCenterY + 14.dp.toPx()
                val arrowPath = Path().apply {
                    moveTo(cx, arrowTipY)
                    lineTo(cx - 8.dp.toPx(), arrowTipY + 16.dp.toPx())
                    lineTo(cx, arrowTipY + 11.dp.toPx())
                    lineTo(cx + 8.dp.toPx(), arrowTipY + 16.dp.toPx())
                    close()
                }
                drawPath(path = arrowPath, color = primaryColor)

                // Distinctive Kaaba badge on the compass rim
                val badgeRadius = 15.dp.toPx()
                drawCircle(
                    color = if (isAligned) primaryColor else tertiaryColor,
                    radius = badgeRadius,
                    center = Offset(cx, kaabaCenterY)
                )
                val cubeSize = 15.dp.toPx()
                val cubeTopLeft = Offset(cx - cubeSize / 2f, kaabaCenterY - cubeSize / 2f)
                // Black Kaaba cube
                drawRoundRect(
                    color = Color(0xFF141414),
                    topLeft = cubeTopLeft,
                    size = Size(cubeSize, cubeSize),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                )
                // Gold Kiswah band across upper third of Kaaba
                drawRect(
                    color = Color(0xFFE9C46A),
                    topLeft = Offset(cubeTopLeft.x + 1.dp.toPx(), cubeTopLeft.y + cubeSize * 0.25f),
                    size = Size(cubeSize - 2.dp.toPx(), 2.4.dp.toPx())
                )
            }
        }

        // Crisp center medallion showing Qibla bearing & alignment state
        Surface(
            shape = CircleShape,
            color = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 2.dp,
                color = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            tonalElevation = 4.dp,
            modifier = Modifier.size(92.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$bearingInt°",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isAligned) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = bearingCardinal,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isAligned) {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }
    }
}

@Composable
private fun QiblaMetricsRow(
    reading: QiblaCompassReading,
    isArabic: Boolean
) {
    val bearingInt = QiblaMath.formatDegreeInt(reading.qiblaBearingDegrees)
    val headingInt = QiblaMath.formatDegreeInt(reading.azimuthDegrees)
    val distanceFormatted = remember(reading.distanceKm, isArabic) {
        val locale = if (isArabic) Locale("ar") else Locale.US
        NumberFormat.getIntegerInstance(locale).format(reading.distanceKm.roundToInt())
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QiblaMetricCard(
            label = stringResource(R.string.qibla_bearing_label),
            value = "$bearingInt° ${QiblaMath.cardinalDirection(reading.qiblaBearingDegrees, isArabic)}",
            modifier = Modifier.weight(1f)
        )
        QiblaMetricCard(
            label = stringResource(R.string.qibla_heading_label),
            value = if (reading.sensorAvailable) {
                "$headingInt° ${QiblaMath.cardinalDirection(reading.azimuthDegrees, isArabic)}"
            } else {
                "—"
            },
            modifier = Modifier.weight(1f)
        )
        QiblaMetricCard(
            label = stringResource(R.string.qibla_distance_label),
            value = stringResource(R.string.qibla_km_format, distanceFormatted),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QiblaMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SensorUnavailableCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qibla_no_sensor_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.SensorsOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.qibla_no_sensor_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = stringResource(R.string.qibla_no_sensor_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun QiblaFooterHint(reading: QiblaCompassReading) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${stringResource(R.string.qibla_flat_hint)} • ${stringResource(R.string.qibla_true_north_note)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
