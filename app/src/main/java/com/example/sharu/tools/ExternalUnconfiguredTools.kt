package com.example.sharu.tools

import com.example.sharu.ai.AiRepository
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.ToolAvailability
import com.example.sharu.model.ToolCategory
import com.example.sharu.workspace.WorkspaceManager

class WebResearchTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "web_research",
        nameEn = "Web Research",
        nameUr = "ویب ریسرچ",
        category = ToolCategory.MEDIA_AND_WEB,
        description = "Live search & web synthesis. Requires a configured search API key.",
        availability = ToolAvailability.NOT_CONFIGURED,
        statusMessage = "Tool not configured yet.",
        requiresConfirmation = true,
        isEnabled = false
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult = ToolExecutionResult(
        success = false,
        output = "Tool not configured yet.",
        errorMessage = "Tool not configured yet. Configure WEB_RESEARCH_API_KEY in backend secrets to activate.",
        isRecoverableError = false
    )
}

class ImageGenerationTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "image_generation",
        nameEn = "Image Generation Integration",
        nameUr = "امیج جنریشن",
        category = ToolCategory.MEDIA_AND_WEB,
        description = "Runtime AI image creation. Requires Firebase AI Logic (Blaze) or an image API backend.",
        availability = ToolAvailability.NOT_CONFIGURED,
        statusMessage = "Tool not configured yet.",
        requiresConfirmation = false,
        isEnabled = false
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult = ToolExecutionResult(
        success = false,
        output = "Tool not configured yet.",
        errorMessage = "Tool not configured yet. Enable Firebase AI Logic or configure an Image Generation backend.",
        isRecoverableError = false
    )
}

class VideoGenerationTool : AgentToolModule {
    override val info = AgentToolInfo(
        id = "video_generation",
        nameEn = "Video Generation Integration",
        nameUr = "ویڈیو جنریشن",
        category = ToolCategory.MEDIA_AND_WEB,
        description = "AI video generation pipeline. Requires an external video generation backend API.",
        availability = ToolAvailability.NOT_CONFIGURED,
        statusMessage = "Tool not configured yet.",
        requiresConfirmation = true,
        isEnabled = false
    )

    override suspend fun execute(
        input: ToolExecutionInput,
        workspaceManager: WorkspaceManager,
        aiRepository: AiRepository
    ): ToolExecutionResult = ToolExecutionResult(
        success = false,
        output = "Tool not configured yet.",
        errorMessage = "Tool not configured yet. Configure VIDEO_GEN_API_KEY in backend secrets to activate.",
        isRecoverableError = false
    )
}
