package com.example.sharu.tools

import com.example.sharu.data.local.ToolConfigDao
import com.example.sharu.data.local.ToolConfigEntity
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.ToolAvailability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ToolRegistry(
    private val toolConfigDao: ToolConfigDao,
    extraModules: List<AgentToolModule> = emptyList()
) {

    private val modules: List<AgentToolModule> = listOf(
        FileAnalysisTool(),
        DocumentCreationTool(),
        DataAnalysisTool(),
        ProjectManagementTool(),
        SummarizationTool(),
        CodeReviewTool(),
        CodeGenerationTool(),
        TranslationTool(),
        StoryGenerationTool(),
        AppDevAssistantTool(),
        WebResearchTool(),
        ImageGenerationTool(),
        VideoGenerationTool()
    ) + extraModules

    private val moduleMap: Map<String, AgentToolModule> = modules.associateBy { it.info.id }

    suspend fun ensureSeeded() {
        val defaults = modules.map { mod ->
            ToolConfigEntity(
                id = mod.info.id,
                isEnabled = mod.info.availability != ToolAvailability.NOT_CONFIGURED,
                requiresConfirmation = mod.info.requiresConfirmation,
                usageCount = 0
            )
        }
        toolConfigDao.insertMissingConfigs(defaults)
    }

    fun observeTools(): Flow<List<AgentToolInfo>> =
        toolConfigDao.observeConfigs().map { configs ->
            val configMap = configs.associateBy { it.id }
            modules.map { module ->
                val cfg = configMap[module.info.id]
                val effectiveEnabled = if (module.info.availability == ToolAvailability.NOT_CONFIGURED) {
                    false
                } else {
                    cfg?.isEnabled ?: module.info.isEnabled
                }
                module.info.copy(
                    isEnabled = effectiveEnabled,
                    requiresConfirmation = cfg?.requiresConfirmation ?: module.info.requiresConfirmation,
                    usageCount = cfg?.usageCount ?: 0
                )
            }
        }

    fun getModule(toolId: String): AgentToolModule? = moduleMap[toolId]

    suspend fun setToolEnabled(toolId: String, enabled: Boolean) {
        val mod = moduleMap[toolId] ?: return
        if (mod.info.availability == ToolAvailability.NOT_CONFIGURED) return
        val existing = toolConfigDao.getConfig(toolId)
        toolConfigDao.upsertConfig(
            (existing ?: ToolConfigEntity(toolId, enabled, mod.info.requiresConfirmation, 0))
                .copy(isEnabled = enabled)
        )
    }

    suspend fun setToolRequiresConfirmation(toolId: String, requiresConfirmation: Boolean) {
        val mod = moduleMap[toolId] ?: return
        val existing = toolConfigDao.getConfig(toolId)
        toolConfigDao.upsertConfig(
            (existing ?: ToolConfigEntity(toolId, mod.info.isEnabled, requiresConfirmation, 0))
                .copy(requiresConfirmation = requiresConfirmation)
        )
    }

    suspend fun incrementUsage(toolId: String) {
        val mod = moduleMap[toolId] ?: return
        val existing = toolConfigDao.getConfig(toolId)
        val currentCount = existing?.usageCount ?: 0
        toolConfigDao.upsertConfig(
            (existing ?: ToolConfigEntity(toolId, mod.info.isEnabled, mod.info.requiresConfirmation, 0))
                .copy(usageCount = currentCount + 1)
        )
    }
}
