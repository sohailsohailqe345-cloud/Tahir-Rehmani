package com.example.sharu.ui

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.sharu.SharuAppContainer
import com.example.sharu.ai.AiRepository
import com.example.sharu.data.local.AgentSettingsDao
import com.example.sharu.data.local.AgentSettingsEntity
import com.example.sharu.data.local.AgentTaskDao
import com.example.sharu.data.local.ChatMessageDao
import com.example.sharu.data.local.ChatMessageEntity
import com.example.sharu.data.local.SessionMemoryDao
import com.example.sharu.data.local.SharuSerializer
import com.example.sharu.data.local.SharuSerializer.toDomain
import com.example.sharu.data.local.UserAccountDao
import com.example.sharu.data.local.UserAccountEntity
import com.example.sharu.engine.TaskExecutionEngine
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentTask
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.AiProviderConfig
import com.example.sharu.model.ChatMessage
import com.example.sharu.model.ChatRole
import com.example.sharu.model.PendingApproval
import com.example.sharu.model.SensitiveActionType
import com.example.sharu.model.SessionMemoryState
import com.example.sharu.model.WorkspaceFile
import com.example.sharu.tools.ToolRegistry
import com.example.sharu.voice.VoiceAgentManager
import com.example.sharu.voice.VoiceUiState
import com.example.sharu.workspace.WorkspaceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class AgentSettingsState(
    val preferredLanguage: AgentLanguage = AgentLanguage.ENGLISH,
    val voiceConversationMode: Boolean = false,
    val autoSpeakResponses: Boolean = false,
    val requireApprovalForSensitiveActions: Boolean = true
)

data class UserProfileState(
    val uid: String = "local-sharu-user",
    val displayName: String = "Sharu Creator",
    val email: String = "creator@sharu.studio",
    val role: String = "Studio Owner"
)

data class PendingFileAction(
    val actionType: SensitiveActionType,
    val file: WorkspaceFile,
    val pendingNewContent: String? = null
)

class SharuAgentViewModel(
    private val userAccountDao: UserAccountDao,
    private val taskDao: AgentTaskDao,
    private val chatDao: ChatMessageDao,
    private val memoryDao: SessionMemoryDao,
    private val settingsDao: AgentSettingsDao,
    private val toolRegistry: ToolRegistry,
    private val workspaceManager: WorkspaceManager,
    private val aiRepository: AiRepository,
    private val voiceManager: VoiceAgentManager,
    private val taskEngine: TaskExecutionEngine
) : ViewModel() {

    val activeTask: StateFlow<AgentTask?> = taskEngine.activeTask
    val pendingApproval: StateFlow<PendingApproval?> = taskEngine.pendingApproval
    val pendingClarification: StateFlow<String?> = taskEngine.pendingClarificationQuestion
    val providerConfig: StateFlow<AiProviderConfig> = aiRepository.providerConfig
    val voiceState: StateFlow<VoiceUiState> = voiceManager.state

    val taskHistory: StateFlow<List<AgentTask>> = taskDao.observeAllTasks()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatMessages: StateFlow<List<ChatMessage>> = chatDao.observeMessages()
        .map { list ->
            list.map {
                ChatMessage(
                    id = it.id,
                    role = ChatRole.fromName(it.roleName),
                    content = it.content,
                    timestamp = it.timestamp,
                    taskId = it.taskId,
                    isSampleAiOutput = it.isSampleAiOutput,
                    attachedFiles = SharuSerializer.decodeStringList(it.attachedFilesJson)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sessionMemory: StateFlow<SessionMemoryState> = memoryDao.observeMemory()
        .map { it?.toDomain() ?: SessionMemoryState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SessionMemoryState())

    val workspaceFiles: StateFlow<List<WorkspaceFile>> = workspaceManager.observeFiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tools: StateFlow<List<AgentToolInfo>> = toolRegistry.observeTools()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val settings: StateFlow<AgentSettingsState> = settingsDao.observeSettings()
        .map { entity ->
            if (entity == null) {
                AgentSettingsState()
            } else {
                AgentSettingsState(
                    preferredLanguage = AgentLanguage.fromName(entity.preferredLanguage),
                    voiceConversationMode = entity.voiceConversationMode,
                    autoSpeakResponses = entity.autoSpeakResponses,
                    requireApprovalForSensitiveActions = entity.requireApprovalForSensitiveActions
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AgentSettingsState())

    val userProfile: StateFlow<UserProfileState> = userAccountDao.observeAccount()
        .map { entity ->
            if (entity == null) UserProfileState()
            else UserProfileState(entity.uid, entity.displayName, entity.email, entity.role)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserProfileState())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _selectedFileContent = MutableStateFlow<Pair<WorkspaceFile, String>?>(null)
    val selectedFileContent: StateFlow<Pair<WorkspaceFile, String>?> = _selectedFileContent.asStateFlow()

    private val _pendingFileAction = MutableStateFlow<PendingFileAction?>(null)
    val pendingFileAction: StateFlow<PendingFileAction?> = _pendingFileAction.asStateFlow()

    private val _pendingAccountEdit = MutableStateFlow<Pair<String, String>?>(null)
    val pendingAccountEdit: StateFlow<Pair<String, String>?> = _pendingAccountEdit.asStateFlow()

    init {
        viewModelScope.launch {
            toolRegistry.ensureSeeded()
            workspaceManager.ensureStarterReadme()
            if (aiRepository is com.example.sharu.ai.SampleAndConfigurableAiRepository) {
                aiRepository.loadFromSettings()
            }
            seedInitialAccountAndWelcomeIfEmpty()
        }
    }

    private suspend fun seedInitialAccountAndWelcomeIfEmpty() {
        val currentSettings = settingsDao.getSettings()
        if (currentSettings == null) {
            settingsDao.upsertSettings(
                AgentSettingsEntity(
                    id = 1,
                    preferredLanguage = AgentLanguage.ENGLISH.name,
                    voiceConversationMode = false,
                    autoSpeakResponses = false,
                    requireApprovalForSensitiveActions = true,
                    providerId = "sharu_sample",
                    providerName = "Sharu Local / Sample AI Engine",
                    endpointUrl = "",
                    selectedModel = "gemini-3.8-flash (Firebase Required)",
                    connectionStatusName = "SAMPLE_MODE",
                    lastTestMessage = "Firebase setup declined. Cloud AI runs in Sample Mode; local tools & task engine are active.",
                    lastTestedAt = null,
                    requestsUsed = 0,
                    dailyLimit = 50,
                    tokensEstimated = 0
                )
            )
        }
        userAccountDao.upsertAccount(
            UserAccountEntity(
                uid = "local-sharu-user",
                displayName = "Sharu Creator",
                email = "creator@sharu.studio",
                role = "Studio Owner",
                preferredLanguage = AgentLanguage.ENGLISH.name,
                createdAt = System.currentTimeMillis()
            )
        )
        // Welcome message only when starting fresh
        val hasMessages = chatDao.observeMessages().first().isNotEmpty()
        val hasTasks = taskDao.observeAllTasks().first().isNotEmpty()
        if (!hasMessages && !hasTasks && memoryDao.getMemory() == null) {
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = "welcome_msg",
                    roleName = ChatRole.AGENT.name,
                    content = "Assalam-o-Alaikum! Welcome to Sharu AI Studio.\nGive me any instruction in English, اردو, or Roman Urdu—I will break it into steps, run active workspace tools, and track progress in real time.",
                    timestamp = System.currentTimeMillis(),
                    taskId = null,
                    isSampleAiOutput = false,
                    attachedFilesJson = "[]"
                )
            )
        }
    }

    fun startTask(instruction: String) {
        val trimmed = instruction.trim()
        if (trimmed.isBlank()) return
        val currentSettings = settings.value
        val provider = providerConfig.value
        if (provider.requestsUsed >= provider.dailyLimit) {
            _statusBanner.value = "Daily usage limit (${provider.dailyLimit}) reached. Adjust limit in Settings."
            return
        }
        viewModelScope.launch {
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    roleName = ChatRole.USER.name,
                    content = trimmed,
                    timestamp = System.currentTimeMillis(),
                    taskId = null,
                    isSampleAiOutput = false,
                    attachedFilesJson = "[]"
                )
            )
        }
        taskEngine.submitTask(
            rawInstruction = trimmed,
            preferredLanguage = currentSettings.preferredLanguage,
            requireSafetyConfirmation = currentSettings.requireApprovalForSensitiveActions,
            onTaskCompletedSpeech = { summary, lang ->
                if (settings.value.autoSpeakResponses || settings.value.voiceConversationMode) {
                    voiceManager.speak(summary, lang)
                }
            }
        )
    }

    fun sendChatOnly(message: String) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return
        val lang = AgentLanguage.detectFromText(trimmed, settings.value.preferredLanguage)
        viewModelScope.launch {
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    roleName = ChatRole.USER.name,
                    content = trimmed,
                    timestamp = System.currentTimeMillis(),
                    taskId = null,
                    isSampleAiOutput = false,
                    attachedFilesJson = "[]"
                )
            )
            // If clarification is pending, route answer to the active task
            if (pendingClarification.value != null) {
                taskEngine.submitClarification(trimmed)
                return@launch
            }
            if (trimmed.startsWith("correct:", ignoreCase = true) || trimmed.startsWith("fix:", ignoreCase = true)) {
                taskEngine.recordCorrection(trimmed)
            }
            val res = aiRepository.generateChatResponse(trimmed, lang, sessionMemory.value)
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    roleName = ChatRole.AGENT.name,
                    content = res.text,
                    timestamp = System.currentTimeMillis(),
                    taskId = activeTask.value?.id,
                    isSampleAiOutput = res.isSampleResponse,
                    attachedFilesJson = "[]"
                )
            )
            if (settings.value.autoSpeakResponses || settings.value.voiceConversationMode) {
                voiceManager.speak(res.text, lang)
            }
        }
    }

    fun pauseTask() = taskEngine.pauseActiveTask()
    fun resumeTask() = taskEngine.resumeActiveTask()
    fun stopTask() = taskEngine.stopActiveTask()
    fun resolveApproval(approved: Boolean) = taskEngine.resolveApproval(approved)
    fun submitClarification(reply: String) {
        viewModelScope.launch {
            chatDao.insertMessage(
                ChatMessageEntity(
                    id = UUID.randomUUID().toString(),
                    roleName = ChatRole.USER.name,
                    content = reply,
                    timestamp = System.currentTimeMillis(),
                    taskId = activeTask.value?.id,
                    isSampleAiOutput = false,
                    attachedFilesJson = "[]"
                )
            )
        }
        taskEngine.submitClarification(reply)
    }

    fun startVoiceInput(autoRunAsTask: Boolean = false) {
        val lang = settings.value.preferredLanguage
        voiceManager.startListening(lang) { transcript ->
            if (autoRunAsTask || settings.value.voiceConversationMode) {
                startTask(transcript)
            } else {
                sendChatOnly(transcript)
            }
        }
    }

    fun stopVoiceInput() = voiceManager.stopListening()

    fun speakText(text: String) {
        val lang = AgentLanguage.detectFromText(text, settings.value.preferredLanguage)
        voiceManager.speak(text, lang)
    }

    fun stopSpeaking() = voiceManager.stopSpeaking()

    fun setLanguage(language: AgentLanguage) = updateSettings {
        it.copy(preferredLanguage = language.name)
    }

    fun setVoiceConversationMode(enabled: Boolean) = updateSettings {
        it.copy(voiceConversationMode = enabled, autoSpeakResponses = if (enabled) true else it.autoSpeakResponses)
    }

    fun setAutoSpeakResponses(enabled: Boolean) = updateSettings {
        it.copy(autoSpeakResponses = enabled)
    }

    fun setRequireSafetyConfirmation(enabled: Boolean) = updateSettings {
        it.copy(requireApprovalForSensitiveActions = enabled)
    }

    fun setToolEnabled(toolId: String, enabled: Boolean) {
        viewModelScope.launch { toolRegistry.setToolEnabled(toolId, enabled) }
    }

    fun setToolRequiresConfirmation(toolId: String, required: Boolean) {
        viewModelScope.launch { toolRegistry.setToolRequiresConfirmation(toolId, required) }
    }

    fun saveProviderConfig(
        providerId: String,
        providerName: String,
        endpointUrl: String,
        selectedModel: String,
        dailyLimit: Int
    ) {
        viewModelScope.launch {
            aiRepository.updateProviderDraft(providerId, providerName, endpointUrl, selectedModel, dailyLimit)
            _statusBanner.value = "Provider settings saved."
        }
    }

    fun testProviderConnection(
        providerId: String,
        providerName: String,
        endpointUrl: String,
        selectedModel: String,
        dailyLimit: Int
    ) {
        viewModelScope.launch {
            aiRepository.updateProviderDraft(providerId, providerName, endpointUrl, selectedModel, dailyLimit)
            val res = aiRepository.testConnection(endpointUrl, selectedModel)
            _statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { it.localizedMessage ?: "Connection test failed." }
            )
        }
    }

    fun importUploadedFile(uri: Uri) {
        viewModelScope.launch {
            val result = workspaceManager.importFromUri(uri)
            _statusBanner.value = result.fold(
                onSuccess = { "Uploaded '${it.name}' to workspace." },
                onFailure = { it.localizedMessage ?: "Failed to import file." }
            )
        }
    }

    fun openFile(file: WorkspaceFile) {
        viewModelScope.launch {
            val content = workspaceManager.readFileContent(file.id)
            content.onSuccess { text ->
                _selectedFileContent.value = file to text
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Unable to open file."
            }
        }
    }

    fun closeFileViewer() {
        _selectedFileContent.value = null
    }

    fun createNewWorkspaceFile(fileName: String, content: String) {
        viewModelScope.launch {
            val res = workspaceManager.createOrSaveFile(fileName, content)
            _statusBanner.value = res.fold(
                onSuccess = { "Saved '${it.name}' to workspace." },
                onFailure = { it.localizedMessage ?: "Could not create file." }
            )
        }
    }

    fun requestSaveEditedFile(file: WorkspaceFile, newContent: String) {
        if (file.isProtected && settings.value.requireApprovalForSensitiveActions) {
            _pendingFileAction.value = PendingFileAction(
                actionType = SensitiveActionType.DESTRUCTIVE_CODE,
                file = file,
                pendingNewContent = newContent
            )
        } else {
            performSaveEditedFile(file, newContent)
        }
    }

    fun requestDeleteFile(file: WorkspaceFile) {
        if (file.isProtected || settings.value.requireApprovalForSensitiveActions) {
            _pendingFileAction.value = PendingFileAction(
                actionType = SensitiveActionType.DELETE_IMPORTANT_FILE,
                file = file
            )
        } else {
            performDeleteFile(file)
        }
    }

    fun resolvePendingFileAction(approved: Boolean) {
        val pending = _pendingFileAction.value ?: return
        _pendingFileAction.value = null
        if (!approved) return
        if (pending.pendingNewContent != null) {
            performSaveEditedFile(pending.file, pending.pendingNewContent)
        } else {
            performDeleteFile(pending.file)
        }
    }

    private fun performSaveEditedFile(file: WorkspaceFile, newContent: String) {
        viewModelScope.launch {
            val res = workspaceManager.createOrSaveFile(
                fileName = file.name,
                content = newContent,
                mimeType = file.mimeType,
                taskId = file.createdByTaskId,
                isProtected = file.isProtected
            )
            res.onSuccess { saved ->
                _selectedFileContent.value = saved to newContent
                _statusBanner.value = "Updated '${saved.name}'."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Update failed."
            }
        }
    }

    private fun performDeleteFile(file: WorkspaceFile) {
        viewModelScope.launch {
            val res = workspaceManager.deleteFile(file.id)
            if (_selectedFileContent.value?.first?.id == file.id) {
                _selectedFileContent.value = null
            }
            _statusBanner.value = res.fold(
                onSuccess = { "Deleted '${file.name}'." },
                onFailure = { it.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun buildShareIntent(file: WorkspaceFile): Intent? =
        workspaceManager.buildShareIntent(file.name, file.mimeType)

    fun requestUpdateUserProfile(displayName: String, email: String) {
        if (settings.value.requireApprovalForSensitiveActions) {
            _pendingAccountEdit.value = displayName to email
        } else {
            performUpdateUserProfile(displayName, email)
        }
    }

    fun resolvePendingAccountEdit(approved: Boolean) {
        val edit = _pendingAccountEdit.value ?: return
        _pendingAccountEdit.value = null
        if (approved) performUpdateUserProfile(edit.first, edit.second)
    }

    private fun performUpdateUserProfile(displayName: String, email: String) {
        viewModelScope.launch {
            userAccountDao.upsertAccount(
                UserAccountEntity(
                    uid = userProfile.value.uid,
                    displayName = displayName.ifBlank { "Sharu Creator" },
                    email = email.ifBlank { "creator@sharu.studio" },
                    role = userProfile.value.role,
                    preferredLanguage = settings.value.preferredLanguage.name,
                    createdAt = System.currentTimeMillis()
                )
            )
            _statusBanner.value = "Account profile updated."
        }
    }

    fun clearHistoryAndMemory() {
        viewModelScope.launch {
            taskEngine.stopActiveTask()
            taskDao.clearAllTasks()
            chatDao.clearMessages()
            memoryDao.clearMemory()
            _statusBanner.value = "Task history and session memory cleared."
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    private fun updateSettings(transform: (AgentSettingsEntity) -> AgentSettingsEntity) {
        viewModelScope.launch {
            val current = settingsDao.getSettings() ?: AgentSettingsEntity(
                id = 1,
                preferredLanguage = AgentLanguage.ENGLISH.name,
                voiceConversationMode = false,
                autoSpeakResponses = false,
                requireApprovalForSensitiveActions = true,
                providerId = providerConfig.value.providerId,
                providerName = providerConfig.value.providerName,
                endpointUrl = providerConfig.value.endpointUrl,
                selectedModel = providerConfig.value.selectedModel,
                connectionStatusName = providerConfig.value.connectionStatus.name,
                lastTestMessage = providerConfig.value.lastTestMessage,
                lastTestedAt = providerConfig.value.lastTestedAt,
                requestsUsed = providerConfig.value.requestsUsed,
                dailyLimit = providerConfig.value.dailyLimit,
                tokensEstimated = providerConfig.value.tokensEstimated
            )
            settingsDao.upsertSettings(transform(current))
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }

    companion object {
        fun provideFactory(container: SharuAppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SharuAgentViewModel(
                    userAccountDao = container.database.userAccountDao(),
                    taskDao = container.database.agentTaskDao(),
                    chatDao = container.database.chatMessageDao(),
                    memoryDao = container.database.sessionMemoryDao(),
                    settingsDao = container.database.agentSettingsDao(),
                    toolRegistry = container.toolRegistry,
                    workspaceManager = container.workspaceManager,
                    aiRepository = container.aiRepository,
                    voiceManager = container.voiceAgentManager,
                    taskEngine = container.taskEngine
                )
            }
        }
    }
}
