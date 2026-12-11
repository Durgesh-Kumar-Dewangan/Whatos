package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.data.preferences.UserSettings
import com.example.service.NotificationPermissionHelper
import com.example.ui.components.AssistantCard
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle

@Composable
fun NotificationSetupWizardScreen(
    settings: UserSettings,
    isNotificationAccessGranted: Boolean,
    isListenerBound: Boolean,
    isWhatsAppInstalled: Boolean,
    onRefreshStatus: () -> Unit,
    onOpenAiProviders: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val design = LocalAppDesignStyle.current
    val savedKeyCount = settings.configuredByokMasks.size

    LifecycleResumeEffect(Unit) {
        onRefreshStatus()
        onPauseOrDispose {}
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "WhatsApp Connection Setup",
                onBack = onBack,
                testTag = "wizard_topbar"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("wizard_list"),
            contentPadding = PaddingValues(horizontal = Dimensions.ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isNotificationAccessGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isNotificationAccessGranted) design.readableAccentText else MaterialTheme.colorScheme.error
                        )
                        Column {
                            Text(
                                text = if (isNotificationAccessGranted) {
                                    if (isListenerBound) "Live Listener Connected" else "Permission Granted • Binding Service"
                                } else {
                                    "Notification Access Not Granted"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "WhatsApp installed: ${if (isWhatsAppInstalled) "Yes (com.whatsapp / w4b)" else "Not detected on device"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                WizardStepCard(
                    stepNumber = 1,
                    title = "Understand Notification Scope",
                    body = "This app only reads WhatsApp notifications that Android exposes while Notification Access is enabled. It never bypasses encryption, reads private databases, or uses Accessibility screen scraping."
                )
            }

            item {
                WizardStepCard(
                    stepNumber = 2,
                    title = "Open Android Notification Access",
                    body = "Tap below to open system Notification Access settings, select WhatsApp AI Assistant, and allow access. On Android 13+ sideloaded APKs, if the toggle is greyed out, open App Info → tap the top-right ⋮ menu → Allow restricted settings first."
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { NotificationPermissionHelper.openNotificationAccessSettings(context) },
                        shape = design.buttonShape,
                        modifier = Modifier.testTag("wizard_open_settings_btn")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Notification Access Settings")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { NotificationPermissionHelper.openAppDetailsSettings(context) },
                        shape = design.buttonShape,
                        modifier = Modifier.testTag("wizard_open_app_info_btn")
                    ) {
                        Text("Open App Info (Allow Restricted Settings)")
                    }
                }
            }

            item {
                WizardStepCard(
                    stepNumber = 3,
                    title = "Verify Live Permission State",
                    body = "After returning to the app, verify the OS actually granted NotificationListenerService access and trigger a live bind if needed."
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            NotificationPermissionHelper.requestRebindIfGranted(context)
                            onRefreshStatus()
                        },
                        shape = design.buttonShape,
                        modifier = Modifier.testTag("wizard_verify_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify & Rebind Listener")
                    }
                }
            }

            item {
                WizardStepCard(
                    stepNumber = 4,
                    title = "Send a Test WhatsApp Message",
                    body = if (settings.lastTestCaptureAt > 0L) {
                        "Last captured notification confirmed: ${settings.lastTestCaptureSummary}"
                    } else {
                        "Send a message to yourself or ask a friend to send a WhatsApp message. Once captured by WhatsAppNotificationListenerService, it will appear here and in Notifications."
                    }
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (settings.lastTestCaptureAt > 0L) design.readableAccentText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (settings.lastTestCaptureAt > 0L) "Capture verified" else "Waiting for live notification event",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (settings.lastTestCaptureAt > 0L) design.readableAccentText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                WizardStepCard(
                    stepNumber = 5,
                    title = "Add Your AI API Keys (Optional • BYOK)",
                    body = if (savedKeyCount > 0) {
                        "$savedKeyCount encrypted provider key(s) configured. Manage Gemini, OpenAI, Claude, Groq, OpenRouter, Hugging Face, or custom HTTPS endpoints anytime."
                    } else {
                        "Local Offline Intelligence works right out of the box with no account. After setup, you can optionally add your own encrypted API key for Gemini, OpenAI, Claude, Groq, OpenRouter, Hugging Face, or any HTTPS OpenAI-compatible provider."
                    }
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenAiProviders,
                        shape = design.buttonShape,
                        modifier = Modifier.testTag("wizard_open_providers_btn")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open AI Providers (Add API Keys)")
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepCard(
    stepNumber: Int,
    title: String,
    body: String,
    extra: @Composable () -> Unit = {}
) {
    val design = LocalAppDesignStyle.current
    AssistantCard(modifier = Modifier.fillMaxWidth()) {
        Text("Step $stepNumber: $title", style = MaterialTheme.typography.titleSmall, color = design.readableAccentText)
        Spacer(modifier = Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        extra()
    }
}
