package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.dp
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SoundwaveLogoBadge
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.viewmodel.ChatTurn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AskAiScreen(
    chatHistory: List<ChatTurn>,
    isThinking: Boolean,
    aiStatusMessage: String = "Running Local Offline Intelligence. Tap to add your own API key in AI Providers.",
    onConfigureAi: (() -> Unit)? = null,
    onBack: () -> Unit,
    onAskQuestion: (String) -> Unit,
    onCreateTaskFromSuggestion: (String) -> Unit,
    onOpenVoiceAssistant: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    var input by remember { mutableStateOf("") }
    var expandedCitationTurnId by remember { mutableStateOf<Long?>(null) }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val suggestions = listOf(
        "What did my manager say about the project?",
        "When is my next meeting?",
        "What deadlines were shared today?",
        "Which group shared the PDF?",
        "Summarize the college group",
        "What tasks are pending?"
    )

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Ask Your WhatsApp",
                onBack = onBack,
                testTag = "ask_ai_topbar"
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            FirebaseAiNoticeBanner(
                visible = true,
                message = aiStatusMessage,
                onClick = onConfigureAi,
                modifier = Modifier.padding(horizontal = Dimensions.ScreenPadding, vertical = 4.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Dimensions.ScreenPadding, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { q ->
                            AssistChip(
                                onClick = { onAskQuestion(q) },
                                label = { Text(q, maxLines = 1) }
                            )
                        }
                    }
                }

                items(chatHistory, key = { it.id }) { turn ->
                    if (turn.isUser) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp),
                                color = design.userBubbleColor,
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = turn.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = timeFmt.format(Date(turn.timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            Icons.Default.DoneAll,
                                            contentDescription = "Sent",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                SoundwaveLogoBadge(size = 32.dp)
                                Surface(
                                    shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = turn.text,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        turn.noticeText?.takeIf { it.isNotBlank() }?.let { note ->
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = design.readableAccentText
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = timeFmt.format(Date(turn.timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.End)
                                        )
                                    }
                                }
                            }

                            // Action pills matching Screen 8 in collage: Related Messages (N) & Create Task
                            if (turn.citations.isNotEmpty() || turn.suggestedTaskTitle != null) {
                                Row(
                                    modifier = Modifier.padding(start = 40.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (turn.citations.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, design.readableAccentText.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable {
                                                    expandedCitationTurnId = if (expandedCitationTurnId == turn.id) null else turn.id
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.FormatListBulleted,
                                                    contentDescription = null,
                                                    tint = design.readableAccentText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Related Messages (${turn.citations.size})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = design.readableAccentText
                                                )
                                            }
                                        }
                                    }
                                    turn.suggestedTaskTitle?.let { taskTitle ->
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, design.readableAccentText.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable { onCreateTaskFromSuggestion(taskTitle) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.AddTask,
                                                    contentDescription = null,
                                                    tint = design.readableAccentText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Create Task",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = design.readableAccentText
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = expandedCitationTurnId == turn.id) {
                                Column(
                                    modifier = Modifier.padding(start = 40.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    turn.citations.forEach { cit ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "${cit.groupName} • ${cit.senderName} • ${timeFmt.format(Date(cit.timestamp))}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(cit.snippet, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isThinking) {
                    item {
                        Row(
                            modifier = Modifier.padding(start = 40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Analyzing captured notification history...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Bottom composer bar (matching Screen 8 in collage)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Ask anything...") },
                        singleLine = true,
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ask_ai_input")
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ask_ai_send_btn")
                    ) {
                        IconButton(onClick = {
                            if (input.isNotBlank()) {
                                val q = input
                                input = ""
                                onAskQuestion(q)
                            } else {
                                onOpenVoiceAssistant()
                            }
                        }) {
                            Icon(
                                imageVector = if (input.isNotBlank()) Icons.AutoMirrored.Filled.Send else Icons.Default.Mic,
                                contentDescription = if (input.isNotBlank()) "Send question" else "Voice input",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
