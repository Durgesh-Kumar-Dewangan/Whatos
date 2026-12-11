package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ProcessingEventEntity
import com.example.data.preferences.UserSettings
import com.example.ui.components.AssistantCard
import com.example.ui.components.GreenSwitch
import com.example.ui.components.ScreenTopBar
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.ThemeColorMath

@Composable
fun SettingsPrivacyScreen(
    settings: UserSettings,
    isNotificationAccessGranted: Boolean,
    messageCount: Int,
    hasDemoData: Boolean,
    processingEvents: List<ProcessingEventEntity>,
    onBack: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onSetDarkMode: (String) -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onUpdatePrivacy: (Boolean?, String?, String?, Int?, Int?, Boolean?, Boolean?) -> Unit,
    onEnableAppLock: (String) -> Unit,
    onDisableAppLock: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onLoadDemo: () -> Unit,
    onClearDemo: () -> Unit,
    onWipeAll: () -> Unit
) {
    val context = LocalContext.current
    val design = LocalAppDesignStyle.current
    val activePreset = AppThemePreset.fromName(settings.themePreset)
    var showPinDialog by remember { mutableStateOf(false) }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var showPrivacyDashboard by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportBackup) }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onRestoreBackup) }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Settings",
                onBack = onBack,
                testTag = "settings_topbar"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = design.screenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(design.itemSpacing)
        ) {
            // Theme & Appearance Studio Quick Picker Card
            item {
                AssistantCard(
                    modifier = Modifier.fillMaxWidth().testTag("settings_theme_studio_row"),
                    onClick = { onNavigate(AppRoute.ThemeStudio) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(design.iconSize(40.dp))
                                .clip(design.badgeShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.palette(),
                                contentDescription = "Theme and Appearance",
                                tint = design.readableAccentText,
                                modifier = Modifier.size(design.iconSize(22.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Theme & Appearance",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activePreset.displayName} • Colors, shape, size & icons",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = AppIcons.chevronRight(),
                            contentDescription = "Customize theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppThemePreset.entries.forEach { preset ->
                                val selected = preset == activePreset && settings.customAccentArgb == 0L
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(preset.previewPrimary)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectThemePreset(preset) }
                                        .testTag("settings_quick_preset_${preset.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = preset.displayName,
                                            tint = ThemeColorMath.resolveContrastOnColor(preset.previewPrimary),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Customize",
                            style = MaterialTheme.typography.labelLarge,
                            color = design.readableAccentText
                        )
                    }
                }
            }

            // Primary Grouped List Card matching Screen 10 in collage
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsRowItem(
                        icon = Icons.Default.Security,
                        title = "Privacy & Security",
                        subtitle = "Local storage, redaction & privacy dashboard",
                        onClick = { showPrivacyDashboard = !showPrivacyDashboard },
                        testTag = "settings_privacy_row"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Default.NotificationsActive,
                        title = "Notification Access",
                        subtitle = "Capture WhatsApp notifications",
                        trailingIcon = if (isNotificationAccessGranted) AppIcons.checkCircle() else AppIcons.warning(),
                        trailingTint = if (isNotificationAccessGranted) design.readableAccentText else MaterialTheme.colorScheme.error,
                        onClick = { onNavigate(AppRoute.SetupWizard) },
                        testTag = "settings_notif_access_row"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "App & Battery",
                        subtitle = "Keep listener reliable in background",
                        onClick = {
                            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }.onFailure {
                                com.example.service.NotificationPermissionHelper.openAppDetailsSettings(context)
                            }
                        },
                        testTag = "settings_battery_row"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Default.RecordVoiceOver,
                        title = "Voice & Audio",
                        subtitle = "TTS, language, speed, pitch",
                        onClick = { onNavigate(AppRoute.Voice) },
                        testTag = "settings_voice_row"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Default.Tune,
                        title = "AI Providers",
                        subtitle = if (settings.configuredByokMasks.isEmpty()) {
                            "Local engine & BYOK API keys"
                        } else {
                            "Local engine & ${settings.configuredByokMasks.size} BYOK key(s) saved"
                        },
                        onClick = { onNavigate(AppRoute.Providers) },
                        testTag = "settings_providers_row"
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SettingsRowItem(
                        icon = Icons.Default.Settings,
                        title = "About Application",
                        subtitle = "Permissions, version & architecture",
                        onClick = { showAboutDialog = true },
                        testTag = "settings_about_row"
                    )
                }
            }

            if (showPrivacyDashboard) {
                item {
                    AssistantCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Privacy Dashboard", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "• Local-first processing: $messageCount messages stored exclusively on-device.\n• Sensitive redaction masks OTPs, passwords, and tokens before storage.\n• Untrusted WhatsApp message text is never executed as AI instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("OTP & Password Redaction", style = MaterialTheme.typography.bodyMedium)
                            GreenSwitch(
                                checked = settings.redactSensitiveData,
                                onCheckedChange = { onUpdatePrivacy(null, null, null, null, null, null, it) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow Cloud AI Transmission", style = MaterialTheme.typography.bodyMedium)
                            GreenSwitch(
                                checked = settings.cloudAiTransmissionEnabled,
                                onCheckedChange = { onUpdatePrivacy(null, null, null, null, null, it, null) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("App Lock (Keystore PIN)", style = MaterialTheme.typography.bodyMedium)
                            }
                            GreenSwitch(
                                checked = settings.appLockEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) showPinDialog = true else onDisableAppLock()
                                }
                            )
                        }
                        if (processingEvents.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Recent Processing Logs (${processingEvents.size})", style = MaterialTheme.typography.labelLarge)
                            processingEvents.take(4).forEach { ev ->
                                Text(
                                    text = "• [${ev.stage}/${ev.status}] ${ev.detail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Data & Storage + Retention + Export/Restore
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = design.readableAccentText)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Data & Storage ($messageCount messages)", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Auto-retention window: ${settings.retentionDays} days", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 30, 90, 365).forEach { days ->
                            FilterChip(
                                selected = settings.retentionDays == days,
                                onClick = { onUpdatePrivacy(null, null, null, null, days, null, null) },
                                label = { Text("${days}d") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("whatsapp_ai_backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = if (hasDemoData) onClearDemo else onLoadDemo,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasDemoData) "Clear Demo" else "Load Demo")
                        }
                        Button(
                            onClick = { showWipeConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("settings_wipe_btn")
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete All")
                        }
                    }
                }
            }

            // Quiet Hours & Dark Mode
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Quiet Hours (${settings.quietHoursStart} - ${settings.quietHoursEnd})", style = MaterialTheme.typography.titleSmall)
                            Text("Suppress non-critical TTS overnight", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GreenSwitch(
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = { onUpdatePrivacy(it, null, null, null, null, null, null) }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Appearance Theme", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (key, label) ->
                            FilterChip(
                                selected = settings.darkModeOverride == key,
                                onClick = { onSetDarkMode(key) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set App Lock PIN") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text("4-6 digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onEnableAppLock(pin)
                    showPinDialog = false
                }, enabled = pin.length >= 4) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Delete All Local Data?") },
            text = { Text("This permanently deletes all captured messages, tasks, files vault metadata, and summaries from your device.") },
            confirmButton = {
                Button(
                    onClick = {
                        onWipeAll()
                        showWipeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("WhatsApp AI Assistant") },
            text = {
                Text(
                    "Permissions Explained:\n" +
                        "• Notification Access: Reads permitted WhatsApp notifications exposed by Android (no Accessibility scraping or private DB bypass).\n" +
                        "• Microphone (Optional): Voice command recognition on tap.\n" +
                        "• Post Notifications: Displays foreground TTS playback & task reminders.\n" +
                        "• Storage Access Framework: Opens only user-selected documents."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    trailingTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    testTag: String,
    onClick: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = title, tint = design.readableAccentText, modifier = Modifier.size(design.iconSize(24.dp)))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(trailingIcon, contentDescription = null, tint = trailingTint)
    }
}
