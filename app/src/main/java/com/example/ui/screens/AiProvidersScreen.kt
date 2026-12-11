package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AIUsageEntity
import com.example.data.preferences.UserSettings
import com.example.domain.ai.AiProviderInfo
import com.example.domain.ai.ProviderTestResult
import com.example.ui.components.AssistantCard
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.GreenSwitch
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.Dimensions
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RedAccent

@Composable
fun AiProvidersScreen(
    settings: UserSettings,
    providers: List<AiProviderInfo>,
    aiUsage: List<AIUsageEntity>,
    testResult: ProviderTestResult?,
    onBack: () -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onSelectPrimary: (String) -> Unit,
    onMoveFallback: (Int, Int) -> Unit,
    onTestProvider: (String) -> Unit,
    onUpdateDailyLimit: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "AI Providers",
                onBack = onBack,
                testTag = "providers_topbar"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = Dimensions.ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FirebaseAiNoticeBanner(visible = true)
            }

            testResult?.let { res ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (res.success) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (res.success) "Connection Verified (${res.latencyMs}ms)" else "Setup Required",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(res.message, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            items(providers, key = { it.id }) { provider ->
                val enabled = provider.id in settings.enabledProviders
                val isPrimary = settings.primaryProviderId == provider.id
                val (icon, tint) = when (provider.id) {
                    "local_offline" -> Icons.Default.Memory to EmeraldPrimary
                    "gemini_firebase" -> Icons.Default.AutoAwesome to BlueSecondary
                    "groq_proxy" -> Icons.Default.Bolt to RedAccent
                    "openrouter_proxy" -> Icons.Default.Hub to MaterialTheme.colorScheme.onSurface
                    else -> Icons.Default.CloudOff to AmberAccent
                }

                AssistantCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_card_${provider.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = provider.name, tint = tint)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${if (isPrimary) "Primary • " else ""}${provider.subtitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GreenSwitch(
                            checked = enabled,
                            onCheckedChange = { onToggleProvider(provider.id, it) }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = provider.setupExplanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPrimary) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPrimary(provider.id) }
                        ) {
                            Text(
                                text = if (isPrimary) "Primary Selected" else "Set Primary",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPrimary) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        OutlinedButton(onClick = { onTestProvider(provider.id) }) {
                            Text("Test Connection")
                        }
                    }
                }
            }

            // Fallback Order (matching Screen 9 in collage)
            item {
                Text("Fallback Order (Reorder)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    settings.fallbackOrder.forEachIndexed { index, id ->
                        val label = providers.firstOrNull { it.id == id }?.name ?: id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = if (index == 0) "$label (First)" else label,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onMoveFallback(index, -1) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = { onMoveFallback(index, 1) },
                                    enabled = index < settings.fallbackOrder.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                                }
                            }
                        }
                    }
                }
            }

            // Daily usage limit & metrics
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Daily Cloud Request Limit: ${settings.dailyAiLimit}", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = settings.dailyAiLimit.toFloat(),
                        onValueChange = { onUpdateDailyLimit(it.toInt()) },
                        valueRange = 10f..500f
                    )
                    Text(
                        text = "Requests logged locally: ${aiUsage.size} • Successful: ${aiUsage.count { it.success }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
