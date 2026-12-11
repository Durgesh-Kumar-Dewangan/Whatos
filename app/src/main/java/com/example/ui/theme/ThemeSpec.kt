package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserSettings
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class AppThemePreset(
    val displayName: String,
    val tagline: String,
    val defaultCardCornerDp: Float,
    val defaultButtonCornerDp: Float,
    val defaultChipCornerDp: Float,
    val defaultSurfaceStyle: SurfaceStyleMode,
    val defaultBadgeShape: BrandBadgeShape,
    val previewBg: Color,
    val previewSurface: Color,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val previewInk: Color
) {
    EMERALD_CLASSIC(
        displayName = "Emerald Classic",
        tagline = "Clean green collage cards & soft pills",
        defaultCardCornerDp = 18f,
        defaultButtonCornerDp = 24f,
        defaultChipCornerDp = 22f,
        defaultSurfaceStyle = SurfaceStyleMode.FLAT_BORDERED,
        defaultBadgeShape = BrandBadgeShape.CIRCLE,
        previewBg = LightBackground,
        previewSurface = LightSurface,
        previewPrimary = EmeraldPrimary,
        previewSecondary = BlueSecondary,
        previewInk = LightTextPrimary
    ),
    FRESH_LIME(
        displayName = "Fresh Lime",
        tagline = "Editorial white cards, lime pills & coral tags",
        defaultCardCornerDp = 24f,
        defaultButtonCornerDp = 28f,
        defaultChipCornerDp = 26f,
        defaultSurfaceStyle = SurfaceStyleMode.SOFT_SHADOW,
        defaultBadgeShape = BrandBadgeShape.CIRCLE,
        previewBg = LimeLightBg,
        previewSurface = LimeLightSurface,
        previewPrimary = LimePrimary,
        previewSecondary = LimeSecondaryOrange,
        previewInk = LimeOnPrimary
    ),
    FOREST_ORGANIC(
        displayName = "Forest Organic",
        tagline = "Botanical green, sharp CTAs & dark + dots",
        defaultCardCornerDp = 16f,
        defaultButtonCornerDp = 11f,
        defaultChipCornerDp = 14f,
        defaultSurfaceStyle = SurfaceStyleMode.SOFT_SHADOW,
        defaultBadgeShape = BrandBadgeShape.ROUNDED_SQUARE,
        previewBg = ForestLightBg,
        previewSurface = ForestLightSurface,
        previewPrimary = ForestPrimary,
        previewSecondary = ForestSecondaryTerra,
        previewInk = ForestActionBlack
    ),
    SKY_TASK_FLOW(
        displayName = "Sky Task Flow",
        tagline = "Curved sky-blue sheet & dark time stamps",
        defaultCardCornerDp = 18f,
        defaultButtonCornerDp = 12f,
        defaultChipCornerDp = 10f,
        defaultSurfaceStyle = SurfaceStyleMode.SOFT_SHADOW,
        defaultBadgeShape = BrandBadgeShape.SQUIRCLE,
        previewBg = Color.White,
        previewSurface = SkyLightSurface,
        previewPrimary = SkyPrimary,
        previewSecondary = SkyTimePillDark,
        previewInk = SkyTimePillDark
    ),
    MONOCHROME_MINIMAL(
        displayName = "Mono Minimal",
        tagline = "Pure Swiss monochrome & tactile soft pills",
        defaultCardCornerDp = 20f,
        defaultButtonCornerDp = 28f,
        defaultChipCornerDp = 24f,
        defaultSurfaceStyle = SurfaceStyleMode.TACTILE_PILL,
        defaultBadgeShape = BrandBadgeShape.SQUIRCLE,
        previewBg = MonoLightBg,
        previewSurface = MonoLightSurface,
        previewPrimary = MonoPrimary,
        previewSecondary = MonoSecondary,
        previewInk = MonoPrimary
    );

    companion object {
        fun fromName(raw: String): AppThemePreset =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EMERALD_CLASSIC
    }
}

enum class AppIconStyle(val displayName: String) {
    ROUNDED("Rounded"),
    OUTLINED("Outlined"),
    FILLED("Filled"),
    TWO_TONE("Two-Tone");

    companion object {
        fun fromName(raw: String): AppIconStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ROUNDED
    }
}

enum class BrandBadgeShape(val displayName: String) {
    AUTO("Auto"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Square"),
    PILL("Capsule");

    companion object {
        fun fromName(raw: String): BrandBadgeShape =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

enum class SurfaceStyleMode(val displayName: String) {
    AUTO("Auto"),
    SOFT_SHADOW("Shadow"),
    FLAT_BORDERED("Hairline"),
    TACTILE_PILL("Soft Bevel");

    companion object {
        fun fromName(raw: String): SurfaceStyleMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

@Immutable
data class ThemeCustomization(
    val preset: AppThemePreset = AppThemePreset.EMERALD_CLASSIC,
    val customAccentArgb: Long = 0L,
    val customSecondaryArgb: Long = 0L,
    val cardCornerDp: Float = -1f, // -1f uses preset default
    val buttonCornerDp: Float = -1f, // -1f uses preset default
    val fontScale: Float = 1.0f,
    val iconScale: Float = 1.0f,
    val spacingScale: Float = 1.0f,
    val iconStyle: AppIconStyle = AppIconStyle.ROUNDED,
    val brandBadgeShape: BrandBadgeShape = BrandBadgeShape.AUTO,
    val surfaceStyle: SurfaceStyleMode = SurfaceStyleMode.AUTO
) {
    fun resolvedCardCornerDp(): Float =
        if (cardCornerDp >= 0f) cardCornerDp.coerceIn(4f, 32f) else preset.defaultCardCornerDp

    fun resolvedButtonCornerDp(): Float =
        if (buttonCornerDp >= 0f) buttonCornerDp.coerceIn(4f, 32f) else preset.defaultButtonCornerDp

    fun resolvedChipCornerDp(): Float =
        if (buttonCornerDp >= 0f) (buttonCornerDp * 0.88f).coerceIn(4f, 28f) else preset.defaultChipCornerDp

    fun resolvedSurfaceStyle(): SurfaceStyleMode =
        if (surfaceStyle == SurfaceStyleMode.AUTO) preset.defaultSurfaceStyle else surfaceStyle

    fun resolvedBadgeShapeEnum(): BrandBadgeShape =
        if (brandBadgeShape == BrandBadgeShape.AUTO) preset.defaultBadgeShape else brandBadgeShape

    fun resolvedBadgeShape(): Shape = when (resolvedBadgeShapeEnum()) {
        BrandBadgeShape.CIRCLE -> CircleShape
        BrandBadgeShape.SQUIRCLE -> RoundedCornerShape(percent = 30)
        BrandBadgeShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 18)
        BrandBadgeShape.PILL -> RoundedCornerShape(percent = 45)
        BrandBadgeShape.AUTO -> CircleShape
    }

    companion object {
        fun fromSettings(settings: UserSettings): ThemeCustomization = ThemeCustomization(
            preset = AppThemePreset.fromName(settings.themePreset),
            customAccentArgb = settings.customAccentArgb,
            customSecondaryArgb = settings.customSecondaryArgb,
            cardCornerDp = settings.cardCornerDp,
            buttonCornerDp = settings.buttonCornerDp,
            fontScale = settings.fontScaleMultiplier.coerceIn(0.85f, 1.25f),
            iconScale = settings.iconScaleMultiplier.coerceIn(0.85f, 1.30f),
            spacingScale = settings.spacingScaleMultiplier.coerceIn(0.80f, 1.25f),
            iconStyle = AppIconStyle.fromName(settings.iconStyle),
            brandBadgeShape = BrandBadgeShape.fromName(settings.brandBadgeShape),
            surfaceStyle = SurfaceStyleMode.fromName(settings.surfaceStyle)
        )
    }
}

@Immutable
data class AppDesignTokens(
    val preset: AppThemePreset,
    val isDark: Boolean,
    val iconStyle: AppIconStyle,
    val badgeShape: Shape,
    val cardCornerDp: Dp,
    val cardShape: RoundedCornerShape,
    val buttonCornerDp: Dp,
    val buttonShape: RoundedCornerShape,
    val chipCornerDp: Dp,
    val chipShape: RoundedCornerShape,
    val surfaceStyle: SurfaceStyleMode,
    val cardElevationDp: Dp,
    val cardBorderWidthDp: Dp,
    val fontScale: Float,
    val iconScale: Float,
    val spacingScale: Float,
    val bannerGradient: List<Color>,
    val onBannerColor: Color,
    val readableAccentText: Color,
    val darkPillColor: Color,
    val onDarkPillColor: Color,
    val tactileTopColor: Color,
    val tactileBottomColor: Color,
    val userBubbleColor: Color,
    val screenPadding: Dp,
    val cardPadding: Dp,
    val itemSpacing: Dp
) {
    fun iconSize(base: Dp = 22.dp): Dp = (base.value * iconScale).coerceIn(12f, 44f).dp
    fun space(base: Dp): Dp = (base.value * spacingScale).coerceIn(2f, 40f).dp
}

val LocalAppDesignStyle = staticCompositionLocalOf {
    buildAppDesignTokens(
        customization = ThemeCustomization(),
        colorScheme = presetColorScheme(AppThemePreset.EMERALD_CLASSIC, isDark = false),
        isDark = false
    )
}

object ThemeColorMath {
    fun resolveContrastOnColor(background: Color): Color {
        return if (background.luminance() > 0.38f) Color(0xFF141914) else Color.White
    }

    fun readableAccentOnSurface(accent: Color, isDark: Boolean): Color {
        val lum = accent.luminance()
        return if (!isDark && lum > 0.36f) {
            lerp(accent, Color(0xFF172010), 0.46f)
        } else if (isDark && lum < 0.22f) {
            lerp(accent, Color.White, 0.58f)
        } else {
            accent
        }
    }

    fun harmonizeCustomScheme(
        base: ColorScheme,
        customPrimaryArgb: Long,
        customSecondaryArgb: Long,
        isDark: Boolean
    ): ColorScheme {
        var result = base
        if (customPrimaryArgb != 0L) {
            val raw = Color(customPrimaryArgb.toInt()).copy(alpha = 1f)
            val primary = if (isDark && raw.luminance() < 0.14f) {
                lerp(raw, Color.White, 0.62f)
            } else {
                raw
            }
            val onPrimary = resolveContrastOnColor(primary)
            val container = if (isDark) {
                lerp(raw, Color(0xFF101312), 0.68f)
            } else {
                lerp(raw, Color.White, 0.84f)
            }
            val onContainer = if (isDark) {
                lerp(raw, Color.White, 0.80f)
            } else {
                lerp(raw, Color(0xFF0E120F), 0.72f)
            }
            result = result.copy(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = container,
                onPrimaryContainer = onContainer
            )
        }
        if (customSecondaryArgb != 0L) {
            val raw = Color(customSecondaryArgb.toInt()).copy(alpha = 1f)
            val secondary = if (isDark && raw.luminance() < 0.14f) {
                lerp(raw, Color.White, 0.58f)
            } else {
                raw
            }
            val onSecondary = resolveContrastOnColor(secondary)
            val container = if (isDark) {
                lerp(raw, Color(0xFF121416), 0.68f)
            } else {
                lerp(raw, Color.White, 0.85f)
            }
            val onContainer = if (isDark) {
                lerp(raw, Color.White, 0.80f)
            } else {
                lerp(raw, Color(0xFF101214), 0.72f)
            }
            result = result.copy(
                secondary = secondary,
                onSecondary = onSecondary,
                secondaryContainer = container,
                onSecondaryContainer = onContainer
            )
        }
        return result
    }

    fun colorToHex(color: Color): String {
        val rgb = color.toArgb() and 0x00FFFFFF
        return String.format("#%06X", rgb)
    }

    fun parseHexColorOrNull(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#").uppercase()
        if (cleaned.length != 6 && cleaned.length != 8) return null
        val parsed = cleaned.toLongOrNull(16) ?: return null
        return if (cleaned.length == 6) {
            0xFF000000L or parsed
        } else {
            0xFF000000L or (parsed and 0x00FFFFFFL)
        }
    }

    fun colorToHsl(color: Color): FloatArray {
        val r = color.red
        val g = color.green
        val b = color.blue
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC
        val l = (maxC + minC) / 2f
        val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
        val h = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        return floatArrayOf(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun hslToColor(hue: Float, saturation: Float, lightness: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(
            red = ((r1 + m).coerceIn(0f, 1f) * 255f).roundToInt(),
            green = ((g1 + m).coerceIn(0f, 1f) * 255f).roundToInt(),
            blue = ((b1 + m).coerceIn(0f, 1f) * 255f).roundToInt()
        )
    }
}
