package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.sharu.ai.SampleAndConfigurableAiRepository
import com.example.sharu.data.local.SharuDatabase
import com.example.sharu.engine.TaskExecutionEngine
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.TaskStatus
import com.example.sharu.model.ToolAvailability
import com.example.sharu.tools.ToolExecutionInput
import com.example.sharu.tools.ToolRegistry
import com.example.sharu.tools.WebResearchTool
import com.example.sharu.ui.screens.DashboardScreen
import com.example.sharu.voice.VoiceUiState
import com.example.sharu.workspace.WorkspaceManager
import com.example.ui.theme.SharuAiStudioTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SharuAgentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: SharuDatabase
    private lateinit var workspaceManager: WorkspaceManager
    private lateinit var toolRegistry: ToolRegistry
    private lateinit var aiRepository: SampleAndConfigurableAiRepository
    private lateinit var engine: TaskExecutionEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SharuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        workspaceManager = WorkspaceManager(context, db.workspaceFileDao())
        toolRegistry = ToolRegistry(db.toolConfigDao())
        aiRepository = SampleAndConfigurableAiRepository(db.agentSettingsDao())
        runBlocking {
            toolRegistry.ensureSeeded()
            workspaceManager.ensureStarterReadme()
        }
        engine = TaskExecutionEngine(
            taskDao = db.agentTaskDao(),
            chatDao = db.chatMessageDao(),
            memoryDao = db.sessionMemoryDao(),
            toolRegistry = toolRegistry,
            workspaceManager = workspaceManager,
            aiRepository = aiRepository,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `detects English Urdu and Roman Urdu accurately`() {
        assertEquals(AgentLanguage.URDU, AgentLanguage.detectFromText("فائل کا تجزیہ کریں", AgentLanguage.ENGLISH))
        assertEquals(AgentLanguage.ROMAN_URDU, AgentLanguage.detectFromText("Mera project plan banao", AgentLanguage.ENGLISH))
        assertEquals(AgentLanguage.ENGLISH, AgentLanguage.detectFromText("Analyze numbers 10, 20, 30", AgentLanguage.ENGLISH))
    }

    @Test
    fun `unconfigured external tool reports Tool not configured yet`() = runBlocking {
        val webTool = WebResearchTool()
        assertEquals(ToolAvailability.NOT_CONFIGURED, webTool.info.availability)
        val result = webTool.execute(
            input = ToolExecutionInput("T-1", "search web", AgentLanguage.ENGLISH, emptyList(), emptyList()),
            workspaceManager = workspaceManager,
            aiRepository = aiRepository
        )
        assertFalse(result.success)
        assertEquals("Tool not configured yet.", result.output)
    }

    @Test
    fun `task execution creates plan updates progress and saves workspace report`() = runBlocking {
        engine.submitTask(
            rawInstruction = "Analyze data 10, 20, 30 and create report",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = true
        )

        var attempts = 0
        while (engine.activeTask.value?.status != TaskStatus.COMPLETED && attempts < 40) {
            delay(100)
            attempts++
        }

        val completed = engine.activeTask.value
        assertNotNull(completed)
        assertEquals(TaskStatus.COMPLETED, completed?.status)
        assertEquals(100, completed?.progressPercent)
        assertTrue((completed?.planSteps?.size ?: 0) >= 2)
        assertTrue(completed?.generatedFiles?.isNotEmpty() == true)
    }

    @Test
    fun `task cancellation stops active task cleanly`() = runBlocking {
        engine.submitTask(
            rawInstruction = "Build a long project roadmap and code review",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = false
        )
        delay(80)
        engine.stopActiveTask()
        delay(80)

        val stopped = engine.activeTask.value
        assertNotNull(stopped)
        assertEquals(TaskStatus.CANCELLED, stopped?.status)
    }

    @Test
    fun `safety gate blocks sensitive action when user denies`() = runBlocking {
        engine.submitTask(
            rawInstruction = "Delete important guide file from workspace",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = true
        )

        var wait = 0
        while (engine.pendingApproval.value == null && wait < 30) {
            delay(50)
            wait++
        }
        assertNotNull(engine.pendingApproval.value)
        engine.resolveApproval(false)

        var endWait = 0
        while (engine.activeTask.value?.status != TaskStatus.CANCELLED && endWait < 30) {
            delay(50)
            endWait++
        }
        assertEquals(TaskStatus.CANCELLED, engine.activeTask.value?.status)
    }

    @Test
    fun `dashboard ui displays Sharu AI Studio controls and sample notice`() = runBlocking<Unit> {
        val tools = toolRegistry.observeTools().first()
        val files = workspaceManager.observeFiles().first()

        composeTestRule.setContent {
            SharuAiStudioTheme {
                DashboardScreen(
                    selectedLanguage = AgentLanguage.ENGLISH,
                    activeTask = null,
                    taskHistory = emptyList(),
                    tools = tools,
                    workspaceFiles = files,
                    sessionMemory = com.example.sharu.model.SessionMemoryState(),
                    providerConfig = aiRepository.providerConfig.value,
                    voiceState = VoiceUiState(),
                    onSelectLanguage = {},
                    onStartTask = {},
                    onPauseTask = {},
                    onResumeTask = {},
                    onStopTask = {},
                    onStartVoiceTask = {},
                    onStopVoice = {},
                    onNavigateToTasks = {},
                    onNavigateToTools = {},
                    onNavigateToFiles = {},
                    onOpenFile = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("SHARU AI STUDIO").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_task_input").performTextInput("Analyze 5, 10, 15")
        composeTestRule.onNodeWithTag("start_task_button").assertIsDisplayed()
    }
}
