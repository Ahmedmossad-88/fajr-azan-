package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioCacheManager
import com.example.data.SoundEntry
import com.example.data.SoundSource
import com.example.ui.CatalogUiState

@Composable
fun SoundsScreen(
    builtInSounds: List<SoundEntry>,
    catalogState: CatalogUiState,
    deviceSounds: List<SoundEntry>,
    favoriteIds: Set<String>,
    playingSoundId: String?,
    cachingSoundIds: Set<String>,
    cachedSafeNames: Set<String>,
    isPickerMode: Boolean,
    isArabic: Boolean,
    onLoadCatalog: () -> Unit,
    onSearchOnlineFree: (String) -> Unit,
    onPickAudioFile: () -> Unit,
    onPickSystemRingtone: () -> Unit,
    onTogglePreview: (SoundEntry) -> Unit,
    onToggleFavorite: (SoundEntry, Boolean) -> Unit,
    onSelectSound: (SoundEntry) -> Unit,
    onCancelPicker: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var islamicFilter by remember { mutableStateOf("ALL") }
    var onlineQuery by remember { mutableStateOf("adhan") }

    val tabTitles = listOf(
        stringResource(R.string.sounds_tab_islamic),
        stringResource(R.string.sounds_tab_online_free),
        stringResource(R.string.sounds_tab_device)
    )

    LaunchedEffect(selectedTab) {
        if (selectedTab == 1 && catalogState is CatalogUiState.Idle) {
            onLoadCatalog()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isPickerMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.action_use_sound) + " — " + stringResource(R.string.nav_sounds),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = onCancelPicker,
                        modifier = Modifier.testTag("cancel_sound_picker_button")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabTitles.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    modifier = Modifier.testTag("sounds_tab_$idx"),
                    text = {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val filtered = remember(builtInSounds, islamicFilter) {
                    when (islamicFilter) {
                        "Athan" -> builtInSounds.filter { it.category == "Athan" }
                        "Quran" -> builtInSounds.filter { it.category == "Quran" }
                        "Alert" -> builtInSounds.filter { it.category == "Alert" }
                        else -> builtInSounds
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to R.string.filter_all,
                            "Athan" to R.string.filter_athan,
                            "Quran" to R.string.filter_quran,
                            "Alert" to R.string.filter_alert
                        ).forEach { (key, labelRes) ->
                            FilterChip(
                                selected = islamicFilter == key,
                                onClick = { islamicFilter = key },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("islamic_filter_${key.lowercase()}")
                            )
                        }
                    }
                    SoundListContent(
                        sounds = filtered,
                        favoriteIds = favoriteIds,
                        playingSoundId = playingSoundId,
                        cachingSoundIds = cachingSoundIds,
                        cachedSafeNames = cachedSafeNames,
                        isArabic = isArabic,
                        onTogglePreview = onTogglePreview,
                        onToggleFavorite = onToggleFavorite,
                        onSelectSound = onSelectSound
                    )
                }
            }

            1 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = onlineQuery,
                            onValueChange = { onlineQuery = it },
                            placeholder = { Text(stringResource(R.string.online_free_sounds_search_hint)) },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("online_sound_search_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = { onSearchOnlineFree(onlineQuery) },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("online_sound_search_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.online_free_sounds_btn))
                        }
                    }

                    // Quick instant category search chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("adhan", "quran", "takbir", "fajr", "dua", "makkah").forEach { tag ->
                            FilterChip(
                                selected = onlineQuery.equals(tag, ignoreCase = true),
                                onClick = {
                                    onlineQuery = tag
                                    onSearchOnlineFree(tag)
                                },
                                label = { Text(tag.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }

                    when (catalogState) {
                        is CatalogUiState.Idle, is CatalogUiState.Loading -> LoadingStateView()
                        is CatalogUiState.Error -> {
                            ErrorStateView(
                                message = catalogState.message,
                                onRetry = { onSearchOnlineFree(onlineQuery) }
                            )
                        }
                        is CatalogUiState.Success -> {
                            if (catalogState.items.isEmpty()) {
                                EmptyStateCard(
                                    title = stringResource(R.string.sounds_tab_online_free),
                                    body = "Try tapping Adhan, Bell, or Chime above to search free downloadable audio."
                                )
                            } else {
                                SoundListContent(
                                    sounds = catalogState.items,
                                    favoriteIds = favoriteIds,
                                    playingSoundId = playingSoundId,
                                    cachingSoundIds = cachingSoundIds,
                                    cachedSafeNames = cachedSafeNames,
                                    isArabic = isArabic,
                                    onTogglePreview = onTogglePreview,
                                    onToggleFavorite = onToggleFavorite,
                                    onSelectSound = onSelectSound
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickAudioFile,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_audio_file_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.sound_pick_audio),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onPickSystemRingtone,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_system_ringtone_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.sound_pick_ringtone),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (deviceSounds.isEmpty()) {
                        EmptyStateCard(
                            title = stringResource(R.string.sounds_tab_device),
                            body = "Choose any MP3, Athan recording, or system ringtone from your phone with zero storage permissions."
                        )
                    } else {
                        SoundListContent(
                            sounds = deviceSounds,
                            favoriteIds = favoriteIds,
                            playingSoundId = playingSoundId,
                            cachingSoundIds = cachingSoundIds,
                            cachedSafeNames = cachedSafeNames,
                            isArabic = isArabic,
                            onTogglePreview = onTogglePreview,
                            onToggleFavorite = onToggleFavorite,
                            onSelectSound = onSelectSound
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundListContent(
    sounds: List<SoundEntry>,
    favoriteIds: Set<String>,
    playingSoundId: String?,
    cachingSoundIds: Set<String>,
    cachedSafeNames: Set<String>,
    isArabic: Boolean,
    onTogglePreview: (SoundEntry) -> Unit,
    onToggleFavorite: (SoundEntry, Boolean) -> Unit,
    onSelectSound: (SoundEntry) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(sounds, key = { it.id }) { sound ->
            val isPlaying = playingSoundId == sound.id
            val isCaching = sound.id in cachingSoundIds
            val isCachedOffline = sound.previewUrl.isBlank() ||
                sound.source == SoundSource.DEVICE ||
                !sound.localCachePath.isNullOrBlank() ||
                AudioCacheManager.safeNameForId(sound.id) in cachedSafeNames
            val isFav = sound.id in favoriteIds
            val displayTitle = if (isArabic && sound.titleAr.isNotBlank()) sound.titleAr else sound.title

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sound_card_${sound.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPlaying) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ),
                border = if (isPlaying) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = { onTogglePreview(sound) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isPlaying) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .testTag("preview_sound_${sound.id}")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) stringResource(R.string.action_stop) else stringResource(R.string.action_preview),
                            tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${sound.category} • ${sound.license}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isCaching) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                                Text(
                                    text = stringResource(R.string.sound_caching),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (isCachedOffline) {
                                Icon(
                                    imageVector = Icons.Filled.OfflinePin,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = if (sound.source == SoundSource.BUILTIN) {
                                        stringResource(R.string.sound_builtin_badge)
                                    } else {
                                        stringResource(R.string.sound_cached_offline)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = sound.attribution.take(28),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onToggleFavorite(sound, isFav) },
                        modifier = Modifier.testTag("fav_sound_${sound.id}")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        onClick = { onSelectSound(sound) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("use_sound_${sound.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCachedOffline) Icons.Filled.Check else Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isCachedOffline) {
                                        stringResource(R.string.action_use_sound)
                                    } else {
                                        stringResource(R.string.sound_download_offline)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingStateView() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorStateView(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Button(onClick = onRetry, modifier = Modifier.testTag("retry_sounds_button")) {
                    Text(stringResource(R.string.action_retry))
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, body: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
