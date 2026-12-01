package com.example.sharu.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.sharu.model.SensitiveActionType
import com.example.sharu.ui.components.ActiveTaskControlCard
import com.example.sharu.ui.components.SafetyApprovalDialog
import com.example.sharu.ui.components.SimpleConfirmDialog
import com.example.sharu.ui.screens.ChatScreen
import com.example.sharu.ui.screens.DashboardScreen
import com.example.sharu.ui.screens.SettingsScreen
import com.example.sharu.ui.screens.TasksScreen
import com.example.sharu.ui.screens.ToolsScreen
import com.example.sharu.ui.screens.WorkspaceScreen
import com.example.ui.theme.CharcoalBase
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.GoldBorderSubtle
import com.example.ui.theme.GoldContainerDark
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SharuGold

enum class SharuRoute(
    val route: String,
    val labelEn: String,
    val labelUr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("dashboard", "Home", "ہوم", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    Chat("chat", "Agent", "ایجنٹ", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    Tasks("tasks", "Tasks", "ٹاسکس", Icons.AutoMirrored.Filled.ListAlt, Icons.AutoMirrored.Outlined.ListAlt),
    Workspace("workspace", "Files", "فائلز", Icons.Filled.FolderOpen, Icons.Outlined.FolderOpen),
    Tools("tools", "Tools", "ٹولز", Icons.Filled.Build, Icons.Outlined.Build),
    Settings("settings", "Settings", "سیٹنگز", Icons.Filled.Settings, Icons.Outlined.Settings);

    companion object {
        val compactNavItems: List<SharuRoute> by lazy { listOf(Home, Chat, Tasks, Workspace, Tools) }
        val railNavItems: List<SharuRoute> by lazy { listOf(Home, Chat, Tasks, Workspace, Tools, Settings) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharuApp(viewModel: SharuAgentViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: SharuRoute.Home.route

    val activeTask by viewModel.activeTask.collectAsStateWithLifecycle()
    val taskHistory by viewModel.taskHistory.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val sessionMemory by viewModel.sessionMemory.collectAsStateWithLifecycle()
    val workspaceFiles by viewModel.workspaceFiles.collectAsStateWithLifecycle()
    val tools by viewModel.tools.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val providerConfig by viewModel.providerConfig.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val pendingApproval by viewModel.pendingApproval.collectAsStateWithLifecycle()
    val pendingClarification by viewModel.pendingClarification.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val selectedFileContent by viewModel.selectedFileContent.collectAsStateWithLifecycle()
    val pendingFileAction by viewModel.pendingFileAction.collectAsStateWithLifecycle()
    val pendingAccountEdit by viewModel.pendingAccountEdit.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    // Safety Approval Dialogs
    pendingApproval?.let { approval ->
        SafetyApprovalDialog(
            approval = approval,
            onApprove = { viewModel.resolveApproval(true) },
            onDeny = { viewModel.resolveApproval(false) }
        )
    }

    pendingFileAction?.let { fileAction ->
        val isDelete = fileAction.actionType == SensitiveActionType.DELETE_IMPORTANT_FILE
        SimpleConfirmDialog(
            title = "${fileAction.actionType.titleEn} • ${fileAction.actionType.titleUr}",
            body = if (isDelete) {
                "Are you sure you want to delete '${fileAction.file.name}' from workspace?"
            } else {
                "'${fileAction.file.name}' is marked as a protected workspace file. Confirm overwriting it?"
            },
            confirmLabel = if (isDelete) "Delete" else "Overwrite",
            isDestructive = isDelete,
            onConfirm = { viewModel.resolvePendingFileAction(true) },
            onDismiss = { viewModel.resolvePendingFileAction(false) }
        )
    }

    pendingAccountEdit?.let { (name, mail) ->
        SimpleConfirmDialog(
            title = "Confirm Account Update",
            body = "Update local Studio profile to $name ($mail)?",
            confirmLabel = "Confirm",
            onConfirm = { viewModel.resolvePendingAccountEdit(true) },
            onDismiss = { viewModel.resolvePendingAccountEdit(false) }
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val isMedium = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "SHARU AI STUDIO",
                                style = MaterialTheme.typography.titleLarge,
                                color = SharuGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${userProfile.displayName} • ${settings.preferredLanguage.urduLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGoldText
                            )
                        }
                    },
                    actions = {
                        if (!isMedium) {
                            IconButton(
                                onClick = { navigateTo(SharuRoute.Settings.route) },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Settings",
                                    tint = if (currentRoute == SharuRoute.Settings.route) SharuGold else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CharcoalBase,
                        titleContentColor = SharuGold
                    )
                )
            },
            bottomBar = {
                if (!isMedium) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = CharcoalBase,
                        tonalElevation = 4.dp
                    ) {
                        SharuRoute.compactNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                modifier = Modifier.testTag("nav_${item.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.labelEn
                                    )
                                },
                                label = { Text(item.labelEn, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = SharuGold,
                                    indicatorColor = SharuGold,
                                    unselectedIconColor = MutedGoldText,
                                    unselectedTextColor = MutedGoldText
                                )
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
                if (isMedium) {
                    NavigationRail(
                        containerColor = CharcoalBase,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        SharuRoute.railNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                modifier = Modifier.testTag("rail_${item.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.labelEn
                                    )
                                },
                                label = { Text(item.labelEn) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = SharuGold,
                                    indicatorColor = SharuGold,
                                    unselectedIconColor = MutedGoldText,
                                    unselectedTextColor = MutedGoldText
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = SharuRoute.Home.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isExpanded) 860.dp else 720.dp)
                    ) {
                        composable(SharuRoute.Home.route) {
                            DashboardScreen(
                                selectedLanguage = settings.preferredLanguage,
                                activeTask = activeTask,
                                taskHistory = taskHistory,
                                tools = tools,
                                workspaceFiles = workspaceFiles,
                                sessionMemory = sessionMemory,
                                providerConfig = providerConfig,
                                voiceState = voiceState,
                                onSelectLanguage = viewModel::setLanguage,
                                onStartTask = viewModel::startTask,
                                onPauseTask = viewModel::pauseTask,
                                onResumeTask = viewModel::resumeTask,
                                onStopTask = viewModel::stopTask,
                                onStartVoiceTask = { viewModel.startVoiceInput(autoRunAsTask = true) },
                                onStopVoice = viewModel::stopVoiceInput,
                                onNavigateToTasks = { navigateTo(SharuRoute.Tasks.route) },
                                onNavigateToTools = { navigateTo(SharuRoute.Tools.route) },
                                onNavigateToFiles = { navigateTo(SharuRoute.Workspace.route) },
                                onOpenFile = { file ->
                                    viewModel.openFile(file)
                                    navigateTo(SharuRoute.Workspace.route)
                                }
                            )
                        }
                        composable(SharuRoute.Chat.route) {
                            ChatScreen(
                                messages = chatMessages,
                                selectedLanguage = settings.preferredLanguage,
                                voiceState = voiceState,
                                voiceConversationMode = settings.voiceConversationMode,
                                autoSpeakResponses = settings.autoSpeakResponses,
                                pendingClarification = pendingClarification,
                                onSelectLanguage = viewModel::setLanguage,
                                onSendChat = viewModel::sendChatOnly,
                                onRunAsTask = viewModel::startTask,
                                onSubmitClarification = viewModel::submitClarification,
                                onStartVoiceInput = { viewModel.startVoiceInput(autoRunAsTask = false) },
                                onStopVoiceInput = viewModel::stopVoiceInput,
                                onSpeakText = viewModel::speakText,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onToggleVoiceConversationMode = viewModel::setVoiceConversationMode,
                                onToggleAutoSpeak = viewModel::setAutoSpeakResponses
                            )
                        }
                        composable(SharuRoute.Tasks.route) {
                            TasksScreen(
                                activeTask = activeTask,
                                taskHistory = taskHistory,
                                onPauseTask = viewModel::pauseTask,
                                onResumeTask = viewModel::resumeTask,
                                onStopTask = viewModel::stopTask,
                                onClearHistory = viewModel::clearHistoryAndMemory
                            )
                        }
                        composable(SharuRoute.Workspace.route) {
                            WorkspaceScreen(
                                files = workspaceFiles,
                                selectedFileContent = selectedFileContent,
                                onImportUri = viewModel::importUploadedFile,
                                onCreateFile = viewModel::createNewWorkspaceFile,
                                onOpenFile = viewModel::openFile,
                                onCloseFile = viewModel::closeFileViewer,
                                onSaveEditedFile = viewModel::requestSaveEditedFile,
                                onDeleteFile = viewModel::requestDeleteFile,
                                onBuildShareIntent = viewModel::buildShareIntent
                            )
                        }
                        composable(SharuRoute.Tools.route) {
                            ToolsScreen(
                                tools = tools,
                                onToggleEnabled = viewModel::setToolEnabled,
                                onToggleConfirmation = viewModel::setToolRequiresConfirmation
                            )
                        }
                        composable(SharuRoute.Settings.route) {
                            SettingsScreen(
                                userProfile = userProfile,
                                settings = settings,
                                providerConfig = providerConfig,
                                onSelectLanguage = viewModel::setLanguage,
                                onToggleSafetyConfirmation = viewModel::setRequireSafetyConfirmation,
                                onToggleVoiceMode = viewModel::setVoiceConversationMode,
                                onToggleAutoSpeak = viewModel::setAutoSpeakResponses,
                                onUpdateAccount = viewModel::requestUpdateUserProfile,
                                onSaveProviderConfig = viewModel::saveProviderConfig,
                                onTestProviderConnection = viewModel::testProviderConnection,
                                onClearHistoryAndMemory = viewModel::clearHistoryAndMemory
                            )
                        }
                    }
                }

                // Supporting Pane on Tablets / Desktops (>= 840.dp)
                if (isExpanded) {
                    Column(
                        modifier = Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Live Agent Telemetry", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                        if (activeTask != null) {
                            ActiveTaskControlCard(
                                task = activeTask!!,
                                onPause = viewModel::pauseTask,
                                onResume = viewModel::resumeTask,
                                onStop = viewModel::stopTask
                            )
                        } else {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = CharcoalCard),
                                border = BorderStroke(1.dp, GoldBorderSubtle)
                            ) {
                                Text(
                                    text = "Agent Idle. Start a task to monitor real-time step execution here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedGoldText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = CharcoalElevated),
                            border = BorderStroke(1.dp, GoldBorderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Session Memory", style = MaterialTheme.typography.titleMedium, color = SharuGold)
                                Text(
                                    text = sessionMemory.currentInstruction.ifBlank { "No active instruction." },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                HorizontalDivider(color = GoldContainerDark)
                                Text(
                                    text = "Files: ${workspaceFiles.size} • History: ${taskHistory.size} tasks",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGoldText
                                )
                                Text(
                                    text = "Model Status: ${providerConfig.connectionStatus.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SharuGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
