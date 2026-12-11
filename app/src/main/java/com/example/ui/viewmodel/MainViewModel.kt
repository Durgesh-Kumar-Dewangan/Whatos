package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.WhatsAppAssistantApp
import com.example.data.local.entity.AIUsageEntity
import com.example.data.local.entity.AttachmentEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.GroupRuleEntity
import com.example.data.local.entity.LinkEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.PriorityLevel
import com.example.data.local.entity.ProcessingEventEntity
import com.example.data.local.entity.ReminderEntity
import com.example.data.local.entity.SpeechHistoryEntity
import com.example.data.local.entity.SummaryEntity
import com.example.data.local.entity.TaskEntity
import com.example.data.local.entity.VIPSenderEntity
import com.example.data.preferences.UserSettings
import com.example.di.AppContainer
import com.example.domain.ai.AiCitation
import com.example.domain.ai.AiProviderInfo
import com.example.domain.ai.ByokProviderClient
import com.example.domain.ai.ProviderTestResult
import com.example.domain.vault.DocumentInspectionHelper
import com.example.receiver.ReminderAlarmReceiver
import com.example.service.NotificationActionCache
import com.example.service.NotificationPermissionHelper
import com.example.service.SpeechForegroundService
import com.example.service.SpeechPlaybackState
import com.example.worker.DigestWorkManagerWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatTurn(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val citations: List<AiCitation> = emptyList(),
    val suggestedTaskTitle: String? = null,
    val noticeText: String? = null
)

data class DashboardMetrics(
    val todayMessages: Int = 0,
    val importantCount: Int = 0,
    val filteredCount: Int = 0,
    val spokenCount: Int = 0,
    val pendingTasksCount: Int = 0
)

class MainViewModel(
    private val appContext: Context,
    private val container: AppContainer
) : ViewModel() {

    private val db = container.database
    private val prefs = container.preferences
    private val speech = container.speechQueueManager
    private val aiRepo = container.aiRepository

    val settings: StateFlow<UserSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val conversations: StateFlow<List<ConversationEntity>> = db.conversationDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<MessageEntity>> = db.messageDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val attachments: StateFlow<List<AttachmentEntity>> = db.vaultDao().observeAttachments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val links: StateFlow<List<LinkEntity>> = db.vaultDao().observeLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = db.taskReminderDao().observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = db.taskReminderDao().observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val summaries: StateFlow<List<SummaryEntity>> = db.summaryDao().observeSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speechHistory: StateFlow<List<SpeechHistoryEntity>> = db.telemetryDao().observeSpeechHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiUsage: StateFlow<List<AIUsageEntity>> = db.telemetryDao().observeAiUsage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val processingEvents: StateFlow<List<ProcessingEventEntity>> = db.telemetryDao().observeProcessingEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val speechState: StateFlow<SpeechPlaybackState> = speech.state

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(messages, tasks, speechHistory) { msgs, taskList, spoken ->
        val dayAgo = System.currentTimeMillis() - 86_400_000L
        val todayMsgs = msgs.filter { it.timestamp >= dayAgo }
        DashboardMetrics(
            todayMessages = todayMsgs.size,
            importantCount = msgs.count { it.priority in listOf("P0", "P1", "P2") },
            filteredCount = msgs.count { it.isFiltered },
            spokenCount = spoken.count { it.status == "COMPLETED" },
            pendingTasksCount = taskList.count { it.status == "PENDING" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val hasDemoData: StateFlow<Boolean> = messages.map { list -> list.any { it.isDemoData } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _chatHistory = MutableStateFlow(
        listOf(
            ChatTurn(
                isUser = false,
                text = "Ask me anything about your captured WhatsApp messages, shared files, deadlines, or pending tasks. Answers stay grounded in your captured notification history.",
                noticeText = "Running Local Offline Intelligence. Add your own API key in AI Providers anytime for live cloud AI."
            )
        )
    )
    val chatHistory: StateFlow<List<ChatTurn>> = _chatHistory.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _providerTestResult = MutableStateFlow<ProviderTestResult?>(null)
    val providerTestResult: StateFlow<ProviderTestResult?> = _providerTestResult.asStateFlow()

    private val _testingProviderId = MutableStateFlow<String?>(null)
    val testingProviderId: StateFlow<String?> = _testingProviderId.asStateFlow()

    private val _statusFeedback = MutableStateFlow<String?>(null)
    val statusFeedback: StateFlow<String?> = _statusFeedback.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    val providers: List<AiProviderInfo> = aiRepo.availableProviders()

    fun consumeFeedback() {
        _statusFeedback.value = null
    }

    fun showFeedback(msg: String) {
        _statusFeedback.value = msg
    }

    // Monitoring & Speech Controls
    fun toggleMonitoring(active: Boolean) {
        viewModelScope.launch {
            prefs.setMonitoringActive(active)
            _statusFeedback.value = if (active) "WhatsApp monitoring active" else "WhatsApp monitoring paused"
        }
    }

    fun toggleSpeechPaused() {
        if (speechState.value.isPaused) {
            speech.resume()
        } else {
            speech.pause()
        }
    }

    fun readLatestMessages() {
        val latest = messages.value.filter { !it.isFiltered }.take(3)
        if (latest.isEmpty()) {
            speech.enqueue(title = "Inbox", text = "No captured messages found yet.")
            _statusFeedback.value = "No messages to read yet"
            return
        }
        SpeechForegroundService.startSafely(appContext, "Reading Latest Messages", "${latest.size} updates queued")
        latest.forEach { msg ->
            speech.enqueue(
                messageId = msg.id,
                title = msg.conversationName,
                text = "${msg.conversationName}, from ${msg.senderName}: ${msg.redactedText}",
                priority = PriorityLevel.fromCode(msg.priority)
            )
        }
    }

    fun readUrgentMessages() {
        val urgent = messages.value.filter { it.priority in listOf("P0", "P1", "P2") }.take(4)
        if (urgent.isEmpty()) {
            speech.enqueue(title = "Urgent Alerts", text = "No urgent messages at the moment.")
            _statusFeedback.value = "No urgent messages found"
            return
        }
        SpeechForegroundService.startSafely(appContext, "Urgent Messages", "${urgent.size} urgent updates")
        urgent.forEach { msg ->
            speech.enqueue(
                messageId = msg.id,
                title = "${msg.priority} • ${msg.conversationName}",
                text = "Urgent from ${msg.senderName} in ${msg.conversationName}: ${msg.redactedText}",
                priority = PriorityLevel.fromCode(msg.priority)
            )
        }
    }

    fun readPendingTasks() {
        val pending = tasks.value.filter { it.status == "PENDING" }
        if (pending.isEmpty()) {
            speech.enqueue(title = "Tasks", text = "You have no pending tasks.")
            return
        }
        val text = buildString {
            append("You have ${pending.size} pending tasks. ")
            pending.take(5).forEachIndexed { idx, t ->
                append("Task ${idx + 1}: ${t.title}, due ${t.deadlineLabel}. ")
            }
        }
        SpeechForegroundService.startSafely(appContext, "Pending Tasks", "${pending.size} tasks")
        speech.enqueue(title = "Pending Tasks", text = text, priority = PriorityLevel.P2)
    }

    fun readFullDailySummary() {
        val list = summaries.value
        if (list.isEmpty()) {
            generateDailyDigest("Manual", speakAfter = true)
            return
        }
        val text = buildString {
            append("Here is your daily WhatsApp briefing across ${list.size} groups. ")
            list.take(6).forEach { s ->
                append("${s.groupName}: ${s.summaryText}. ")
            }
        }
        SpeechForegroundService.startSafely(appContext, "Daily Summary", "Reading ${list.size} group briefings")
        speech.enqueue(title = "Daily WhatsApp Briefing", text = text, priority = PriorityLevel.P2)
    }

    fun replayMessageSpeech(message: MessageEntity) {
        SpeechForegroundService.startSafely(appContext, message.conversationName, message.senderName)
        speech.enqueue(
            messageId = message.id,
            title = message.conversationName,
            text = "${message.conversationName}, ${message.senderName}: ${message.redactedText}",
            priority = PriorityLevel.P1
        )
    }

    fun skipSpeech() = speech.skip()
    fun repeatLastSpeech() = speech.repeatLast()
    fun stopSpeechQueue() {
        speech.stopAll()
        SpeechForegroundService.stop(appContext)
    }

    fun refreshAudioRoutes() = speech.refreshRoutes()

    fun updateSpeechSettings(
        speed: Float? = null,
        pitch: Float? = null,
        language: String? = null,
        hinglishNorm: Boolean? = null,
        audioRoute: String? = null
    ) {
        viewModelScope.launch {
            prefs.updateSpeechConfig(speed, pitch, language, hinglishNorm, audioRoute)
        }
    }

    // Conversation / Group Management
    fun updateConversation(updated: ConversationEntity) {
        viewModelScope.launch {
            db.conversationDao().update(updated)
        }
    }

    fun addManualGroup(name: String, packageName: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val key = "${packageName}:${clean.lowercase()}"
            if (db.conversationDao().findByKey(key) == null) {
                db.conversationDao().upsert(
                    ConversationEntity(
                        conversationKey = key,
                        name = clean,
                        packageName = packageName,
                        isGroup = true
                    )
                )
                _statusFeedback.value = "Added $clean"
            }
        }
    }

    fun observeVipSenders(conversationId: Long) = db.rulesAndVipDao().observeVipSenders(conversationId)
    fun observeGroupRules(conversationId: Long) = db.rulesAndVipDao().observeRules(conversationId)

    fun addVipSender(conversationId: Long, senderName: String) {
        if (senderName.isBlank()) return
        viewModelScope.launch {
            db.rulesAndVipDao().insertVipSender(
                VIPSenderEntity(conversationId = conversationId, senderName = senderName.trim())
            )
            _statusFeedback.value = "Added VIP sender: ${senderName.trim()}"
        }
    }

    fun removeVipSender(vipId: Long) {
        viewModelScope.launch { db.rulesAndVipDao().deleteVipSender(vipId) }
    }

    fun addGroupRule(conversationId: Long, keyword: String, action: String) {
        if (keyword.isBlank()) return
        viewModelScope.launch {
            db.rulesAndVipDao().insertRule(
                GroupRuleEntity(conversationId = conversationId, keyword = keyword.trim(), action = action)
            )
            _statusFeedback.value = "Keyword rule saved"
        }
    }

    fun removeGroupRule(ruleId: Long) {
        viewModelScope.launch { db.rulesAndVipDao().deleteRule(ruleId) }
    }

    fun deleteConversationHistory(conversationId: Long) {
        viewModelScope.launch {
            container.backupExportManager.deleteConversationHistory(conversationId)
            _statusFeedback.value = "Group history deleted"
        }
    }

    // Inbox actions
    fun toggleSavedMessage(msg: MessageEntity) {
        viewModelScope.launch {
            db.messageDao().setSaved(msg.id, !msg.isSaved)
        }
    }

    fun toggleImportantMessage(msg: MessageEntity) {
        viewModelScope.launch {
            val newImportant = !msg.isMarkedImportant
            val newPriority = if (newImportant) PriorityLevel.P1.code else PriorityLevel.P3.code
            db.messageDao().setImportant(msg.id, newImportant, newPriority)
        }
    }

    fun overrideMessagePriority(messageId: Long, priority: PriorityLevel) {
        viewModelScope.launch {
            db.messageDao().overridePriority(messageId, priority.code)
            _statusFeedback.value = "Priority updated to ${priority.code}"
        }
    }

    fun openWhatsAppNotification(msg: MessageEntity): Boolean {
        val pending = NotificationActionCache.get(msg.dedupHash)
        if (pending != null) {
            runCatching {
                pending.send()
                return true
            }
        }
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(msg.packageName)
            ?: appContext.packageManager.getLaunchIntentForPackage("com.whatsapp")
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(launchIntent)
            return true
        }
        _statusFeedback.value = "Original notification PendingIntent expired and WhatsApp is not installed."
        return false
    }

    fun summarizeConversationToChat(conversationName: String) {
        viewModelScope.launch {
            val msgs = messages.value.filter { it.conversationName.equals(conversationName, ignoreCase = true) }
            val result = aiRepo.summarizeConversation(conversationName, msgs)
            _chatHistory.value = _chatHistory.value + listOf(
                ChatTurn(isUser = true, text = "Summarize $conversationName"),
                ChatTurn(
                    isUser = false,
                    text = result.answer,
                    citations = result.citations,
                    noticeText = result.noticeMessage
                )
            )
            speech.enqueue(title = "$conversationName Summary", text = result.answer)
        }
    }

    // Ask Your WhatsApp AI
    fun askQuestion(question: String) {
        val clean = question.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _chatHistory.value = _chatHistory.value + ChatTurn(isUser = true, text = clean)
            _isAiThinking.value = true
            try {
                val res = aiRepo.answerQuestion(clean)
                _chatHistory.value = _chatHistory.value + ChatTurn(
                    isUser = false,
                    text = res.answer,
                    citations = res.citations,
                    suggestedTaskTitle = res.suggestedTaskTitle,
                    noticeText = res.noticeMessage
                )
            } finally {
                _isAiThinking.value = false
            }
        }
    }

    // Tasks & Reminders
    fun saveTask(
        existingId: Long = 0L,
        title: String,
        description: String,
        groupName: String,
        dueDateText: String,
        dueTimeText: String,
        priority: PriorityLevel,
        isConfirmed: Boolean = true
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val label = listOf(dueDateText, dueTimeText).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Today" }
            db.taskReminderDao().upsertTask(
                TaskEntity(
                    id = existingId,
                    title = title.trim(),
                    description = description.trim(),
                    groupName = groupName.ifBlank { "Personal" },
                    deadlineLabel = label,
                    dueDateText = dueDateText,
                    dueTimeText = dueTimeText,
                    dueAt = System.currentTimeMillis() + 3_600_000L * 3,
                    priority = priority.code,
                    status = "PENDING",
                    isConfirmedByUser = isConfirmed
                )
            )
            _statusFeedback.value = if (existingId == 0L) "Task created" else "Task updated"
        }
    }

    fun confirmSuggestedTask(task: TaskEntity) {
        viewModelScope.launch {
            db.taskReminderDao().updateTask(task.copy(isConfirmedByUser = true))
            _statusFeedback.value = "AI task confirmed"
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val next = if (task.status == "COMPLETED") "PENDING" else "COMPLETED"
            db.taskReminderDao().updateStatus(task.id, next)
        }
    }

    fun snoozeTask(task: TaskEntity, extraHours: Int = 2) {
        viewModelScope.launch {
            db.taskReminderDao().updateTask(
                task.copy(
                    status = "PENDING",
                    dueAt = System.currentTimeMillis() + extraHours * 3_600_000L,
                    deadlineLabel = "Snoozed (+${extraHours}h)"
                )
            )
            _statusFeedback.value = "Task snoozed by $extraHours hours"
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            db.taskReminderDao().deleteTask(taskId)
            _statusFeedback.value = "Task deleted"
        }
    }

    fun scheduleTaskReminder(task: TaskEntity, delayMinutes: Int) {
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
            val reminderId = db.taskReminderDao().insertReminder(
                ReminderEntity(
                    taskId = task.id,
                    title = task.title,
                    triggerAt = triggerAt
                )
            )
            ReminderAlarmReceiver.scheduleReminder(
                context = appContext,
                reminderId = reminderId,
                triggerAtMillis = triggerAt,
                title = "WhatsApp Task: ${task.title}",
                detail = "${task.groupName} • ${task.deadlineLabel}"
            )
            _statusFeedback.value = "Reminder set for $delayMinutes minutes from now"
        }
    }

    fun buildCalendarInsertIntent(task: TaskEntity): Intent {
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, task.title)
            putExtra(CalendarContract.Events.DESCRIPTION, "${task.description}\nSource: ${task.groupName} (${task.senderName})")
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, task.dueAt)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, task.dueAt + 3_600_000L)
        }
    }

    // Files & Links Vault
    fun attachLocalFileToRecord(attachmentId: Long, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val inspection = DocumentInspectionHelper.inspectUserSelectedUri(appContext, uri)
            db.vaultDao().linkLocalFile(
                id = attachmentId,
                uri = uri.toString(),
                preview = inspection.previewText,
                sizeLabel = inspection.sizeLabel
            )
            _statusFeedback.value = "Linked ${inspection.displayName} locally"
        }
    }

    fun addManualLocalDocument(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val inspection = DocumentInspectionHelper.inspectUserSelectedUri(appContext, uri)
            val ext = inspection.displayName.substringAfterLast('.', "OTHER").uppercase()
            val fileType = when (ext) {
                "PDF" -> "PDF"
                "DOC", "DOCX" -> "DOC"
                "PPT", "PPTX" -> "PPT"
                "XLS", "XLSX", "CSV" -> "XLS"
                "PNG", "JPG", "JPEG", "WEBP" -> "IMG"
                else -> "OTHER"
            }
            db.vaultDao().insertAttachment(
                AttachmentEntity(
                    messageId = 0L,
                    conversationId = 0L,
                    groupName = "User Linked Vault",
                    senderName = "Local Storage",
                    filename = inspection.displayName,
                    fileType = fileType,
                    sizeLabel = inspection.sizeLabel,
                    fileUri = uri.toString(),
                    extractedTextPreview = inspection.previewText,
                    isLocallyAccessible = true
                )
            )
            _statusFeedback.value = "Added ${inspection.displayName} to Vault"
        }
    }

    // Daily Digest
    fun generateDailyDigest(intervalLabel: String, speakAfter: Boolean = false) {
        viewModelScope.launch {
            val since = when (intervalLabel) {
                "10m" -> System.currentTimeMillis() - 10 * 60_000L
                "15m" -> System.currentTimeMillis() - 15 * 60_000L
                "30m" -> System.currentTimeMillis() - 30 * 60_000L
                "Hourly" -> System.currentTimeMillis() - 60 * 60_000L
                else -> System.currentTimeMillis() - 24 * 60 * 60_000L
            }
            val list = container.digestGenerator.generateConsolidatedDigest(intervalLabel, since)
            if (list.isEmpty()) {
                _statusFeedback.value = "No captured messages found for $intervalLabel window"
            } else {
                _statusFeedback.value = "Generated digest for ${list.size} group(s)"
                if (speakAfter) {
                    readFullDailySummary()
                }
            }
        }
    }

    // AI Providers (Local + Encrypted BYOK)
    fun setPrimaryProvider(providerId: String) {
        viewModelScope.launch {
            val current = settings.value
            val enabled = current.enabledProviders + providerId
            prefs.updateProviders(primaryId = providerId, enabledProviders = enabled)
            val info = providers.firstOrNull { it.id == providerId }
            val name = info?.name ?: providerId
            if (providerId != "local_offline" && providerId in current.configuredByokMasks) {
                prefs.updatePrivacyAndRetention(cloudAiConsent = true)
                _statusFeedback.value = "Primary AI set to $name (BYOK active)"
            } else if (providerId != "local_offline") {
                _statusFeedback.value = "Primary set to $name. Add your API key to enable live requests."
            } else {
                _statusFeedback.value = "Primary AI set to Local Offline Intelligence"
            }
        }
    }

    fun toggleProviderEnabled(providerId: String, enabled: Boolean) {
        viewModelScope.launch {
            val updated = if (enabled) {
                settings.value.enabledProviders + providerId
            } else {
                (settings.value.enabledProviders - providerId).ifEmpty { setOf("local_offline") }
            }
            prefs.updateProviders(enabledProviders = updated)
        }
    }

    fun saveProviderByokConfig(
        providerId: String,
        apiKey: String?,
        model: String?,
        baseUrl: String?,
        promoteToPrimary: Boolean
    ) {
        val info = providers.firstOrNull { it.id == providerId } ?: return
        val hasExistingKey = providerId in settings.value.configuredByokMasks
        val trimmedKey = apiKey?.trim().orEmpty()
        if (trimmedKey.isEmpty() && !hasExistingKey) {
            _statusFeedback.value = "Enter an API key for ${info.name}"
            return
        }
        val candidateUrl = baseUrl?.trim().orEmpty().ifBlank { info.defaultBaseUrl }
        val urlError = ByokProviderClient.validateHttpsBaseUrl(candidateUrl)
        if (urlError != null) {
            _statusFeedback.value = urlError
            return
        }
        val resolvedModel = model?.trim().orEmpty().ifBlank { info.defaultModel }
        viewModelScope.launch {
            prefs.saveProviderByokConfig(
                providerId = providerId,
                apiKey = trimmedKey.ifEmpty { null },
                model = resolvedModel,
                baseUrl = candidateUrl,
                promoteToPrimary = promoteToPrimary
            )
            if (_providerTestResult.value?.providerId == providerId) {
                _providerTestResult.value = null
            }
            _statusFeedback.value = if (promoteToPrimary) {
                "${info.name} saved (encrypted) and set as primary"
            } else {
                "${info.name} configuration saved encrypted on device"
            }
        }
    }

    fun clearProviderByokKey(providerId: String) {
        val info = providers.firstOrNull { it.id == providerId }
        viewModelScope.launch {
            prefs.clearProviderByokKey(providerId)
            if (_providerTestResult.value?.providerId == providerId) {
                _providerTestResult.value = null
            }
            _statusFeedback.value = "Removed API key for ${info?.name ?: providerId}"
        }
    }

    fun moveFallbackProvider(index: Int, delta: Int) {
        viewModelScope.launch {
            val list = settings.value.fallbackOrder.toMutableList()
            val target = index + delta
            if (index in list.indices && target in list.indices) {
                val item = list.removeAt(index)
                list.add(target, item)
                prefs.updateProviders(fallbackOrder = list)
            }
        }
    }

    fun updateDailyAiLimit(limit: Int) {
        viewModelScope.launch { prefs.updateProviders(dailyLimit = limit) }
    }

    fun testProvider(providerId: String) {
        if (_testingProviderId.value != null) return
        viewModelScope.launch {
            _testingProviderId.value = providerId
            try {
                _providerTestResult.value = aiRepo.testProviderConnection(providerId)
            } finally {
                _testingProviderId.value = null
            }
        }
    }

    // Settings, Privacy, Demo, Backup
    fun setDarkMode(mode: String) {
        viewModelScope.launch { prefs.setDarkMode(mode) }
    }

    fun updateThemeAppearance(
        themePreset: String? = null,
        customAccentArgb: Long? = null,
        customSecondaryArgb: Long? = null,
        cardCornerDp: Float? = null,
        buttonCornerDp: Float? = null,
        fontScaleMultiplier: Float? = null,
        iconScaleMultiplier: Float? = null,
        spacingScaleMultiplier: Float? = null,
        iconStyle: String? = null,
        brandBadgeShape: String? = null,
        surfaceStyle: String? = null
    ) {
        viewModelScope.launch {
            prefs.updateThemeAppearance(
                themePreset = themePreset,
                customAccentArgb = customAccentArgb,
                customSecondaryArgb = customSecondaryArgb,
                cardCornerDp = cardCornerDp,
                buttonCornerDp = buttonCornerDp,
                fontScaleMultiplier = fontScaleMultiplier,
                iconScaleMultiplier = iconScaleMultiplier,
                spacingScaleMultiplier = spacingScaleMultiplier,
                iconStyle = iconStyle,
                brandBadgeShape = brandBadgeShape,
                surfaceStyle = surfaceStyle
            )
        }
    }

    fun resetThemeAppearance() {
        viewModelScope.launch {
            prefs.resetThemeAppearance()
            _statusFeedback.value = "Theme reset to Emerald Classic defaults"
        }
    }

    fun updatePrivacySettings(
        quietEnabled: Boolean? = null,
        quietStart: String? = null,
        quietEnd: String? = null,
        digestMinutes: Int? = null,
        retentionDays: Int? = null,
        cloudAiConsent: Boolean? = null,
        redactSensitive: Boolean? = null
    ) {
        viewModelScope.launch {
            prefs.updatePrivacyAndRetention(
                quietEnabled = quietEnabled,
                quietStart = quietStart,
                quietEnd = quietEnd,
                digestMinutes = digestMinutes,
                retentionDays = retentionDays,
                cloudAiConsent = cloudAiConsent,
                redactSensitive = redactSensitive
            )
            if (digestMinutes != null) {
                DigestWorkManagerWorker.schedule(appContext, digestMinutes)
            }
        }
    }

    fun enableAppLock(pin: String) {
        if (pin.length < 4) return
        viewModelScope.launch {
            prefs.setAppLock(enabled = true, newPin = pin)
            _isAppUnlocked.value = true
            _statusFeedback.value = "App Lock PIN encrypted with Android Keystore"
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            prefs.setAppLock(enabled = false)
            _isAppUnlocked.value = true
            _statusFeedback.value = "App Lock disabled"
        }
    }

    fun unlockWithPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = prefs.verifyPin(pin)
            if (ok) _isAppUnlocked.value = true
            onResult(ok)
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            container.demoDataSeeder.loadSampleDemoData()
            _statusFeedback.value = "Sample demo data loaded (labeled)"
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            container.demoDataSeeder.clearSampleDemoData()
            _statusFeedback.value = "Sample demo data removed"
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            container.backupExportManager.writeExportToUri(uri)
                .onSuccess { bytes -> _statusFeedback.value = "Exported backup ($bytes bytes)" }
                .onFailure { _statusFeedback.value = "Export failed: ${it.localizedMessage}" }
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            container.backupExportManager.restoreFromUri(uri)
                .onSuccess { count -> _statusFeedback.value = "Restored $count records" }
                .onFailure { _statusFeedback.value = "Restore failed: ${it.localizedMessage}" }
        }
    }

    fun wipeAllHistory() {
        viewModelScope.launch {
            container.backupExportManager.deleteAllHistory()
            _statusFeedback.value = "All local notification history deleted"
        }
    }

    fun checkNotificationPermission(): Boolean =
        NotificationPermissionHelper.isNotificationAccessGranted(appContext)

    fun isWhatsAppInstalled(): Boolean =
        NotificationPermissionHelper.isWhatsAppInstalled(appContext)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as WhatsAppAssistantApp
                MainViewModel(app.applicationContext, app.container)
            }
        }
    }
}
