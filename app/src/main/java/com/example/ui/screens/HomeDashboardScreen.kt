package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.preferences.UserSettings
import com.example.service.SpeechPlaybackState
import com.example.ui.components.AssistantCard
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GreenGradientBannerCard
import com.example.ui.components.GreenSwitch
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SoundwaveLogoBadge
import com.example.ui.components.TactilePillButton
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.PurpleAccent
import com.example.ui.viewmodel.DashboardMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    settings: UserSettings,
    metrics: DashboardMetrics,
    recentImportant: List<MessageEntity>,
    recentGroups: List<ConversationEntity>,
    speechState: SpeechPlaybackState,
    isNotificationAccessGranted: Boolean,
    isListenerConnected: Boolean,
    isWhatsAppInstalled: Boolean,
    hasDemoData: Boolean,
    onToggleMonitoring: (Boolean) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onOpenMenu: () -> Unit,
    onReadLatest: () -> Unit,
    onSummarizeAll: () -> Unit,
    onReadUrgent: () -> Unit,
    onTogglePauseSpeech: () -> Unit,
    onLoadDemoData: () -> Unit,
    onClearDemoData: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val isSkyFlow = design.preset == AppThemePreset.SKY_TASK_FLOW
    val isMono = design.preset == AppThemePreset.MONOCHROME_MINIMAL
    val isForest = design.preset == AppThemePreset.FOREST_ORGANIC
    val isLime = design.preset == AppThemePreset.FRESH_LIME

    val tiles = listOf(
        HomeTileSpec("Groups", "${recentGroups.size} chats", AppIcons.groups(), design.readableAccentText, AppRoute.Groups, "tile_groups"),
        HomeTileSpec("Tasks", "${metrics.pendingTasksCount} pending", AppIcons.taskBoard(), OrangeAccent, AppRoute.Tasks, "tile_tasks"),
        HomeTileSpec("Files", "Vault & links", AppIcons.files(), MaterialTheme.colorScheme.secondary, AppRoute.Files, "tile_files"),
        HomeTileSpec("Summary", "Daily digest", AppIcons.summary(), PurpleAccent, AppRoute.Digest, "tile_summary"),
        HomeTileSpec("Search", "Ask AI", AppIcons.search(), MaterialTheme.colorScheme.secondary, AppRoute.AskAi, "tile_search"),
        HomeTileSpec("Settings", "Privacy & UI", AppIcons.settings(), design.readableAccentText, AppRoute.Settings, "tile_settings")
    )

    val listBg = if (isSkyFlow) {
        if (design.isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.background
    }
    val horizontalPad = if (isSkyFlow) 0.dp else design.screenPadding
    val contentSidePad = if (isSkyFlow) design.screenPadding else 0.dp
    val sectionTitleColor = if (isSkyFlow) {
        if (design.isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val sectionActionColor = if (isSkyFlow) {
        if (design.isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
    } else if (isLime) {
        MaterialTheme.colorScheme.secondary
    } else {
        design.readableAccentText
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(listBg)
            .testTag("home_list"),
        contentPadding = PaddingValues(
            start = horizontalPad,
            end = horizontalPad,
            top = if (isSkyFlow) 0.dp else 10.dp,
            bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (isSkyFlow) 12.dp else design.space(14.dp))
    ) {
        when (design.preset) {
            AppThemePreset.FRESH_LIME -> {
                item {
                    FreshLimeHomeHero(
                        tiles = tiles,
                        unreadCount = metrics.importantCount,
                        onOpenMenu = onOpenMenu,
                        onNavigate = onNavigate
                    )
                }
            }
            AppThemePreset.FOREST_ORGANIC -> {
                item {
                    ForestOrganicHomeHero(
                        tiles = tiles,
                        onOpenMenu = onOpenMenu,
                        onNavigate = onNavigate
                    )
                }
            }
            AppThemePreset.SKY_TASK_FLOW -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                        color = if (design.isDark) MaterialTheme.colorScheme.surface else Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SkyTaskFlowHomeHero(
                            tiles = tiles,
                            onOpenMenu = onOpenMenu,
                            onNavigate = onNavigate
                        )
                    }
                }
            }
            AppThemePreset.MONOCHROME_MINIMAL -> {
                item {
                    MonochromeMinimalHomeHero(
                        tiles = tiles,
                        metrics = metrics,
                        isMonitoringActive = settings.isMonitoringActive,
                        onToggleMonitoring = onToggleMonitoring,
                        onOpenMenu = onOpenMenu,
                        onNavigate = onNavigate
                    )
                }
            }
            AppThemePreset.EMERALD_CLASSIC -> {
                item {
                    ClassicEmeraldHeader(
                        onOpenMenu = onOpenMenu,
                        onNavigate = onNavigate
                    )
                }
            }
        }

        // Real Connection Status & Setup Wizard Banner
        item {
            val statusLabel = when {
                !isNotificationAccessGranted -> "Notification Access Required"
                isListenerConnected -> "Notification Listener Connected"
                else -> "Permission Granted • Ready for Events"
            }
            val providerShortName = when (settings.primaryProviderId) {
                "gemini_firebase" -> "Gemini"
                "openai_byok" -> "OpenAI"
                "anthropic_byok" -> "Claude"
                "groq_proxy" -> "Groq"
                "openrouter_proxy" -> "OpenRouter"
                "huggingface_proxy" -> "Hugging Face"
                "custom_openai" -> "Custom AI"
                else -> "Local Offline"
            }
            val aiLabel = if (
                settings.primaryProviderId != "local_offline" &&
                settings.cloudAiTransmissionEnabled &&
                settings.primaryProviderId in settings.configuredByokMasks
            ) {
                "AI: $providerShortName (BYOK)"
            } else {
                "AI: Local Offline"
            }
            Surface(
                shape = design.chipShape,
                color = when {
                    isSkyFlow -> MaterialTheme.colorScheme.surface
                    isNotificationAccessGranted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f)
                },
                border = BorderStroke(
                    0.6.dp,
                    if (isNotificationAccessGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ),
                shadowElevation = if (isSkyFlow) 3.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = contentSidePad)
                    .clip(design.chipShape)
                    .clickable { onNavigate(AppRoute.SetupWizard) }
                    .testTag("listener_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isNotificationAccessGranted) AppIcons.checkCircle() else AppIcons.warning(),
                            contentDescription = statusLabel,
                            tint = if (isNotificationAccessGranted) design.readableAccentText else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(design.iconSize(20.dp))
                        )
                        Column {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$aiLabel • WhatsApp ${if (isWhatsAppInstalled) "detected" else "not detected"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isSkyFlow) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = design.darkPillColor
                        ) {
                            Text(
                                text = if (isNotificationAccessGranted) "Verify" else "Setup",
                                style = MaterialTheme.typography.labelSmall,
                                color = design.onDarkPillColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Text(
                            text = if (isNotificationAccessGranted) "Verify" else "Setup",
                            style = MaterialTheme.typography.labelLarge,
                            color = design.readableAccentText
                        )
                    }
                }
            }
        }

        // Demo Data Banner if active
        item {
            DemoModeBanner(
                visible = hasDemoData,
                onClearDemo = onClearDemoData,
                modifier = Modifier.padding(horizontal = contentSidePad)
            )
        }

        // Prominent Monitoring ON/OFF Banner (Mono renders its tactile pill toggle in hero above)
        if (!isMono) {
            item {
                if (isSkyFlow) {
                    AssistantCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = contentSidePad)
                    ) {
                        MonitoringBannerRow(
                            isMonitoringActive = settings.isMonitoringActive,
                            isNotificationAccessGranted = isNotificationAccessGranted,
                            titleColor = MaterialTheme.colorScheme.onSurface,
                            subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onBanner = false,
                            onToggleMonitoring = onToggleMonitoring
                        )
                    }
                } else {
                    GreenGradientBannerCard(modifier = Modifier.padding(horizontal = contentSidePad)) {
                        MonitoringBannerRow(
                            isMonitoringActive = settings.isMonitoringActive,
                            isNotificationAccessGranted = isNotificationAccessGranted,
                            titleColor = design.onBannerColor,
                            subtitleColor = design.onBannerColor.copy(alpha = 0.86f),
                            onBanner = true,
                            onToggleMonitoring = onToggleMonitoring
                        )
                    }
                }
            }
        }

        // Classic 2x3 Grid Navigation Tiles (other presets display bespoke hero navigation tiles above)
        if (design.preset == AppThemePreset.EMERALD_CLASSIC) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tiles.chunked(3).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                DashboardGridTile(
                                    tile = tile,
                                    modifier = Modifier.weight(1f).testTag(tile.testTag),
                                    onClick = { onNavigate(tile.route) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Stats Strip (Mono renders its inline editorial stats in hero)
        if (!isMono) {
            item {
                AssistantCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentSidePad)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricCounter("Today", metrics.todayMessages, design.readableAccentText)
                        MetricCounter("Important", metrics.importantCount, if (isLime || isForest) MaterialTheme.colorScheme.secondary else OrangeAccent)
                        MetricCounter("Filtered", metrics.filteredCount, MaterialTheme.colorScheme.secondary)
                        MetricCounter("Spoken", metrics.spokenCount, PurpleAccent)
                        MetricCounter("Tasks", metrics.pendingTasksCount, design.readableAccentText)
                    }
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(
                modifier = Modifier.padding(horizontal = contentSidePad),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = sectionTitleColor
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionPill("Read latest", Icons.Default.RecordVoiceOver, "qa_read_latest", onReadLatest)
                    QuickActionPill("Summarize all", AppIcons.askAi(), "qa_summarize_all", onSummarizeAll)
                    QuickActionPill("Read urgent", Icons.Default.PriorityHigh, "qa_read_urgent", onReadUrgent)
                    QuickActionPill("Pending tasks", AppIcons.taskBoard(), "qa_pending_tasks") { onNavigate(AppRoute.Tasks) }
                    QuickActionPill("Files & links", AppIcons.files(), "qa_files_links") { onNavigate(AppRoute.Files) }
                    QuickActionPill("Ask AI chat", AppIcons.search(), "qa_ask_ai") { onNavigate(AppRoute.AskAi) }
                    QuickActionPill(
                        label = if (speechState.isPaused) "Resume speech" else "Pause speech",
                        icon = if (speechState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        tag = "qa_pause_resume",
                        onClick = onTogglePauseSpeech
                    )
                    QuickActionPill("Voice studio", AppIcons.voice(), "qa_voice") { onNavigate(AppRoute.Voice) }
                    QuickActionPill("Themes", AppIcons.palette(), "qa_themes") { onNavigate(AppRoute.ThemeStudio) }
                    QuickActionPill("AI Providers", AppIcons.tune(), "qa_providers") { onNavigate(AppRoute.Providers) }
                }
            }
        }

        // Empty-state prompt to try sample data OR connect WhatsApp
        if (recentImportant.isEmpty() && recentGroups.isEmpty()) {
            item {
                AssistantCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentSidePad)
                ) {
                    Text(
                        text = "No Captured Notifications Yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Grant Notification Access to capture real WhatsApp messages automatically, or load clearly labeled sample data to explore every screen right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (isMono) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TactilePillButton(
                                text = "Setup Wizard",
                                onClick = { onNavigate(AppRoute.SetupWizard) },
                                emphasize = true,
                                modifier = Modifier.fillMaxWidth().testTag("home_setup_wizard_btn")
                            )
                            TactilePillButton(
                                text = "+ Load Demo Data",
                                onClick = onLoadDemoData,
                                leadingIcon = Icons.Default.Science,
                                modifier = Modifier.fillMaxWidth().testTag("home_load_demo_btn")
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onNavigate(AppRoute.SetupWizard) },
                                shape = design.buttonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("home_setup_wizard_btn")
                            ) {
                                Text("Setup Wizard")
                            }
                            OutlinedButton(
                                onClick = onLoadDemoData,
                                shape = design.buttonShape,
                                modifier = Modifier.testTag("home_load_demo_btn")
                            ) {
                                Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Demo Data")
                            }
                        }
                    }
                }
            }
        }

        // Recent Important Notifications
        if (recentImportant.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentSidePad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLime) "Popular Updates" else "Recent Important",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = sectionTitleColor
                    )
                    Text(
                        text = if (isLime) "View all →" else "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = sectionActionColor,
                        modifier = Modifier.clickable { onNavigate(AppRoute.Inbox) }
                    )
                }
            }
            items(recentImportant.take(3).size) { idx ->
                val msg = recentImportant[idx]
                ThemedImportantMessageCard(
                    msg = msg,
                    timeText = timeFormatter.format(Date(msg.timestamp)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentSidePad),
                    onClick = { onNavigate(AppRoute.Inbox) }
                )
            }
        }

        // Recent Group Activity
        if (recentGroups.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentSidePad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isLime) "Active Circles" else "Recent Group Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = sectionTitleColor
                    )
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelLarge,
                        color = sectionActionColor,
                        modifier = Modifier.clickable { onNavigate(AppRoute.Groups) }
                    )
                }
            }
            items(recentGroups.take(3).size) { idx ->
                val conv = recentGroups[idx]
                AssistantCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentSidePad),
                    onClick = { onNavigate(AppRoute.Groups) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = conv.lastMessagePreview.ifBlank { "No recent preview" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isForest) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${conv.messageCount}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(design.darkPillColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.chevronRight(),
                                        contentDescription = "Open group",
                                        tint = design.onDarkPillColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = if (isLime) CircleShape else RoundedCornerShape(10.dp),
                                color = if (isLime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${conv.messageCount} msgs",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isLime) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
private fun ClassicEmeraldHeader(
    onOpenMenu: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("home_menu_btn")) {
                Icon(AppIcons.menu(), contentDescription = "Open navigation drawer")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onNavigate(AppRoute.ThemeStudio) }, modifier = Modifier.testTag("home_theme_btn")) {
                    Icon(AppIcons.palette(), contentDescription = "Theme & Appearance")
                }
                IconButton(onClick = { onNavigate(AppRoute.Inbox) }, modifier = Modifier.testTag("home_bell_btn")) {
                    Icon(AppIcons.notifications(), contentDescription = "Notification inbox")
                }
                IconButton(onClick = { onNavigate(AppRoute.Settings) }, modifier = Modifier.testTag("home_profile_btn")) {
                    Icon(
                        Icons.Default.AccountCircle,
                        contentDescription = "Settings and Privacy",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SoundwaveLogoBadge(size = 58.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = "WhatsApp AI\nAssistant",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Listen • Summarize • Organize",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MonitoringBannerRow(
    isMonitoringActive: Boolean,
    isNotificationAccessGranted: Boolean,
    titleColor: Color,
    subtitleColor: Color,
    onBanner: Boolean,
    onToggleMonitoring: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isMonitoringActive) "AI Assistant Active" else "Monitoring Paused",
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (!isNotificationAccessGranted) {
                    "Tap banner above to grant Notification Access"
                } else if (isMonitoringActive) {
                    "Monitoring your WhatsApp"
                } else {
                    "Notification capture paused by user"
                },
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor
            )
        }
        GreenSwitch(
            checked = isMonitoringActive,
            onCheckedChange = onToggleMonitoring,
            onBanner = onBanner,
            modifier = Modifier.testTag("home_monitoring_switch")
        )
    }
}

@Composable
private fun ThemedImportantMessageCard(
    msg: MessageEntity,
    timeText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    if (design.preset == AppThemePreset.SKY_TASK_FLOW) {
        // Floating white card with flush dark charcoal bottom-right time pill ("10:00 AM")
        Surface(
            shape = design.cardShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = modifier
                .clip(design.cardShape)
                .clickable(onClick = onClick)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.chats(selected = true),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(design.iconSize(22.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = msg.conversationName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${msg.senderName}: ${msg.redactedText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 12.dp),
                    color = design.darkPillColor,
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = design.onDarkPillColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    } else {
        AssistantCard(modifier = modifier, onClick = onClick) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PriorityBadge(msg.priority)
                    Text(
                        text = msg.conversationName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (design.preset == AppThemePreset.FRESH_LIME) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${msg.senderName}: ${msg.redactedText}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (design.preset == AppThemePreset.FOREST_ORGANIC) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(design.darkPillColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.add(),
                            contentDescription = "Inspect update",
                            tint = design.onDarkPillColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    if (design.preset == AppThemePreset.SKY_TASK_FLOW) {
        Surface(
            shape = design.chipShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier
                .clip(design.chipShape)
                .clickable(onClick = onClick)
                .testTag(tag)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    } else {
        AssistChip(
            onClick = onClick,
            shape = design.chipShape,
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun DashboardGridTile(
    tile: HomeTileSpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    AssistantCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(design.iconSize(40.dp))
                    .clip(design.badgeShape)
                    .background(tile.tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = tile.tint,
                    modifier = Modifier.size(design.iconSize(22.dp))
                )
            }
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleSmall,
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

@Composable
private fun MetricCounter(label: String, count: Int, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
