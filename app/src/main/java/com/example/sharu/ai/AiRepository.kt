package com.example.sharu.ai

import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AiProviderConfig
import com.example.sharu.model.SessionMemoryState
import kotlinx.coroutines.flow.StateFlow

data class PlannedStepBlueprint(
    val title: String,
    val description: String,
    val toolId: String
)

data class AiGenerationResult(
    val text: String,
    val isSampleResponse: Boolean,
    val notice: String?,
    val estimatedTokens: Int
)

interface AiRepository {
    val providerConfig: StateFlow<AiProviderConfig>

    suspend fun updateProviderDraft(
        providerId: String,
        providerName: String,
        endpointUrl: String,
        selectedModel: String,
        dailyLimit: Int
    )

    suspend fun testConnection(endpointUrl: String, model: String): Result<String>

    suspend fun generateTaskPlan(
        instruction: String,
        language: AgentLanguage,
        memory: SessionMemoryState
    ): List<PlannedStepBlueprint>

    suspend fun executeAiAssistedStep(
        toolId: String,
        instruction: String,
        language: AgentLanguage,
        contextSummary: String
    ): AiGenerationResult

    suspend fun generateChatResponse(
        message: String,
        language: AgentLanguage,
        memory: SessionMemoryState
    ): AiGenerationResult
}
