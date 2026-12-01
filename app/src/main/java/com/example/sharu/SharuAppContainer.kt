package com.example.sharu

import android.content.Context
import com.example.sharu.ai.SampleAndConfigurableAiRepository
import com.example.sharu.data.local.SharuDatabase
import com.example.sharu.engine.TaskExecutionEngine
import com.example.sharu.tools.ToolRegistry
import com.example.sharu.voice.VoiceAgentManager
import com.example.sharu.workspace.WorkspaceManager

class SharuAppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: SharuDatabase = SharuDatabase.getInstance(appContext)
    val workspaceManager: WorkspaceManager = WorkspaceManager(appContext, database.workspaceFileDao())
    val toolRegistry: ToolRegistry = ToolRegistry(database.toolConfigDao())
    val aiRepository: SampleAndConfigurableAiRepository =
        SampleAndConfigurableAiRepository(database.agentSettingsDao())
    val voiceAgentManager: VoiceAgentManager = VoiceAgentManager(appContext)
    val taskEngine: TaskExecutionEngine = TaskExecutionEngine(
        taskDao = database.agentTaskDao(),
        chatDao = database.chatMessageDao(),
        memoryDao = database.sessionMemoryDao(),
        toolRegistry = toolRegistry,
        workspaceManager = workspaceManager,
        aiRepository = aiRepository
    )
}
