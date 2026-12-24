package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import com.example.quran.QuranSurahRepository
import com.example.ui.QuranAudioProgress
import com.example.ui.QuranReaderUiState
import com.example.ui.theme.AppIcons
import com.example.ui.theme.CairoFamily
import com.example.util.safeShareText
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

private data class QuranPlayerBackdropTheme(
    val nameAr: String,
    val nameEn: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val glowColor: Color,
    val accentGold: Color,
    val silhouetteColor: Color
)

private val quranPlayerThemes = listOf(
    QuranPlayerBackdropTheme(
        nameAr = "كعبة المسجد الحرام",
        nameEn = "Kaaba Amber Gold",
        topColor = Color(0xFF17130E),
        midColor = Color(0xFF6B4310),
        bottomColor = Color(0xFF8C5308),
        glowColor = Color(0xFFE7B661),
        accentGold = Color(0xFFF6D28B),
        silhouetteColor = Color(0xFF2B1B08)
    ),
    QuranPlayerBackdropTheme(
        nameAr = "الروضة الزمردية",
        nameEn = "Madinah Emerald",
        topColor = Color(0xFF071A15),
        midColor = Color(0xFF124638),
        bottomColor = Color(0xFF0E604A),
        glowColor = Color(0xFF56D4A7),
        accentGold = Color(0xFFF3CF82),
        silhouetteColor = Color(0xFF06251D)
    ),
    QuranPlayerBackdropTheme(
        nameAr = "ليلة الحرم",
        nameEn = "Haram Night",
        topColor = Color(0xFF090D1A),
        midColor = Color(0xFF1A2542),
        bottomColor = Color(0xFF131D36),
        glowColor = Color(0xFF7FA6F2),
        accentGold = Color(0xFFF0C97A),
        silhouetteColor = Color(0xFF091022)
    ),
    QuranPlayerBackdropTheme(
        nameAr = "سماء الفجر",
        nameEn = "Fajr Dawn",
        topColor = Color(0xFF11182E),
        midColor = Color(0xFF2A3B66),
        bottomColor = Color(0xFF5C4256),
        glowColor = Color(0xFFEFA57D),
        accentGold = Color(0xFFFBD5A6),
        silhouetteColor = Color(0xFF171B30)
    )
)

/**
 * Lightweight GPU-accelerated spring bounce feedback on press for pro tactile polish.
 */
fun Modifier.springPressScale(
    pressedScale: Float = 0.94f,
    interactionSource: MutableInteractionSource
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranFullScreenPlayer(
    quranReader: QuranReaderUiState,
    audioProgressFlow: StateFlow<QuranAudioProgress>,
    isArabic: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: (Int) -> Unit,
    onSeekTo: (Int) -> Unit,
    onSeekRelative: (Int) -> Unit,
    onNextSurah: () -> Unit,
    onPreviousSurah: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onCycleTheme: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onDownloadSurah: (String, Int) -> Unit,
    onSelectSurahFromQueue: (Int) -> Unit,
    onSelectReciter: (String) -> Unit,
    onOpenFullMushaf: (Int) -> Unit,
    onLoadTafsir: (Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    BackHandler { onCollapse() }

    val activeSurahNum = quranReader.playingSurahNumber ?: quranReader.openSurah?.meta?.number ?: 1
    val meta = remember(activeSurahNum) { QuranSurahRepository.metaFor(activeSurahNum) }
    val reciter = quranReader.activeReciter
    val theme = quranPlayerThemes[quranReader.playerThemeIndex.coerceIn(0, quranPlayerThemes.lastIndex)]
    val isDownloaded = quranReader.downloadedAudioByReciter[reciter.id]?.contains(activeSurahNum) == true
    val isDownloading = "${reciter.id}_$activeSurahNum" in quranReader.downloadingKeys

    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showTafsirSheet by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quran_fullscreen_player")
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to theme.topColor,
                        0.42f to theme.midColor,
                        1.0f to theme.bottomColor
                    )
                )
                val radialGlow = Brush.radialGradient(
                    colors = listOf(
                        theme.glowColor.copy(alpha = 0.28f),
                        theme.glowColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.44f),
                    radius = size.width * 0.85f
                )
                val archPath = Path()
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawRect(brush = radialGlow)

                    // Subtle geometric Kaaba / Masjid Al-Haram architectural silhouette
                    val cx = size.width * 0.5f
                    val baseY = size.height * 0.72f
                    val kaabaW = size.width * 0.72f
                    val kaabaH = size.height * 0.31f
                    val kaabaTop = baseY - kaabaH
                    val leftX = cx - kaabaW * 0.5f

                    // Two soft minaret silhouettes behind Kaaba
                    val minaretW = size.width * 0.045f
                    val minaretH = size.height * 0.13f
                    val leftMinX = cx - kaabaW * 0.24f
                    val rightMinX = cx + kaabaW * 0.20f
                    drawRoundRect(
                        color = theme.accentGold.copy(alpha = 0.13f),
                        topLeft = Offset(leftMinX, kaabaTop - minaretH),
                        size = Size(minaretW, minaretH + 24f),
                        cornerRadius = CornerRadius(minaretW * 0.5f, minaretW * 0.5f)
                    )
                    drawRoundRect(
                        color = theme.accentGold.copy(alpha = 0.13f),
                        topLeft = Offset(rightMinX, kaabaTop - minaretH * 0.92f),
                        size = Size(minaretW, minaretH + 24f),
                        cornerRadius = CornerRadius(minaretW * 0.5f, minaretW * 0.5f)
                    )

                    // Kaaba perspective faces (subtle architectural depth)
                    val leftFace = Path().apply {
                        moveTo(leftX, kaabaTop + 18f)
                        lineTo(cx, kaabaTop)
                        lineTo(cx, baseY)
                        lineTo(leftX, baseY - 12f)
                        close()
                    }
                    val rightFace = Path().apply {
                        moveTo(cx, kaabaTop)
                        lineTo(leftX + kaabaW, kaabaTop + 18f)
                        lineTo(leftX + kaabaW, baseY - 12f)
                        lineTo(cx, baseY)
                        close()
                    }
                    drawPath(leftFace, color = theme.silhouetteColor.copy(alpha = 0.72f))
                    drawPath(rightFace, color = theme.silhouetteColor.copy(alpha = 0.54f))

                    // Golden Kiswah calligraphy band across the upper third of the Kaaba
                    val bandY = kaabaTop + kaabaH * 0.24f
                    val bandH = kaabaH * 0.12f
                    val kiswahLeft = Path().apply {
                        moveTo(leftX, bandY + 14f)
                        lineTo(cx, bandY)
                        lineTo(cx, bandY + bandH)
                        lineTo(leftX, bandY + bandH + 14f)
                        close()
                    }
                    val kiswahRight = Path().apply {
                        moveTo(cx, bandY)
                        lineTo(leftX + kaabaW, bandY + 14f)
                        lineTo(leftX + kaabaW, bandY + bandH + 14f)
                        lineTo(cx, bandY + bandH)
                        close()
                    }
                    drawPath(kiswahLeft, color = theme.accentGold.copy(alpha = 0.34f))
                    drawPath(kiswahRight, color = theme.accentGold.copy(alpha = 0.24f))

                    // Soft Haram colonnade arches along the horizon
                    val archCount = 7
                    val archW = size.width / archCount
                    val archTopY = baseY - 26f
                    for (i in 0 until archCount) {
                        archPath.reset()
                        val ax = i * archW
                        archPath.moveTo(ax + 4f, baseY + 20f)
                        archPath.lineTo(ax + 4f, archTopY + 12f)
                        archPath.quadraticTo(ax + archW * 0.5f, archTopY - 14f, ax + archW - 4f, archTopY + 12f)
                        archPath.lineTo(ax + archW - 4f, baseY + 20f)
                        archPath.close()
                        drawPath(archPath, color = theme.accentGold.copy(alpha = 0.06f))
                    }

                    // Bottom atmospheric vignette so controls have 100% crisp contrast
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, theme.bottomColor.copy(alpha = 0.94f)),
                            startY = size.height * 0.58f,
                            endY = size.height * 0.85f
                        )
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Collapse button + Surah Name + Riwayah + Current Queue pill
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.testTag("quran_player_collapse_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.KeyboardArrowDown,
                            contentDescription = if (isArabic) "تصغير المشغل" else "Collapse player",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabic) meta.nameAr else meta.nameEn,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isArabic) reciter.riwayahAr else reciter.riwayahEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Outlined pill "القائمة الحالية" (Current Queue)
            Surface(
                onClick = { showQueueSheet = true },
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.24f),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.85f)),
                modifier = Modifier.testTag("quran_player_queue_pill")
            ) {
                Text(
                    text = if (isArabic) "القائمة الحالية" else "Current Queue",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp)
                )
            }

            Spacer(Modifier.weight(0.55f))

            // Live Ayah Frosted Card (isolated progress observer!)
            LiveAyahOverlayCard(
                quranReader = quranReader,
                audioProgressFlow = audioProgressFlow,
                isArabic = isArabic,
                onTapCard = {
                    onLoadTafsir(activeSurahNum)
                    showTafsirSheet = true
                }
            )

            Spacer(Modifier.weight(0.75f))

            // Reciter Name (clickable to switch reciter) + Playback Speed Pill
            Text(
                text = if (isArabic) reciter.nameAr else reciter.nameEn,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showReciterSheet = true }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("quran_player_reciter_btn")
            )

            Spacer(Modifier.height(8.dp))

            val speedLabel = String.format(Locale.US, "%.2gx", quranReader.playbackSpeed)
            Surface(
                onClick = onCycleSpeed,
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.25f),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.85f)),
                modifier = Modifier.testTag("quran_player_speed_btn")
            ) {
                Text(
                    text = if (isArabic) "سرعة التلاوة $speedLabel" else "Speed $speedLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Theme Palette (left) + Sleep Timer (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("quran_player_theme_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Palette,
                        contentDescription = if (isArabic) "تغيير سمة المشغل" else "Switch player theme",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (quranReader.sleepTimerRemainingSec > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = theme.accentGold.copy(alpha = 0.24f)
                        ) {
                            Text(
                                text = formatPlayerMmSs(quranReader.sleepTimerRemainingSec * 1000),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = theme.accentGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSleepSheet = true },
                        modifier = Modifier.testTag("quran_player_sleep_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.Timer,
                            contentDescription = if (isArabic) "مؤقت النوم" else "Sleep timer",
                            tint = if (quranReader.sleepTimerRemainingSec > 0) theme.accentGold else Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Isolated Progress Scrubber (only this subtree ticks every 500ms!)
            IsolatedPlayerScrubber(
                audioProgressFlow = audioProgressFlow,
                onSeekTo = onSeekTo
            )

            Spacer(Modifier.height(8.dp))

            // Main 7-Button Transport Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("quran_player_shuffle_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Shuffle,
                        contentDescription = if (isArabic) "عشوائي" else "Shuffle",
                        tint = if (quranReader.shuffleMode) theme.accentGold else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    IconButton(
                        onClick = onPreviousSurah,
                        modifier = Modifier.testTag("quran_player_prev_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.SkipPrevious,
                            contentDescription = if (isArabic) "السورة السابقة" else "Previous Surah",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { onSeekRelative(-10_000) },
                    modifier = Modifier.testTag("quran_player_rew10_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Replay10,
                        contentDescription = if (isArabic) "ترجيع ١٠ ثوان" else "Rewind 10s",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Large Tactile Play/Pause Button with Spring Bounce
                val playInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { onTogglePlayPause(activeSurahNum) },
                    interactionSource = playInteraction,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(68.dp)
                        .springPressScale(0.90f, playInteraction)
                        .testTag("quran_player_play_pause_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (quranReader.isAudioLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            AnimatedContent(
                                targetState = quranReader.isAudioPlaying,
                                transitionSpec = {
                                    fadeIn(tween(140)) togetherWith fadeOut(tween(110))
                                },
                                label = "play_pause_icon"
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) AppIcons.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) {
                                        if (isArabic) "إيقاف مؤقت" else "Pause"
                                    } else {
                                        if (isArabic) "تشغيل" else "Play"
                                    },
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = { onSeekRelative(10_000) },
                    modifier = Modifier.testTag("quran_player_fwd10_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Forward10,
                        contentDescription = if (isArabic) "تقديم ١٠ ثوان" else "Forward 10s",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    IconButton(
                        onClick = onNextSurah,
                        modifier = Modifier.testTag("quran_player_next_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.SkipNext,
                            contentDescription = if (isArabic) "السورة التالية" else "Next Surah",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleRepeat,
                    modifier = Modifier.testTag("quran_player_repeat_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.Repeat,
                        contentDescription = if (isArabic) "تكرار السورة" else "Repeat Surah",
                        tint = if (quranReader.repeatCurrentSurah) theme.accentGold else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom 4-Action Utility Bar (Download, Full Mushaf, Safe Share, Tafsir)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onDownloadSurah(reciter.id, activeSurahNum) },
                    modifier = Modifier.testTag("quran_player_download_btn")
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            color = theme.accentGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isDownloaded) AppIcons.DownloadDone else AppIcons.Download,
                            contentDescription = if (isArabic) "تحميل بدون إنترنت" else "Download offline",
                            tint = if (isDownloaded) theme.accentGold else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        onCollapse()
                        onOpenFullMushaf(activeSurahNum)
                    },
                    modifier = Modifier.testTag("quran_player_mushaf_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.QueueMusic,
                        contentDescription = if (isArabic) "فتح المصحف الكامل" else "Open full Mushaf",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val shareBody = if (isArabic) {
                            "أستمع الآن إلى سورة ${meta.nameAr} بصوت القارئ ${reciter.nameAr} (${reciter.riwayahAr})\nعبر تطبيق منبه الفجر"
                        } else {
                            "Listening to Surah ${meta.nameEn} recited by ${reciter.nameEn} (${reciter.riwayahEn}) on Fajr Alarm"
                        }
                        if (!safeShareText(context, shareBody, meta.nameAr)) {
                            onShowMessage(if (isArabic) "تعذر فتح قائمة المشاركة" else "Unable to share right now")
                        }
                    },
                    modifier = Modifier.testTag("quran_player_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = if (isArabic) "مشاركة التلاوة" else "Share recitation",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onLoadTafsir(activeSurahNum)
                        showTafsirSheet = true
                    },
                    modifier = Modifier.testTag("quran_player_tafsir_btn")
                ) {
                    Icon(
                        imageVector = AppIcons.MenuBook,
                        contentDescription = if (isArabic) "التفسير الميسر" else "Tafsir",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    // Current Queue 114-Surah Bottom Sheet
    if (showQueueSheet) {
        var search by remember { mutableStateOf("") }
        val filtered = remember(search) {
            val q = search.trim()
            if (q.isEmpty()) QuranSurahRepository.allSurahs
            else QuranSurahRepository.allSurahs.filter {
                it.nameAr.contains(q) || it.nameEn.contains(q, ignoreCase = true) || it.number.toString() == q
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (isArabic) "القائمة الحالية — ١١٤ سورة" else "Current Queue — 114 Surahs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(if (isArabic) "ابحث عن سورة..." else "Search Surah...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.number }, contentType = { "queue_surah" }) { s ->
                        val isCurrent = s.number == activeSurahNum
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSelectSurahFromQueue(s.number)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (isArabic) QuranSurahRepository.formatArabicDigits(s.number) else s.number.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = if (isArabic) "سورة ${s.nameAr}" else s.nameEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isArabic) "${QuranSurahRepository.formatArabicDigits(s.ayahCount)} آية" else "${s.ayahCount} Ayahs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = AppIcons.VolumeUp,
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

    // Sleep Timer Quick Picker Sheet
    if (showSleepSheet) {
        ModalBottomSheet(onDismissRequest = { showSleepSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isArabic) "مؤقت إيقاف التلاوة" else "Recitation Sleep Timer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val presets = listOf(0, 10, 15, 30, 45, 60)
                presets.forEach { mins ->
                    Surface(
                        onClick = {
                            onSetSleepTimer(mins)
                            showSleepSheet = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                mins == 0 -> if (isArabic) "إيقاف المؤقت" else "Turn Off Timer"
                                isArabic -> "بعد ${QuranSurahRepository.formatArabicDigits(mins)} دقيقة"
                                else -> "Stop after $mins minutes"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Quick Reciter Switcher Sheet
    if (showReciterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReciterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (isArabic) "اختر القارئ" else "Choose Reciter",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(QuranSurahRepository.reciters, key = { it.id }, contentType = { "player_reciter" }) { r ->
                        val selected = r.id == reciter.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSelectReciter(r.id)
                                    showReciterSheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) r.nameAr else r.nameEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) r.riwayahAr else r.riwayahEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    // Live Tafsir Sheet
    if (showTafsirSheet) {
        LaunchedEffect(activeSurahNum) {
            onLoadTafsir(activeSurahNum)
        }
        ModalBottomSheet(
            onDismissRequest = { showTafsirSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                Text(
                    text = if (isArabic) "التفسير الميسّر — سورة ${meta.nameAr}" else "Al-Muyassar Tafsir — ${meta.nameEn}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                val ayahs = quranReader.openSurah?.takeIf { it.meta.number == activeSurahNum }?.ayahs.orEmpty()
                if (quranReader.isLoadingTafsir || ayahs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(ayahs, key = { it.numberInSurah }, contentType = { "tafsir_ayah" }) { ayah ->
                            val tafsirText = quranReader.tafsirByAyah[ayah.numberInSurah].orEmpty()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${ayah.arabicText} ﴿${QuranSurahRepository.formatArabicDigits(ayah.numberInSurah)}﴾",
                                    fontFamily = CairoFamily,
                                    fontSize = if (quranReader.lowVisionMode) 24.sp else 19.sp,
                                    lineHeight = if (quranReader.lowVisionMode) 36.sp else 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (tafsirText.isNotBlank()) {
                                    Text(
                                        text = tafsirText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = if (quranReader.lowVisionMode) 18.sp else 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveAyahOverlayCard(
    quranReader: QuranReaderUiState,
    audioProgressFlow: StateFlow<QuranAudioProgress>,
    isArabic: Boolean,
    onTapCard: () -> Unit
) {
    val progress by audioProgressFlow.collectAsStateWithLifecycle()
    val playingNum = quranReader.playingSurahNumber ?: quranReader.openSurah?.meta?.number ?: 1
    val loaded = quranReader.openSurah?.takeIf { it.meta.number == playingNum }
    val ayahs = loaded?.ayahs.orEmpty()
    val activeIdx = remember(ayahs, progress.positionMs, progress.durationMs) {
        QuranSurahRepository.estimateActiveAyahIndex(ayahs, progress.positionMs, progress.durationMs)
    }
    val activeAyah = ayahs.getOrNull(activeIdx)

    Surface(
        onClick = onTapCard,
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_player_live_ayah_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            if (activeAyah == null) {
                Text(
                    text = QuranSurahRepository.BASMALAH,
                    fontFamily = CairoFamily,
                    fontSize = if (quranReader.lowVisionMode) 28.sp else 23.sp,
                    lineHeight = if (quranReader.lowVisionMode) 42.sp else 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            } else {
                AnimatedContent(
                    targetState = activeAyah,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 6 }) togetherWith
                            (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 6 })
                    },
                    label = "live_ayah_crossfade"
                ) { ayah ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${ayah.arabicText} ﴿${QuranSurahRepository.formatArabicDigits(ayah.numberInSurah)}﴾",
                            fontFamily = CairoFamily,
                            fontSize = if (quranReader.lowVisionMode) 28.sp else 22.sp,
                            lineHeight = if (quranReader.lowVisionMode) 42.sp else 35.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isArabic && ayah.englishText.isNotBlank()) {
                            Text(
                                text = ayah.englishText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IsolatedPlayerScrubber(
    audioProgressFlow: StateFlow<QuranAudioProgress>,
    onSeekTo: (Int) -> Unit
) {
    val progress by audioProgressFlow.collectAsStateWithLifecycle()
    val duration = progress.durationMs.coerceAtLeast(1)
    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    val displayPos = if (isDragging) dragPos.toInt() else progress.positionMs.coerceIn(0, duration)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = formatPlayerMmSs(displayPos),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Slider(
            value = displayPos.toFloat(),
            onValueChange = {
                isDragging = true
                dragPos = it
            },
            onValueChangeFinished = {
                isDragging = false
                onSeekTo(dragPos.toInt())
            },
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("quran_player_scrubber")
        )
        Text(
            text = formatPlayerMmSs(progress.durationMs),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

internal fun formatPlayerMmSs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
