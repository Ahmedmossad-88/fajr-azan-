package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.quran.AdhkarRepository
import com.example.quran.DhikrItem
import com.example.quran.QuranRadioStation
import com.example.quran.QuranSurahRepository
import com.example.quran.SurahAyah
import com.example.ui.DailyVerseUiState
import com.example.ui.QuranAudioProgress
import com.example.ui.QuranReaderUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalHeroPalette
import com.example.ui.theme.CairoFamily
import com.example.util.safeShareText
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class QuranMoreTool {
    DOWNLOADS,
    RECENTS,
    FAVORITES,
    ADHKAR,
    TASBIH,
    DAILY_VERSE,
    QURAN_SETTINGS
}

@Composable
fun FloatingQuranMiniPlayer(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onExpandFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSurah = quranReader.playingSurahNumber
    val activeRadio = quranReader.activeRadio
    val hasActive = (activeSurah != null || activeRadio != null) &&
        (quranReader.isAudioPlaying || quranReader.isAudioPaused || quranReader.isAudioLoading)
    if (!hasActive) return

    val title = when {
        activeRadio != null -> if (isArabic) activeRadio.titleAr else activeRadio.titleEn
        activeSurah != null -> {
            val m = QuranSurahRepository.metaFor(activeSurah)
            if (isArabic) "سورة ${m.nameAr}" else "Surah ${m.nameEn}"
        }
        else -> ""
    }
    val subtitle = when {
        activeRadio != null -> if (isArabic) "بث مباشر 24/7" else "24/7 Live Radio"
        else -> if (isArabic) quranReader.activeReciter.nameAr else quranReader.activeReciter.nameEn
    }
    val hero = LocalHeroPalette.current
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = {
            if (activeSurah != null) onExpandFullPlayer()
        },
        interactionSource = interaction,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .springPressScale(0.98f, interaction)
            .testTag("quran_floating_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(hero.start, hero.mid, hero.end)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = hero.accent.copy(alpha = 0.22f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (quranReader.isAudioPlaying) {
                        LiveAudioWaveBars(color = hero.accent)
                    } else {
                        Icon(
                            imageVector = if (activeRadio != null) AppIcons.Radio else AppIcons.MenuBook,
                            contentDescription = null,
                            tint = hero.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = hero.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("mini_player_toggle_btn")
            ) {
                if (quranReader.isAudioLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (quranReader.isAudioPlaying) AppIcons.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isArabic) "تشغيل أو إيقاف" else "Play or pause",
                        tint = Color.White
                    )
                }
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("mini_player_stop_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isArabic) "إغلاق المشغل" else "Close player",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun LiveAudioWaveBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_wave")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(540, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
        label = "bar3"
    )
    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16 * frac).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun LiveQuranRadioView(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onPlayRadio: (QuranRadioStation) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "radio_header", contentType = "header") {
            val hero = LocalHeroPalette.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = hero.accent.copy(alpha = 0.22f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Radio,
                                contentDescription = null,
                                tint = hero.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "إذاعات القرآن الكريم المباشرة" else "Live Holy Quran Radio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isArabic) "بث مباشر خاشع ٢٤ ساعة بدون انقطاع" else "24/7 continuous recitations worldwide",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }
                }
            }
        }

        items(QuranSurahRepository.liveRadioStations, key = { it.id }, contentType = { "radio_station" }) { station ->
            val isThis = quranReader.playingRadioId == station.id
            val isPlaying = isThis && quranReader.isAudioPlaying
            val isLoading = isThis && quranReader.isAudioLoading
            val interaction = remember { MutableInteractionSource() }
            Card(
                onClick = { onPlayRadio(station) },
                interactionSource = interaction,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isThis) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    1.dp,
                    if (isThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .springPressScale(0.97f, interaction)
                    .testTag("radio_station_${station.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isLoading -> CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                isPlaying -> LiveAudioWaveBars(color = MaterialTheme.colorScheme.onPrimary)
                                else -> Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) station.titleAr else station.titleEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabic) station.subtitleAr else station.subtitleEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isPlaying) Color(0xFFD32F2F) else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = if (isPlaying) (if (isArabic) "مباشر" else "LIVE") else (if (isArabic) "تشغيل" else "Play"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlaying) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuranMoreSheetGrid(
    lowVisionMode: Boolean,
    isArabic: Boolean,
    onToggleLowVision: () -> Unit,
    onSelectTool: (QuranMoreTool) -> Unit
) {
    data class TileSpec(
        val labelAr: String,
        val labelEn: String,
        val icon: ImageVector,
        val tint: Color,
        val active: Boolean = false,
        val tag: String,
        val onClick: () -> Unit
    )

    val tiles = listOf(
        TileSpec(
            labelAr = "نظام ضعيفي\nالبصر",
            labelEn = "Low Vision\nMode",
            icon = AppIcons.Visibility,
            tint = if (lowVisionMode) Color(0xFF00796B) else Color(0xFF0277BD),
            active = lowVisionMode,
            tag = "more_tile_low_vision",
            onClick = onToggleLowVision
        ),
        TileSpec(
            labelAr = "أذكار\nالصباح والمساء",
            labelEn = "Morning &\nEvening Adhkar",
            icon = AppIcons.WbTwilight,
            tint = Color(0xFF0288D1),
            tag = "more_tile_adhkar",
            onClick = { onSelectTool(QuranMoreTool.ADHKAR) }
        ),
        TileSpec(
            labelAr = "السبحة\nالإلكترونية",
            labelEn = "Digital\nTasbih",
            icon = AppIcons.CheckCircleOutlined,
            tint = Color(0xFF00838F),
            tag = "more_tile_tasbih",
            onClick = { onSelectTool(QuranMoreTool.TASBIH) }
        ),
        TileSpec(
            labelAr = "آية اليوم\nالمختارة",
            labelEn = "Daily\nVerse",
            icon = AppIcons.AutoAwesome,
            tint = Color(0xFF1565C0),
            tag = "more_tile_daily_verse",
            onClick = { onSelectTool(QuranMoreTool.DAILY_VERSE) }
        ),
        TileSpec(
            labelAr = "التحميلات",
            labelEn = "Downloads",
            icon = AppIcons.Download,
            tint = Color(0xFF0277BD),
            tag = "more_tile_downloads",
            onClick = { onSelectTool(QuranMoreTool.DOWNLOADS) }
        ),
        TileSpec(
            labelAr = "آخر ما تم\nتشغيله",
            labelEn = "Recently\nPlayed",
            icon = AppIcons.History,
            tint = Color(0xFF039BE5),
            tag = "more_tile_recents",
            onClick = { onSelectTool(QuranMoreTool.RECENTS) }
        ),
        TileSpec(
            labelAr = "المفضلة",
            labelEn = "Favorites",
            icon = Icons.Filled.Favorite,
            tint = Color(0xFF1976D2),
            tag = "more_tile_favorites",
            onClick = { onSelectTool(QuranMoreTool.FAVORITES) }
        ),
        TileSpec(
            labelAr = "إعدادات\nالقرآن",
            labelEn = "Quran\nSettings",
            icon = Icons.Filled.Settings,
            tint = Color(0xFF01579B),
            tag = "more_tile_settings",
            onClick = { onSelectTool(QuranMoreTool.QURAN_SETTINGS) }
        )
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        tiles.chunked(4).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowTiles.forEach { tile ->
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .springPressScale(0.92f, interaction)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = tile.onClick
                            )
                            .padding(vertical = 4.dp)
                            .testTag(tile.tag)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = tile.tint,
                            border = if (tile.active) BorderStroke(2.5.dp, Color(0xFFFFD54F)) else null,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = if (isArabic) tile.labelAr else tile.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun QuranSettingsSubView(
    quranReader: QuranReaderUiState,
    isArabic: Boolean,
    onBack: () -> Unit,
    onToggleAutoNext: () -> Unit,
    onToggleMobileData: () -> Unit,
    onToggleLowVision: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleTheme: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val themeNamesAr = listOf("كعبة المسجد الحرام", "الروضة الزمردية", "ليلة الحرم", "سماء الفجر")
    val themeNamesEn = listOf("Kaaba Gold", "Madinah Emerald", "Haram Night", "Fajr Dawn")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "qsettings_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = if (isArabic) "إعدادات القرآن والمشغل" else "Quran & Player Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item(key = "qsettings_group_1") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    QuranSettingToggleRow(
                        icon = AppIcons.SkipNext,
                        iconBg = Color(0xFFB39DDB),
                        title = if (isArabic) "الانتقال التلقائي للسورة التالية" else "Auto-play next Surah",
                        checked = quranReader.autoPlayNextSurah,
                        onCheckedChange = { onToggleAutoNext() }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    QuranSettingToggleRow(
                        icon = AppIcons.Download,
                        iconBg = Color(0xFF5C6BC0),
                        title = if (isArabic) "التحميل باستخدام بيانات الهاتف" else "Download using mobile data",
                        checked = quranReader.downloadOverMobileData,
                        onCheckedChange = { onToggleMobileData() }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    QuranSettingToggleRow(
                        icon = AppIcons.Visibility,
                        iconBg = Color(0xFF00897B),
                        title = if (isArabic) "نظام ضعيفي البصر (خط كبير وواضح)" else "Low-Vision Mode (Large Clear Text)",
                        checked = quranReader.lowVisionMode,
                        onCheckedChange = { onToggleLowVision() }
                    )
                }
            }
        }

        item(key = "qsettings_group_2") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    val speedStr = String.format(Locale.US, "%.2gx", quranReader.playbackSpeed)
                    QuranSettingActionRow(
                        icon = AppIcons.Timer,
                        iconBg = Color(0xFF00796B),
                        title = if (isArabic) "سرعة التلاوة الافتراضية" else "Default Recitation Speed",
                        valueText = speedStr,
                        onClick = onCycleSpeed
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    QuranSettingActionRow(
                        icon = AppIcons.Palette,
                        iconBg = Color(0xFF26A69A),
                        title = if (isArabic) "اختيار سمة المشغل" else "Player Backdrop Theme",
                        valueText = if (isArabic) themeNamesAr[quranReader.playerThemeIndex.coerceIn(0, 3)]
                        else themeNamesEn[quranReader.playerThemeIndex.coerceIn(0, 3)],
                        onClick = onCycleTheme
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    QuranSettingActionRow(
                        icon = Icons.Filled.Share,
                        iconBg = Color(0xFF66BB6A),
                        title = if (isArabic) "مشاركة تطبيق منبه الفجر والقرآن" else "Share Fajr Alarm & Quran",
                        valueText = "",
                        onClick = {
                            val txt = if (isArabic) {
                                "جرّب تطبيق منبه الفجر — منبه ذكي للفجر، القرآن الكريم كاملاً بصوت ٣٠ قارئاً، التفسير الميسّر، القبلة، ومتابعة الصلوات!"
                            } else {
                                "Try Fajr Alarm — Smart Fajr Alarm, Full Quran with 30 reciters, Tafsir, Qibla & Prayer Tracker!"
                            }
                            if (!safeShareText(context, txt)) {
                                onShowMessage(if (isArabic) "تعذر فتح المشاركة" else "Unable to share")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuranSettingToggleRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = iconBg,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun QuranSettingActionRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    valueText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = iconBg,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (valueText.isNotBlank()) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun FullSurahReaderPane(
    quranReader: QuranReaderUiState,
    audioProgressFlow: StateFlow<QuranAudioProgress>,
    isArabic: Boolean,
    initialTafsirExpanded: Boolean = false,
    onBack: () -> Unit,
    onOpenSurah: (Int) -> Unit,
    onLoadTafsir: (Int) -> Unit,
    onToggleFullSurahPlay: (Int) -> Unit,
    onExpandFullPlayer: () -> Unit,
    onPlaySingleAyah: (Int, SurahAyah) -> Unit,
    onDownloadSurah: (String, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val hero = LocalHeroPalette.current
    var mushafMode by remember(initialTafsirExpanded) { mutableStateOf(!initialTafsirExpanded) }
    var showTafsirInline by remember(initialTafsirExpanded) { mutableStateOf(initialTafsirExpanded) }
    var fontSizeSp by remember(quranReader.lowVisionMode) {
        mutableFloatStateOf(if (quranReader.lowVisionMode) 28f else 22f)
    }

    val loaded = quranReader.openSurah
    val activeNumber = loaded?.meta?.number ?: quranReader.loadingSurahNumber ?: 1
    val meta = loaded?.meta ?: QuranSurahRepository.metaFor(activeNumber)

    LaunchedEffect(activeNumber, showTafsirInline) {
        if (showTafsirInline) onLoadTafsir(activeNumber)
    }

    val mushafParagraphs = remember(loaded) {
        if (loaded == null) emptyList()
        else loaded.ayahs.chunked(12).map { chunk ->
            chunk.joinToString(" ") { ayah ->
                "${ayah.arabicText} ﴿${QuranSurahRepository.formatArabicDigits(ayah.numberInSurah)}﴾"
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "surah_reader_topbar", contentType = "topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("surah_reader_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.onboarding_back_btn)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "سورة ${meta.nameAr}" else "Surah ${meta.nameEn}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (meta.isMakki) stringResource(R.string.quran_makki) else stringResource(R.string.quran_madani)} • ${stringResource(R.string.quran_ayah_count, meta.ayahCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(17f) }) {
                        Icon(AppIcons.Remove, contentDescription = "Smaller text")
                    }
                    IconButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(36f) }) {
                        Icon(Icons.Filled.Add, contentDescription = "Larger text")
                    }
                    if (loaded != null) {
                        IconButton(
                            onClick = {
                                val header = if (isArabic) "سورة ${meta.nameAr}" else "Surah ${meta.nameEn}"
                                val body = loaded.ayahs.take(12).joinToString(" ") {
                                    "${it.arabicText} ﴿${QuranSurahRepository.formatArabicDigits(it.numberInSurah)}﴾"
                                }
                                if (!safeShareText(context, "$header\n\n$body")) {
                                    onShowMessage(if (isArabic) "تعذر فتح المشاركة" else "Unable to share")
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.quran_share_verse))
                        }
                    }
                }
            }
        }

        // Compact Surah Audio Banner with 1-tap launch into Immersive Full-Screen Player
        item(key = "surah_audio_banner", contentType = "audio_banner") {
            val isThisPlaying = quranReader.playingSurahNumber == meta.number && quranReader.isAudioPlaying
            val isThisLoading = quranReader.playingSurahNumber == meta.number && quranReader.isAudioLoading
            val reciter = quranReader.activeReciter
            val isDownloaded = quranReader.downloadedAudioByReciter[reciter.id]?.contains(meta.number) == true
            val isDownloading = "${reciter.id}_${meta.number}" in quranReader.downloadingKeys

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onToggleFullSurahPlay(meta.number) },
                        shape = CircleShape,
                        color = hero.accent,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isThisLoading) {
                                CircularProgressIndicator(
                                    color = Color(0xFF1F1600),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isThisPlaying) AppIcons.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF1F1600)
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (quranReader.playingSurahNumber != meta.number) {
                                    onToggleFullSurahPlay(meta.number)
                                }
                                onExpandFullPlayer()
                            }
                    ) {
                        Text(
                            text = if (isArabic) reciter.nameAr else reciter.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabic) "اضغط لفتح المشغّل الكامل والآية المباشرة" else "Tap to open immersive full-screen player",
                            style = MaterialTheme.typography.labelSmall,
                            color = hero.accent
                        )
                    }
                    IconButton(onClick = { onDownloadSurah(reciter.id, meta.number) }) {
                        if (isDownloading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                imageVector = if (isDownloaded) AppIcons.DownloadDone else AppIcons.Download,
                                contentDescription = if (isArabic) "تحميل السورة" else "Download Surah",
                                tint = if (isDownloaded) hero.accent else Color.White
                            )
                        }
                    }
                }
            }
        }

        // Reading Mode Toggle: Mushaf | Verses | Tafsir
        item(key = "surah_mode_row", contentType = "mode_row") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mushafMode && !showTafsirInline,
                    onClick = {
                        mushafMode = true
                        showTafsirInline = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 3)
                ) {
                    Text(stringResource(R.string.quran_mode_mushaf), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = !mushafMode && !showTafsirInline,
                    onClick = {
                        mushafMode = false
                        showTafsirInline = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 3)
                ) {
                    Text(stringResource(R.string.quran_mode_verse_by_verse), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = showTafsirInline,
                    onClick = {
                        mushafMode = false
                        showTafsirInline = true
                        onLoadTafsir(activeNumber)
                    },
                    shape = SegmentedButtonDefaults.itemShape(2, 3)
                ) {
                    Text(if (isArabic) "تفسير ميسر" else "Tafsir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when {
            quranReader.loadingSurahNumber != null -> {
                item(key = "surah_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            quranReader.loadError != null -> {
                item(key = "surah_error") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(quranReader.loadError, color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center)
                            Button(onClick = { onOpenSurah(activeNumber) }) {
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }
            }
            loaded != null -> {
                if (meta.number != 1 && meta.number != 9) {
                    item(key = "basmalah", contentType = "basmalah") {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = QuranSurahRepository.BASMALAH,
                                    fontFamily = CairoFamily,
                                    fontSize = (fontSizeSp + 1f).sp,
                                    lineHeight = (fontSizeSp * 1.7f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }

                if (mushafMode && !showTafsirInline) {
                    items(mushafParagraphs.indices.toList(), key = { "mushaf_${meta.number}_$it" }, contentType = { "mushaf_chunk" }) { idx ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = mushafParagraphs[idx],
                                    fontFamily = CairoFamily,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.9f).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(loaded.ayahs, key = { "ayah_${meta.number}_${it.numberInSurah}" }, contentType = { "ayah_row" }) { ayah ->
                        val ayahKey = "${meta.number}:${ayah.numberInSurah}"
                        val isAyahPlaying = quranReader.playingSingleAyahKey == ayahKey && quranReader.isAudioPlaying
                        val isAyahLoading = quranReader.playingSingleAyahKey == ayahKey && quranReader.isAudioLoading
                        val tafsir = quranReader.tafsirByAyah[ayah.numberInSurah]

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isAyahPlaying) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isAyahPlaying) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = if (isArabic) "آية ${QuranSurahRepository.formatArabicDigits(ayah.numberInSurah)}"
                                            else "${meta.number}:${ayah.numberInSurah}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onPlaySingleAyah(meta.number, ayah) }) {
                                            if (isAyahLoading) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(
                                                    imageVector = if (isAyahPlaying) AppIcons.Stop else Icons.Filled.PlayArrow,
                                                    contentDescription = stringResource(R.string.daily_verse_listen),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val ref = if (isArabic) "سورة ${meta.nameAr} • آية ${ayah.numberInSurah}"
                                                else "Surah ${meta.nameEn} ${meta.number}:${ayah.numberInSurah}"
                                                if (!safeShareText(context, "﴿ ${ayah.arabicText} ﴾\n— $ref")) {
                                                    onShowMessage(if (isArabic) "تعذر فتح المشاركة" else "Unable to share")
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = "${ayah.arabicText} ﴿${QuranSurahRepository.formatArabicDigits(ayah.numberInSurah)}﴾",
                                        fontFamily = CairoFamily,
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * 1.85f).sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (!isArabic && ayah.englishText.isNotBlank()) {
                                    Text(
                                        text = ayah.englishText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AnimatedVisibility(visible = showTafsirInline) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = if (isArabic) "التفسير الميسّر:" else "Al-Muyassar Tafsir:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = when {
                                                    !tafsir.isNullOrBlank() -> tafsir
                                                    quranReader.isLoadingTafsir -> if (isArabic) "جاري تحميل التفسير..." else "Loading Tafsir..."
                                                    else -> if (isArabic) "تأكد من الاتصال بالإنترنت لتحميل التفسير." else "Connect to internet to load Tafsir."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontSize = if (quranReader.lowVisionMode) 18.sp else 14.sp,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Prev / Next Surah Navigation buttons
                item(key = "surah_footer_nav") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (meta.number > 1) {
                            val prev = QuranSurahRepository.metaFor(meta.number - 1)
                            OutlinedButton(
                                onClick = { onOpenSurah(prev.number) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "السابقة: ${prev.nameAr}" else "Prev: ${prev.nameEn}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (meta.number < 114) {
                            val next = QuranSurahRepository.metaFor(meta.number + 1)
                            Button(
                                onClick = { onOpenSurah(next.number) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "التالية: ${next.nameAr}" else "Next: ${next.nameEn}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
fun AdhkarSubView(
    isArabic: Boolean,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableIntStateOf(0) }
    val counts = remember { mutableStateMapOf<String, Int>() }
    val list = if (filter == 0) AdhkarRepository.morningAdhkar else AdhkarRepository.eveningAdhkar

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "adhkar_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = stringResource(R.string.quran_tab_adhkar),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item(key = "adhkar_filter") {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = filter == 0,
                    onClick = { filter = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text(stringResource(R.string.adhkar_morning))
                }
                SegmentedButton(
                    selected = filter == 1,
                    onClick = { filter = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text(stringResource(R.string.adhkar_evening))
                }
            }
        }
        items(list, key = { it.id }, contentType = { "dhikr" }) { dhikr ->
            LightweightDhikrCard(
                item = dhikr,
                doneCount = counts[dhikr.id] ?: 0,
                isArabic = isArabic,
                onTap = {
                    val cur = counts[dhikr.id] ?: 0
                    if (cur < dhikr.targetCount) counts[dhikr.id] = cur + 1
                },
                onShare = {
                    val text = "${dhikr.arabicText}\n— ${if (isArabic) dhikr.referenceAr else dhikr.referenceEn}"
                    if (!safeShareText(context, text)) {
                        onShowMessage(if (isArabic) "تعذر المشاركة" else "Unable to share")
                    }
                }
            )
        }
    }
}

@Composable
private fun LightweightDhikrCard(
    item: DhikrItem,
    doneCount: Int,
    isArabic: Boolean,
    onTap: () -> Unit,
    onShare: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val completed = doneCount >= item.targetCount
    val interaction = remember { MutableInteractionSource() }

    Card(
        onClick = {
            if (!completed) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTap()
            }
        },
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .springPressScale(0.98f, interaction)
            .testTag("quran_dhikr_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (completed) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = item.arabicText,
                    fontFamily = CairoFamily,
                    fontSize = 19.sp,
                    lineHeight = 32.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!isArabic) {
                Text(
                    text = item.englishMeaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) item.referenceAr else item.referenceEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (completed) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = "$doneCount / ${item.targetCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (completed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TasbihSubView(
    isArabic: Boolean,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var presetIndex by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(0) }
    var sessionTotal by remember { mutableIntStateOf(0) }
    var customTarget by remember { mutableIntStateOf(33) }
    val preset = AdhkarRepository.tasbihPresets[presetIndex]
    val progress = (count.toFloat() / customTarget.toFloat()).coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val activeColor = MaterialTheme.colorScheme.primary
    val circleInteraction = remember { MutableInteractionSource() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tasbih_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                Text(
                    text = stringResource(R.string.quran_tab_tasbih),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        item(key = "tasbih_body") {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdhkarRepository.tasbihPresets.forEachIndexed { idx, p ->
                            FilterChip(
                                selected = idx == presetIndex,
                                onClick = {
                                    presetIndex = idx
                                    customTarget = p.target
                                    count = 0
                                },
                                label = { Text(if (isArabic) p.arabicText else p.englishText) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 99, 100).forEach { target ->
                            FilterChip(
                                selected = customTarget == target,
                                onClick = {
                                    customTarget = target
                                    if (count > target) count = 0
                                },
                                label = { Text("$target") }
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = preset.arabicText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = activeColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(224.dp)
                            .springPressScale(0.94f, circleInteraction)
                            .clip(CircleShape)
                            .clickable(interactionSource = circleInteraction, indication = null) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                sessionTotal++
                                count = if (count + 1 > customTarget) 1 else count + 1
                            }
                            .testTag("full_tasbih_tap_circle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                            drawArc(color = activeColor, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false, style = stroke)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                                color = activeColor
                            )
                            Text(
                                text = "/ $customTarget",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.tasbih_tap_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.tasbih_session_total, sessionTotal),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { count = 0 },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("full_tasbih_reset_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.timer_reset))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyVerseSubView(
    dailyVerse: DailyVerseUiState,
    isArabic: Boolean,
    onBack: () -> Unit,
    onToggleVersePlay: () -> Unit,
    onNextVerse: () -> Unit,
    onOpenSurah: (Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val hero = LocalHeroPalette.current
    val verse = dailyVerse.verse

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
            Text(
                text = stringResource(R.string.daily_verse_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(hero.start, hero.mid, hero.end)))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = verse.referenceLabel(isArabic),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = hero.accent
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = verse.arabicText,
                        fontFamily = CairoFamily,
                        fontSize = 24.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (!isArabic) {
                    Text(
                        text = verse.englishTranslation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onToggleVersePlay,
                        shape = RoundedCornerShape(14.dp),
                        color = hero.accent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (dailyVerse.isPlaying) AppIcons.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF1F1600)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (dailyVerse.isPlaying) stringResource(R.string.daily_verse_stop) else stringResource(R.string.daily_verse_listen),
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1F1600)
                            )
                        }
                    }
                    Surface(
                        onClick = { onOpenSurah(verse.surahNumber) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "السورة كاملة" else "Full Surah",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = onNextVerse) {
                        Text(if (isArabic) "آية أخرى" else "Next Verse", color = Color.White)
                    }
                    IconButton(
                        onClick = {
                            if (!safeShareText(context, "﴿ ${verse.arabicText} ﴾\n— ${verse.referenceLabel(isArabic)}")) {
                                onShowMessage(if (isArabic) "تعذر المشاركة" else "Unable to share")
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White)
                    }
                }
            }
        }
    }
}
