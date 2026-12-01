package com.example.sharu.tools

import com.example.sharu.ai.AiRepository
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.ToolAvailability
import com.example.sharu.model.ToolCategory
import com.example.sharu.workspace.WorkspaceManager

class CodeGenerationTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "code_generation",
        nameEn = "Code Generation",
        nameUr = "کوڈ جنریشن",
        category = ToolCategory.ENGINEERING,
        description = "Generates Kotlin/Compose code drafts via AiRepository (Sample Mode unless Firebase AI Logic is enabled).",
        availability = ToolAvailability.SAMPLE_MODE_FIREBASE_REQUIRED,
        statusMessage = "Sample Mode — Firebase AI Logic required for live generation",
        requiresConfirmation = false,
        isEnabled = true
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult {
        val aiRes = aiRepository.executeAiAssistedStep(
            toolId = info.id,
            instruction = input.instruction,
            language = input.language,
            contextSummary = input.accumulatedOutputs.joinToString(" | ")
        )
        val fileName = "GeneratedModule_${input.taskId.take(5)}.kt"
        val saved = workspaceManager.createOrSaveFile(
            fileName = fileName,
            content = aiRes.text,
            mimeType = "text/x-kotlin",
            taskId = input.taskId,
            isProtected = false
        ).getOrNull()
        return ToolExecutionResult(
            success = true,
            output = aiRes.text,
            createdFileName = saved?.name,
            isSampleAiOutput = aiRes.isSampleResponse
        )
    }
}

class StoryGenerationTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "story_generation",
        nameEn = "Story Generation",
        nameUr = "کہانی تخلیق",
        category = ToolCategory.INTELLIGENCE,
        description = "Crafts stories in Urdu, Roman Urdu, or English (Sample Mode unless Firebase AI Logic is enabled).",
        availability = ToolAvailability.SAMPLE_MODE_FIREBASE_REQUIRED,
        statusMessage = "Sample Mode — Firebase AI Logic required for live generation",
        requiresConfirmation = false,
        isEnabled = true
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult {
        val aiRes = aiRepository.executeAiAssistedStep(
            toolId = info.id,
            instruction = input.instruction,
            language = input.language,
            contextSummary = ""
        )
        return ToolExecutionResult(
            success = true,
            output = aiRes.text,
            isSampleAiOutput = aiRes.isSampleResponse
        )
    }
}

class TranslationTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "translation",
        nameEn = "Translation (Urdu / English)",
        nameUr = "ترجمہ (اردو / انگریزی)",
        category = ToolCategory.INTELLIGENCE,
        description = "Translates between Urdu, Roman Urdu, and English (Sample Mode unless Firebase AI Logic is enabled).",
        availability = ToolAvailability.SAMPLE_MODE_FIREBASE_REQUIRED,
        statusMessage = "Sample Mode — Firebase AI Logic required for live neural translation",
        requiresConfirmation = false,
        isEnabled = true
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult {
        val aiRes = aiRepository.executeAiAssistedStep(
            toolId = info.id,
            instruction = input.instruction,
            language = input.language,
            contextSummary = ""
        )
        return ToolExecutionResult(
            success = true,
            output = aiRes.text,
            isSampleAiOutput = aiRes.isSampleResponse
        )
    }
}

class AppDevAssistantTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "app_dev_assistant",
        nameEn = "App Development Assistance",
        nameUr = "ایپ ڈیولپمنٹ معاون",
        category = ToolCategory.ENGINEERING,
        description = "Provides Android architecture & Jetpack Compose guidance via AiRepository.",
        availability = ToolAvailability.SAMPLE_MODE_FIREBASE_REQUIRED,
        statusMessage = "Sample Mode — Firebase AI Logic required for live assistant",
        requiresConfirmation = false,
        isEnabled = true
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult {
        val aiRes = aiRepository.executeAiAssistedStep(
            toolId = info.id,
            instruction = input.instruction,
            language = input.language,
            contextSummary = input.accumulatedOutputs.joinToString(" | ")
        )
        return ToolExecutionResult(
            success = true,
            output = aiRes.text,
            isSampleAiOutput = aiRes.isSampleResponse
        )
    }
}
