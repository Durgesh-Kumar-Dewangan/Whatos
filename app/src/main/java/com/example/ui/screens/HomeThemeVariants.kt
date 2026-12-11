package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ui.components.SkyTopRightPocketDecoration
import com.example.ui.components.SoundwaveLogoBadge
import com.example.ui.components.TactilePillButton
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.AppIcons
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.viewmodel.DashboardMetrics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class HomeTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val route: AppRoute,
    val testTag: String
)

/**
 * Fresh Lime Editorial hero echoing the uploaded "HealthyFood" screenshot:
 * Top action row with search + bell (orange alert dot) + rounded badge, bold 2-line display header,
 * and tall vertical capsule category selector tabs with a circular white inner icon disc.
 */
@Composable
fun FreshLimeHomeHero(
    tiles: List<HomeTileSpec>,
    unreadCount: Int,
    onOpenMenu: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val design = LocalAppDesignStyle.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(design.space(14.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("home_menu_btn")) {
                    Icon(AppIcons.menu(), contentDescription = "Open navigation drawer")
                }
                IconButton(onClick = { onNavigate(AppRoute.AskAi) }) {
                    Icon(AppIcons.search(), contentDescription = "Search messages with AI")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { onNavigate(AppRoute.ThemeStudio) }, modifier = Modifier.testTag("home_theme_btn")) {
                    Icon(AppIcons.palette(), contentDescription = "Theme & Appearance", tint = MaterialTheme.colorScheme.secondary)
                }
                Box {
                    IconButton(onClick = { onNavigate(AppRoute.Inbox) }, modifier = Modifier.testTag("home_bell_btn")) {
                        Icon(AppIcons.notifications(), contentDescription = "Notification inbox")
                    }
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clickable { onNavigate(AppRoute.Settings) }
                        .testTag("home_profile_btn")
                ) {
                    SoundwaveLogoBadge(size = 36.dp)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "WhatsApp AI\nVoice Assistant",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Listen • Summarize • Organize",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tall vertical capsule category tiles matching screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tiles.forEachIndexed { idx, tile ->
                val active = idx == 0
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    shadowElevation = if (active) 5.dp else 2.dp,
                    border = if (active) null else BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .width(70.dp)
                        .height(104.dp)
                        .clip(CircleShape)
                        .clickable { onNavigate(tile.route) }
                        .testTag(tile.testTag)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = if (active) Color(0xFF1A2408) else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(design.iconSize(22.dp))
                            )
                        }
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Forest Organic Minimal hero echoing the uploaded "Find you best food" screenshot:
 * Compact greeting + badge row, bold 2-line headline, bordered pill search launcher beside
 * a solid forest-green rounded-square tune/theme button, and crisp vertical category pills.
 */
@Composable
fun ForestOrganicHomeHero(
    tiles: List<HomeTileSpec>,
    onOpenMenu: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val design = LocalAppDesignStyle.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(design.space(14.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .clickable { onNavigate(AppRoute.Settings) }
                    .testTag("home_profile_btn")
            ) {
                SoundwaveLogoBadge(size = 40.dp)
                Column {
                    Text(
                        text = "WhatsApp AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Organized daily updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = { onNavigate(AppRoute.Inbox) }, modifier = Modifier.testTag("home_bell_btn")) {
                    Icon(AppIcons.notifications(), contentDescription = "Notification inbox")
                }
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("home_menu_btn")) {
                    Icon(AppIcons.grid(), contentDescription = "Open navigation menu")
                }
            }
        }

        Text(
            text = "Find your important\nmessages & tasks.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Pill search launcher paired with signature forest-green square-rounded tune button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = design.buttonShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(design.buttonShape)
                    .clickable { onNavigate(AppRoute.AskAi) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Search chats, PDFs or ask AI",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = AppIcons.search(),
                        contentDescription = "Ask AI search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onNavigate(AppRoute.ThemeStudio) }
                    .testTag("home_theme_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = AppIcons.tune(),
                        contentDescription = "Theme & Appearance customization",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(design.iconSize(22.dp))
                    )
                }
            }
        }

        // Slender vertical bordered category tiles ending with solid forest accent tile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tiles.forEachIndexed { idx, tile ->
                val emphasized = idx == 0
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (emphasized) null else BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = if (emphasized) 3.dp else 1.dp,
                    modifier = Modifier
                        .width(74.dp)
                        .height(86.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigate(tile.route) }
                        .testTag(tile.testTag)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (emphasized) Color.White.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = if (emphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(design.iconSize(18.dp))
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (emphasized) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sky Blue Task Flow hero echoing the uploaded "My Task" screenshot:
 * Pure white top surface with organic curved sky-blue top-right avatar pocket,
 * bold title + elevated sky-blue rounded-square '+' button, Today + date row, and 5-day selector strip.
 */
@Composable
fun SkyTaskFlowHomeHero(
    tiles: List<HomeTileSpec>,
    onOpenMenu: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val design = LocalAppDesignStyle.current
    val todayLabel = remember {
        SimpleDateFormat("EEEE, d MMM", Locale.getDefault()).format(Calendar.getInstance().time)
    }
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val days = remember {
        val dayNumFmt = SimpleDateFormat("dd", Locale.getDefault())
        val weekFmt = SimpleDateFormat("EEEEE", Locale.getDefault())
        (0..4).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            dayNumFmt.format(cal.time) to weekFmt.format(cal.time)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (design.isDark) MaterialTheme.colorScheme.surface else Color.White)
    ) {
        SkyTopRightPocketDecoration(
            pocketColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .width(148.dp)
                .height(86.dp)
                .align(Alignment.TopEnd)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 20.dp)
                .clickable { onNavigate(AppRoute.Settings) }
                .testTag("home_profile_btn")
        ) {
            SoundwaveLogoBadge(
                size = 42.dp,
                backgroundColor = Color.White,
                barColor = MaterialTheme.colorScheme.primary,
                shapeOverride = CircleShape
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = design.screenPadding, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("home_menu_btn")) {
                    Icon(AppIcons.menu(), contentDescription = "Open navigation drawer")
                }
                IconButton(onClick = { onNavigate(AppRoute.Inbox) }, modifier = Modifier.testTag("home_bell_btn")) {
                    Icon(AppIcons.notifications(), contentDescription = "Notification inbox")
                }
                IconButton(onClick = { onNavigate(AppRoute.ThemeStudio) }, modifier = Modifier.testTag("home_theme_btn")) {
                    Icon(AppIcons.palette(), contentDescription = "Theme & Appearance", tint = MaterialTheme.colorScheme.primary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "My Assistant",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(AppRoute.Tasks) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.add(),
                                contentDescription = "Open tasks",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Signature 5-day horizontal date tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEachIndexed { idx, (num, letter) ->
                    val selected = idx == selectedDayOffset
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shadowElevation = if (selected) 3.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedDayOffset = idx }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = num,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Compact sky shortcut chips exposing every tile testTag
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tiles.forEach { tile ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onNavigate(tile.route) }
                            .testTag(tile.testTag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = tile.icon,
                                contentDescription = tile.title,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(design.iconSize(16.dp))
                            )
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/**
 * Monochrome Editorial Soft-UI hero echoing the uploaded "Daniel Ayomide" reference:
 * Pure quiet whitespace, rounded monochrome avatar emblem, title with verified starburst glyph,
 * crisp inline bold tabular stat counts, tactile soft-beveled pill CTA, and 3x2 rounded square grid.
 */
@Composable
fun MonochromeMinimalHomeHero(
    tiles: List<HomeTileSpec>,
    metrics: DashboardMetrics,
    isMonitoringActive: Boolean,
    onToggleMonitoring: (Boolean) -> Unit,
    onOpenMenu: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val design = LocalAppDesignStyle.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(design.space(14.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clickable { onNavigate(AppRoute.Settings) }
                    .testTag("home_profile_btn")
            ) {
                SoundwaveLogoBadge(size = 56.dp)
            }
            Row {
                IconButton(onClick = { onNavigate(AppRoute.ThemeStudio) }, modifier = Modifier.testTag("home_theme_btn")) {
                    Icon(AppIcons.palette(), contentDescription = "Theme & Appearance")
                }
                IconButton(onClick = { onNavigate(AppRoute.Inbox) }, modifier = Modifier.testTag("home_bell_btn")) {
                    Icon(AppIcons.notifications(), contentDescription = "Notification inbox")
                }
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("home_menu_btn")) {
                    Icon(AppIcons.menu(), contentDescription = "Open navigation menu")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "WhatsApp AI",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Icon(
                    imageVector = AppIcons.verified(),
                    contentDescription = "On-device verified",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(design.iconSize(22.dp))
                )
            }
            Text(
                text = "Listen, summarize, and organize your permitted WhatsApp notifications privately on-device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Inline editorial bold tabular stats ("600 Followers  100 Post" rhythm)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            InlineEditorialStat(metrics.todayMessages, "Today")
            InlineEditorialStat(metrics.importantCount, "Important")
            InlineEditorialStat(metrics.pendingTasksCount, "Tasks")
        }

        // Tactile soft-beveled full-width pill action ("+ Follow" rhythm)
        TactilePillButton(
            text = if (isMonitoringActive) "✓  Monitoring Active" else "+  Enable Monitoring",
            onClick = { onToggleMonitoring(!isMonitoringActive) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_monitoring_switch")
        )

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Workspace",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        // Clean 3x2 rounded square soft-gray tile grid ("My Work" gallery rhythm)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles.chunked(3).forEach { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowTiles.forEach { tile ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(98.dp)
                                .shadow(0.5.dp, design.cardShape, clip = false)
                                .clip(design.cardShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, design.cardShape)
                                .clickable { onNavigate(tile.route) }
                                .padding(10.dp)
                                .testTag(tile.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = tile.title,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(design.iconSize(24.dp))
                                )
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    text = tile.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun InlineEditorialStat(count: Int, label: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            ) {
                append(count.toString())
            }
            append(" ")
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                append(label)
            }
        },
        style = MaterialTheme.typography.titleMedium
    )
}
