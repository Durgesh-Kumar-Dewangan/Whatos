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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.PriorityLevel
import com.example.ui.components.AssistantCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterPillRow
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SearchBarField
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.Dimensions
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxScreen(
    messages: List<MessageEntity>,
    onBack: () -> Unit,
    onToggleSaved: (MessageEntity) -> Unit,
    onToggleImportant: (MessageEntity) -> Unit,
    onOverridePriority: (Long, PriorityLevel) -> Unit,
    onReplaySpeech: (MessageEntity) -> Unit,
    onSummarizeConversation: (String) -> Unit,
    onOpenWhatsApp: (MessageEntity) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var sortByPriority by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<MessageEntity?>(null) }

    val filtered = remember(messages, filter, searchQuery, sortByPriority) {
        val list = messages.filter { msg ->
            val matchesFilter = when (filter) {
                "IMPORTANT" -> msg.isMarkedImportant || msg.priority in listOf("P0", "P1", "P2")
                "URGENT" -> msg.priority in listOf("P0", "P1")
                "TASKS" -> msg.hasTask || msg.hasDeadline
                "MENTIONS" -> msg.hasMention
                "DOCUMENTS" -> !msg.attachmentFilename.isNullOrBlank() || !msg.extractedLink.isNullOrBlank()
                "FILTERED" -> msg.isFiltered
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                msg.conversationName.contains(searchQuery, ignoreCase = true) ||
                msg.senderName.contains(searchQuery, ignoreCase = true) ||
                msg.redactedText.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
        if (sortByPriority) {
            list.sortedWith(compareBy<MessageEntity> { PriorityLevel.fromCode(it.priority).rank }.thenByDescending { it.timestamp })
        } else {
            list.sortedByDescending { it.timestamp }
        }
    }

    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Notifications",
                onBack = onBack,
                testTag = "inbox_topbar",
                actions = {
                    IconButton(onClick = { sortByPriority = !sortByPriority }) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = "Sort by priority or time",
                            tint = if (sortByPriority) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SearchBarField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search messages, senders, groups...",
                testTag = "inbox_search_field"
            )

            FilterPillRow(
                items = listOf(
                    "ALL" to "All",
                    "IMPORTANT" to "Important",
                    "URGENT" to "Urgent",
                    "TASKS" to "Tasks",
                    "MENTIONS" to "Mentions",
                    "DOCUMENTS" to "Docs",
                    "FILTERED" to "Filtered"
                ),
                selectedKey = filter,
                onSelect = { filter = it }
            )

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.NotificationsNone,
                    title = "No Notifications Match",
                    subtitle = "Captured WhatsApp messages appear here with sender, priority, attachments, and speech status."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.id }) { msg ->
                        AssistantCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inbox_item_${msg.id}"),
                            onClick = { selectedMessage = msg }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldBright),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Chat,
                                        contentDescription = msg.conversationName,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = msg.conversationName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = timeFmt.format(Date(msg.timestamp)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${msg.senderName}: ${msg.redactedText}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PriorityBadge(msg.priority)
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "${msg.classification} • ${msg.speechStatus}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (!msg.attachmentFilename.isNullOrBlank()) {
                                            Icon(Icons.Default.AttachFile, contentDescription = "Attachment", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        }
                                        if (!msg.extractedLink.isNullOrBlank()) {
                                            Icon(Icons.Default.Link, contentDescription = "Link", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                                IconButton(onClick = { onToggleImportant(msg) }) {
                                    Icon(
                                        imageVector = if (msg.isMarkedImportant) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Mark important",
                                        tint = if (msg.isMarkedImportant) AmberAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMessage?.let { active ->
        val msg = messages.firstOrNull { it.id == active.id } ?: active
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(msg.conversationName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "From ${msg.senderName} • ${timeFmt.format(Date(msg.timestamp))} • Extraction: ${msg.extractionQuality}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onToggleSaved(msg) }) {
                        Icon(
                            imageVector = if (msg.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save notification"
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = msg.redactedText,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                msg.attachmentFilename?.let { file ->
                    Text("Exposed filename: $file", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                msg.extractedLink?.let { link ->
                    Text("Extracted link: $link", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }

                Text("Override Classification Priority", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityLevel.entries.forEach { level ->
                        val selected = msg.priority == level.code
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOverridePriority(msg.id, level) }
                        ) {
                            Text(
                                text = level.code,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onReplaySpeech(msg) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Replay Speech")
                    }
                    OutlinedButton(
                        onClick = {
                            onSummarizeConversation(msg.conversationName)
                            selectedMessage = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Summarize")
                    }
                }

                OutlinedButton(
                    onClick = { onOpenWhatsApp(msg) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Original WhatsApp Notification")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
