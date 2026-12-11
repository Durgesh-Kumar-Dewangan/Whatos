package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.UserSettings
import com.example.ui.components.AssistantCard
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SkyTopRightPocketDecoration
import com.example.ui.components.SoundwaveLogoBadge
import com.example.ui.components.TactilePillButton
import com.example.ui.theme.AppIconStyle
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.BrandBadgeShape
import com.example.ui.theme.CuratedAccentSwatches
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.SurfaceStyleMode
import com.example.ui.theme.ThemeColorMath
import com.example.ui.theme.ThemeCustomization
import kotlin.math.roundToInt

@Composable
fun ThemeStudioScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onSetDarkMode: (String) -> Unit,
    onUpdateAppearance: (
        themePreset: String?,
        customAccentArgb: Long?,
        customSecondaryArgb: Long?,
        cardCornerDp: Float?,
        buttonCornerDp: Float?,
        fontScaleMultiplier: Float?,
        iconScaleMultiplier: Float?,
        spacingScaleMultiplier: Float?,
        iconStyle: String?,
        brandBadgeShape: String?,
        surfaceStyle: String?
    ) -> Unit,
    onResetAppearance: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    val customization = remember(settings) { ThemeCustomization.fromSettings(settings) }
    var editingSecondary by remember { mutableStateOf(false) }

    val activeEditableColor = if (editingSecondary) {
        if (settings.customSecondaryArgb != 0L) Color(settings.customSecondaryArgb.toInt())
        else MaterialTheme.colorScheme.secondary
    } else {
        if (settings.customAccentArgb != 0L) Color(settings.customAccentArgb.toInt())
        else MaterialTheme.colorScheme.primary
    }

    val initialHsl = remember(activeEditableColor) { ThemeColorMath.colorToHsl(activeEditableColor) }
    var hue by remember { mutableFloatStateOf(initialHsl[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsl[1]) }
    var lightness by remember { mutableFloatStateOf(initialHsl[2]) }
    var hexInput by remember { mutableStateOf(ThemeColorMath.colorToHex(activeEditableColor)) }
    var hexError by remember { mutableStateOf(false) }

    LaunchedEffect(editingSecondary, settings.themePreset, settings.customAccentArgb, settings.customSecondaryArgb) {
        val hsl = ThemeColorMath.colorToHsl(activeEditableColor)
        hue = hsl[0]
        saturation = hsl[1]
        lightness = hsl[2]
        hexInput = ThemeColorMath.colorToHex(activeEditableColor)
        hexError = false
    }

    val commitColor: (Long) -> Unit = { argb ->
        if (editingSecondary) {
            onUpdateAppearance(null, null, argb, null, null, null, null, null, null, null, null)
        } else {
            onUpdateAppearance(null, argb, null, null, null, null, null, null, null, null, null)
        }
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Theme & Appearance",
                onBack = onBack,
                testTag = "theme_studio_topbar",
                actions = {
                    TextButton(
                        onClick = onResetAppearance,
                        modifier = Modifier.testTag("theme_reset_top_btn")
                    ) {
                        Text("Reset")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .testTag("theme_studio_list"),
            contentPadding = PaddingValues(horizontal = design.screenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(design.itemSpacing)
        ) {
            // Live interactive preview reflecting exact tokens right now
            item {
                LiveThemePreviewStage(preset = customization.preset)
            }

            // 5 Reference-Matched Theme Style Presets
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "UI Style Presets",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Each style switches colors, layout chrome, shapes, and badges instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppThemePreset.entries.forEach { preset ->
                            val selected = customization.preset == preset
                            PresetThumbnailCard(
                                preset = preset,
                                selected = selected,
                                onClick = {
                                    onUpdateAppearance(
                                        preset.name,
                                        0L,
                                        0L,
                                        -1f,
                                        -1f,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        null
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Light / Dark / System Mode
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Color Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, label) ->
                            FilterChip(
                                selected = settings.darkModeOverride == key,
                                onClick = { onSetDarkMode(key) },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f).testTag("theme_mode_$key")
                            )
                        }
                    }
                }
            }

            // Custom Color Picker (Swatches + HSL Sliders + Hex)
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom Colors", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (settings.customAccentArgb != 0L || settings.customSecondaryArgb != 0L) {
                            TextButton(
                                onClick = {
                                    onUpdateAppearance(null, 0L, 0L, null, null, null, null, null, null, null, null)
                                }
                            ) {
                                Text("Use Preset Colors")
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !editingSecondary,
                            onClick = { editingSecondary = false },
                            label = { Text("Primary Accent") },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        )
                        FilterChip(
                            selected = editingSecondary,
                            onClick = { editingSecondary = true },
                            label = { Text("Secondary Badge") },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CuratedAccentSwatches.forEach { swatch ->
                            val swatchArgb = (swatch.toArgb().toLong() and 0xFFFFFFFFL)
                            val isSelected = ThemeColorMath.colorToHex(activeEditableColor) == ThemeColorMath.colorToHex(swatch)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        hexInput = ThemeColorMath.colorToHex(swatch)
                                        hexError = false
                                        commitColor(swatchArgb)
                                    }
                                    .testTag("swatch_${ThemeColorMath.colorToHex(swatch).removePrefix("#")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected color",
                                        tint = ThemeColorMath.resolveContrastOnColor(swatch),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Hue: ${hue.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red
                                    )
                                )
                            )
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            val c = ThemeColorMath.hslToColor(hue, saturation, lightness)
                            hexInput = ThemeColorMath.colorToHex(c)
                            hexError = false
                        },
                        onValueChangeFinished = {
                            val c = ThemeColorMath.hslToColor(hue, saturation, lightness)
                            commitColor(c.toArgb().toLong() and 0xFFFFFFFFL)
                        },
                        valueRange = 0f..359f
                    )

                    Text("Saturation: ${(saturation * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = saturation,
                        onValueChange = {
                            saturation = it
                            val c = ThemeColorMath.hslToColor(hue, saturation, lightness)
                            hexInput = ThemeColorMath.colorToHex(c)
                        },
                        onValueChangeFinished = {
                            val c = ThemeColorMath.hslToColor(hue, saturation, lightness)
                            commitColor(c.toArgb().toLong() and 0xFFFFFFFFL)
                        },
                        valueRange = 0f..1f
                    )

                    Text("Lightness: ${(lightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = lightness,
                        onValueChange = {
                            lightness = it
                            val c = ThemeColorMath.hslToColor(hue, saturation, lightness)
                            hexInput = ThemeColorMath.colorToHex(c)
                        },
                        onValueChangeFinished = {
                            val c = ThemeColorMath.hslToColor(hue, saturation, lightness)
                            commitColor(c.toArgb().toLong() and 0xFFFFFFFFL)
                        },
                        valueRange = 0.08f..0.78f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ThemeColorMath.hslToColor(hue, saturation, lightness))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        )
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = {
                                if (it.length <= 7) {
                                    hexInput = it.uppercase()
                                    hexError = false
                                }
                            },
                            label = { Text("Hex Color (#RRGGBB)") },
                            isError = hexError,
                            singleLine = true,
                            shape = design.buttonShape,
                            modifier = Modifier.weight(1f).testTag("theme_hex_input")
                        )
                        Button(
                            onClick = {
                                val parsed = ThemeColorMath.parseHexColorOrNull(hexInput)
                                if (parsed != null) {
                                    hexError = false
                                    commitColor(parsed)
                                } else {
                                    hexError = true
                                }
                            },
                            shape = design.buttonShape,
                            modifier = Modifier.testTag("theme_hex_apply_btn")
                        ) {
                            Text("Apply")
                        }
                    }
                    if (hexError) {
                        Text(
                            text = "Enter a valid 6-digit hex value like #9CCB3B or #3998E6",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Corner Shape Controls
            item {
                val cardDp = customization.resolvedCardCornerDp()
                val btnDp = customization.resolvedButtonCornerDp()
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Shapes & Corner Radius", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Sharp", 8f, 6f),
                            Triple("Balanced", 16f, 12f),
                            Triple("Rounded", 22f, 20f),
                            Triple("Pill", 28f, 30f),
                            Triple("Auto", -1f, -1f)
                        ).forEach { (label, cVal, bVal) ->
                            val selected = if (cVal < 0f) {
                                settings.cardCornerDp < 0f && settings.buttonCornerDp < 0f
                            } else {
                                settings.cardCornerDp.roundToInt() == cVal.roundToInt() &&
                                    settings.buttonCornerDp.roundToInt() == bVal.roundToInt()
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateAppearance(null, null, null, cVal, bVal, null, null, null, null, null, null)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Card Corners: ${cardDp.roundToInt()} dp", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = cardDp,
                        onValueChange = {
                            onUpdateAppearance(null, null, null, it, null, null, null, null, null, null, null)
                        },
                        valueRange = 4f..32f
                    )
                    Text("Buttons, Chips & Search Bar: ${btnDp.roundToInt()} dp", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = btnDp,
                        onValueChange = {
                            onUpdateAppearance(null, null, null, null, it, null, null, null, null, null, null)
                        },
                        valueRange = 4f..32f
                    )
                }
            }

            // Size & Spacing Density Controls
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Size & Layout Density", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("Compact", 0.85f, 0.92f),
                            Triple("Default", 1.0f, 1.0f),
                            Triple("Spacious", 1.20f, 1.08f)
                        ).forEach { (label, spScale, fScale) ->
                            val selected = kotlin.math.abs(settings.spacingScaleMultiplier - spScale) < 0.05f
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateAppearance(null, null, null, null, null, fScale, fScale, spScale, null, null, null)
                                },
                                label = { Text(label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Text Scale: ${(settings.fontScaleMultiplier * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.fontScaleMultiplier,
                        onValueChange = {
                            onUpdateAppearance(null, null, null, null, null, it, null, null, null, null, null)
                        },
                        valueRange = 0.85f..1.25f
                    )
                    Text("Icon Scale: ${(settings.iconScaleMultiplier * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.iconScaleMultiplier,
                        onValueChange = {
                            onUpdateAppearance(null, null, null, null, null, null, it, null, null, null, null)
                        },
                        valueRange = 0.85f..1.30f
                    )
                    Text("Spacing & Padding: ${(settings.spacingScaleMultiplier * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = settings.spacingScaleMultiplier,
                        onValueChange = {
                            onUpdateAppearance(null, null, null, null, null, null, null, it, null, null, null)
                        },
                        valueRange = 0.80f..1.25f
                    )
                }
            }

            // Icon Pack, Brand Logo Shape & Card Surface Style
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Icons, Badge Shape & Depth", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Icon Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppIconStyle.entries.forEach { style ->
                            FilterChip(
                                selected = customization.iconStyle == style,
                                onClick = {
                                    onUpdateAppearance(null, null, null, null, null, null, null, null, style.name, null, null)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.home(selected = true, style = style),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text(style.displayName) },
                                modifier = Modifier.testTag("icon_style_${style.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Brand Logo & Avatar Shape", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrandBadgeShape.entries.forEach { shapeOption ->
                            val selected = customization.brandBadgeShape == shapeOption
                            val previewShape = when (shapeOption) {
                                BrandBadgeShape.CIRCLE -> CircleShape
                                BrandBadgeShape.SQUIRCLE -> RoundedCornerShape(percent = 30)
                                BrandBadgeShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 18)
                                BrandBadgeShape.PILL -> RoundedCornerShape(percent = 45)
                                BrandBadgeShape.AUTO -> customization.preset.defaultBadgeShape.let {
                                    if (it == BrandBadgeShape.CIRCLE) CircleShape else RoundedCornerShape(percent = 28)
                                }
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateAppearance(null, null, null, null, null, null, null, null, null, shapeOption.name, null)
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(previewShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                },
                                label = { Text(shapeOption.displayName) },
                                modifier = Modifier.testTag("badge_shape_${shapeOption.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Card Surface Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SurfaceStyleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = customization.surfaceStyle == mode,
                                onClick = {
                                    onUpdateAppearance(null, null, null, null, null, null, null, null, null, null, mode.name)
                                },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }
                }
            }

            // Reset button
            item {
                OutlinedButton(
                    onClick = onResetAppearance,
                    shape = design.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("theme_reset_btn")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset to Emerald Classic Defaults")
                }
            }
        }
    }
}

@Composable
private fun LiveThemePreviewStage(preset: AppThemePreset) {
    val design = LocalAppDesignStyle.current
    Surface(
        shape = design.cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = design.cardElevationDp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (preset == AppThemePreset.SKY_TASK_FLOW) {
                SkyTopRightPocketDecoration(
                    pocketColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .width(120.dp)
                        .height(68.dp)
                        .align(Alignment.TopEnd)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(design.cardPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SoundwaveLogoBadge(size = 42.dp)
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (preset == AppThemePreset.MONOCHROME_MINIMAL) {
                                    Icon(
                                        imageVector = AppIcons.verified(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Live preview • ${design.cardCornerDp.value.roundToInt()}dp cards • ${design.iconStyle.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = design.chipShape,
                        color = if (preset == AppThemePreset.SKY_TASK_FLOW) design.darkPillColor
                        else MaterialTheme.colorScheme.secondary
                    ) {
                        Text(
                            text = "10:00 AM",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (preset == AppThemePreset.SKY_TASK_FLOW) design.onDarkPillColor
                            else MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        AppIcons.groups() to "Groups",
                        AppIcons.taskBoard() to "Tasks",
                        AppIcons.askAi() to "Ask AI"
                    ).forEachIndexed { idx, (icon, label) ->
                        val active = idx == 0
                        Surface(
                            shape = design.chipShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(design.iconSize(15.dp))
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (preset == AppThemePreset.MONOCHROME_MINIMAL) {
                    TactilePillButton(
                        text = "+ Quick Action Preview",
                        onClick = {},
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    )
                } else {
                    Button(
                        onClick = {},
                        shape = design.buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Text("Primary Button Preview", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetThumbnailCard(
    preset: AppThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (selected) 5.dp else 1.dp,
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("preset_card_${preset.name}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Bespoke miniature Compose artwork echoing each uploaded UI reference
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(preset.previewBg)
                    .border(0.6.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            ) {
                when (preset) {
                    AppThemePreset.EMERALD_CLASSIC -> EmeraldMiniMockup(preset)
                    AppThemePreset.FRESH_LIME -> FreshLimeMiniMockup(preset)
                    AppThemePreset.FOREST_ORGANIC -> ForestOrganicMiniMockup(preset)
                    AppThemePreset.SKY_TASK_FLOW -> SkyTaskMiniMockup(preset)
                    AppThemePreset.MONOCHROME_MINIMAL -> MonoMinimalMiniMockup(preset)
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected preset",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.tagline,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmeraldMiniMockup(p: AppThemePreset) {
    Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(p.previewPrimary))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.width(44.dp).height(5.dp).clip(CircleShape).background(p.previewInk))
                Box(Modifier.width(30.dp).height(3.dp).clip(CircleShape).background(p.previewInk.copy(alpha = 0.3f)))
            }
        }
        Box(
            Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(8.dp)).background(p.previewPrimary)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(Modifier.width(14.dp).height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
        }
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) {
                    Box(
                        Modifier.weight(1f).height(26.dp).clip(RoundedCornerShape(7.dp))
                            .background(Color.White).border(0.5.dp, Color(0xFFDDE5DF), RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(p.previewPrimary.copy(alpha = 0.28f)))
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(Color.White))
    }
}

@Composable
private fun FreshLimeMiniMockup(p: AppThemePreset) {
    Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(p.previewInk.copy(alpha = 0.5f)))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(p.previewSecondary))
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(3.dp)).background(p.previewPrimary))
            }
        }
        Box(Modifier.width(56.dp).height(6.dp).clip(CircleShape).background(p.previewInk))
        Box(Modifier.width(42.dp).height(5.dp).clip(CircleShape).background(p.previewInk))
        // Tall vertical pill categories (signature lime pill with white inner circle)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) { idx ->
                Box(
                    modifier = Modifier.weight(1f).height(34.dp).clip(CircleShape)
                        .background(if (idx == 0) p.previewPrimary else Color.White)
                        .border(0.5.dp, Color(0xFFE4EBD4), CircleShape)
                        .padding(top = 4.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        Modifier.size(12.dp).clip(CircleShape)
                            .background(if (idx == 0) Color.White else Color(0xFFF0F3E8))
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(2) {
                Box(
                    Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                        .border(0.5.dp, Color(0xFFE5ECD7), RoundedCornerShape(10.dp))
                        .padding(4.dp)
                ) {
                    Box(Modifier.width(20.dp).height(6.dp).clip(CircleShape).background(p.previewSecondary))
                    Box(
                        Modifier.align(Alignment.BottomStart).width(22.dp).height(6.dp)
                            .clip(CircleShape).background(p.previewPrimary)
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape).background(p.previewPrimary))
    }
}

@Composable
private fun ForestOrganicMiniMockup(p: AppThemePreset) {
    Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(p.previewPrimary))
                Box(Modifier.width(36.dp).height(5.dp).clip(CircleShape).background(p.previewInk))
            }
            Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(p.previewInk.copy(alpha = 0.5f)))
        }
        // Search pill + solid forest green square filter icon
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                Modifier.weight(1f).height(18.dp).clip(RoundedCornerShape(7.dp))
                    .background(Color.White).border(0.6.dp, Color(0xFFD5DFD9), RoundedCornerShape(7.dp))
            )
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(p.previewPrimary))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) {
                Box(
                    Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(8.dp))
                        .background(Color.White).border(0.5.dp, Color(0xFFDCE5E0), RoundedCornerShape(8.dp))
                )
            }
            Box(Modifier.weight(0.9f).height(20.dp).clip(RoundedCornerShape(8.dp)).background(p.previewPrimary))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(2) {
                Box(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                        .padding(5.dp)
                ) {
                    Box(Modifier.width(24.dp).height(4.dp).clip(CircleShape).background(p.previewSecondary))
                    Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(p.previewInk))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(5.dp)).background(p.previewPrimary))
    }
}

@Composable
private fun SkyTaskMiniMockup(p: AppThemePreset) {
    Box(modifier = Modifier.fillMaxSize()) {
        SkyTopRightPocketDecoration(
            pocketColor = p.previewPrimary,
            modifier = Modifier.width(52.dp).height(34.dp).align(Alignment.TopEnd)
        )
        Box(
            Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 10.dp)
                .size(13.dp).clip(CircleShape).background(Color.White)
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(42.dp).height(7.dp).clip(CircleShape).background(p.previewInk))
                    Box(Modifier.size(16.dp).clip(RoundedCornerShape(5.dp)).background(p.previewPrimary))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(4) { idx ->
                        Box(
                            Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(5.dp))
                                .background(if (idx == 0) p.previewPrimary else Color.White)
                                .border(0.6.dp, Color(0xFFC5DCEF), RoundedCornerShape(5.dp))
                        )
                    }
                }
            }
            // Bold curved sky-blue lower sheet holding floating white cards with dark bottom-right pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(p.previewPrimary)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) {
                        Box(
                            Modifier.fillMaxWidth().height(28.dp)
                                .clip(RoundedCornerShape(8.dp)).background(Color.White)
                        ) {
                            Box(
                                Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
                                    .size(12.dp).clip(CircleShape).background(p.previewPrimary.copy(alpha = 0.25f))
                            )
                            Box(
                                Modifier.align(Alignment.BottomEnd)
                                    .width(30.dp).height(9.dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, bottomEnd = 5.dp))
                                    .background(p.previewSecondary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoMinimalMiniMockup(p: AppThemePreset) {
    Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFE5E5E8)),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(p.previewInk))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.width(54.dp).height(6.dp).clip(CircleShape).background(p.previewInk))
            Canvas(Modifier.size(7.dp)) { drawCircle(p.previewInk) }
        }
        Box(Modifier.fillMaxWidth(0.85f).height(4.dp).clip(CircleShape).background(Color(0xFFC8C8CE)))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(28.dp).height(4.dp).clip(CircleShape).background(p.previewInk))
            Box(Modifier.width(24.dp).height(4.dp).clip(CircleShape).background(p.previewInk))
        }
        // Tactile soft-elevated off-white pill button
        Box(
            Modifier.fillMaxWidth().height(16.dp).clip(CircleShape)
                .background(Color(0xFFF2F2F4))
                .border(0.7.dp, Color(0xFFDCDCE0), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.width(26.dp).height(3.dp).clip(CircleShape).background(p.previewInk))
        }
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) {
                    Box(Modifier.weight(1f).height(20.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFECECEF)))
                }
            }
        }
    }
}
