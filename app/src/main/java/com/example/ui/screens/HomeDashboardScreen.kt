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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.Dimensions
import com.example.ui.theme.EmeraldPrimary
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
    val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_list"),
        contentPadding = PaddingValues(horizontal = Dimensions.ScreenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar (matching Screen 1 in collage)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenMenu, modifier = Modifier.testTag("home_menu_btn")) {
                    Icon(Icons.Default.Menu, contentDescription = "Open navigation drawer")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onNavigate(AppRoute.Inbox) }, modifier = Modifier.testTag("home_bell_btn")) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notification inbox")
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
        }

        // Brand Identity: Soundwave Badge + Title + Tagline (matching Screen 1)
        item {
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

        // Real Connection Status & Setup Wizard Banner (never claim connected just because WhatsApp is installed!)
        item {
            val statusLabel = when {
                !isNotificationAccessGranted -> "Notification Access Required"
                isListenerConnected -> "Notification Listener Connected"
                else -> "Permission Granted • Ready for Events"
            }
            val aiLabel = if (settings.primaryProviderId == "local_offline") {
                "AI: Local Offline"
            } else {
                "AI: Local Fallback (Firebase Needed)"
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isNotificationAccessGranted) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                },
                border = BorderStroke(
                    0.5.dp,
                    if (isNotificationAccessGranted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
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
                            imageVector = if (isNotificationAccessGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = statusLabel,
                            tint = if (isNotificationAccessGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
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
                    Text(
                        text = if (isNotificationAccessGranted) "Verify" else "Setup",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Demo Data Banner if active
        item {
            DemoModeBanner(
                visible = hasDemoData,
                onClearDemo = onClearDemoData
            )
        }

        // Prominent Monitoring ON/OFF Green Gradient Card (matching Screen 1)
        item {
            GreenGradientBannerCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.isMonitoringActive) "AI Assistant Active" else "Monitoring Paused",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (!isNotificationAccessGranted) {
                                "Tap banner above to grant Notification Access"
                            } else if (settings.isMonitoringActive) {
                                "Monitoring your WhatsApp"
                            } else {
                                "Notification capture paused by user"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    GreenSwitch(
                        checked = settings.isMonitoringActive,
                        onCheckedChange = onToggleMonitoring,
                        modifier = Modifier.testTag("home_monitoring_switch")
                    )
                }
            }
        }

        // 2x3 Grid Navigation Tiles (matching Screen 1 collage: Groups, Tasks, Files, Summary, Search, Settings)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardGridTile(
                        title = "Groups",
                        subtitle = "${recentGroups.size} chats",
                        icon = Icons.Default.Groups,
                        tint = EmeraldPrimary,
                        modifier = Modifier.weight(1f).testTag("tile_groups"),
                        onClick = { onNavigate(AppRoute.Groups) }
                    )
                    DashboardGridTile(
                        title = "Tasks",
                        subtitle = "${metrics.pendingTasksCount} pending",
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        tint = OrangeAccent,
                        modifier = Modifier.weight(1f).testTag("tile_tasks"),
                        onClick = { onNavigate(AppRoute.Tasks) }
                    )
                    DashboardGridTile(
                        title = "Files",
                        subtitle = "Vault & links",
                        icon = Icons.Default.Folder,
                        tint = BlueSecondary,
                        modifier = Modifier.weight(1f).testTag("tile_files"),
                        onClick = { onNavigate(AppRoute.Files) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardGridTile(
                        title = "Summary",
                        subtitle = "Daily digest",
                        icon = Icons.Default.Description,
                        tint = PurpleAccent,
                        modifier = Modifier.weight(1f).testTag("tile_summary"),
                        onClick = { onNavigate(AppRoute.Digest) }
                    )
                    DashboardGridTile(
                        title = "Search",
                        subtitle = "Ask AI",
                        icon = Icons.Default.Search,
                        tint = BlueSecondary,
                        modifier = Modifier.weight(1f).testTag("tile_search"),
                        onClick = { onNavigate(AppRoute.AskAi) }
                    )
                    DashboardGridTile(
                        title = "Settings",
                        subtitle = "Privacy & AI",
                        icon = Icons.Default.Settings,
                        tint = EmeraldPrimary,
                        modifier = Modifier.weight(1f).testTag("tile_settings"),
                        onClick = { onNavigate(AppRoute.Settings) }
                    )
                }
            }
        }

        // Live Stats Strip
        item {
            AssistantCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricCounter("Today", metrics.todayMessages, EmeraldPrimary)
                    MetricCounter("Important", metrics.importantCount, OrangeAccent)
                    MetricCounter("Filtered", metrics.filteredCount, BlueSecondary)
                    MetricCounter("Spoken", metrics.spokenCount, PurpleAccent)
                    MetricCounter("Tasks", metrics.pendingTasksCount, EmeraldPrimary)
                }
            }
        }

        // 7 Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = onReadLatest,
                        label = { Text("Read latest") },
                        leadingIcon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("qa_read_latest")
                    )
                    AssistChip(
                        onClick = onSummarizeAll,
                        label = { Text("Summarize all") },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("qa_summarize_all")
                    )
                    AssistChip(
                        onClick = onReadUrgent,
                        label = { Text("Read urgent") },
                        leadingIcon = { Icon(Icons.Default.PriorityHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("qa_read_urgent")
                    )
                    AssistChip(
                        onClick = { onNavigate(AppRoute.Tasks) },
                        label = { Text("Pending tasks") },
                        modifier = Modifier.testTag("qa_pending_tasks")
                    )
                    AssistChip(
                        onClick = { onNavigate(AppRoute.Files) },
                        label = { Text("Files & links") },
                        modifier = Modifier.testTag("qa_files_links")
                    )
                    AssistChip(
                        onClick = { onNavigate(AppRoute.AskAi) },
                        label = { Text("Ask AI chat") },
                        modifier = Modifier.testTag("qa_ask_ai")
                    )
                    AssistChip(
                        onClick = onTogglePauseSpeech,
                        label = { Text(if (speechState.isPaused) "Resume speech" else "Pause speech") },
                        leadingIcon = {
                            Icon(
                                if (speechState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("qa_pause_resume")
                    )
                    AssistChip(
                        onClick = { onNavigate(AppRoute.Voice) },
                        label = { Text("Voice studio") },
                        leadingIcon = { Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = { onNavigate(AppRoute.Providers) },
                        label = { Text("AI Providers") }
                    )
                }
            }
        }

        // Empty-state prompt to try sample data OR connect WhatsApp
        if (recentImportant.isEmpty() && recentGroups.isEmpty()) {
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No Captured Notifications Yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Grant Notification Access to capture real WhatsApp messages automatically, or load clearly labeled sample data to explore every screen right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onNavigate(AppRoute.SetupWizard) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("home_setup_wizard_btn")
                        ) {
                            Text("Setup Wizard")
                        }
                        OutlinedButton(
                            onClick = onLoadDemoData,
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

        // Recent Important Notifications
        if (recentImportant.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Important", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onNavigate(AppRoute.Inbox) }
                    )
                }
            }
            items(recentImportant.take(3).size) { idx ->
                val msg = recentImportant[idx]
                AssistantCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(AppRoute.Inbox) }
                ) {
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = timeFormatter.format(Date(msg.timestamp)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${msg.senderName}: ${msg.redactedText}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Recent Group Activity
        if (recentGroups.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Group Activity", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Manage",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onNavigate(AppRoute.Groups) }
                    )
                }
            }
            items(recentGroups.take(3).size) { idx ->
                val conv = recentGroups[idx]
                AssistantCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(AppRoute.Groups) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = conv.lastMessagePreview.ifBlank { "No recent preview" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${conv.messageCount} msgs",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardGridTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    AssistantCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1
            )
            Text(
                text = subtitle,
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
