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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.GroupRuleEntity
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.ReadingMode
import com.example.data.local.entity.VIPSenderEntity
import com.example.ui.components.AssistantCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterPillRow
import com.example.ui.components.GreenSwitch
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SearchBarField
import com.example.ui.theme.Dimensions
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupManagementScreen(
    conversations: List<ConversationEntity>,
    onBack: () -> Unit,
    onUpdateConversation: (ConversationEntity) -> Unit,
    onAddManualGroup: (String, String) -> Unit,
    onDeleteGroupHistory: (Long) -> Unit,
    observeVipSenders: (Long) -> Flow<List<VIPSenderEntity>>,
    observeGroupRules: (Long) -> Flow<List<GroupRuleEntity>>,
    onAddVip: (Long, String) -> Unit,
    onRemoveVip: (Long) -> Unit,
    onAddRule: (Long, String, String) -> Unit,
    onRemoveRule: (Long) -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var selectedConversation by remember { mutableStateOf<ConversationEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val activeCount = conversations.count { it.isMonitoringEnabled && it.readingMode != ReadingMode.MUTED.name }
    val mutedCount = conversations.count { !it.isMonitoringEnabled || it.readingMode == ReadingMode.MUTED.name }

    val filtered = remember(conversations, filter, searchQuery) {
        conversations.filter { c ->
            val matchesFilter = when (filter) {
                "ACTIVE" -> c.isMonitoringEnabled && c.readingMode != ReadingMode.MUTED.name
                "MUTED" -> !c.isMonitoringEnabled || c.readingMode == ReadingMode.MUTED.name
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() || c.name.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Groups",
                onBack = onBack,
                testTag = "groups_topbar",
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Default.Search, contentDescription = "Search groups")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("groups_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add group or contact rule")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Dimensions.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showSearch) {
                SearchBarField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search groups or contacts...",
                    testTag = "groups_search_field"
                )
            }

            FilterPillRow(
                items = listOf(
                    "ALL" to "All (${conversations.size})",
                    "ACTIVE" to "Active ($activeCount)",
                    "MUTED" to "Muted ($mutedCount)"
                ),
                selectedKey = filter,
                onSelect = { filter = it }
            )

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Group,
                    title = "No Groups Discovered Yet",
                    subtitle = "Groups and direct chats from WhatsApp (com.whatsapp) and WhatsApp Business (com.whatsapp.w4b) appear automatically as notifications arrive.",
                    actionLabel = "Add Group Rule",
                    onAction = { showAddDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { conv ->
                        val mode = ReadingMode.fromName(conv.readingMode)
                        AssistantCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_card_${conv.id}"),
                            onClick = { selectedConversation = conv }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                        imageVector = if (conv.isGroup) Icons.Default.Group else Icons.Default.Person,
                                        contentDescription = conv.name,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = conv.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        PriorityBadge(conv.priority)
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${mode.displayName} • ${conv.messageCount} msgs • ${timeFmt.format(Date(conv.lastMessageAt))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                GreenSwitch(
                                    checked = conv.isMonitoringEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateConversation(
                                            conv.copy(
                                                isMonitoringEnabled = enabled,
                                                readingMode = if (!enabled) ReadingMode.MUTED.name
                                                else if (conv.readingMode == ReadingMode.MUTED.name) ReadingMode.IMPORTANT_ONLY.name
                                                else conv.readingMode
                                            )
                                        )
                                    }
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Customize group",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Group Customization Bottom Sheet
    selectedConversation?.let { activeConv ->
        val currentConv = conversations.firstOrNull { it.id == activeConv.id } ?: activeConv
        val vipList by observeVipSenders(currentConv.id).collectAsState(initial = emptyList())
        val ruleList by observeGroupRules(currentConv.id).collectAsState(initial = emptyList())
        var newVip by remember { mutableStateOf("") }
        var newRuleKeyword by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { selectedConversation = null }) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(currentConv.name, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (currentConv.packageName == "com.whatsapp.w4b") "WhatsApp Business" else "WhatsApp Messenger",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    Text("Reading Mode", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReadingMode.entries.chunked(2).forEach { rowModes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowModes.forEach { mode ->
                                    val selected = currentConv.readingMode == mode.name
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onUpdateConversation(
                                                    currentConv.copy(
                                                        readingMode = mode.name,
                                                        isMonitoringEnabled = mode != ReadingMode.MUTED
                                                    )
                                                )
                                            }
                                    ) {
                                        Text(
                                            text = mode.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Default Priority", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PriorityLevel.P0, PriorityLevel.P1, PriorityLevel.P2, PriorityLevel.P3, PriorityLevel.P4).forEach { p ->
                            val selected = currentConv.priority == p.code
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateConversation(currentConv.copy(priority = p.code)) }
                            ) {
                                Text(
                                    text = p.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AI Processing", style = MaterialTheme.typography.titleSmall)
                            Text("Include this chat in summaries & Q&A", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        GreenSwitch(
                            checked = currentConv.aiProcessingEnabled,
                            onCheckedChange = { onUpdateConversation(currentConv.copy(aiProcessingEnabled = it)) }
                        )
                    }
                }

                item {
                    Text("Digest Interval", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 120).forEach { mins ->
                            val selected = currentConv.digestIntervalMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateConversation(currentConv.copy(digestIntervalMinutes = mins)) }
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("VIP Senders (Always Announce)", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newVip,
                            onValueChange = { newVip = it },
                            placeholder = { Text("Sender name (e.g., Manager)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            onAddVip(currentConv.id, newVip)
                            newVip = ""
                        }) {
                            Text("Add")
                        }
                    }
                    vipList.forEach { vip ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("★ ${vip.senderName}", style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { onRemoveVip(vip.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove VIP")
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Keyword Rules (Promote to Urgent)", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newRuleKeyword,
                            onValueChange = { newRuleKeyword = it },
                            placeholder = { Text("Keyword (e.g., deployment)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            onAddRule(currentConv.id, newRuleKeyword, "PROMOTE_URGENT")
                            newRuleKeyword = ""
                        }) {
                            Text("Save")
                        }
                    }
                    ruleList.forEach { rule ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("\"${rule.keyword}\" → ${rule.action}", style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { onRemoveRule(rule.id) }) {
                                Icon(Icons.Default.Close, contentDescription = "Delete rule")
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            onDeleteGroupHistory(currentConv.id)
                            selectedConversation = null
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Group History", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var groupName by remember { mutableStateOf("") }
        var isBusiness by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add WhatsApp Group / Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Exact WhatsApp title") },
                        singleLine = true
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("WhatsApp Business (w4b)", style = MaterialTheme.typography.bodyMedium)
                        GreenSwitch(checked = isBusiness, onCheckedChange = { isBusiness = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddManualGroup(groupName, if (isBusiness) "com.whatsapp.w4b" else "com.whatsapp")
                    showAddDialog = false
                }) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
