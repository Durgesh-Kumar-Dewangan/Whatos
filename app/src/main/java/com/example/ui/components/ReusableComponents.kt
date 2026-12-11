package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.BlueContainer
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnBlueContainer
import com.example.ui.theme.OnPurpleContainer
import com.example.ui.theme.OnRedContainer
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleContainer
import com.example.ui.theme.RedAccent
import com.example.ui.theme.RedContainer
import com.example.ui.theme.SurfaceStyleMode

@Composable
fun SoundwaveLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    backgroundColor: Color? = null,
    barColor: Color? = null,
    shapeOverride: Shape? = null
) {
    val design = LocalAppDesignStyle.current
    val scaledSize = (size.value * design.iconScale.coerceIn(0.88f, 1.18f)).dp
    val shape = shapeOverride ?: design.badgeShape
    val resolvedBars = barColor ?: design.onBannerColor
    val barHeights = listOf(0.28f, 0.52f, 0.72f, 0.52f, 0.28f)
    val bgBrush = if (backgroundColor != null) {
        Brush.linearGradient(colors = listOf(backgroundColor, backgroundColor))
    } else {
        Brush.linearGradient(colors = design.bannerGradient)
    }
    Box(
        modifier = modifier
            .size(scaledSize)
            .clip(shape)
            .background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(scaledSize * 0.06f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            barHeights.forEach { ratio ->
                Box(
                    modifier = Modifier
                        .width(scaledSize * 0.08f)
                        .height(scaledSize * ratio)
                        .clip(CircleShape)
                        .background(resolvedBars)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    testTag: String = "screen_top_bar",
    containerColor: Color = MaterialTheme.colorScheme.background,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val design = LocalAppDesignStyle.current
    TopAppBar(
        modifier = Modifier.testTag(testTag),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("${testTag}_back")
                ) {
                    Icon(
                        imageVector = AppIcons.back(),
                        contentDescription = "Navigate back",
                        modifier = Modifier.size(design.iconSize(22.dp))
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
fun AssistantCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: Dp? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val design = LocalAppDesignStyle.current
    val resolvedPadding = contentPadding ?: design.cardPadding
    val shape = design.cardShape
    val clickModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    if (design.surfaceStyle == SurfaceStyleMode.TACTILE_PILL && containerColor == MaterialTheme.colorScheme.surface) {
        Box(
            modifier = clickModifier
                .shadow(elevation = design.cardElevationDp, shape = shape, clip = false)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(design.tactileTopColor, design.tactileBottomColor)))
                .border(design.cardBorderWidthDp, MaterialTheme.colorScheme.outlineVariant, shape)
        ) {
            Column(
                modifier = Modifier.padding(resolvedPadding),
                content = content
            )
        }
    } else {
        Card(
            modifier = clickModifier,
            shape = shape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = design.cardElevationDp),
            border = BorderStroke(design.cardBorderWidthDp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(resolvedPadding),
                content = content
            )
        }
    }
}

@Composable
fun GreenGradientBannerCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val design = LocalAppDesignStyle.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = design.cardShape,
        shadowElevation = if (design.surfaceStyle == SurfaceStyleMode.SOFT_SHADOW) 5.dp else 2.dp
    ) {
        Box(
            modifier = Modifier
                .background(Brush.horizontalGradient(colors = design.bannerGradient))
                .padding(design.cardPadding)
        ) {
            CompositionLocalProvider(LocalContentColor provides design.onBannerColor) {
                Column(content = content)
            }
        }
    }
}

@Composable
fun TactilePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    emphasize: Boolean = false
) {
    val design = LocalAppDesignStyle.current
    val shape = design.buttonShape
    val bgBrush = if (emphasize) {
        Brush.horizontalGradient(design.bannerGradient)
    } else {
        Brush.verticalGradient(listOf(design.tactileTopColor, design.tactileBottomColor))
    }
    val fgColor = if (emphasize) design.onBannerColor else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(elevation = if (design.isDark) 1.dp else 3.dp, shape = shape, clip = false)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (emphasize) 0.dp else 1.dp,
                color = if (emphasize) Color.Transparent else MaterialTheme.colorScheme.outline,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(design.iconSize(18.dp))
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SkyTopRightPocketDecoration(
    pocketColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            cubicTo(
                w * 0.92f, h * 0.68f,
                w * 0.62f, h * 0.80f,
                w * 0.34f, h * 0.72f
            )
            cubicTo(
                w * 0.10f, h * 0.64f,
                w * 0.14f, h * 0.12f,
                0f, 0f
            )
            close()
        }
        drawPath(path = path, color = pocketColor)
    }
}

@Composable
fun GreenSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onBanner: Boolean = false
) {
    val design = LocalAppDesignStyle.current
    val trackChecked = when {
        onBanner && design.preset == AppThemePreset.FRESH_LIME -> design.onBannerColor.copy(alpha = 0.85f)
        onBanner && design.preset == AppThemePreset.MONOCHROME_MINIMAL -> design.onBannerColor
        onBanner -> Color.White.copy(alpha = 0.34f)
        else -> MaterialTheme.colorScheme.primary
    }
    val thumbChecked = when {
        onBanner && design.preset == AppThemePreset.FRESH_LIME -> MaterialTheme.colorScheme.primary
        onBanner && design.preset == AppThemePreset.MONOCHROME_MINIMAL -> MaterialTheme.colorScheme.primary
        onBanner -> Color.White
        else -> MaterialTheme.colorScheme.onPrimary
    }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = thumbChecked,
            checkedTrackColor = trackChecked,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (onBanner) Color.Black.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outline,
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
fun FilterPillRow(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val design = LocalAppDesignStyle.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(design.space(8.dp))
    ) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            val shape = design.chipShape
            val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            val border = when {
                selected -> null
                design.preset == AppThemePreset.SKY_TASK_FLOW -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            }
            Surface(
                shape = shape,
                color = bg,
                border = border,
                shadowElevation = if (selected && design.surfaceStyle == SurfaceStyleMode.SOFT_SHADOW) 3.dp else 0.dp,
                modifier = Modifier
                    .clip(shape)
                    .clickable { onSelect(key) }
                    .testTag("filter_pill_$key")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    modifier = Modifier.padding(
                        horizontal = design.space(15.dp),
                        vertical = design.space(9.dp)
                    )
                )
            }
        }
    }
}

@Composable
fun SearchBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_field",
    onFilterAction: (() -> Unit)? = null
) {
    val design = LocalAppDesignStyle.current
    val showForestAccentButton = design.preset == AppThemePreset.FOREST_ORGANIC
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = AppIcons.search(),
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(design.iconSize(20.dp))
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = design.buttonShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
        if (showForestAccentButton && onFilterAction != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onFilterAction)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.tune(),
                        contentDescription = "Toggle filter options",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(design.iconSize(22.dp))
                    )
                }
            }
        }
    }
}

@Composable
fun FileTypeBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val design = LocalAppDesignStyle.current
    val (bg, fg) = if (design.preset == AppThemePreset.MONOCHROME_MINIMAL) {
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
    } else {
        when (label.uppercase()) {
            "PDF" -> RedContainer to RedAccent
            "DOC", "DOCX" -> BlueContainer to BlueSecondary
            "PPT", "PPTX" -> OrangeContainer to OrangeAccent
            "XLS", "XLSX" -> EmeraldContainer to EmeraldPrimary
            "IMG", "PNG", "JPG", "VID" -> PurpleContainer to PurpleAccent
            "LNK", "URL", "MEET", "MAP" -> BlueContainer to OnBlueContainer
            else -> AmberContainer to OnAmberContainer
        }
    }
    Surface(
        modifier = modifier.size(design.iconSize(44.dp)),
        shape = design.chipShape,
        color = bg
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label.take(4).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun PriorityBadge(
    priority: String,
    modifier: Modifier = Modifier
) {
    val design = LocalAppDesignStyle.current
    val (bg, fg) = when {
        design.preset == AppThemePreset.MONOCHROME_MINIMAL ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
        design.preset == AppThemePreset.FRESH_LIME && priority.uppercase() in listOf("P0", "P1", "P2") ->
            MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.onSecondary
        design.preset == AppThemePreset.SKY_TASK_FLOW && priority.uppercase() in listOf("P0", "P1") ->
            design.darkPillColor to design.onDarkPillColor
        priority.uppercase() in listOf("P0", "CRITICAL") -> RedContainer to OnRedContainer
        priority.uppercase() in listOf("P1", "URGENT") -> OrangeContainer to OrangeAccent
        priority.uppercase() in listOf("P2", "IMPORTANT") -> AmberContainer to OnAmberContainer
        priority.uppercase() in listOf("P3", "INFO") -> BlueContainer to OnBlueContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape((design.chipCornerDp * 0.55f).coerceIn(4.dp, 16.dp)),
        color = bg
    ) {
        Text(
            text = priority,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun FirebaseAiNoticeBanner(
    visible: Boolean = true,
    message: String = "Running Local Offline Intelligence. Add your own API key in AI Providers for live cloud AI.",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val design = LocalAppDesignStyle.current
    AnimatedVisibility(visible = visible, modifier = modifier) {
        val baseModifier = Modifier.fillMaxWidth().clip(design.chipShape)
        val surfaceModifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier
        Surface(
            shape = design.chipShape,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
            modifier = surfaceModifier
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "AI engine status",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(design.iconSize(18.dp))
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun DemoModeBanner(
    visible: Boolean,
    onClearDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val design = LocalAppDesignStyle.current
    AnimatedVisibility(visible = visible, modifier = modifier) {
        Surface(
            shape = design.chipShape,
            color = AmberContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = "Demo mode active",
                        tint = OnAmberContainer,
                        modifier = Modifier.size(design.iconSize(18.dp))
                    )
                    Text(
                        text = "Sample Demo Data Active (clearly labeled)",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnAmberContainer
                    )
                }
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmberAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClearDemo)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val design = LocalAppDesignStyle.current
    AssistantCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = design.badgeShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(design.iconSize(56.dp))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = design.readableAccentText,
                        modifier = Modifier.size(design.iconSize(28.dp))
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = design.buttonShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(design.buttonShape)
                        .clickable(onClick = onAction)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
