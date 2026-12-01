package com.example.sharu.tools

import com.example.sharu.ai.AiRepository
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.workspace.WorkspaceManager

data class ToolExecutionInput(
    val taskId: String,
    val instruction: String,
    val language: AgentLanguage,
    val accumulatedOutputs: List<String>,
    val workspaceFilesSnapshot: List<String>
)

data class ToolExecutionResult(
    val success: Boolean,
    val output: String,
    val createdFileName: String? = null,
    val isSampleAiOutput: Boolean = false,
    val errorMessage: String? = null,
    val isRecoverableError: Boolean = false
)

interface AgentToolModule {
    val info: AgentToolInfo

    suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult
}
