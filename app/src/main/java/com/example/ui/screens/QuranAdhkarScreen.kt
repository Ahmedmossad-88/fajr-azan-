package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.quran.QuranRadioStation
import com.example.quran.QuranReciter
import com.example.quran.QuranSurahRepository
import com.example.quran.SurahAyah
import com.example.ui.DailyVerseUiState
import com.example.ui.QuranAudioProgress
import com.example.ui.QuranReaderUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalHeroPalette
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale

private enum class QuranHubTab(
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector
) {
    RECITERS("القُرّاء", "Reciters", AppIcons.Person),
    MY_MUSHAF("مصحفي", "My Mushaf", AppIcons.MenuBook),
    TAFSIR("تفسير", "Tafsir", AppIcons.AutoAwesome),
    LIVE_RADIO("البث الحي", "Live", AppIcons.Radio),
    MORE("المزيد", "More", AppIcons.MoreHoriz)
}

private data class GroupedReciter(
    val nameAr: String,
    val nameEn: String,
    val letterAr: String,
    val entries: List<QuranReciter>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranAdhkarScreen(
    dailyVerse: DailyVerseUiState,
    quranReader: QuranReaderUiState,
    audioProgressFlow: StateFlow<QuranAudioProgress>,
    listState: LazyListState,
    isArabic: Boolean,
    onToggleVersePlay: () -> Unit,
    onNextVerse: () -> Unit,
    onOpenSurah: (Int) -> Unit,
    onCloseSurah: () -> Unit,
    onLoadTafsir: (Int) -> Unit,
    onToggleFullSurahPlay: (Int) -> Unit,
    onPlaySurahWithReciter: (String, Int, Boolean) -> Unit,
    onPlayLiveRadio: (QuranRadioStation) -> Unit,
    onPlaySingleAyah: (Int, SurahAyah) -> Unit,
    onStopSurahAudio: () -> Unit,
    onExpandFullPlayer: () -> Unit,
    onToggleFavoriteReciter: (String) -> Unit,
    onDownloadSurahAudio: (String, Int) -> Unit,
    onToggleAutoNextSurah: () -> Unit,
    onToggleMobileDataDownloads: () -> Unit,
    onToggleLowVisionMode: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onCyclePlayerTheme: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var activeTab by remember { mutableStateOf(QuranHubTab.RECITERS) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var activeMoreTool by remember { mutableStateOf<QuranMoreTool?>(null) }
    var openReaderInTafsirMode by remember { mutableStateOf(false) }
    var sheetReciter by remember { mutableStateOf<QuranReciter?>(null) }
    var sheetFilterDownloadedOnly by remember { mutableStateOf(false) }

    // Search & filter state for Reciters directory
    var showReciterSearch by remember { mutableStateOf(false) }
    var reciterQuery by remember { mutableStateOf("") }
    var showRiwayahBar by remember { mutableStateOf(false) }
    var selectedRiwayahKey by remember { mutableStateOf("all") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val isSurahReaderOpen = !quranReader.isFullPlayerExpanded && (
        quranReader.openSurah != null ||
            quranReader.loadingSurahNumber != null ||
            quranReader.loadError != null
        )

    if (isSurahReaderOpen) {
        BackHandler {
            openReaderInTafsirMode = false
            onCloseSurah()
        }
        FullSurahReaderPane(
            quranReader = quranReader,
            audioProgressFlow = audioProgressFlow,
            isArabic = isArabic,
            initialTafsirExpanded = openReaderInTafsirMode,
            onBack = {
                openReaderInTafsirMode = false
                onCloseSurah()
            },
            onOpenSurah = onOpenSurah,
            onLoadTafsir = onLoadTafsir,
            onToggleFullSurahPlay = onToggleFullSurahPlay,
            onExpandFullPlayer = onExpandFullPlayer,
            onPlaySingleAyah = onPlaySingleAyah,
            onDownloadSurah = onDownloadSurahAudio,
            onShowMessage = onShowMessage
        )
        return
    }

    if (activeMoreTool != null) {
        BackHandler { activeMoreTool = null }
        when (activeMoreTool) {
            QuranMoreTool.ADHKAR -> AdhkarSubView(
                isArabic = isArabic,
                onBack = { activeMoreTool = null },
                onShowMessage = onShowMessage
            )
            QuranMoreTool.TASBIH -> TasbihSubView(
                isArabic = isArabic,
                onBack = { activeMoreTool = null }
            )
            QuranMoreTool.DAILY_VERSE -> DailyVerseSubView(
                dailyVerse = dailyVerse,
                isArabic = isArabic,
                onBack = { activeMoreTool = null },
                onToggleVersePlay = onToggleVersePlay,
                onNextVerse = onNextVerse,
                onOpenSurah = { num ->
                    activeMoreTool = null
                    openReaderInTafsirMode = false
                    onOpenSurah(num)
                },
                onShowMessage = onShowMessage
            )
            QuranMoreTool.QURAN_SETTINGS -> QuranSettingsSubView(
                quranReader = quranReader,
                isArabic = isArabic,
                onBack = { activeMoreTool = null },
                onToggleAutoNext = onToggleAutoNextSurah,
                onToggleMobileData = onToggleMobileDataDownloads,
                onToggleLowVision = onToggleLowVisionMode,
                onCycleSpeed = onCyclePlaybackSpeed,
                onCycleTheme = onCyclePlayerTheme,
                onShowMessage = onShowMessage
            )
            QuranMoreTool.DOWNLOADS -> QuranDownloadsSubView(
                quranReader = quranReader,
                isArabic = isArabic,
                onBack = { activeMoreTool = null },
                onOpenReciterDownloads = { reciter ->
                    sheetReciter = reciter
                    sheetFilterDownloadedOnly = true
                },
                onBrowseReciters = {
                    activeMoreTool = null
                    activeTab = QuranHubTab.RECITERS
                }
            )
            QuranMoreTool.RECENTS -> QuranRecentsSubView(
                quranReader = quranReader,
                isArabic = isArabic,
                onBack = { activeMoreTool = null },
                onPlayEntry = { reciterId, surahNum ->
                    onPlaySurahWithReciter(reciterId, surahNum, true)
                }
            )
            QuranMoreTool.FAVORITES -> {
                activeMoreTool = null
                activeTab = QuranHubTab.RECITERS
                favoritesOnly = true
            }
            null -> Unit
        }
        return
    }

    val hero = LocalHeroPalette.current
    val hasActiveAudio = (quranReader.playingSurahNumber != null || quranReader.playingRadioId != null) &&
        (quranReader.isAudioPlaying || quranReader.isAudioPaused || quranReader.isAudioLoading)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sleek Blue/Primary Quran Hub Header matching Screenshot 1 & 3
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(hero.start, hero.mid, hero.end)))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) activeTab.titleAr else activeTab.titleEn,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (activeTab == QuranHubTab.RECITERS) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showReciterSearch = !showReciterSearch },
                                modifier = Modifier.testTag("quran_reciters_search_btn")
                            ) {
                                Icon(
                                    imageVector = if (showReciterSearch) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = if (isArabic) "بحث" else "Search",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = { showRiwayahBar = !showRiwayahBar },
                                modifier = Modifier.testTag("quran_reciters_filter_btn")
                            ) {
                                Icon(
                                    imageVector = AppIcons.FilterList,
                                    contentDescription = if (isArabic) "تصفية الرواية" else "Filter Riwayah",
                                    tint = if (selectedRiwayahKey != "all") hero.accent else Color.White
                                )
                            }
                            IconButton(
                                onClick = { favoritesOnly = !favoritesOnly },
                                modifier = Modifier.testTag("quran_reciters_fav_filter_btn")
                            ) {
                                Icon(
                                    imageVector = if (favoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isArabic) "المفضلة" else "Favorites",
                                    tint = if (favoritesOnly) hero.accent else Color.White
                                )
                            }
                        }
                    } else if (quranReader.lowVisionMode) {
                        Surface(
                            onClick = onToggleLowVisionMode,
                            shape = RoundedCornerShape(999.dp),
                            color = hero.accent.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = if (isArabic) "وضع ضعيفي البصر" else "Low Vision ON",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = hero.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 5-Tab Quran Sub-Navigation Strip (القُرّاء • مصحفي • تفسير • البث الحي • المزيد)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuranHubTab.entries.forEach { tab ->
                        val selected = activeTab == tab && tab != QuranHubTab.MORE
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                if (tab == QuranHubTab.MORE) {
                                    showMoreSheet = true
                                } else {
                                    activeTab = tab
                                }
                            },
                            interactionSource = interaction,
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .weight(1f)
                                .springPressScale(0.94f, interaction)
                                .testTag("quran_subtab_${tab.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) hero.start else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isArabic) tab.titleAr else tab.titleEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) hero.start else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main Quran Sub-Tab Content with Smooth GPU Crossfade
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "quran_subtab_transition"
            ) { tab ->
                when (tab) {
                    QuranHubTab.RECITERS -> RecitersDirectoryTab(
                        quranReader = quranReader,
                        listState = listState,
                        isArabic = isArabic,
                        showSearch = showReciterSearch,
                        searchQuery = reciterQuery,
                        onSearchChange = { reciterQuery = it },
                        showRiwayahBar = showRiwayahBar,
                        selectedRiwayahKey = selectedRiwayahKey,
                        onSelectRiwayah = { selectedRiwayahKey = it },
                        favoritesOnly = favoritesOnly,
                        onToggleFavorite = onToggleFavoriteReciter,
                        onOpenReciter = { reciter ->
                            sheetReciter = reciter
                            sheetFilterDownloadedOnly = false
                        },
                        onQuickPlayReciter = { reciter ->
                            onPlaySurahWithReciter(reciter.id, 1, true)
                        }
                    )

                    QuranHubTab.MY_MUSHAF -> MyMushafTab(
                        quranReader = quranReader,
                        isArabic = isArabic,
                        onToggleFavorite = onToggleFavoriteReciter,
                        onOpenReciter = { reciter, downloadedOnly ->
                            sheetReciter = reciter
                            sheetFilterDownloadedOnly = downloadedOnly
                        },
                        onQuickPlayReciter = { reciter ->
                            onPlaySurahWithReciter(reciter.id, 1, true)
                        },
                        onOpenSurah = { num ->
                            openReaderInTafsirMode = false
                            onOpenSurah(num)
                        },
                        onOpenAllDownloads = { activeMoreTool = QuranMoreTool.DOWNLOADS }
                    )

                    QuranHubTab.TAFSIR -> TafsirSurahsTab(
                        quranReader = quranReader,
                        isArabic = isArabic,
                        onOpenSurahForTafsir = { num ->
                            openReaderInTafsirMode = true
                            onOpenSurah(num)
                            onLoadTafsir(num)
                        }
                    )

                    QuranHubTab.LIVE_RADIO -> LiveQuranRadioView(
                        quranReader = quranReader,
                        isArabic = isArabic,
                        onPlayRadio = onPlayLiveRadio
                    )

                    QuranHubTab.MORE -> Unit
                }
            }

            // Floating Mini-Player pinned cleanly at the bottom of Quran Hub
            if (hasActiveAudio) {
                FloatingQuranMiniPlayer(
                    quranReader = quranReader,
                    isArabic = isArabic,
                    onExpandFullPlayer = onExpandFullPlayer,
                    onTogglePlayPause = {
                        val sNum = quranReader.playingSurahNumber
                        val radio = quranReader.activeRadio
                        when {
                            sNum != null -> onToggleFullSurahPlay(sNum)
                            radio != null -> onPlayLiveRadio(radio)
                        }
                    },
                    onStop = onStopSurahAudio,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }

    // "المزيد" More Sheet matching Screenshot 2's 2x4 Colorful Icon Tile Grid
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            QuranMoreSheetGrid(
                lowVisionMode = quranReader.lowVisionMode,
                isArabic = isArabic,
                onToggleLowVision = {
                    onToggleLowVisionMode()
                    showMoreSheet = false
                },
                onSelectTool = { tool ->
                    showMoreSheet = false
                    activeMoreTool = tool
                }
            )
        }
    }

    // Reciter 114-Surah Picker Sheet (Play Full Surah -> Launches Immersive Player + Download Offline MP3)
    sheetReciter?.let { reciter ->
        ReciterSurahsBottomSheet(
            reciter = reciter,
            quranReader = quranReader,
            downloadedOnly = sheetFilterDownloadedOnly,
            isArabic = isArabic,
            onDismiss = { sheetReciter = null },
            onPlaySurah = { surahNum ->
                sheetReciter = null
                onPlaySurahWithReciter(reciter.id, surahNum, true)
            },
            onReadSurah = { surahNum ->
                sheetReciter = null
                openReaderInTafsirMode = false
                onOpenSurah(surahNum)
            },
            onDownloadSurah = { surahNum ->
                onDownloadSurahAudio(reciter.id, surahNum)
            }
        )
    }
}

@Composable
private fun RecitersDirectoryTab(
    quranReader: QuranReaderUiState,
    listState: LazyListState,
    isArabic: Boolean,
    showSearch: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    showRiwayahBar: Boolean,
    selectedRiwayahKey: String,
    onSelectRiwayah: (String) -> Unit,
    favoritesOnly: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenReciter: (QuranReciter) -> Unit,
    onQuickPlayReciter: (QuranReciter) -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeLetter by remember { mutableStateOf("") }

    val groupedReciters = remember(searchQuery, selectedRiwayahKey, favoritesOnly, quranReader.favoriteReciterIds) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        val filtered = QuranSurahRepository.reciters.filter { r ->
            val matchQuery = q.isEmpty() || r.nameAr.contains(q) || r.nameEn.lowercase(Locale.ROOT).contains(q) || r.riwayahAr.contains(q)
            val matchRiwayah = selectedRiwayahKey == "all" || r.riwayahFilterKey == selectedRiwayahKey
            val matchFav = !favoritesOnly || r.id in quranReader.favoriteReciterIds
            matchQuery && matchRiwayah && matchFav
        }
        filtered
            .groupBy { it.nameAr }
            .map { (nameAr, entries) ->
                val first = entries.first()
                GroupedReciter(nameAr = nameAr, nameEn = first.nameEn, letterAr = first.letterAr, entries = entries)
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(if (isArabic) "ابحث باسم القارئ..." else "Search reciter name...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        AnimatedVisibility(visible = showRiwayahBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranSurahRepository.riwayahFilterKeys.forEach { (key, ar, en) ->
                    FilterChip(
                        selected = selectedRiwayahKey == key,
                        onClick = { onSelectRiwayah(key) },
                        label = { Text(if (isArabic) ar else en) }
                    )
                }
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Main Reciters List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (groupedReciters.isEmpty()) {
                    item(key = "empty_reciters") {
                        Text(
                            text = if (isArabic) "لا يوجد قراء مطابقون للبحث" else "No matching reciters",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp)
                        )
                    }
                } else {
                    items(groupedReciters, key = { it.nameAr }, contentType = { "reciter_group" }) { group ->
                        ReciterGroupCard(
                            group = group,
                            favoriteIds = quranReader.favoriteReciterIds,
                            lowVision = quranReader.lowVisionMode,
                            isArabic = isArabic,
                            onToggleFavorite = onToggleFavorite,
                            onOpenReciter = onOpenReciter,
                            onQuickPlayReciter = onQuickPlayReciter
                        )
                    }
                }
            }

            // Vertical Arabic Alphabet Jump Rail matching Screenshot 1!
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(28.dp)
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                QuranSurahRepository.arabicAlphabetIndex.forEach { letter ->
                    val isSelected = activeLetter == letter
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                activeLetter = letter
                                val idx = groupedReciters.indexOfFirst { it.letterAr == letter }
                                if (idx >= 0) {
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                            }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReciterGroupCard(
    group: GroupedReciter,
    favoriteIds: Set<String>,
    lowVision: Boolean,
    isArabic: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenReciter: (QuranReciter) -> Unit,
    onQuickPlayReciter: (QuranReciter) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reciter_card_${group.entries.first().id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Reciter Name Row (clickable -> opens 114 Surahs for default riwayah)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenReciter(group.entries.first()) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) group.nameAr else group.nameEn,
                    style = if (lowVision) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // One crisp row per Riwayah matching Screenshot 1 (Mushaf icon + Riwayah + Play + Heart)
            group.entries.forEach { reciter ->
                val isFav = reciter.id in favoriteIds
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenReciter(reciter) }
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isArabic) reciter.riwayahAr else reciter.riwayahEn,
                        style = if (lowVision) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onQuickPlayReciter(reciter) },
                        modifier = Modifier.testTag("reciter_play_${reciter.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = if (isArabic) "تشغيل" else "Play",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { onToggleFavorite(reciter.id) },
                        modifier = Modifier.testTag("reciter_fav_${reciter.id}")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isArabic) "مفضلة" else "Favorite",
                            tint = if (isFav) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyMushafTab(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenReciter: (QuranReciter, Boolean) -> Unit,
    onQuickPlayReciter: (QuranReciter) -> Unit,
    onOpenSurah: (Int) -> Unit,
    onOpenAllDownloads: () -> Unit
) {
    val favoriteReciters = remember(quranReader.favoriteReciterIds) {
        QuranSurahRepository.reciters.filter { it.id in quranReader.favoriteReciterIds }
    }
    val downloadedByReciter = quranReader.downloadedAudioByReciter

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Favorite Reciters section (Screenshot 3 top)
        if (favoriteReciters.isNotEmpty()) {
            item(key = "mushaf_fav_title", contentType = "section_title") {
                Text(
                    text = if (isArabic) "القُرّاء المفضلون" else "Favorite Reciters",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(favoriteReciters.take(4), key = { "fav_${it.id}" }, contentType = { "fav_reciter" }) { reciter ->
                ReciterGroupCard(
                    group = GroupedReciter(reciter.nameAr, reciter.nameEn, reciter.letterAr, listOf(reciter)),
                    favoriteIds = quranReader.favoriteReciterIds,
                    lowVision = quranReader.lowVisionMode,
                    isArabic = isArabic,
                    onToggleFavorite = onToggleFavorite,
                    onOpenReciter = { onOpenReciter(it, false) },
                    onQuickPlayReciter = onQuickPlayReciter
                )
            }
        }

        // Downloads section matching Screenshot 3 ("تحميلات" + "عرض الكل")
        item(key = "mushaf_downloads_header", contentType = "section_title") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "التحميلات" else "Downloads",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isArabic) "عرض الكل" else "View All",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAllDownloads)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (downloadedByReciter.isEmpty()) {
            item(key = "mushaf_downloads_empty", contentType = "empty") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isArabic) {
                            "لم تقم بتحميل أي سورة بعد. افتح أي قارئ واضغط أيقونة التحميل للاستماع بدون إنترنت."
                        } else {
                            "No downloaded Surahs yet. Open any reciter and tap Download to listen offline."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(downloadedByReciter.entries.toList(), key = { "dl_${it.key}" }, contentType = { "dl_card" }) { (reciterId, surahSet) ->
                val reciter = QuranSurahRepository.reciterById(reciterId)
                Card(
                    onClick = { onOpenReciter(reciter, true) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isArabic) reciter.nameAr else reciter.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) reciter.riwayahAr else reciter.riwayahEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isArabic) "(${QuranSurahRepository.formatArabicDigits(surahSet.size)}) سورة"
                                else "(${surahSet.size}) Surahs",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Quick-Open Complete Mushaf Surahs
        item(key = "mushaf_quick_surahs_title", contentType = "section_title") {
            Text(
                text = if (isArabic) "قراءة المصحف الكامل (١١٤ سورة)" else "Read Full Mushaf (114 Surahs)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(QuranSurahRepository.allSurahs, key = { "mushaf_s_${it.number}" }, contentType = { "surah_row" }) { meta ->
            val cached = meta.number in quranReader.cachedSurahNumbers
            Card(
                onClick = { onOpenSurah(meta.number) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isArabic) QuranSurahRepository.formatArabicDigits(meta.number) else meta.number.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isArabic) "سورة ${meta.nameAr}" else meta.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${if (meta.isMakki) stringResource(R.string.quran_makki) else stringResource(R.string.quran_madani)} • ${stringResource(R.string.quran_ayah_count, meta.ayahCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (cached) {
                        Icon(
                            imageVector = AppIcons.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirSurahsTab(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onOpenSurahForTafsir: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val surahs = remember(query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) QuranSurahRepository.allSurahs
        else QuranSurahRepository.allSurahs.filter {
            it.nameAr.contains(q) || it.nameEn.lowercase(Locale.ROOT).contains(q) || it.number.toString() == q
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "tafsir_search", contentType = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isArabic) "ابحث في التفسير الميسّر (١١٤ سورة)..." else "Search Surah for Al-Muyassar Tafsir...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(surahs, key = { "taf_${it.number}" }, contentType = { "tafsir_surah" }) { meta ->
            Card(
                onClick = { onOpenSurahForTafsir(meta.number) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isArabic) QuranSurahRepository.formatArabicDigits(meta.number) else meta.number.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isArabic) "تفسير سورة ${meta.nameAr}" else "Tafsir: ${meta.nameEn}",
                                style = if (quranReader.lowVisionMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "التفسير الميسّر • ${QuranSurahRepository.formatArabicDigits(meta.ayahCount)} آية"
                                else "Al-Muyassar • ${meta.ayahCount} Ayahs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = AppIcons.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReciterSurahsBottomSheet(
    reciter: QuranReciter,
    quranReader: QuranReaderUiState,
    downloadedOnly: Boolean,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onPlaySurah: (Int) -> Unit,
    onReadSurah: (Int) -> Unit,
    onDownloadSurah: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val dlSet = quranReader.downloadedAudioByReciter[reciter.id].orEmpty()
    val surahs = remember(query, downloadedOnly, dlSet) {
        val base = if (downloadedOnly) QuranSurahRepository.allSurahs.filter { it.number in dlSet }
        else QuranSurahRepository.allSurahs
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) base
        else base.filter { it.nameAr.contains(q) || it.nameEn.lowercase(Locale.ROOT).contains(q) || it.number.toString() == q }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = if (isArabic) reciter.nameAr else reciter.nameEn,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isArabic) reciter.riwayahAr else reciter.riwayahEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isArabic) "ابحث عن سورة للتشغيل أو التحميل..." else "Search Surah to play or download...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(surahs, key = { it.number }, contentType = { "reciter_surah" }) { meta ->
                    val isDl = meta.number in dlSet
                    val isDownloading = "${reciter.id}_${meta.number}" in quranReader.downloadingKeys
                    Card(
                        onClick = { onPlaySurah(meta.number) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isArabic) QuranSurahRepository.formatArabicDigits(meta.number) else meta.number.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "سورة ${meta.nameAr}" else meta.nameEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) "${QuranSurahRepository.formatArabicDigits(meta.ayahCount)} آية" else "${meta.ayahCount} Ayahs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onReadSurah(meta.number) }) {
                                Icon(AppIcons.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDownloadSurah(meta.number) }) {
                                if (isDownloading) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(
                                        imageVector = if (isDl) AppIcons.DownloadDone else AppIcons.Download,
                                        contentDescription = null,
                                        tint = if (isDl) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onPlaySurah(meta.number) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranDownloadsSubView(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenReciterDownloads: (QuranReciter) -> Unit,
    onBrowseReciters: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "dl_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = if (isArabic) "التحميلات (بدون إنترنت)" else "Offline Downloads",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        val entries = quranReader.downloadedAudioByReciter.entries.toList()
        if (entries.isEmpty()) {
            item(key = "dl_empty") {
                Card(
                    onClick = onBrowseReciters,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(AppIcons.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text(
                            text = if (isArabic) "لا توجد تحميلات صوتية بعد" else "No offline audio downloaded yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "اضغط هنا لاختيار قارئ وتحميل السور للاستماع بدون إنترنت" else "Tap here to browse reciters and download Surahs offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(entries, key = { it.key }) { (reciterId, set) ->
                val reciter = QuranSurahRepository.reciterById(reciterId)
                Card(
                    onClick = { onOpenReciterDownloads(reciter) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) reciter.nameAr else reciter.nameEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) reciter.riwayahAr else reciter.riwayahEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (isArabic) "(${QuranSurahRepository.formatArabicDigits(set.size)}) سورة" else "${set.size} Surahs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranRecentsSubView(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onBack: () -> Unit,
    onPlayEntry: (String, Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "recents_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = if (isArabic) "آخر ما تم تشغيله" else "Recently Played",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (quranReader.recentEntries.isEmpty()) {
            item(key = "recents_empty") {
                Text(
                    text = if (isArabic) "لم تستمع إلى أي سورة مؤخراً" else "No recent recitations yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            items(quranReader.recentEntries, key = { "${it.reciterId}_${it.surahNumber}_${it.timestampMs}" }) { entry ->
                val reciter = QuranSurahRepository.reciterById(entry.reciterId)
                val meta = QuranSurahRepository.metaFor(entry.surahNumber)
                Card(
                    onClick = { onPlayEntry(entry.reciterId, entry.surahNumber) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "سورة ${meta.nameAr}" else "Surah ${meta.nameEn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) reciter.nameAr else reciter.nameEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
