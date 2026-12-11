package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.TaskEntity
import com.example.ui.components.AssistantCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterPillRow
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.SearchBarField
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.Dimensions
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OrangeAccent

@Composable
fun TasksRemindersScreen(
    tasks: List<TaskEntity>,
    onBack: () -> Unit,
    onSaveTask: (Long, String, String, String, String, String, PriorityLevel) -> Unit,
    onConfirmSuggestedTask: (TaskEntity) -> Unit,
    onToggleComplete: (TaskEntity) -> Unit,
    onSnoozeTask: (TaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onScheduleReminder: (TaskEntity, Int) -> Unit,
    buildCalendarIntent: (TaskEntity) -> Intent
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingReminderTask by remember { mutableStateOf<TaskEntity?>(null) }

    val now = System.currentTimeMillis()
    val pendingCount = tasks.count { it.status == "PENDING" }
    val doneCount = tasks.count { it.status == "COMPLETED" }
    val overdueCount = tasks.count { it.status == "PENDING" && it.dueAt < now }

    val unconfirmedAiTasks = tasks.filter { it.isAiSuggested && !it.isConfirmedByUser }

    val filtered = remember(tasks, filter, searchQuery) {
        tasks.filter { t ->
            val matchesFilter = when (filter) {
                "PENDING" -> t.status == "PENDING"
                "DONE" -> t.status == "COMPLETED"
                "OVERDUE" -> t.status == "PENDING" && t.dueAt < now
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.groupName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = "Tasks & Reminders",
                onBack = onBack,
                testTag = "tasks_topbar"
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = EmeraldBright,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("tasks_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create new task")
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
            SearchBarField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search tasks or groups...",
                testTag = "tasks_search_field"
            )

            FilterPillRow(
                items = listOf(
                    "ALL" to "All (${tasks.size})",
                    "PENDING" to "Pending ($pendingCount)",
                    "DONE" to "Done ($doneCount)",
                    "OVERDUE" to "Overdue ($overdueCount)"
                ),
                selectedKey = filter,
                onSelect = { filter = it }
            )

            if (unconfirmedAiTasks.isNotEmpty()) {
                val suggested = unconfirmedAiTasks.first()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Confirm AI-Detected Task?",
                            style = MaterialTheme.typography.titleSmall,
                            color = OnAmberContainer
                        )
                        Text(
                            text = "\"${suggested.title}\" (${suggested.groupName} • ${suggested.deadlineLabel})",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnAmberContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onConfirmSuggestedTask(suggested) }) {
                                Text("Confirm & Keep")
                            }
                            OutlinedButton(onClick = { onDeleteTask(suggested.id) }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.TaskAlt,
                    title = "No Tasks Here",
                    subtitle = "Action items detected from WhatsApp deadlines and tasks you create manually appear here.",
                    actionLabel = "Create Task",
                    onAction = { showCreateDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { task ->
                        val isDone = task.status == "COMPLETED"
                        AssistantCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("task_card_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleComplete(task) },
                                    modifier = Modifier.testTag("task_check_${task.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = if (isDone) "Mark pending" else "Mark completed",
                                        tint = if (isDone) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${task.groupName} • ${task.deadlineLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Flag,
                                    contentDescription = "Priority ${task.priority}",
                                    tint = if (task.priority in listOf("P0", "P1")) MaterialTheme.colorScheme.error else OrangeAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PriorityBadge(task.priority)
                                Row {
                                    IconButton(onClick = { pendingReminderTask = task }) {
                                        Icon(Icons.Default.Alarm, contentDescription = "Set reminder", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = {
                                        runCatching { context.startActivity(buildCalendarIntent(task)) }
                                    }) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = "Add to Calendar", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onSnoozeTask(task) }) {
                                        Icon(Icons.Default.Snooze, contentDescription = "Snooze task", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { editingTask = task }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingTask != null) {
        val current = editingTask
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var desc by remember(current) { mutableStateOf(current?.description.orEmpty()) }
        var group by remember(current) { mutableStateOf(current?.groupName ?: "Office Team") }
        var dateTxt by remember(current) { mutableStateOf(current?.dueDateText ?: "Tomorrow") }
        var timeTxt by remember(current) { mutableStateOf(current?.dueTimeText ?: "10:00 AM") }
        var priority by remember(current) { mutableStateOf(PriorityLevel.fromCode(current?.priority ?: "P2")) }

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingTask = null
            },
            title = { Text(if (current == null) "Create New Task" else "Edit Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Name") }, singleLine = true)
                    OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Group / Source") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dateTxt, onValueChange = { dateTxt = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = timeTxt, onValueChange = { timeTxt = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveTask(current?.id ?: 0L, title, desc, group, dateTxt, timeTxt, priority)
                    showCreateDialog = false
                    editingTask = null
                }) {
                    Text(if (current == null) "Create Task" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    editingTask = null
                }) { Text("Cancel") }
            }
        )
    }

    pendingReminderTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingReminderTask = null },
            title = { Text("Confirm Local Reminder") },
            text = {
                Text("Schedule an Android notification reminder for \"${task.title}\" (${task.groupName})?")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onScheduleReminder(task, 15)
                        pendingReminderTask = null
                    }) { Text("In 15m") }
                    Button(onClick = {
                        onScheduleReminder(task, 60)
                        pendingReminderTask = null
                    }) { Text("In 1h") }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReminderTask = null }) { Text("Cancel") }
            }
        )
    }
}
