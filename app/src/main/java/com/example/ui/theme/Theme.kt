package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.data.AppPageThemeKey
import com.example.data.CustomThemeConfig

@Immutable
data class IslamicThemePreset(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val accentLight: Color,
    val accentDark: Color,
    val surfaceTintLight: Color,
    val surfaceTintDark: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroGold: Color
)

@Immutable
data class HeroPalette(
    val start: Color = IslamicHeroDeepEmerald,
    val mid: Color = IslamicHeroMidEmerald,
    val end: Color = IslamicHeroNightTeal,
    val accent: Color = IslamicMakkahGold
)

val LocalHeroPalette = staticCompositionLocalOf { HeroPalette() }

object IslamicThemePresets {
    val all: List<IslamicThemePreset> = listOf(
        IslamicThemePreset(
            id = "emerald_gold",
            nameEn = "Makkah Emerald",
            nameAr = "زمرد مكة والذهب",
            primaryLight = DawnLightPrimary,
            primaryDark = DawnDarkPrimary,
            accentLight = DawnLightSecondary,
            accentDark = DawnDarkSecondary,
            surfaceTintLight = DawnLightBackground,
            surfaceTintDark = DawnDarkBackground,
            heroStart = IslamicHeroDeepEmerald,
            heroMid = IslamicHeroMidEmerald,
            heroEnd = IslamicHeroNightTeal,
            heroGold = IslamicMakkahGold
        ),
        IslamicThemePreset(
            id = "midnight_sapphire",
            nameEn = "Midnight Sapphire",
            nameAr = "ياقوت الليل",
            primaryLight = Color(0xFF1D4ED8),
            primaryDark = Color(0xFF93C5FD),
            accentLight = Color(0xFF0E7490),
            accentDark = Color(0xFF67E8F9),
            surfaceTintLight = Color(0xFFF3F6FC),
            surfaceTintDark = Color(0xFF080E1C),
            heroStart = Color(0xFF0C1E4A),
            heroMid = Color(0xFF1A3A7A),
            heroEnd = Color(0xFF0A1633),
            heroGold = Color(0xFFFDE68A)
        ),
        IslamicThemePreset(
            id = "medina_rose",
            nameEn = "Medina Rose",
            nameAr = "ورد المدينة والرمال",
            primaryLight = Color(0xFF9D3456),
            primaryDark = Color(0xFFF9A8C6),
            accentLight = Color(0xFFB4692D),
            accentDark = Color(0xFFF6C28B),
            surfaceTintLight = Color(0xFFFDF6F3),
            surfaceTintDark = Color(0xFF1A0D12),
            heroStart = Color(0xFF5A1830),
            heroMid = Color(0xFF832747),
            heroEnd = Color(0xFF3E1022),
            heroGold = Color(0xFFFCD9A8)
        ),
        IslamicThemePreset(
            id = "royal_amber",
            nameEn = "Royal Amber",
            nameAr = "عنبر ملكي",
            primaryLight = Color(0xFF9A5B13),
            primaryDark = Color(0xFFF5C16C),
            accentLight = Color(0xFF1E6B52),
            accentDark = Color(0xFF5AD2A7),
            surfaceTintLight = Color(0xFFFBF7EE),
            surfaceTintDark = Color(0xFF16110A),
            heroStart = Color(0xFF4A2B08),
            heroMid = Color(0xFF754612),
            heroEnd = Color(0xFF2E1A06),
            heroGold = Color(0xFFFFE09E)
        ),
        IslamicThemePreset(
            id = "andalusian_teal",
            nameEn = "Andalusian Teal",
            nameAr = "فيروز الأندلس",
            primaryLight = Color(0xFF0F766E),
            primaryDark = Color(0xFF5EEAD4),
            accentLight = Color(0xFFC27803),
            accentDark = Color(0xFFFBD38D),
            surfaceTintLight = Color(0xFFF1F9F8),
            surfaceTintDark = Color(0xFF071617),
            heroStart = Color(0xFF073B3A),
            heroMid = Color(0xFF0F5E5B),
            heroEnd = Color(0xFF062A2D),
            heroGold = Color(0xFFFDE08D)
        ),
        IslamicThemePreset(
            id = "minimal_slate",
            nameEn = "Serene Slate",
            nameAr = "أردواز هادئ",
            primaryLight = Color(0xFF334155),
            primaryDark = Color(0xFFCBD5E1),
            accentLight = Color(0xFF0F766E),
            accentDark = Color(0xFF5EEAD4),
            surfaceTintLight = Color(0xFFF5F6F8),
            surfaceTintDark = Color(0xFF0B0F14),
            heroStart = Color(0xFF1E293B),
            heroMid = Color(0xFF334155),
            heroEnd = Color(0xFF0F172A),
            heroGold = Color(0xFFE2E8F0)
        )
    )

    val quickSwatches: List<Color> = listOf(
        Color(0xFF0B6E4F), // Emerald
        Color(0xFF0F766E), // Teal
        Color(0xFF1D4ED8), // Sapphire
        Color(0xFF3730A3), // Indigo
        Color(0xFF6D28D9), // Royal Purple
        Color(0xFF9D3456), // Medina Rose
        Color(0xFFBE123C), // Crimson
        Color(0xFFB45309), // Amber
        Color(0xFFB6811E), // Makkah Gold
        Color(0xFF3F6212), // Olive
        Color(0xFF155E75), // Ocean Cyan
        Color(0xFF334155), // Slate
        Color(0xFF7C2D12), // Terracotta
        Color(0xFF4D7C0F), // Leaf
        Color(0xFF0369A1), // Sky
        Color(0xFF86198F), // Plum
        Color(0xFF92400E), // Bronze
        Color(0xFF065F46)  // Forest
    )

    fun findById(id: String): IslamicThemePreset =
        all.firstOrNull { it.id == id } ?: all.first()
}

private val DefaultLightColorScheme = lightColorScheme(
    primary = DawnLightPrimary,
    onPrimary = DawnLightOnPrimary,
    primaryContainer = DawnLightPrimaryContainer,
    onPrimaryContainer = DawnLightOnPrimaryContainer,
    secondary = DawnLightSecondary,
    onSecondary = DawnLightOnSecondary,
    secondaryContainer = DawnLightSecondaryContainer,
    onSecondaryContainer = DawnLightOnSecondaryContainer,
    tertiary = DawnLightTertiary,
    onTertiary = DawnLightOnTertiary,
    tertiaryContainer = DawnLightTertiaryContainer,
    onTertiaryContainer = DawnLightOnTertiaryContainer,
    background = DawnLightBackground,
    onBackground = DawnLightOnBackground,
    surface = DawnLightSurface,
    onSurface = DawnLightOnSurface,
    surfaceVariant = DawnLightSurfaceVariant,
    onSurfaceVariant = DawnLightOnSurfaceVariant,
    surfaceContainer = DawnLightSurfaceContainer,
    surfaceContainerHigh = DawnLightSurfaceContainerHigh,
    surfaceContainerLow = DawnLightSurfaceContainerLow,
    outline = DawnLightOutline,
    outlineVariant = DawnLightOutlineVariant,
    error = DawnLightError,
    errorContainer = DawnLightErrorContainer,
    onErrorContainer = DawnLightOnErrorContainer
)

private val DefaultDarkColorScheme = darkColorScheme(
    primary = DawnDarkPrimary,
    onPrimary = DawnDarkOnPrimary,
    primaryContainer = DawnDarkPrimaryContainer,
    onPrimaryContainer = DawnDarkOnPrimaryContainer,
    secondary = DawnDarkSecondary,
    onSecondary = DawnDarkOnSecondary,
    secondaryContainer = DawnDarkSecondaryContainer,
    onSecondaryContainer = DawnDarkOnSecondaryContainer,
    tertiary = DawnDarkTertiary,
    onTertiary = DawnDarkOnTertiary,
    tertiaryContainer = DawnDarkTertiaryContainer,
    onTertiaryContainer = DawnDarkOnTertiaryContainer,
    background = DawnDarkBackground,
    onBackground = DawnDarkOnBackground,
    surface = DawnDarkSurface,
    onSurface = DawnDarkOnSurface,
    surfaceVariant = DawnDarkSurfaceVariant,
    onSurfaceVariant = DawnDarkOnSurfaceVariant,
    surfaceContainer = DawnDarkSurfaceContainer,
    surfaceContainerHigh = DawnDarkSurfaceContainerHigh,
    surfaceContainerLow = DawnDarkSurfaceContainerLow,
    outline = DawnDarkOutline,
    outlineVariant = DawnDarkOutlineVariant,
    error = DawnDarkError,
    errorContainer = DawnDarkErrorContainer,
    onErrorContainer = DawnDarkOnErrorContainer
)

private fun contrastOnColor(bg: Color): Color =
    if (bg.luminance() > 0.42f) Color(0xFF101815) else Color(0xFFFFFFFF)

private fun normalizeSeedForMode(seed: Color, darkTheme: Boolean): Color {
    val lum = seed.luminance()
    return if (darkTheme) {
        if (lum < 0.34f) lerp(seed, Color.White, 0.42f) else seed
    } else {
        if (lum > 0.58f) lerp(seed, Color.Black, 0.38f) else seed
    }
}

fun buildDynamicThemeBundle(
    darkTheme: Boolean,
    customTheme: CustomThemeConfig,
    activePage: AppPageThemeKey? = null
): Pair<ColorScheme, HeroPalette> {
    val pageOverrideArgb = activePage?.let { customTheme.pageAccentOverrides[it] }
    val isDefaultEmerald = customTheme.presetId == "emerald_gold" &&
        customTheme.customPrimaryArgb == null &&
        customTheme.customAccentArgb == null &&
        customTheme.customSurfaceTintArgb == null &&
        pageOverrideArgb == null

    if (isDefaultEmerald) {
        return Pair(
            if (darkTheme) DefaultDarkColorScheme else DefaultLightColorScheme,
            HeroPalette()
        )
    }

    val preset = IslamicThemePresets.findById(customTheme.presetId)
    val basePrimaryRaw = when {
        pageOverrideArgb != null -> Color(pageOverrideArgb)
        customTheme.customPrimaryArgb != null -> Color(customTheme.customPrimaryArgb)
        else -> if (darkTheme) preset.primaryDark else preset.primaryLight
    }
    val baseAccentRaw = when {
        customTheme.customAccentArgb != null -> Color(customTheme.customAccentArgb)
        else -> if (darkTheme) preset.accentDark else preset.accentLight
    }
    val baseSurfaceTint = when {
        customTheme.customSurfaceTintArgb != null -> Color(customTheme.customSurfaceTintArgb)
        else -> if (darkTheme) preset.surfaceTintDark else preset.surfaceTintLight
    }

    val primary = if (pageOverrideArgb != null || customTheme.customPrimaryArgb != null) {
        normalizeSeedForMode(basePrimaryRaw, darkTheme)
    } else {
        basePrimaryRaw
    }
    val secondary = if (customTheme.customAccentArgb != null) {
        normalizeSeedForMode(baseAccentRaw, darkTheme)
    } else {
        baseAccentRaw
    }

    val heroPalette = if (pageOverrideArgb != null || customTheme.customPrimaryArgb != null) {
        val rawHeroSeed = pageOverrideArgb?.let { Color(it) } ?: Color(customTheme.customPrimaryArgb!!)
        HeroPalette(
            start = lerp(rawHeroSeed, Color(0xFF04090A), 0.58f),
            mid = lerp(rawHeroSeed, Color(0xFF071113), 0.28f),
            end = lerp(rawHeroSeed, Color(0xFF020608), 0.68f),
            accent = lerp(baseAccentRaw, Color(0xFFFFF3C4), 0.55f)
        )
    } else {
        HeroPalette(
            start = preset.heroStart,
            mid = preset.heroMid,
            end = preset.heroEnd,
            accent = preset.heroGold
        )
    }

    val scheme = if (darkTheme) {
        val bg = lerp(Color(0xFF090F0E), baseSurfaceTint, 0.28f)
        val surface = lerp(bg, Color.White, 0.04f)
        val surfaceLow = lerp(bg, Color.White, 0.025f)
        val surfaceCont = lerp(bg, Color.White, 0.06f)
        val surfaceHigh = lerp(bg, Color.White, 0.11f)
        val surfaceHighest = lerp(bg, Color.White, 0.16f)
        val primaryCont = lerp(primary, Color.Black, 0.68f)
        val secondaryCont = lerp(secondary, Color.Black, 0.68f)
        val outline = lerp(primary, Color(0xFF8EA39B), 0.55f).copy(alpha = 0.45f)

        darkColorScheme(
            primary = primary,
            onPrimary = contrastOnColor(primary),
            primaryContainer = primaryCont,
            onPrimaryContainer = lerp(primary, Color.White, 0.72f),
            secondary = secondary,
            onSecondary = contrastOnColor(secondary),
            secondaryContainer = secondaryCont,
            onSecondaryContainer = lerp(secondary, Color.White, 0.72f),
            tertiary = lerp(primary, secondary, 0.5f),
            onTertiary = contrastOnColor(lerp(primary, secondary, 0.5f)),
            tertiaryContainer = lerp(primaryCont, secondaryCont, 0.5f),
            onTertiaryContainer = Color(0xFFE6F4F1),
            background = bg,
            onBackground = Color(0xFFF2F6F4),
            surface = surface,
            onSurface = Color(0xFFF2F6F4),
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = Color(0xFFA7BAB2),
            surfaceContainer = surfaceCont,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            surfaceContainerLow = surfaceLow,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f),
            error = DawnDarkError,
            errorContainer = DawnDarkErrorContainer,
            onErrorContainer = DawnDarkOnErrorContainer
        )
    } else {
        val bg = lerp(Color(0xFFFAF9F6), baseSurfaceTint, 0.35f)
        val surface = lerp(Color.White, baseSurfaceTint, 0.10f)
        val surfaceLow = lerp(Color(0xFFF4F2EC), baseSurfaceTint, 0.25f)
        val surfaceCont = lerp(Color.White, baseSurfaceTint, 0.16f)
        val surfaceHigh = lerp(Color(0xFFEBE7DC), baseSurfaceTint, 0.28f)
        val surfaceHighest = lerp(Color(0xFFE2DDD1), baseSurfaceTint, 0.32f)
        val primaryCont = lerp(primary, Color.White, 0.84f)
        val secondaryCont = lerp(secondary, Color.White, 0.84f)
        val outline = lerp(primary, Color(0xFF7B857F), 0.65f).copy(alpha = 0.45f)

        lightColorScheme(
            primary = primary,
            onPrimary = contrastOnColor(primary),
            primaryContainer = primaryCont,
            onPrimaryContainer = lerp(primary, Color.Black, 0.45f),
            secondary = secondary,
            onSecondary = contrastOnColor(secondary),
            secondaryContainer = secondaryCont,
            onSecondaryContainer = lerp(secondary, Color.Black, 0.45f),
            tertiary = lerp(primary, secondary, 0.5f),
            onTertiary = contrastOnColor(lerp(primary, secondary, 0.5f)),
            tertiaryContainer = lerp(primaryCont, secondaryCont, 0.5f),
            onTertiaryContainer = Color(0xFF102A26),
            background = bg,
            onBackground = Color(0xFF121F1A),
            surface = surface,
            onSurface = Color(0xFF121F1A),
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = Color(0xFF4F615A),
            surfaceContainer = surfaceCont,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            surfaceContainerLow = surfaceLow,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f),
            error = DawnLightError,
            errorContainer = DawnLightErrorContainer,
            onErrorContainer = DawnLightOnErrorContainer
        )
    }

    return Pair(scheme, heroPalette)
}

fun Color.toHexRgbString(): String {
    val rgb = this.toArgb() and 0xFFFFFF
    return String.format(java.util.Locale.US, "#%06X", rgb)
}

fun parseHexColorOrNull(raw: String): Color? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

val FajrShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FajrAlarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    customTheme: CustomThemeConfig = CustomThemeConfig(),
    activePage: AppPageThemeKey? = null,
    content: @Composable () -> Unit
) {
    val (targetScheme, heroPalette) = remember(darkTheme, customTheme, activePage) {
        buildDynamicThemeBundle(
            darkTheme = darkTheme,
            customTheme = customTheme,
            activePage = activePage
        )
    }

    val typography = buildAppTypography(isArabic = isArabic)
    CompositionLocalProvider(LocalHeroPalette provides heroPalette) {
        MaterialTheme(
            colorScheme = targetScheme,
            typography = typography,
            shapes = FajrShapes,
            content = content
        )
    }
}
