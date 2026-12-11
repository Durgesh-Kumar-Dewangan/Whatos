package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AIUsageEntity
import com.example.data.preferences.UserSettings
import com.example.domain.ai.AiProviderInfo
import com.example.domain.ai.ByokProviderClient
import com.example.domain.ai.ProviderTestResult
import com.example.ui.components.AssistantCard
import com.example.ui.components.GreenSwitch
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.BlueSecondary
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.RedAccent
import java.net.URI

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiProvidersScreen(
    settings: UserSettings,
    providers: List<AiProviderInfo>,
    aiUsage: List<AIUsageEntity>,
    testResult: ProviderTestResult?,
    testingProviderId: String?,
    onBack: () -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onSelectPrimary: (String) -> Unit,
    onToggleCloudAi: (Boolean) -> Unit,
    onSaveByokConfig: (String, String?, String?, String?, Boolean) -> Unit,
    onClearByokKey: (String) -> Unit,
    onMoveFallback: (Int, Int) -> Unit,
    onTestProvider: (String) -> Unit,
    onUpdateDailyLimit: (Int) -> Unit
) {
    val design = LocalAppDesignStyle.current
    var editingProvider by remember { mutableStateOf<AiProviderInfo?>(null) }
    val savedCount = settings.configuredByokMasks.size
    val activeProviderName = remember(settings.primaryProviderId, providers) {
        providers.firstOrNull { it.id == settings.primaryProviderId }?.name ?: "Local Offline"
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "AI Providers (BYOK)",
                onBack = onBack,
                testTag = "providers_topbar"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("providers_list"),
            contentPadding = PaddingValues(horizontal = Dimensions.ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Security & BYOK Encryption Banner
            item {
                Surface(
                    shape = design.cardShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Encrypted key storage",
                            tint = design.readableAccentText,
                            modifier = Modifier.padding(top = 2.dp).size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Bring Your Own API Key • Zero Keys Bundled",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Add your personal API key for any provider below. Keys are encrypted on-device with Android Keystore (AES-256-GCM), excluded from JSON backups, and sent directly to each provider over HTTPS. If offline or unconfigured, Local Offline Intelligence responds automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Master Cloud AI Transmission Control
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Allow Cloud AI Requests",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Primary: $activeProviderName • $savedCount key(s) saved • Sensitive data redaction ${if (settings.redactSensitiveData) "ON" else "OFF"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GreenSwitch(
                            checked = settings.cloudAiTransmissionEnabled,
                            onCheckedChange = onToggleCloudAi,
                            modifier = Modifier.testTag("providers_cloud_toggle")
                        )
                    }
                }
            }

            // Live Connection Test Result Banner
            testResult?.let { res ->
                item {
                    val testedName = providers.firstOrNull { it.id == res.providerId }?.name ?: res.providerId
                    Surface(
                        shape = design.chipShape,
                        color = if (res.success) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("providers_test_result")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (res.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = if (res.success) design.readableAccentText else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (res.success) {
                                        "$testedName Verified (${res.latencyMs}ms)"
                                    } else {
                                        "$testedName — Check Configuration"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(res.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Provider Cards
            items(providers, key = { it.id }) { provider ->
                val enabled = provider.id in settings.enabledProviders
                val isPrimary = settings.primaryProviderId == provider.id
                val maskedKey = settings.configuredByokMasks[provider.id]
                val hasKey = !maskedKey.isNullOrBlank()
                val activeModel = settings.providerModels[provider.id]?.ifBlank { provider.defaultModel } ?: provider.defaultModel
                val activeBaseUrl = settings.providerBaseUrls[provider.id]?.ifBlank { provider.defaultBaseUrl } ?: provider.defaultBaseUrl
                val isTesting = testingProviderId == provider.id
                val isMono = design.preset == AppThemePreset.MONOCHROME_MINIMAL

                val (icon, rawTint) = when (provider.id) {
                    "local_offline" -> Icons.Default.Memory to design.readableAccentText
                    "gemini_firebase" -> Icons.Default.AutoAwesome to BlueSecondary
                    "openai_byok" -> Icons.Default.Psychology to design.readableAccentText
                    "anthropic_byok" -> Icons.Default.Forum to OrangeAccent
                    "groq_proxy" -> Icons.Default.Bolt to RedAccent
                    "openrouter_proxy" -> Icons.Default.Hub to PurpleAccent
                    "huggingface_proxy" -> Icons.Default.CloudQueue to AmberAccent
                    else -> Icons.Default.Dns to MaterialTheme.colorScheme.secondary
                }
                val tint = if (isMono) MaterialTheme.colorScheme.onSurface else rawTint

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
                                .size(design.iconSize(42.dp))
                                .clip(design.badgeShape)
                                .background(tint.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = provider.name, tint = tint)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = provider.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val badgeText = when {
                                    isPrimary -> "Primary"
                                    !provider.supportsByok -> "Ready"
                                    hasKey -> "Saved"
                                    else -> "BYOK"
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isPrimary -> MaterialTheme.colorScheme.primary
                                        hasKey || !provider.supportsByok -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isPrimary -> MaterialTheme.colorScheme.onPrimary
                                            hasKey || !provider.supportsByok -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = provider.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

                    if (provider.supportsByok) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val hostLabel = remember(activeBaseUrl) {
                            runCatching { URI(activeBaseUrl).host }.getOrNull().orEmpty()
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (hasKey) "Key: $maskedKey (encrypted)" else "Key: Not configured yet",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (hasKey) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (hasKey) design.readableAccentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("provider_key_status_${provider.id}")
                                )
                                Text(
                                    text = if (hostLabel.isNotBlank()) "Model: $activeModel • $hostLabel" else "Model: $activeModel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (provider.supportsByok) {
                            Button(
                                onClick = { editingProvider = provider },
                                shape = design.buttonShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("provider_configure_btn_${provider.id}")
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (hasKey) "Edit Key" else "Add API Key", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Surface(
                            shape = design.buttonShape,
                            color = if (isPrimary) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .clip(design.buttonShape)
                                .clickable { onSelectPrimary(provider.id) }
                                .testTag("provider_primary_btn_${provider.id}")
                        ) {
                            Text(
                                text = if (isPrimary) "Primary Selected" else "Set Primary",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (isPrimary) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { onTestProvider(provider.id) },
                            enabled = testingProviderId == null,
                            shape = design.buttonShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("provider_test_btn_${provider.id}")
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Testing...")
                            } else {
                                Text(if (provider.supportsByok) "Test Connection" else "Test Engine")
                            }
                        }
                    }
                }
            }

            // Fallback Order (Reorderable chain)
            item {
                Text(
                    text = "Fallback Order (Reorder)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    settings.fallbackOrder.forEachIndexed { index, id ->
                        val info = providers.firstOrNull { it.id == id }
                        val label = info?.name ?: id
                        val ready = id == "local_offline" || id in settings.configuredByokMasks
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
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
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (index == 0) "$label (First)" else label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (ready) "Ready" else "No key saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ready) design.readableAccentText else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { onMoveFallback(index, -1) },
                                    enabled = index > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move $label up")
                                }
                                IconButton(
                                    onClick = { onMoveFallback(index, 1) },
                                    enabled = index < settings.fallbackOrder.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move $label down")
                                }
                            }
                        }
                    }
                }
            }

            // Daily usage limit & local telemetry
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Daily Cloud Request Limit: ${settings.dailyAiLimit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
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

    editingProvider?.let { provider ->
        val existingMask = settings.configuredByokMasks[provider.id]
        val savedModel = settings.providerModels[provider.id]?.ifBlank { provider.defaultModel } ?: provider.defaultModel
        val savedBaseUrl = settings.providerBaseUrls[provider.id]?.ifBlank { provider.defaultBaseUrl } ?: provider.defaultBaseUrl
        ByokConfigDialog(
            provider = provider,
            existingMask = existingMask,
            initialModel = savedModel,
            initialBaseUrl = savedBaseUrl,
            defaultPromote = existingMask == null || settings.primaryProviderId == provider.id,
            onDismiss = { editingProvider = null },
            onSave = { apiKey, model, baseUrl, promote ->
                onSaveByokConfig(provider.id, apiKey, model, baseUrl, promote)
                editingProvider = null
            },
            onRemoveKey = {
                onClearByokKey(provider.id)
                editingProvider = null
            }
        )
    }
    }
}

@Composable
private fun ByokConfigDialog(
    provider: AiProviderInfo,
    existingMask: String?,
    initialModel: String,
    initialBaseUrl: String,
    defaultPromote: Boolean,
    onDismiss: () -> Unit,
    onSave: (apiKey: String?, model: String, baseUrl: String, promoteToPrimary: Boolean) -> Unit,
    onRemoveKey: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    var apiKey by remember(provider.id) { mutableStateOf("") }
    var showKey by remember(provider.id) { mutableStateOf(false) }
    var model by remember(provider.id) { mutableStateOf(initialModel) }
    var baseUrl by remember(provider.id) { mutableStateOf(initialBaseUrl) }
    var promoteToPrimary by remember(provider.id) { mutableStateOf(defaultPromote) }
    var formError by remember(provider.id) { mutableStateOf<String?>(null) }
    val hasExistingKey = !existingMask.isNullOrBlank()
    val urlValidationError = remember(baseUrl) {
        if (baseUrl.isBlank()) "Base URL cannot be empty."
        else ByokProviderClient.validateHttpsBaseUrl(baseUrl)
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Configure ${provider.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (hasExistingKey) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Saved key: $existingMask — leave API key blank to keep it.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        formError = null
                    },
                    label = { Text(if (hasExistingKey) "New API Key (optional)" else "API Key") },
                    placeholder = { Text(provider.keyPlaceholder) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showKey) "Hide API key" else "Show API key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("byok_key_input")
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = {
                        model = it
                        formError = null
                    },
                    label = { Text("Model ID") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("byok_model_input")
                )

                if (provider.recommendedModels.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        provider.recommendedModels.forEach { presetModel ->
                            FilterChip(
                                selected = model.trim() == presetModel,
                                onClick = { model = presetModel },
                                label = { Text(presetModel, maxLines = 1) }
                            )
                        }
                    }
                }

                if (provider.allowsCustomBaseUrl) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = {
                            baseUrl = it
                            formError = null
                        },
                        label = { Text("HTTPS Base URL") },
                        singleLine = true,
                        isError = urlValidationError != null,
                        supportingText = urlValidationError?.let { err ->
                            { Text(err, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("byok_base_url_input")
                    )
                    if (baseUrl.trim().trimEnd('/') != provider.defaultBaseUrl.trimEnd('/')) {
                        TextButton(
                            onClick = { baseUrl = provider.defaultBaseUrl },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text("Reset default URL", color = design.readableAccentText)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Set as primary & enable cloud AI",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    GreenSwitch(
                        checked = promoteToPrimary,
                        onCheckedChange = { promoteToPrimary = it },
                        modifier = Modifier.testTag("byok_promote_switch")
                    )
                }

                formError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Text(
                    text = "Encrypted locally with Android Keystore (AES-256-GCM). Sent only over HTTPS directly to this endpoint.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasExistingKey) {
                    TextButton(
                        onClick = onRemoveKey,
                        modifier = Modifier.testTag("byok_remove_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove Saved Key", color = MaterialTheme.colorScheme.error)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val cleanKey = apiKey.trim()
                            val cleanModel = model.trim()
                            val cleanUrl = baseUrl.trim()
                            when {
                                !hasExistingKey && cleanKey.isEmpty() ->
                                    formError = "Please enter your ${provider.name} API key."
                                cleanModel.isEmpty() ->
                                    formError = "Model ID cannot be empty."
                                urlValidationError != null ->
                                    formError = urlValidationError
                                else -> onSave(cleanKey.ifEmpty { null }, cleanModel, cleanUrl, promoteToPrimary)
                            }
                        },
                        shape = design.buttonShape,
                        modifier = Modifier.testTag("byok_save_btn")
                    ) {
                        Text(if (hasExistingKey && apiKey.isBlank()) "Save Settings" else "Save Key")
                    }
                }
            }
        }
    }
}
