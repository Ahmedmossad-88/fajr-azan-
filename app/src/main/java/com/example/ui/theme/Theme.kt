package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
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

private val DarkColorScheme = darkColorScheme(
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
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = buildAppTypography(isArabic = isArabic)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = FajrShapes,
        content = content
    )
}
