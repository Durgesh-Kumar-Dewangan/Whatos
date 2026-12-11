package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SummaryEntity
import com.example.ui.components.AssistantCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.GreenGradientBannerCard
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.OnAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DailyDigestScreen(
    summaries: List<SummaryEntity>,
    aiStatusMessage: String = "Running Local Offline Intelligence. Tap to add your own API key in AI Providers.",
    onConfigureAi: (() -> Unit)? = null,
    onBack: () -> Unit,
    onGenerateDigest: (String) -> Unit,
    onListenFullSummary: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    val intervals = listOf("10m", "15m", "30m", "Hourly", "Morning", "Afternoon", "Evening", "Manual")
    var selectedInterval by remember { mutableStateOf("Morning") }
    val dateLabel = remember { SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date()) }
    val totalUpdates = summaries.sumOf { it.updateCount }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Daily Summary",
                onBack = onBack,
                testTag = "digest_topbar"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = Dimensions.ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                FirebaseAiNoticeBanner(
                    visible = true,
                    message = aiStatusMessage,
                    onClick = onConfigureAi
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    intervals.forEach { interval ->
                        FilterChip(
                            selected = selectedInterval == interval,
                            onClick = {
                                selectedInterval = interval
                                onGenerateDigest(interval)
                            },
                            label = { Text(interval) }
                        )
                    }
                }
            }

            item {
                GreenGradientBannerCard {
                    Text(
                        text = "Your Daily WhatsApp Briefing",
                        style = MaterialTheme.typography.titleLarge,
                        color = design.onBannerColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${summaries.size} groups • $totalUpdates important updates",
                        style = MaterialTheme.typography.bodyMedium,
                        color = design.onBannerColor.copy(alpha = 0.88f)
                    )
                }
            }

            if (summaries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AutoAwesome,
                        title = "No Digest Generated Yet",
                        subtitle = "Tap an interval chip above or Generate Now to build a deduplicated briefing from your captured messages.",
                        actionLabel = "Generate Manual Digest",
                        onAction = { onGenerateDigest("Manual") }
                    )
                }
            } else {
                items(summaries, key = { it.id }) { summary ->
                    AssistantCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                Text(summary.groupName, style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberContainer
                            ) {
                                Text(
                                    text = "${summary.updateCount} updates",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = OnAmberContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(summary.summaryText, style = MaterialTheme.typography.bodyMedium)
                        if (summary.decisionsText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Decisions: ${summary.decisionsText}", style = MaterialTheme.typography.bodySmall, color = design.readableAccentText)
                        }
                        if (summary.deadlinesText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Deadlines: ${summary.deadlinesText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        if (summary.unansweredQuestionsText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Open Questions: ${summary.unansweredQuestionsText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (summary.generatedBy.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Generated by ${summary.generatedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = onListenFullSummary,
                        shape = design.buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("digest_listen_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Listen Full Summary", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
