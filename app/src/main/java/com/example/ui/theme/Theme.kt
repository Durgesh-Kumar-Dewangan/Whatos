package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

private val EmeraldLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = BlueSecondary,
    onSecondary = Color.White,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = OnBlueContainer,
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = RedAccent,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = OnRedContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val EmeraldDarkColors = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF042614),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = DarkBlueSecondary,
    onSecondary = Color(0xFF0B1F44),
    secondaryContainer = DarkBlueContainer,
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val FreshLimeLightColors = lightColorScheme(
    primary = LimePrimary,
    onPrimary = LimeOnPrimary,
    primaryContainer = LimeContainer,
    onPrimaryContainer = OnLimeContainer,
    secondary = LimeSecondaryOrange,
    onSecondary = Color.White,
    secondaryContainer = LimeSecondaryContainer,
    onSecondaryContainer = OnLimeSecondaryContainer,
    tertiary = LimeSecondaryOrange,
    onTertiary = Color.White,
    tertiaryContainer = LimeSecondaryContainer,
    onTertiaryContainer = OnLimeSecondaryContainer,
    error = RedAccent,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = OnRedContainer,
    background = LimeLightBg,
    onBackground = Color(0xFF1A2016),
    surface = LimeLightSurface,
    onSurface = Color(0xFF1A2016),
    surfaceVariant = LimeLightVariant,
    onSurfaceVariant = Color(0xFF5F6858),
    outline = LimeOutline,
    outlineVariant = LimeOutlineVariant
)

private val FreshLimeDarkColors = darkColorScheme(
    primary = LimeDarkPrimary,
    onPrimary = Color(0xFF162006),
    primaryContainer = LimeDarkContainer,
    onPrimaryContainer = Color(0xFFE5F6BD),
    secondary = Color(0xFFF6A454),
    onSecondary = Color(0xFF3E1E04),
    secondaryContainer = Color(0xFF5A2F0A),
    onSecondaryContainer = Color(0xFFFDEBD7),
    tertiary = Color(0xFFF6A454),
    onTertiary = Color(0xFF3E1E04),
    tertiaryContainer = Color(0xFF5A2F0A),
    onTertiaryContainer = Color(0xFFFDEBD7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = LimeDarkBg,
    onBackground = Color(0xFFF0F4E9),
    surface = LimeDarkSurface,
    onSurface = Color(0xFFF0F4E9),
    surfaceVariant = LimeDarkVariant,
    onSurfaceVariant = Color(0xFFAEB9A0),
    outline = Color(0xFF3B472E),
    outlineVariant = Color(0xFF2B3521)
)

private val ForestOrganicLightColors = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = ForestContainer,
    onPrimaryContainer = OnForestContainer,
    secondary = ForestSecondaryTerra,
    onSecondary = Color.White,
    secondaryContainer = ForestSecondaryContainer,
    onSecondaryContainer = OnForestSecondaryContainer,
    tertiary = Color(0xFFD99B07),
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = RedAccent,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = OnRedContainer,
    background = ForestLightBg,
    onBackground = ForestActionBlack,
    surface = ForestLightSurface,
    onSurface = ForestActionBlack,
    surfaceVariant = ForestLightVariant,
    onSurfaceVariant = Color(0xFF55635C),
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant
)

private val ForestOrganicDarkColors = darkColorScheme(
    primary = ForestDarkPrimary,
    onPrimary = Color(0xFF062516),
    primaryContainer = ForestDarkContainer,
    onPrimaryContainer = Color(0xFFC7F0DA),
    secondary = Color(0xFFF0895D),
    onSecondary = Color(0xFF3D1404),
    secondaryContainer = Color(0xFF5E240B),
    onSecondaryContainer = Color(0xFFFCE6DC),
    tertiary = Color(0xFFF2C94C),
    onTertiary = Color(0xFF3A2900),
    tertiaryContainer = Color(0xFF5A4100),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = ForestDarkBg,
    onBackground = Color(0xFFECF2EE),
    surface = ForestDarkSurface,
    onSurface = Color(0xFFECF2EE),
    surfaceVariant = ForestDarkVariant,
    onSurfaceVariant = Color(0xFF9EB0A6),
    outline = Color(0xFF2E4237),
    outlineVariant = Color(0xFF213129)
)

private val SkyTaskFlowLightColors = lightColorScheme(
    primary = SkyPrimary,
    onPrimary = Color.White,
    primaryContainer = SkyContainer,
    onPrimaryContainer = OnSkyContainer,
    secondary = SkySecondarySlate,
    onSecondary = Color.White,
    secondaryContainer = SkySecondaryContainer,
    onSecondaryContainer = OnSkySecondaryContainer,
    tertiary = SkyDeep,
    onTertiary = Color.White,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = OnSkyContainer,
    error = RedAccent,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = OnRedContainer,
    background = SkyLightBg,
    onBackground = SkyTimePillDark,
    surface = SkyLightSurface,
    onSurface = SkyTimePillDark,
    surfaceVariant = SkyLightVariant,
    onSurfaceVariant = Color(0xFF5D7285),
    outline = SkyOutline,
    outlineVariant = SkyOutlineVariant
)

private val SkyTaskFlowDarkColors = darkColorScheme(
    primary = SkyDarkPrimary,
    onPrimary = Color(0xFF07233B),
    primaryContainer = SkyDarkContainer,
    onPrimaryContainer = Color(0xFFD1EBFE),
    secondary = Color(0xFFCBD5E1),
    onSecondary = Color(0xFF141B22),
    secondaryContainer = Color(0xFF24303C),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF7CC4FA),
    onTertiary = Color(0xFF082238),
    tertiaryContainer = Color(0xFF153A59),
    onTertiaryContainer = Color(0xFFD1EBFE),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = SkyDarkBg,
    onBackground = Color(0xFFEAF2F9),
    surface = SkyDarkSurface,
    onSurface = Color(0xFFEAF2F9),
    surfaceVariant = SkyDarkVariant,
    onSurfaceVariant = Color(0xFF9AB0C4),
    outline = Color(0xFF2B4156),
    outlineVariant = Color(0xFF1F3142)
)

private val MonochromeLightColors = lightColorScheme(
    primary = MonoPrimary,
    onPrimary = Color.White,
    primaryContainer = MonoContainer,
    onPrimaryContainer = OnMonoContainer,
    secondary = MonoSecondary,
    onSecondary = Color.White,
    secondaryContainer = MonoSecondaryContainer,
    onSecondaryContainer = OnMonoSecondaryContainer,
    tertiary = Color(0xFF3F3F46),
    onTertiary = Color.White,
    tertiaryContainer = MonoContainer,
    onTertiaryContainer = MonoPrimary,
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = OnRedContainer,
    background = MonoLightBg,
    onBackground = MonoPrimary,
    surface = MonoLightSurface,
    onSurface = MonoPrimary,
    surfaceVariant = MonoLightVariant,
    onSurfaceVariant = Color(0xFF63636B),
    outline = MonoOutline,
    outlineVariant = MonoOutlineVariant
)

private val MonochromeDarkColors = darkColorScheme(
    primary = MonoDarkPrimary,
    onPrimary = Color(0xFF0E0E10),
    primaryContainer = MonoDarkContainer,
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF141417),
    secondaryContainer = Color(0xFF222227),
    onSecondaryContainer = Color(0xFFE4E4E7),
    tertiary = Color(0xFFD4D4D8),
    onTertiary = Color(0xFF141417),
    tertiaryContainer = Color(0xFF27272A),
    onTertiaryContainer = Color(0xFFF4F4F5),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = MonoDarkBg,
    onBackground = Color(0xFFF5F5F7),
    surface = MonoDarkSurface,
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = MonoDarkVariant,
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = MonoDarkOutline,
    outlineVariant = MonoDarkOutlineVariant
)

fun presetColorScheme(preset: AppThemePreset, isDark: Boolean): ColorScheme = when (preset) {
    AppThemePreset.EMERALD_CLASSIC -> if (isDark) EmeraldDarkColors else EmeraldLightColors
    AppThemePreset.FRESH_LIME -> if (isDark) FreshLimeDarkColors else FreshLimeLightColors
    AppThemePreset.FOREST_ORGANIC -> if (isDark) ForestOrganicDarkColors else ForestOrganicLightColors
    AppThemePreset.SKY_TASK_FLOW -> if (isDark) SkyTaskFlowDarkColors else SkyTaskFlowLightColors
    AppThemePreset.MONOCHROME_MINIMAL -> if (isDark) MonochromeDarkColors else MonochromeLightColors
}

fun buildAppDesignTokens(
    customization: ThemeCustomization,
    colorScheme: ColorScheme,
    isDark: Boolean
): AppDesignTokens {
    val cardCorner = customization.resolvedCardCornerDp().dp
    val buttonCorner = customization.resolvedButtonCornerDp().dp
    val chipCorner = customization.resolvedChipCornerDp().dp
    val surfaceMode = customization.resolvedSurfaceStyle()
    val elevation = when (surfaceMode) {
        SurfaceStyleMode.SOFT_SHADOW -> if (isDark) 2.dp else 4.dp
        SurfaceStyleMode.FLAT_BORDERED -> 0.5.dp
        SurfaceStyleMode.TACTILE_PILL -> if (isDark) 1.dp else 2.dp
        SurfaceStyleMode.AUTO -> 1.dp
    }
    val borderWidth = when (surfaceMode) {
        SurfaceStyleMode.SOFT_SHADOW -> if (isDark) 0.6.dp else 0.4.dp
        SurfaceStyleMode.FLAT_BORDERED -> 0.9.dp
        SurfaceStyleMode.TACTILE_PILL -> 1.dp
        SurfaceStyleMode.AUTO -> 0.6.dp
    }
    val hasCustom = customization.customAccentArgb != 0L
    val bannerColors = when {
        hasCustom -> listOf(
            lerp(colorScheme.primary, Color.White, if (isDark) 0.08f else 0.14f),
            colorScheme.primary,
            lerp(colorScheme.primary, Color.Black, 0.22f)
        )
        customization.preset == AppThemePreset.EMERALD_CLASSIC ->
            if (isDark) listOf(Color(0xFF15803D), Color(0xFF0F5E2D), Color(0xFF0A3F1F))
            else listOf(EmeraldBright, EmeraldPrimary, EmeraldDeep)
        customization.preset == AppThemePreset.FRESH_LIME ->
            if (isDark) listOf(Color(0xFF425D18), Color(0xFF314710))
            else listOf(LimeBright, LimePrimary)
        customization.preset == AppThemePreset.FOREST_ORGANIC ->
            if (isDark) listOf(Color(0xFF1D583B), Color(0xFF123B27))
            else listOf(ForestBright, ForestPrimary, ForestDeep)
        customization.preset == AppThemePreset.SKY_TASK_FLOW ->
            if (isDark) listOf(Color(0xFF1F66A3), Color(0xFF154B7A))
            else listOf(SkyBright, SkyPrimary)
        else ->
            if (isDark) listOf(MonoTactileTopDark, MonoTactileBottomDark)
            else listOf(MonoPrimary, MonoBright)
    }
    val onBanner = ThemeColorMath.resolveContrastOnColor(bannerColors[bannerColors.size / 2])
    val userBubble = when {
        !hasCustom && customization.preset == AppThemePreset.EMERALD_CLASSIC ->
            if (isDark) WhatsAppBubbleGreenDark else WhatsAppBubbleGreen
        else -> colorScheme.primaryContainer
    }
    return AppDesignTokens(
        preset = customization.preset,
        isDark = isDark,
        iconStyle = customization.iconStyle,
        badgeShape = customization.resolvedBadgeShape(),
        cardCornerDp = cardCorner,
        cardShape = RoundedCornerShape(cardCorner),
        buttonCornerDp = buttonCorner,
        buttonShape = RoundedCornerShape(buttonCorner),
        chipCornerDp = chipCorner,
        chipShape = RoundedCornerShape(chipCorner),
        surfaceStyle = surfaceMode,
        cardElevationDp = elevation,
        cardBorderWidthDp = borderWidth,
        fontScale = customization.fontScale,
        iconScale = customization.iconScale,
        spacingScale = customization.spacingScale,
        bannerGradient = bannerColors,
        onBannerColor = onBanner,
        readableAccentText = ThemeColorMath.readableAccentOnSurface(colorScheme.primary, isDark),
        darkPillColor = if (isDark) Color(0xFFE6ECF2) else SkyTimePillDark,
        onDarkPillColor = if (isDark) Color(0xFF12181E) else Color.White,
        tactileTopColor = if (isDark) MonoTactileTopDark else MonoTactileTopLight,
        tactileBottomColor = if (isDark) MonoTactileBottomDark else MonoTactileBottomLight,
        userBubbleColor = userBubble,
        screenPadding = (16f * customization.spacingScale).coerceIn(10f, 24f).dp,
        cardPadding = (15f * customization.spacingScale).coerceIn(10f, 22f).dp,
        itemSpacing = (12f * customization.spacingScale).coerceIn(7f, 20f).dp
    )
}

private fun TextUnit.scaleBy(factor: Float): TextUnit =
    if (this == TextUnit.Unspecified) this else this * factor

private fun TextStyle.scaleBy(factor: Float): TextStyle =
    if (factor == 1f) this else copy(
        fontSize = fontSize.scaleBy(factor),
        lineHeight = lineHeight.scaleBy(factor)
    )

private fun scaledTypography(base: Typography, factor: Float): Typography {
    if (factor == 1f) return base
    return Typography(
        displayLarge = base.displayLarge.scaleBy(factor),
        displayMedium = base.displayMedium.scaleBy(factor),
        displaySmall = base.displaySmall.scaleBy(factor),
        headlineLarge = base.headlineLarge.scaleBy(factor),
        headlineMedium = base.headlineMedium.scaleBy(factor),
        headlineSmall = base.headlineSmall.scaleBy(factor),
        titleLarge = base.titleLarge.scaleBy(factor),
        titleMedium = base.titleMedium.scaleBy(factor),
        titleSmall = base.titleSmall.scaleBy(factor),
        bodyLarge = base.bodyLarge.scaleBy(factor),
        bodyMedium = base.bodyMedium.scaleBy(factor),
        bodySmall = base.bodySmall.scaleBy(factor),
        labelLarge = base.labelLarge.scaleBy(factor),
        labelMedium = base.labelMedium.scaleBy(factor),
        labelSmall = base.labelSmall.scaleBy(factor)
    )
}

@Composable
fun WhatsAppAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    customization: ThemeCustomization = ThemeCustomization(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = remember(darkTheme, dynamicColor, customization.preset, customization.customAccentArgb, customization.customSecondaryArgb) {
        val base = when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            else -> presetColorScheme(customization.preset, darkTheme)
        }
        ThemeColorMath.harmonizeCustomScheme(
            base = base,
            customPrimaryArgb = customization.customAccentArgb,
            customSecondaryArgb = customization.customSecondaryArgb,
            isDark = darkTheme
        )
    }

    val designTokens = remember(customization, colorScheme, darkTheme) {
        buildAppDesignTokens(customization, colorScheme, darkTheme)
    }

    val typography = remember(customization.fontScale) {
        scaledTypography(AppTypography, customization.fontScale)
    }

    val shapes = remember(designTokens.cardCornerDp, designTokens.buttonCornerDp, designTokens.chipCornerDp) {
        Shapes(
            extraSmall = RoundedCornerShape((designTokens.chipCornerDp * 0.55f).coerceAtLeast(4.dp)),
            small = RoundedCornerShape(designTokens.chipCornerDp),
            medium = RoundedCornerShape(designTokens.cardCornerDp),
            large = RoundedCornerShape(designTokens.cardCornerDp),
            extraLarge = RoundedCornerShape(designTokens.buttonCornerDp)
        )
    }

    CompositionLocalProvider(LocalAppDesignStyle provides designTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
