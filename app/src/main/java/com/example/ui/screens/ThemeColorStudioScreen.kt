package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppPageThemeKey
import com.example.data.CustomThemeConfig
import com.example.data.ThemeModePref
import com.example.ui.theme.AppIcons
import com.example.ui.theme.IslamicThemePresets
import com.example.ui.theme.LocalHeroPalette
import com.example.ui.theme.buildDynamicThemeBundle
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.toHexRgbString

private enum class CustomColorRole { PRIMARY, ACCENT, SURFACE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeColorStudioScreen(
    themeMode: ThemeModePref,
    customTheme: CustomThemeConfig,
    isDarkTheme: Boolean,
    isArabic: Boolean,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeModePref) -> Unit,
    onSelectPreset: (String) -> Unit,
    onSetCustomGlobalColors: (Int?, Int?, Int?) -> Unit,
    onSetPageAccentColor: (AppPageThemeKey, Int?) -> Unit,
    onResetTheme: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Presets, 1 = Global Custom, 2 = Per-Page
    var activeRole by remember { mutableStateOf(CustomColorRole.PRIMARY) }
    var selectedPageKey by remember { mutableStateOf(AppPageThemeKey.HOME) }

    val hero = LocalHeroPalette.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.color_studio_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.color_studio_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("color_studio_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onResetTheme,
                        modifier = Modifier.testTag("color_studio_reset_btn")
                    ) {
                        Icon(
                            AppIcons.RestartAlt,
                            contentDescription = stringResource(R.string.color_studio_reset)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Preview Card (reflects active page override when in Per-Page tab)
            item(key = "live_preview") {
                val previewPage = if (activeTab == 2) selectedPageKey else null
                val (previewScheme, previewHero) = buildDynamicThemeBundle(
                    darkTheme = isDarkTheme,
                    customTheme = customTheme,
                    activePage = previewPage
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(previewHero.start, previewHero.mid, previewHero.end)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    AppIcons.Palette,
                                    contentDescription = null,
                                    tint = previewHero.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.color_studio_live_preview),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = previewHero.accent
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = previewScheme.primary
                            ) {
                                Text(
                                    text = previewScheme.primary.toHexRgbString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = if (previewPage != null) {
                                "${stringResource(R.string.app_name)} • ${pageDisplayLabel(previewPage)}"
                            } else {
                                stringResource(R.string.app_name)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewScheme.primary
                            ) {
                                Text(
                                    text = stringResource(R.string.prayer_fajr),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = previewScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewScheme.secondary
                            ) {
                                Text(
                                    text = stringResource(R.string.prayer_dhuhr),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = previewScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "04:45",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Theme Mode Row (Light / Dark / System)
            item(key = "theme_mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeModePref.SYSTEM to R.string.theme_system,
                        ThemeModePref.LIGHT to R.string.theme_light,
                        ThemeModePref.DARK to R.string.theme_dark
                    ).forEach { (pref, labelRes) ->
                        FilterChip(
                            selected = themeMode == pref,
                            onClick = { onSetThemeMode(pref) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_mode_${pref.name}")
                        )
                    }
                }
            }

            // 3-way Segmented Switch: Presets | Custom Picker | Per-Page
            item(key = "studio_tabs") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        modifier = Modifier.testTag("studio_tab_presets")
                    ) {
                        Text(stringResource(R.string.color_studio_tab_presets), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        modifier = Modifier.testTag("studio_tab_custom")
                    ) {
                        Text(stringResource(R.string.color_studio_tab_custom), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        modifier = Modifier.testTag("studio_tab_pages")
                    ) {
                        Text(stringResource(R.string.color_studio_tab_pages), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    // Curated Islamic Presets (2-column grid rows)
                    item(key = "presets_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            IslamicThemePresets.all.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        val isSelected = customTheme.presetId == preset.id &&
                                            customTheme.customPrimaryArgb == null
                                        Card(
                                            onClick = { onSelectPreset(preset.id) },
                                            shape = RoundedCornerShape(18.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                            ),
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("preset_theme_${preset.id}")
                                        ) {
                                            Column {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(54.dp)
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(preset.heroStart, preset.heroMid, preset.heroEnd)
                                                            )
                                                        )
                                                        .padding(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.align(Alignment.CenterStart),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Box(
                                                            Modifier
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(preset.primaryLight)
                                                                .border(1.5.dp, Color.White, CircleShape)
                                                        )
                                                        Box(
                                                            Modifier
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(preset.heroGold)
                                                                .border(1.5.dp, Color.White, CircleShape)
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            Icons.Filled.CheckCircle,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier
                                                                .size(20.dp)
                                                                .align(Alignment.TopEnd)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = if (isArabic) preset.nameAr else preset.nameEn,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (rowPresets.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Global Free Custom Color Picker
                    item(key = "custom_role_picker") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.color_studio_pick_role),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = activeRole == CustomColorRole.PRIMARY,
                                        onClick = { activeRole = CustomColorRole.PRIMARY },
                                        label = { Text(stringResource(R.string.color_role_primary)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = activeRole == CustomColorRole.ACCENT,
                                        onClick = { activeRole = CustomColorRole.ACCENT },
                                        label = { Text(stringResource(R.string.color_role_accent)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = activeRole == CustomColorRole.SURFACE,
                                        onClick = { activeRole = CustomColorRole.SURFACE },
                                        label = { Text(stringResource(R.string.color_role_surface)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                val currentPreset = IslamicThemePresets.findById(customTheme.presetId)
                                val currentColor = when (activeRole) {
                                    CustomColorRole.PRIMARY -> customTheme.customPrimaryArgb?.let { Color(it) }
                                        ?: currentPreset.primaryLight
                                    CustomColorRole.ACCENT -> customTheme.customAccentArgb?.let { Color(it) }
                                        ?: currentPreset.accentLight
                                    CustomColorRole.SURFACE -> customTheme.customSurfaceTintArgb?.let { Color(it) }
                                        ?: currentPreset.surfaceTintLight
                                }

                                FreeColorPickerPanel(
                                    currentColor = currentColor,
                                    onColorPicked = { picked ->
                                        val argb = picked.toArgb()
                                        when (activeRole) {
                                            CustomColorRole.PRIMARY -> onSetCustomGlobalColors(
                                                argb,
                                                customTheme.customAccentArgb,
                                                customTheme.customSurfaceTintArgb
                                            )
                                            CustomColorRole.ACCENT -> onSetCustomGlobalColors(
                                                customTheme.customPrimaryArgb ?: currentPreset.primaryLight.toArgb(),
                                                argb,
                                                customTheme.customSurfaceTintArgb
                                            )
                                            CustomColorRole.SURFACE -> onSetCustomGlobalColors(
                                                customTheme.customPrimaryArgb ?: currentPreset.primaryLight.toArgb(),
                                                customTheme.customAccentArgb,
                                                argb
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Per-Page Color Customization
                    item(key = "per_page_selector") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.color_studio_per_page_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppPageThemeKey.entries.forEach { pageKey ->
                                    val overrideColor = customTheme.pageAccentOverrides[pageKey]?.let { Color(it) }
                                    FilterChip(
                                        selected = selectedPageKey == pageKey,
                                        onClick = { selectedPageKey = pageKey },
                                        leadingIcon = {
                                            if (overrideColor != null) {
                                                Box(
                                                    Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(overrideColor)
                                                )
                                            } else {
                                                Icon(
                                                    pageIcon(pageKey),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        },
                                        label = { Text(pageDisplayLabel(pageKey)) },
                                        modifier = Modifier.testTag("page_color_chip_${pageKey.name.lowercase()}")
                                    )
                                }
                            }

                            val activeOverrideArgb = customTheme.pageAccentOverrides[selectedPageKey]
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                pageIcon(selectedPageKey),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column {
                                                Text(
                                                    text = pageDisplayLabel(selectedPageKey),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (activeOverrideArgb != null) {
                                                        Color(activeOverrideArgb).toHexRgbString()
                                                    } else {
                                                        stringResource(R.string.color_studio_following_global)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (activeOverrideArgb != null) {
                                            OutlinedButton(
                                                onClick = { onSetPageAccentColor(selectedPageKey, null) },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("page_color_clear_btn")
                                            ) {
                                                Text(stringResource(R.string.color_studio_follow_global))
                                            }
                                        }
                                    }

                                    FreeColorPickerPanel(
                                        currentColor = activeOverrideArgb?.let { Color(it) }
                                            ?: MaterialTheme.colorScheme.primary,
                                        onColorPicked = { picked ->
                                            onSetPageAccentColor(selectedPageKey, picked.toArgb())
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "reset_footer") {
                OutlinedButton(
                    onClick = onResetTheme,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("color_studio_reset_all_btn")
                ) {
                    Icon(AppIcons.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.color_studio_reset_all))
                }
            }
        }
    }
}

@Composable
private fun FreeColorPickerPanel(
    currentColor: Color,
    onColorPicked: (Color) -> Unit
) {
    val hsv = remember(currentColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(currentColor.toArgb(), it) }
    }
    var hue by remember(currentColor) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(currentColor) { mutableFloatStateOf(hsv[1].coerceIn(0.08f, 1f)) }
    var value by remember(currentColor) { mutableFloatStateOf(hsv[2].coerceIn(0.18f, 1f)) }
    var hexInput by remember(currentColor) { mutableStateOf(currentColor.toHexRgbString()) }

    val sliderColor = remember(hue, sat, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick Curated Swatches (3 rows of 6)
        IslamicThemePresets.quickSwatches.chunked(6).forEach { swatchRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                swatchRow.forEach { swatch ->
                    val selected = swatch.toArgb() == currentColor.toArgb()
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                shape = CircleShape
                            )
                            .clickable { onColorPicked(swatch) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Hue Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.color_slider_hue), style = MaterialTheme.typography.labelMedium)
                Text("${hue.toInt()}°", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(
                value = hue,
                onValueChange = { hue = it },
                onValueChangeFinished = {
                    onColorPicked(Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))))
                },
                valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = sliderColor, activeTrackColor = sliderColor)
            )
        }

        // Saturation Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.color_slider_saturation), style = MaterialTheme.typography.labelMedium)
                Text("${(sat * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(
                value = sat,
                onValueChange = { sat = it },
                onValueChangeFinished = {
                    onColorPicked(Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))))
                },
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(thumbColor = sliderColor, activeTrackColor = sliderColor)
            )
        }

        // Brightness Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.color_slider_brightness), style = MaterialTheme.typography.labelMedium)
                Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Slider(
                value = value,
                onValueChange = { value = it },
                onValueChangeFinished = {
                    onColorPicked(Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))))
                },
                valueRange = 0.15f..1f,
                colors = SliderDefaults.colors(thumbColor = sliderColor, activeTrackColor = sliderColor)
            )
        }

        // Hex input + Apply
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sliderColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            )
            OutlinedTextField(
                value = hexInput,
                onValueChange = { hexInput = it.take(7) },
                singleLine = true,
                label = { Text("HEX") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val parsed = parseHexColorOrNull(hexInput) ?: sliderColor
                    onColorPicked(parsed)
                },
                modifier = Modifier.height(52.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@Composable
private fun pageDisplayLabel(page: AppPageThemeKey): String = when (page) {
    AppPageThemeKey.HOME -> stringResource(R.string.nav_alarms)
    AppPageThemeKey.TRACKER -> stringResource(R.string.nav_tracker)
    AppPageThemeKey.QIBLA -> stringResource(R.string.nav_qibla)
    AppPageThemeKey.QURAN -> stringResource(R.string.nav_quran_adhkar)
}

private fun pageIcon(page: AppPageThemeKey): ImageVector = when (page) {
    AppPageThemeKey.HOME -> AppIcons.Alarm
    AppPageThemeKey.TRACKER -> Icons.Filled.CheckCircle
    AppPageThemeKey.QIBLA -> AppIcons.Explore
    AppPageThemeKey.QURAN -> AppIcons.MenuBook
}
