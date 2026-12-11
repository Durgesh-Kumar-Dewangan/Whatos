package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.entity.PriorityLevel
import com.example.service.ListenerConnectionState
import com.example.ui.components.SoundwaveLogoBadge
import com.example.ui.navigation.AppRoute
import com.example.ui.navigation.PrimaryBottomNavItems
import com.example.ui.screens.AiProvidersScreen
import com.example.ui.screens.AskAiScreen
import com.example.ui.screens.DailyDigestScreen
import com.example.ui.screens.FilesLinksScreen
import com.example.ui.screens.GroupManagementScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NotificationInboxScreen
import com.example.ui.screens.NotificationSetupWizardScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.screens.TasksRemindersScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.AppIcons
import com.example.ui.theme.Dimensions
import com.example.ui.theme.LocalAppDesignStyle
import com.example.ui.theme.ThemeCustomization
import com.example.ui.theme.WhatsAppAssistantTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.darkModeOverride) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }
            val customization = remember(settings) { ThemeCustomization.fromSettings(settings) }
            WhatsAppAssistantTheme(darkTheme = darkTheme, customization = customization) {
                WhatsAppAssistantRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun WhatsAppAssistantRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val attachments by viewModel.attachments.collectAsStateWithLifecycle()
    val links by viewModel.links.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()
    val speechHistory by viewModel.speechHistory.collectAsStateWithLifecycle()
    val aiUsage by viewModel.aiUsage.collectAsStateWithLifecycle()
    val processingEvents by viewModel.processingEvents.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val isAiThinking by viewModel.isAiThinking.collectAsStateWithLifecycle()
    val providerTestResult by viewModel.providerTestResult.collectAsStateWithLifecycle()
    val testingProviderId by viewModel.testingProviderId.collectAsStateWithLifecycle()
    val hasDemoData by viewModel.hasDemoData.collectAsStateWithLifecycle()
    val statusFeedback by viewModel.statusFeedback.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    val isListenerBound by ListenerConnectionState.isServiceBound.collectAsStateWithLifecycle()

    val activeCloudProvider = remember(settings.primaryProviderId, settings.configuredByokMasks, settings.cloudAiTransmissionEnabled) {
        if (settings.primaryProviderId != "local_offline" &&
            settings.cloudAiTransmissionEnabled &&
            settings.primaryProviderId in settings.configuredByokMasks
        ) {
            viewModel.providers.firstOrNull { it.id == settings.primaryProviderId }
        } else null
    }
    val activeAiBannerText = remember(activeCloudProvider, settings.providerModels) {
        if (activeCloudProvider != null) {
            val model = settings.providerModels[activeCloudProvider.id]?.ifBlank { activeCloudProvider.defaultModel }
                ?: activeCloudProvider.defaultModel
            "Active AI: ${activeCloudProvider.name} ($model • BYOK). Tap to change provider or test connection."
        } else {
            "Running Local Offline Intelligence. Tap to add your own API key (Gemini, OpenAI, Claude, Groq & more)."
        }
    }

    var isNotifAccessGranted by remember { mutableStateOf(viewModel.checkNotificationPermission()) }
    val isWhatsAppInstalled = remember { viewModel.isWhatsAppInstalled() }

    LifecycleResumeEffect(Unit) {
        isNotifAccessGranted = viewModel.checkNotificationPermission()
        onPauseOrDispose {}
    }

    // Request POST_NOTIFICATIONS cleanly on Android 13+ when needed for reminders/playback
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(statusFeedback) {
        statusFeedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeFeedback()
        }
    }

    if (settings.appLockEnabled && settings.hasAppLockPin && !isAppUnlocked) {
        AppLockGateScreen(
            onVerifyPin = { pin, cb -> viewModel.unlockWithPin(pin, cb) }
        )
        return
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoute.Home.route

    val navigateTo: (AppRoute) -> Unit = { target ->
        if (target == AppRoute.Home) {
            navController.popBackStack(AppRoute.Home.route, inclusive = false)
        } else {
            navController.navigate(target.route) {
                launchSingleTop = true
                if (target in PrimaryBottomNavItems.map { it.route }) {
                    popUpTo(AppRoute.Home.route) { saveState = true }
                    restoreState = true
                }
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SoundwaveLogoBadge(size = 42.dp)
                        Column {
                            Text("WhatsApp AI Assistant", style = MaterialTheme.typography.titleMedium)
                            Text("10-Screen Productivity Suite", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                val drawerEntries = listOf(
                    AppRoute.Home to AppIcons.home(true),
                    AppRoute.Groups to AppIcons.chats(true),
                    AppRoute.Inbox to AppIcons.notifications(),
                    AppRoute.AskAi to AppIcons.askAi(),
                    AppRoute.Tasks to AppIcons.tasks(true),
                    AppRoute.Files to AppIcons.files(true),
                    AppRoute.Digest to AppIcons.summary(),
                    AppRoute.Voice to AppIcons.voice(),
                    AppRoute.Providers to AppIcons.tune(),
                    AppRoute.ThemeStudio to AppIcons.palette(),
                    AppRoute.Settings to AppIcons.settings()
                )
                drawerEntries.forEach { (route, icon) ->
                    NavigationDrawerItem(
                        label = { Text(route.title) },
                        selected = currentRoute == route.route,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateTo(route)
                        },
                        icon = { Icon(icon, contentDescription = route.title) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            val design = LocalAppDesignStyle.current
                            PrimaryBottomNavItems.forEach { item ->
                                val selected = currentRoute == item.route.route ||
                                    (item.route == AppRoute.Settings && currentRoute in listOf(
                                        AppRoute.Voice.route,
                                        AppRoute.Providers.route,
                                        AppRoute.ThemeStudio.route,
                                        AppRoute.SetupWizard.route
                                    ))
                                val navIcon = when (item.route) {
                                    AppRoute.Home -> AppIcons.home(selected)
                                    AppRoute.Groups -> AppIcons.chats(selected)
                                    AppRoute.Tasks -> AppIcons.tasks(selected)
                                    AppRoute.Files -> AppIcons.files(selected)
                                    else -> AppIcons.more()
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = navIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = design.readableAccentText,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            PrimaryBottomNavItems.forEach { item ->
                                val selected = currentRoute == item.route.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.Home.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = Dimensions.MaxContentWidth)
                        ) {
                            composable(AppRoute.Home.route) {
                                HomeDashboardScreen(
                                    settings = settings,
                                    metrics = metrics,
                                    recentImportant = messages.filter { it.priority in listOf("P0", "P1", "P2") },
                                    recentGroups = conversations,
                                    speechState = speechState,
                                    isNotificationAccessGranted = isNotifAccessGranted,
                                    isListenerConnected = isListenerBound,
                                    isWhatsAppInstalled = isWhatsAppInstalled,
                                    hasDemoData = hasDemoData,
                                    onToggleMonitoring = viewModel::toggleMonitoring,
                                    onNavigate = navigateTo,
                                    onOpenMenu = { scope.launch { drawerState.open() } },
                                    onReadLatest = viewModel::readLatestMessages,
                                    onSummarizeAll = {
                                        viewModel.generateDailyDigest("Manual", speakAfter = true)
                                        navigateTo(AppRoute.Digest)
                                    },
                                    onReadUrgent = viewModel::readUrgentMessages,
                                    onTogglePauseSpeech = viewModel::toggleSpeechPaused,
                                    onLoadDemoData = viewModel::loadDemoData,
                                    onClearDemoData = viewModel::clearDemoData
                                )
                            }

                            composable(AppRoute.Groups.route) {
                                GroupManagementScreen(
                                    conversations = conversations,
                                    onBack = { navController.popBackStack() },
                                    onUpdateConversation = viewModel::updateConversation,
                                    onAddManualGroup = viewModel::addManualGroup,
                                    onDeleteGroupHistory = viewModel::deleteConversationHistory,
                                    observeVipSenders = viewModel::observeVipSenders,
                                    observeGroupRules = viewModel::observeGroupRules,
                                    onAddVip = viewModel::addVipSender,
                                    onRemoveVip = viewModel::removeVipSender,
                                    onAddRule = viewModel::addGroupRule,
                                    onRemoveRule = viewModel::removeGroupRule
                                )
                            }

                            composable(AppRoute.Inbox.route) {
                                NotificationInboxScreen(
                                    messages = messages,
                                    onBack = { navController.popBackStack() },
                                    onToggleSaved = viewModel::toggleSavedMessage,
                                    onToggleImportant = viewModel::toggleImportantMessage,
                                    onOverridePriority = viewModel::overrideMessagePriority,
                                    onReplaySpeech = viewModel::replayMessageSpeech,
                                    onSummarizeConversation = { name ->
                                        viewModel.summarizeConversationToChat(name)
                                        navigateTo(AppRoute.AskAi)
                                    },
                                    onOpenWhatsApp = { msg -> viewModel.openWhatsAppNotification(msg) }
                                )
                            }

                            composable(AppRoute.AskAi.route) {
                                AskAiScreen(
                                    chatHistory = chatHistory,
                                    isThinking = isAiThinking,
                                    aiStatusMessage = activeAiBannerText,
                                    onConfigureAi = { navigateTo(AppRoute.Providers) },
                                    onBack = { navController.popBackStack() },
                                    onAskQuestion = viewModel::askQuestion,
                                    onCreateTaskFromSuggestion = { title ->
                                        viewModel.saveTask(
                                            title = title,
                                            description = "Created from Ask Your WhatsApp AI",
                                            groupName = "WhatsApp AI",
                                            dueDateText = "Today",
                                            dueTimeText = "5:00 PM",
                                            priority = PriorityLevel.P2,
                                            isConfirmed = true
                                        )
                                        navigateTo(AppRoute.Tasks)
                                    },
                                    onOpenVoiceAssistant = { navigateTo(AppRoute.Voice) }
                                )
                            }

                            composable(AppRoute.Tasks.route) {
                                TasksRemindersScreen(
                                    tasks = tasks,
                                    onBack = { navController.popBackStack() },
                                    onSaveTask = { id, title, desc, group, dateTxt, timeTxt, prio ->
                                        viewModel.saveTask(id, title, desc, group, dateTxt, timeTxt, prio)
                                    },
                                    onConfirmSuggestedTask = viewModel::confirmSuggestedTask,
                                    onToggleComplete = viewModel::toggleTaskCompleted,
                                    onSnoozeTask = { viewModel.snoozeTask(it) },
                                    onDeleteTask = viewModel::deleteTask,
                                    onScheduleReminder = viewModel::scheduleTaskReminder,
                                    buildCalendarIntent = viewModel::buildCalendarInsertIntent
                                )
                            }

                            composable(AppRoute.Files.route) {
                                FilesLinksScreen(
                                    attachments = attachments,
                                    links = links,
                                    onBack = { navController.popBackStack() },
                                    onAttachLocalFile = viewModel::attachLocalFileToRecord,
                                    onAddManualDocument = viewModel::addManualLocalDocument
                                )
                            }

                            composable(AppRoute.Digest.route) {
                                DailyDigestScreen(
                                    summaries = summaries,
                                    aiStatusMessage = activeAiBannerText,
                                    onConfigureAi = { navigateTo(AppRoute.Providers) },
                                    onBack = { navController.popBackStack() },
                                    onGenerateDigest = { interval -> viewModel.generateDailyDigest(interval) },
                                    onListenFullSummary = viewModel::readFullDailySummary
                                )
                            }

                            composable(AppRoute.Voice.route) {
                                VoiceAssistantScreen(
                                    settings = settings,
                                    speechState = speechState,
                                    speechHistory = speechHistory,
                                    onBack = { navController.popBackStack() },
                                    onReadLatest = viewModel::readLatestMessages,
                                    onReadUrgent = viewModel::readUrgentMessages,
                                    onSummarizeGroup = {
                                        viewModel.generateDailyDigest("Manual", speakAfter = true)
                                        navigateTo(AppRoute.Digest)
                                    },
                                    onReadPendingTasks = viewModel::readPendingTasks,
                                    onReadDailyDigest = viewModel::readFullDailySummary,
                                    onOpenFilesQuestion = {
                                        viewModel.askQuestion("Which group shared the PDF or files?")
                                        navigateTo(AppRoute.AskAi)
                                    },
                                    onVoiceQuery = { spoken ->
                                        viewModel.askQuestion(spoken)
                                        navigateTo(AppRoute.AskAi)
                                    },
                                    onPauseResume = viewModel::toggleSpeechPaused,
                                    onSkip = viewModel::skipSpeech,
                                    onRepeatLast = viewModel::repeatLastSpeech,
                                    onStopAll = viewModel::stopSpeechQueue,
                                    onRefreshRoutes = viewModel::refreshAudioRoutes,
                                    onUpdateSpeechSettings = viewModel::updateSpeechSettings
                                )
                            }

                            composable(AppRoute.Providers.route) {
                                AiProvidersScreen(
                                    settings = settings,
                                    providers = viewModel.providers,
                                    aiUsage = aiUsage,
                                    testResult = providerTestResult,
                                    testingProviderId = testingProviderId,
                                    onBack = { navController.popBackStack() },
                                    onToggleProvider = viewModel::toggleProviderEnabled,
                                    onSelectPrimary = viewModel::setPrimaryProvider,
                                    onToggleCloudAi = { enabled ->
                                        viewModel.updatePrivacySettings(cloudAiConsent = enabled)
                                    },
                                    onSaveByokConfig = viewModel::saveProviderByokConfig,
                                    onClearByokKey = viewModel::clearProviderByokKey,
                                    onMoveFallback = viewModel::moveFallbackProvider,
                                    onTestProvider = viewModel::testProvider,
                                    onUpdateDailyLimit = viewModel::updateDailyAiLimit
                                )
                            }

                            composable(AppRoute.Settings.route) {
                                SettingsPrivacyScreen(
                                    settings = settings,
                                    isNotificationAccessGranted = isNotifAccessGranted,
                                    messageCount = messages.size,
                                    hasDemoData = hasDemoData,
                                    processingEvents = processingEvents,
                                    onBack = { navController.popBackStack() },
                                    onNavigate = navigateTo,
                                    onSetDarkMode = viewModel::setDarkMode,
                                    onSelectThemePreset = { preset ->
                                        viewModel.updateThemeAppearance(
                                            themePreset = preset.name,
                                            customAccentArgb = 0L,
                                            customSecondaryArgb = 0L,
                                            cardCornerDp = -1f,
                                            buttonCornerDp = -1f
                                        )
                                    },
                                    onUpdatePrivacy = viewModel::updatePrivacySettings,
                                    onEnableAppLock = viewModel::enableAppLock,
                                    onDisableAppLock = viewModel::disableAppLock,
                                    onExportBackup = viewModel::exportBackup,
                                    onRestoreBackup = viewModel::restoreBackup,
                                    onLoadDemo = viewModel::loadDemoData,
                                    onClearDemo = viewModel::clearDemoData,
                                    onWipeAll = viewModel::wipeAllHistory
                                )
                            }

                            composable(AppRoute.ThemeStudio.route) {
                                ThemeStudioScreen(
                                    settings = settings,
                                    onBack = { navController.popBackStack() },
                                    onSetDarkMode = viewModel::setDarkMode,
                                    onUpdateAppearance = viewModel::updateThemeAppearance,
                                    onResetAppearance = viewModel::resetThemeAppearance
                                )
                            }

                            composable(AppRoute.SetupWizard.route) {
                                NotificationSetupWizardScreen(
                                    settings = settings,
                                    isNotificationAccessGranted = isNotifAccessGranted,
                                    isListenerBound = isListenerBound,
                                    isWhatsAppInstalled = isWhatsAppInstalled,
                                    onRefreshStatus = {
                                        isNotifAccessGranted = viewModel.checkNotificationPermission()
                                    },
                                    onOpenAiProviders = { navigateTo(AppRoute.Providers) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockGateScreen(
    onVerifyPin: (String, (Boolean) -> Unit) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = "App Locked", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
            Text("WhatsApp AI Assistant Locked", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pin = it },
                label = { Text("Enter PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            error?.let {
                Spacer(modifier = Modifier.height(6.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = {
                onVerifyPin(pin) { ok ->
                    if (!ok) error = "Incorrect PIN. Please try again."
                }
            }) {
                Text("Unlock")
            }
        }
    }
}
