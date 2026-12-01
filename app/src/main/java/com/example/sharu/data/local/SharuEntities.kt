package com.example.sharu.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val uid: String,
    val displayName: String,
    val email: String,
    val role: String,
    val preferredLanguage: String,
    val createdAt: Long
)

@Entity(tableName = "agent_tasks")
data class AgentTaskEntity(
    @PrimaryKey val id: String,
    val instruction: String,
    val languageName: String,
    val planStepsJson: String,
    val currentStepIndex: Int,
    val progressPercent: Int,
    val startTime: Long,
    val completionTime: Long?,
    val statusName: String,
    val errorMessage: String?,
    val finalResult: String?,
    val generatedFilesJson: String
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val roleName: String,
    val content: String,
    val timestamp: Long,
    val taskId: String?,
    val isSampleAiOutput: Boolean,
    val attachedFilesJson: String
)

@Entity(tableName = "session_memory")
data class SessionMemoryEntity(
    @PrimaryKey val id: Int = 1,
    val currentInstruction: String,
    val previousStepsJson: String,
    val createdFilesJson: String,
    val userCorrectionsJson: String,
    val currentProgressPercent: Int,
    val lastUpdatedAt: Long
)

@Entity(tableName = "workspace_files")
data class WorkspaceFileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val contentPreview: String,
    val createdByTaskId: String?,
    val isProtected: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "tool_configs")
data class ToolConfigEntity(
    @PrimaryKey val id: String,
    val isEnabled: Boolean,
    val requiresConfirmation: Boolean,
    val usageCount: Int
)

@Entity(tableName = "agent_settings")
data class AgentSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val preferredLanguage: String,
    val voiceConversationMode: Boolean,
    val autoSpeakResponses: Boolean,
    val requireApprovalForSensitiveActions: Boolean,
    val providerId: String,
    val providerName: String,
    val endpointUrl: String,
    val selectedModel: String,
    val connectionStatusName: String,
    val lastTestMessage: String,
    val lastTestedAt: Long?,
    val requestsUsed: Int,
    val dailyLimit: Int,
    val tokensEstimated: Int
)
