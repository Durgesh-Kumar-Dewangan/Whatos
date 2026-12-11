package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SpeakerPhone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.entity.SpeechHistoryEntity
import com.example.data.preferences.UserSettings
import com.example.service.SpeechPlaybackState
import com.example.service.VoiceCommandRecognizer
import com.example.ui.components.AssistantCard
import com.example.ui.components.GreenSwitch
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VoiceAssistantScreen(
    settings: UserSettings,
    speechState: SpeechPlaybackState,
    speechHistory: List<SpeechHistoryEntity>,
    onBack: () -> Unit,
    onReadLatest: () -> Unit,
    onReadUrgent: () -> Unit,
    onSummarizeGroup: () -> Unit,
    onReadPendingTasks: () -> Unit,
    onReadDailyDigest: () -> Unit,
    onOpenFilesQuestion: () -> Unit,
    onVoiceQuery: (String) -> Unit,
    onPauseResume: () -> Unit,
    onSkip: () -> Unit,
    onRepeatLast: () -> Unit,
    onStopAll: () -> Unit,
    onRefreshRoutes: () -> Unit,
    onUpdateSpeechSettings: (Float?, Float?, String?, Boolean?, String?) -> Unit
) {
    val context = LocalContext.current
    val design = LocalAppDesignStyle.current
    val recognizer = remember { VoiceCommandRecognizer(context) }
    val recState by recognizer.state.collectAsState()
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { recognizer.destroy() }
    }

    val startVoiceCapture = {
        recognizer.startListening(settings.speechLanguage) { spoken ->
            val lower = spoken.lowercase()
            when {
                "latest" in lower -> onReadLatest()
                "urgent" in lower -> onReadUrgent()
                "task" in lower -> onReadPendingTasks()
                "summary" in lower || "digest" in lower -> onReadDailyDigest()
                else -> onVoiceQuery(spoken)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            startVoiceCapture()
        } else {
            permissionDeniedNote = "Microphone permission is needed for voice input. Quick voice actions below still work without mic access."
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (recState.isListening || speechState.isSpeaking) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse"
    )

    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Voice Assistant",
                onBack = onBack,
                testTag = "voice_topbar"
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
            // Glowing Microphone Hero (matching Screen 7 in collage)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(152.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                        )
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(design.bannerGradient))
                                .clickable {
                                    if (recState.isListening) {
                                        recognizer.stopListening()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            startVoiceCapture()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                }
                                .testTag("voice_mic_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Tap to speak",
                                tint = design.onBannerColor,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (recState.isListening) "Listening..." else "Tap to speak",
                        style = MaterialTheme.typography.titleMedium,
                        color = design.readableAccentText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = speechState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recState.recognizedText.isNotBlank()) {
                        Text(
                            text = "Heard: \"${recState.recognizedText}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    (permissionDeniedNote ?: recState.errorMessage)?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Active Playback Queue Controls
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = speechState.currentTitle ?: "Speech Queue (${speechState.queueSize} queued)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = speechState.currentText ?: "Sequential TTS • Call & Audio Focus Protected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Row {
                            IconButton(onClick = onRepeatLast, modifier = Modifier.testTag("voice_repeat_btn")) {
                                Icon(Icons.Default.Replay, contentDescription = "Repeat last announcement")
                            }
                            IconButton(onClick = onPauseResume, modifier = Modifier.testTag("voice_pause_resume_btn")) {
                                Icon(
                                    imageVector = if (speechState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = if (speechState.isPaused) "Resume speech" else "Pause speech"
                                )
                            }
                            IconButton(onClick = onSkip, modifier = Modifier.testTag("voice_skip_btn")) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Skip announcement")
                            }
                            IconButton(onClick = onStopAll, modifier = Modifier.testTag("voice_stop_btn")) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop queue")
                            }
                        }
                    }
                }
            }

            // Action List Cards matching Screen 7 in collage
            item {
                VoiceCommandRowCard(
                    icon = Icons.Default.ChatBubbleOutline,
                    label = "Read latest messages",
                    onClick = onReadLatest,
                    testTag = "voice_cmd_latest"
                )
            }
            item {
                VoiceCommandRowCard(
                    icon = Icons.Default.PriorityHigh,
                    label = "Read urgent messages",
                    onClick = onReadUrgent,
                    testTag = "voice_cmd_urgent"
                )
            }
            item {
                VoiceCommandRowCard(
                    icon = Icons.Default.Description,
                    label = "Summarize a group",
                    onClick = onSummarizeGroup,
                    testTag = "voice_cmd_summarize"
                )
            }
            item {
                VoiceCommandRowCard(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    label = "My pending tasks",
                    onClick = onReadPendingTasks,
                    testTag = "voice_cmd_tasks"
                )
            }
            item {
                VoiceCommandRowCard(
                    icon = Icons.Default.FolderOpen,
                    label = "What files were shared?",
                    onClick = onOpenFilesQuestion,
                    testTag = "voice_cmd_files"
                )
            }

            // Speech Rate, Pitch, Language, Hinglish, and Output Routing Controls
            item {
                AssistantCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Voice & Pronunciation Controls", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Speech Speed: ${String.format("%.2fx", settings.speechSpeed)}", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.speechSpeed,
                        onValueChange = { onUpdateSpeechSettings(it, null, null, null, null) },
                        valueRange = 0.6f..1.8f
                    )

                    Text("Voice Pitch: ${String.format("%.2fx", settings.speechPitch)}", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.speechPitch,
                        onValueChange = { onUpdateSpeechSettings(null, it, null, null, null) },
                        valueRange = 0.7f..1.5f
                    )

                    Text("Language", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        speechState.availableLanguages.take(6).forEach { tag ->
                            val label = when (tag) {
                                "en-IN" -> "English (India)"
                                "en-US" -> "English (US)"
                                "hi-IN" -> "Hindi (हिन्दी)"
                                else -> tag
                            }
                            FilterChip(
                                selected = settings.speechLanguage == tag,
                                onClick = { onUpdateSpeechSettings(null, null, tag, null, null) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hinglish Normalization", style = MaterialTheme.typography.titleSmall)
                            Text("Expands 'kal', 'aaj', 'msg', 'baje' for clear TTS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GreenSwitch(
                            checked = settings.hinglishNormalization,
                            onCheckedChange = { onUpdateSpeechSettings(null, null, null, it, null) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val routeIcon = when {
                                speechState.routeState.isBluetoothConnected -> Icons.Default.BluetoothAudio
                                speechState.routeState.isWiredHeadsetConnected -> Icons.Default.Headphones
                                else -> Icons.Default.SpeakerPhone
                            }
                            Icon(routeIcon, contentDescription = null, tint = design.readableAccentText)
                            Column {
                                Text("Output: ${speechState.routeState.activeRouteLabel}", style = MaterialTheme.typography.titleSmall)
                                Text("Pref: ${settings.audioOutputPreference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(onClick = onRefreshRoutes) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Detect")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AUTO", "BLUETOOTH", "WIRED", "SPEAKER").forEach { route ->
                            FilterChip(
                                selected = settings.audioOutputPreference == route,
                                onClick = { onUpdateSpeechSettings(null, null, null, null, route) },
                                label = { Text(route) }
                            )
                        }
                    }
                }
            }

            if (speechHistory.isNotEmpty()) {
                item {
                    Text("Recent Speech History", style = MaterialTheme.typography.titleMedium)
                }
                items(speechHistory.take(8), key = { it.id }) { entry ->
                    AssistantCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${entry.outputRoute} • ${timeFmt.format(Date(entry.spokenAt))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.spokenText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceCommandRowCard(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    AssistantCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(icon, contentDescription = null, tint = design.readableAccentText)
                Text(label, style = MaterialTheme.typography.titleSmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
