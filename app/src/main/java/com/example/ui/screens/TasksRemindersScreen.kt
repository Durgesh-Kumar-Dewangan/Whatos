package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.SkyTopRightPocketDecoration
import com.example.ui.components.SoundwaveLogoBadge
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AppIcons
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OrangeAccent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
    val design = LocalAppDesignStyle.current
    val isSkyFlow = design.preset == AppThemePreset.SKY_TASK_FLOW
    var filter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDayOffset by remember { mutableIntStateOf(0) }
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

    val days = remember {
        val numFmt = SimpleDateFormat("dd", Locale.getDefault())
        val weekFmt = SimpleDateFormat("EEEEE", Locale.getDefault())
        (0..4).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            numFmt.format(cal.time) to weekFmt.format(cal.time)
        }
    }
    val todayLabel = remember {
        SimpleDateFormat("EEEE, d MMM", Locale.getDefault()).format(Calendar.getInstance().time)
    }

    Scaffold(
        topBar = {
            if (!isSkyFlow) {
                ScreenTopBar(
                    title = "Tasks & Reminders",
                    onBack = onBack,
                    testTag = "tasks_topbar"
                )
            }
        },
        floatingActionButton = {
            if (!isSkyFlow) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = if (design.preset == AppThemePreset.FOREST_ORGANIC) RoundedCornerShape(14.dp) else CircleShape,
                    modifier = Modifier.testTag("tasks_add_fab")
                ) {
                    Icon(AppIcons.add(), contentDescription = "Create new task")
                }
            }
        }
    ) { padding ->
        if (isSkyFlow) {
            // Authentic "My Task" split layout matching Screenshot 232709
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (design.isDark) MaterialTheme.colorScheme.surface else Color.White)
                    .padding(padding)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SkyTopRightPocketDecoration(
                        pocketColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .width(136.dp)
                            .height(76.dp)
                            .align(Alignment.TopEnd)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 18.dp)
                    ) {
                        SoundwaveLogoBadge(
                            size = 38.dp,
                            backgroundColor = Color.White,
                            barColor = MaterialTheme.colorScheme.primary,
                            shapeOverride = CircleShape
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = design.screenPadding, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("tasks_topbar")) {
                            Icon(AppIcons.back(), contentDescription = "Navigate back")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Tasks & Reminders",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showCreateDialog = true }
                                        .testTag("tasks_add_fab")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(AppIcons.add(), contentDescription = "Create new task", tint = MaterialTheme.colorScheme.onPrimary)
                                    }
                                }
                                Text(todayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            days.forEachIndexed { idx, (num, letter) ->
                                val selected = idx == selectedDayOffset
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedDayOffset = idx }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = num,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }

                // Bold top-rounded sky-blue lower sheet holding floating white task cards
                Surface(
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    color = if (design.isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = design.screenPadding, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                            SuggestedTaskBanner(
                                suggested = unconfirmedAiTasks.first(),
                                onConfirm = onConfirmSuggestedTask,
                                onDismiss = onDeleteTask
                            )
                        }

                        if (filtered.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Default.TaskAlt,
                                title = "No Tasks Here",
                                subtitle = "Tap + above to create a task or let WhatsApp deadline alerts create suggestions.",
                                actionLabel = "Create Task",
                                onAction = { showCreateDialog = true }
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(filtered, key = { it.id }) { task ->
                                    SkyFlowTaskCard(
                                        task = task,
                                        onToggleComplete = { onToggleComplete(task) },
                                        onRemind = { pendingReminderTask = task },
                                        onCalendar = { runCatching { context.startActivity(buildCalendarIntent(task)) } },
                                        onEdit = { editingTask = task },
                                        onDelete = { onDeleteTask(task.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = design.screenPadding),
                verticalArrangement = Arrangement.spacedBy(design.itemSpacing)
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
                    SuggestedTaskBanner(
                        suggested = unconfirmedAiTasks.first(),
                        onConfirm = onConfirmSuggestedTask,
                        onDismiss = onDeleteTask
                    )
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
                                            tint = if (isDone) design.readableAccentText else MaterialTheme.colorScheme.onSurfaceVariant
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
                                            Icon(AppIcons.alarm(), contentDescription = "Set reminder", modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = {
                                            runCatching { context.startActivity(buildCalendarIntent(task)) }
                                        }) {
                                            Icon(AppIcons.calendar(), contentDescription = "Add to Calendar", modifier = Modifier.size(20.dp))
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
    }

    if (showCreateDialog || editingTask != null) {
        val current = editingTask
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var desc by remember(current) { mutableStateOf(current?.description.orEmpty()) }
        var group by remember(current) { mutableStateOf(current?.groupName ?: "Office Team") }
        var dateTxt by remember(current) { mutableStateOf(current?.dueDateText ?: "Tomorrow") }
        var timeTxt by remember(current) { mutableStateOf(current?.dueTimeText ?: "10:00 AM") }
        val priority = remember(current) { PriorityLevel.fromCode(current?.priority ?: "P2") }
        val quickCategories = listOf("Office Team", "College", "Family", "Personal")

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingTask = null
            },
            title = { Text(if (current == null) "Create New Task" else "Edit Task", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isSkyFlow) {
                        val transparentColors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                            unfocusedIndicatorColor = MaterialTheme.colorScheme.outline
                        )
                        TextField(value = title, onValueChange = { title = it }, label = { Text("Task Name") }, singleLine = true, colors = transparentColors)
                        Text("Select Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickCategories.forEach { cat ->
                                val selected = group.equals(cat, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { group = cat }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextField(value = dateTxt, onValueChange = { dateTxt = it }, label = { Text("Date") }, singleLine = true, colors = transparentColors, modifier = Modifier.weight(1f))
                            TextField(value = timeTxt, onValueChange = { timeTxt = it }, label = { Text("Time") }, singleLine = true, colors = transparentColors, modifier = Modifier.weight(1f))
                        }
                        TextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2, colors = transparentColors)
                    } else {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Name") }, singleLine = true)
                        OutlinedTextField(value = group, onValueChange = { group = it }, label = { Text("Group / Source") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = dateTxt, onValueChange = { dateTxt = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = timeTxt, onValueChange = { timeTxt = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveTask(current?.id ?: 0L, title, desc, group, dateTxt, timeTxt, priority)
                        showCreateDialog = false
                        editingTask = null
                    },
                    shape = design.buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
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

@Composable
private fun SkyFlowTaskCard(
    task: TaskEntity,
    onToggleComplete: () -> Unit,
    onRemind: () -> Unit,
    onCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val design = LocalAppDesignStyle.current
    val isDone = task.status == "COMPLETED"
    val badgeTime = task.dueTimeText.ifBlank { task.deadlineLabel.ifBlank { "Today" } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Subtle vertical timeline indicator on left edge (echoing Screenshot 232709)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f))
            )
            HorizontalDivider(
                modifier = Modifier.width(2.dp).height(64.dp),
                color = Color.White.copy(alpha = 0.35f)
            )
        }
        Surface(
            shape = design.cardShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .weight(1f)
                .testTag("task_card_${task.id}")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 30.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable(onClick = onToggleComplete)
                                .testTag("task_check_${task.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Default.CheckBox else AppIcons.taskBoard(),
                                contentDescription = if (isDone) "Mark pending" else "Mark completed",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = task.groupName + if (task.description.isNotBlank()) " • ${task.description}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                    Row(modifier = Modifier.padding(top = 4.dp)) {
                        IconButton(onClick = onRemind, modifier = Modifier.size(36.dp)) {
                            Icon(AppIcons.alarm(), contentDescription = "Set reminder", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onCalendar, modifier = Modifier.size(36.dp)) {
                            Icon(AppIcons.calendar(), contentDescription = "Add to Calendar", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                // High-contrast jet-charcoal pill time badge pinned flush to bottom-right
                Surface(
                    shape = RoundedCornerShape(topStart = 12.dp),
                    color = design.darkPillColor,
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Text(
                        text = badgeTime,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = design.onDarkPillColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestedTaskBanner(
    suggested: TaskEntity,
    onConfirm: (TaskEntity) -> Unit,
    onDismiss: (Long) -> Unit
) {
    val design = LocalAppDesignStyle.current
    Surface(
        shape = design.chipShape,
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
                Button(onClick = { onConfirm(suggested) }, shape = design.buttonShape) {
                    Text("Confirm & Keep")
                }
                OutlinedButton(onClick = { onDismiss(suggested.id) }, shape = design.buttonShape) {
                    Text("Dismiss")
                }
            }
        }
    }
}
