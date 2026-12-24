package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LanguagePref
import com.example.data.ThemeModePref
import com.example.fajr.CityPreset
import com.example.fajr.DEFAULT_CITY_PRESETS
import com.example.fajr.FajrCalcMethod
import com.example.ui.MainUiState
import com.example.util.ReliabilityStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsSettingsScreen(
    state: MainUiState,
    reliability: ReliabilityStatus,
    isSignedIn: Boolean,
    userEmail: String?,
    isArabic: Boolean,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onSetTheme: (ThemeModePref) -> Unit,
    onSetLanguage: (LanguagePref) -> Unit,
    onSelectCity: (CityPreset) -> Unit,
    onSelectMethod: (FajrCalcMethod) -> Unit,
    onDetectLocation: () -> Unit,
    onAddPhrase: (String, String, String) -> Unit,
    onDeletePhrase: (String) -> Unit,
    onOpenReliability: () -> Unit
) {
    var newPhrase by remember { mutableStateOf("") }
    var newPhraseLang by remember { mutableStateOf(if (isArabic) "AR" else "EN") }
    var showCityPicker by remember { mutableStateOf(false) }

    val avgDismissSec = remember(state.wakeLogs) {
        if (state.wakeLogs.isEmpty()) 0
        else state.wakeLogs.map { it.dismissDurationSeconds }.average().toInt()
    }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = stringResource(R.string.insights_streak_label),
                    value = "${state.prefs.currentStreak} ${stringResource(R.string.insights_days_suffix)}",
                    icon = Icons.Filled.LocalFireDepartment,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = stringResource(R.string.insights_best_streak),
                    value = "${state.prefs.bestStreak}",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = stringResource(R.string.insights_avg_dismiss),
                    value = "${avgDismissSec}s",
                    icon = Icons.Filled.Timer,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = stringResource(R.string.insights_total_wakes),
                    value = "${state.wakeLogs.size}",
                    icon = Icons.Filled.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Account / Guest Mode Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Filled.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSignedIn) stringResource(R.string.signed_in_as) else stringResource(R.string.guest_mode_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isSignedIn) userEmail.orEmpty() else stringResource(R.string.guest_mode_banner_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    if (isSignedIn) {
                        OutlinedButton(
                            onClick = onSignOutClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_sign_out))
                        }
                    } else {
                        Button(
                            onClick = onSignInClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_sign_in_button")
                        ) {
                            Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sign in")
                        }
                    }
                }
            }
        }

        // Reliability Shortcut
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenReliability)
                    .testTag("settings_reliability_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (reliability.allCriticalReady) {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (reliability.allCriticalReady) Icons.Filled.Shield else Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (reliability.allCriticalReady) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onErrorContainer
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reliability_check_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (reliability.allCriticalReady) stringResource(R.string.status_granted) else stringResource(R.string.reliability_check_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Appearance & Language
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.settings_theme_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeModePref.SYSTEM to R.string.theme_system,
                            ThemeModePref.LIGHT to R.string.theme_light,
                            ThemeModePref.DARK to R.string.theme_dark
                        ).forEach { (pref, labelRes) ->
                            FilterChip(
                                selected = state.prefs.themeMode == pref,
                                onClick = { onSetTheme(pref) },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("theme_chip_${pref.name}")
                            )
                        }
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.settings_language_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            LanguagePref.SYSTEM to R.string.lang_system,
                            LanguagePref.EN to R.string.lang_english,
                            LanguagePref.AR to R.string.lang_arabic
                        ).forEach { (pref, labelRes) ->
                            FilterChip(
                                selected = state.prefs.language == pref,
                                onClick = { onSetLanguage(pref) },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("lang_chip_${pref.name}")
                            )
                        }
                    }
                }
            }
        }

        // Fajr Location & Calculation Method
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.settings_fajr_location), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "${state.prefs.cityName} • Fajr %02d:%02d • Sunrise %02d:%02d".format(
                            state.dawnTimes.fajrHour,
                            state.dawnTimes.fajrMinute,
                            state.dawnTimes.sunriseHour,
                            state.dawnTimes.sunriseMinute
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDetectLocation,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detect_location_button")
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.settings_detect_location),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { showCityPicker = !showCityPicker },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("toggle_city_presets_button")
                        ) {
                            Text(if (showCityPicker) stringResource(R.string.action_close) else "Cities")
                        }
                    }

                    if (showCityPicker) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DEFAULT_CITY_PRESETS.forEach { preset ->
                                Surface(
                                    onClick = {
                                        onSelectCity(preset)
                                        showCityPicker = false
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (state.prefs.cityName == preset.nameEn) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isArabic) preset.nameAr else preset.nameEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FajrCalcMethod.entries.forEach { method ->
                            FilterChip(
                                selected = state.prefs.calcMethod == method,
                                onClick = { onSelectMethod(method) },
                                label = { Text(if (isArabic) method.labelAr else method.labelEn) }
                            )
                        }
                    }
                }
            }
        }

        // Custom Typing Phrases
        item {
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
                        stringResource(R.string.settings_phrases_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newPhrase,
                            onValueChange = { newPhrase = it },
                            placeholder = { Text(stringResource(R.string.settings_phrases_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_phrase_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                if (newPhrase.isNotBlank()) {
                                    onAddPhrase(newPhrase.trim(), newPhraseLang, "FAJR")
                                    newPhrase = ""
                                }
                            },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("add_phrase_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add phrase")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = newPhraseLang == "EN", onClick = { newPhraseLang = "EN" }, label = { Text("EN") })
                        FilterChip(selected = newPhraseLang == "AR", onClick = { newPhraseLang = "AR" }, label = { Text("AR") })
                    }
                    state.phrases.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.text, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${p.language} • ${p.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeletePhrase(p.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.action_delete))
                            }
                        }
                    }
                }
            }
        }

        // Recent Wake Logs
        if (state.wakeLogs.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.insights_recent_logs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(state.wakeLogs.take(15), key = { it.id }) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.alarmLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${log.missionsSummary} • ${dateFmt.format(Date(log.completedAtMillis))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (log.usedEmergencyEscape) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (log.usedEmergencyEscape) "Emergency" else "${log.dismissDurationSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = if (log.usedEmergencyEscape) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
