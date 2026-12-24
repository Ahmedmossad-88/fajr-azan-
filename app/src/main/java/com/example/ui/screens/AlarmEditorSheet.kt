package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlarmItem
import com.example.data.AlarmMode
import com.example.data.MissionConfig
import com.example.data.MissionDifficulty
import com.example.data.MissionType
import com.example.missions.PhotoReferenceCaptureDialog
import com.example.missions.PhotoSimilarityMatcher
import com.example.missions.missionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    initialAlarm: AlarmItem?,
    activeSoundTitle: String,
    activeSoundId: String,
    activeSoundSource: com.example.data.SoundSource,
    activeSoundUri: String,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit,
    onDelete: (String) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onPreviewMissions: (List<MissionConfig>, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf(initialAlarm?.label ?: "Alarm") }
    var mode by remember { mutableStateOf(initialAlarm?.mode ?: AlarmMode.FIXED) }
    var offsetMinutes by remember { mutableIntStateOf(initialAlarm?.offsetMinutes ?: 0) }
    val timePickerState = rememberTimePickerState(
        initialHour = initialAlarm?.hour ?: 9,
        initialMinute = initialAlarm?.minute ?: 0
    )
    var volumeRamp by remember { mutableStateOf(initialAlarm?.volumeRamp ?: true) }
    var volumeLock by remember { mutableStateOf(initialAlarm?.volumeLock ?: true) }
    var snoozeLimit by remember { mutableIntStateOf(initialAlarm?.snoozeLimit ?: 1) }
    var emergencyShutdownMinutes by remember { mutableIntStateOf(if (initialAlarm?.emergencyShutdownMinutes == 10) 10 else 5) }
    var wakeUpCheckMinutes by remember { mutableIntStateOf(initialAlarm?.wakeUpCheckMinutes ?: 0) }
    var barcodeValue by remember { mutableStateOf(initialAlarm?.barcodeValue.orEmpty()) }
    var photoRefPath by remember { mutableStateOf(initialAlarm?.photoRefPath.orEmpty()) }
    var showPhotoCaptureDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    PhotoSimilarityMatcher.copyUriToRefPhoto(context, uri)
                }
                if (!savedPath.isNullOrBlank()) {
                    photoRefPath = savedPath
                }
            }
        }
    }

    val photoThumb by produceState<ImageBitmap?>(initialValue = null, photoRefPath) {
        value = withContext(Dispatchers.IO) {
            if (photoRefPath.isNotBlank() && File(photoRefPath).exists()) {
                BitmapFactory.decodeFile(photoRefPath)?.asImageBitmap()
            } else null
        }
    }

    val repeatDays = remember {
        mutableStateListOf<Int>().apply {
            addAll(initialAlarm?.repeatDays ?: listOf(1, 2, 3, 4, 5, 6, 7))
        }
    }

    val selectedMissions = remember {
        mutableStateListOf<MissionConfig>().apply {
            addAll(
                initialAlarm?.missions?.ifEmpty {
                    listOf(MissionConfig(MissionType.MATH, MissionDifficulty.EASY, 3))
                } ?: listOf(MissionConfig(MissionType.MATH, MissionDifficulty.EASY, 3))
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialAlarm == null) stringResource(R.string.action_add_alarm)
                    else stringResource(R.string.action_edit),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (initialAlarm != null) {
                    IconButton(
                        onClick = { onDelete(initialAlarm.id) },
                        modifier = Modifier.testTag("editor_delete_alarm_btn")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 60) label = it },
                label = { Text(stringResource(R.string.alarm_label_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_label_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Mode Selector: Fixed Time (Normal Alarm) + All 5 Prayers + Sunrise
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlarmMode.entries.forEach { entry ->
                    FilterChip(
                        selected = mode == entry,
                        onClick = { mode = entry },
                        label = { Text(stringResource(alarmModeLabelRes(entry))) },
                        modifier = Modifier.testTag("editor_mode_${entry.name.lowercase()}")
                    )
                }
            }

            if (mode == AlarmMode.FIXED) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimePicker(state = timePickerState)
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val refName = stringResource(alarmModeLabelRes(mode))
                        Text(
                            text = when {
                                offsetMinutes < 0 -> stringResource(R.string.alarm_offset_before, -offsetMinutes, refName)
                                offsetMinutes > 0 -> stringResource(R.string.alarm_offset_after, offsetMinutes, refName)
                                else -> stringResource(R.string.alarm_offset_exact, refName)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        Slider(
                            value = offsetMinutes.toFloat(),
                            onValueChange = { offsetMinutes = (it.toInt() / 5) * 5 },
                            valueRange = -90f..60f,
                            steps = 29
                        )
                    }
                }
            }

            // Repeat Days
            val dayLabels = listOf(
                1 to R.string.day_mon,
                2 to R.string.day_tue,
                3 to R.string.day_wed,
                4 to R.string.day_thu,
                5 to R.string.day_fri,
                6 to R.string.day_sat,
                7 to R.string.day_sun
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                dayLabels.forEach { (dayNum, strRes) ->
                    val selected = dayNum in repeatDays
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable {
                                if (selected) repeatDays.remove(dayNum) else repeatDays.add(dayNum)
                            }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(strRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Sound Picker row
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSoundPicker() }
                    .testTag("editor_sound_row")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.nav_sounds), style = MaterialTheme.typography.titleSmall)
                    Text(activeSoundTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }

            // All 6 Missions Multi-Stacker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.missions_section_title), style = MaterialTheme.typography.titleSmall)
                    TextButton(
                        onClick = { onPreviewMissions(selectedMissions.toList(), photoRefPath) },
                        modifier = Modifier.testTag("editor_preview_mission_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.test_mission_action))
                    }
                }

                MissionType.entries.forEach { mType ->
                    val existing = selectedMissions.firstOrNull { it.type == mType }
                    val isChecked = existing != null
                    Surface(
                        color = if (isChecked) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isChecked) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(missionIcon(mType), contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(missionTitle(mType), style = MaterialTheme.typography.titleSmall)
                                }
                                Switch(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            selectedMissions.add(MissionConfig(mType, MissionDifficulty.MEDIUM))
                                        } else if (selectedMissions.size > 1) {
                                            selectedMissions.removeAll { it.type == mType }
                                        }
                                    },
                                    modifier = Modifier.testTag("editor_mission_toggle_${mType.name.lowercase()}")
                                )
                            }
                            if (existing != null && mType == MissionType.BARCODE) {
                                OutlinedTextField(
                                    value = barcodeValue,
                                    onValueChange = { if (it.length <= 180) barcodeValue = it },
                                    label = { Text(stringResource(R.string.barcode_target_hint)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .testTag("editor_barcode_input")
                                )
                            } else if (existing != null && mType == MissionType.PHOTO) {
                                Column(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val thumb = photoThumb
                                    if (thumb != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Image(
                                                bitmap = thumb,
                                                contentDescription = stringResource(R.string.mission_photo_target_label),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Text(
                                                text = stringResource(R.string.mission_photo_saved_badge),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { showPhotoCaptureDialog = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("editor_photo_capture_btn")
                                        ) {
                                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.mission_photo_take_target), maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("editor_photo_gallery_btn")
                                        ) {
                                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.mission_photo_pick_gallery))
                                        }
                                    }
                                }
                            } else if (existing != null && mType != MissionType.TYPING) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 6.dp)
                                ) {
                                    MissionDifficulty.entries.forEach { diff ->
                                        val diffLabel = when (diff) {
                                            MissionDifficulty.EASY -> stringResource(R.string.difficulty_easy)
                                            MissionDifficulty.MEDIUM -> stringResource(R.string.difficulty_medium)
                                            MissionDifficulty.HARD -> stringResource(R.string.difficulty_hard)
                                        }
                                        FilterChip(
                                            selected = existing.difficulty == diff,
                                            onClick = {
                                                val i = selectedMissions.indexOfFirst { it.type == mType }
                                                if (i >= 0) {
                                                    selectedMissions[i] = MissionConfig(mType, diff, MissionConfig.defaultTarget(mType, diff))
                                                }
                                            },
                                            label = { Text(diffLabel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Anti-Cheat Volume Lock, Fade-in, Snooze
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.volume_lock_label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = volumeLock, onCheckedChange = { volumeLock = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.volume_ramp_label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = volumeRamp, onCheckedChange = { volumeRamp = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.snooze_limit_label), style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (snoozeLimit > 0) snoozeLimit-- }) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease snooze")
                            }
                            Text(
                                text = if (snoozeLimit == 0) stringResource(R.string.snooze_none) else "$snoozeLimit",
                                style = MaterialTheme.typography.titleSmall
                            )
                            IconButton(onClick = { if (snoozeLimit < 5) snoozeLimit++ }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase snooze")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.emergency_shutdown_timer_label),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = emergencyShutdownMinutes == 5,
                                onClick = { emergencyShutdownMinutes = 5 },
                                label = { Text(stringResource(R.string.emergency_shutdown_5m)) },
                                modifier = Modifier.testTag("editor_shutdown_5m")
                            )
                            FilterChip(
                                selected = emergencyShutdownMinutes == 10,
                                onClick = { emergencyShutdownMinutes = 10 },
                                label = { Text(stringResource(R.string.emergency_shutdown_10m)) },
                                modifier = Modifier.testTag("editor_shutdown_10m")
                            )
                        }
                    }
                    // Alarmy-style Wake-Up Check selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.wake_check_label),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                0 to R.string.wake_check_off,
                                3 to R.string.wake_check_3m,
                                5 to R.string.wake_check_5m,
                                10 to R.string.wake_check_10m
                            ).forEach { (mins, resId) ->
                                FilterChip(
                                    selected = wakeUpCheckMinutes == mins,
                                    onClick = { wakeUpCheckMinutes = mins },
                                    label = { Text(stringResource(resId)) },
                                    modifier = Modifier.testTag("editor_wake_check_${mins}m")
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val updated = (initialAlarm ?: AlarmItem(id = "", label = label)).copy(
                            label = label.trim().ifBlank { "Fajr Alarm" },
                            mode = mode,
                            hour = timePickerState.hour,
                            minute = timePickerState.minute,
                            offsetMinutes = offsetMinutes,
                            repeatDays = repeatDays.sorted(),
                            soundSource = activeSoundSource,
                            soundId = activeSoundId,
                            soundTitle = activeSoundTitle,
                            soundUri = activeSoundUri,
                            volumeRamp = volumeRamp,
                            volumeLock = volumeLock,
                            snoozeLimit = snoozeLimit,
                            emergencyShutdownMinutes = emergencyShutdownMinutes,
                            wakeUpCheckMinutes = wakeUpCheckMinutes,
                            barcodeValue = barcodeValue.trim(),
                            photoRefPath = photoRefPath,
                            missions = selectedMissions.toList()
                        )
                        onSave(updated)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("editor_save_alarm_btn")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }

    if (showPhotoCaptureDialog) {
        PhotoReferenceCaptureDialog(
            onCaptured = { savedPath ->
                photoRefPath = savedPath
                showPhotoCaptureDialog = false
            },
            onDismiss = { showPhotoCaptureDialog = false }
        )
    }
}
