package com.example

import com.example.sharu.ai.AiGenerationResult
import com.example.sharu.ai.AiRepository
import com.example.sharu.ai.PlannedStepBlueprint
import com.example.sharu.ai.SampleAndConfigurableAiRepository
import com.example.sharu.data.local.AgentSettingsDao
import com.example.sharu.data.local.AgentSettingsEntity
import com.example.sharu.data.local.AgentTaskDao
import com.example.sharu.data.local.AgentTaskEntity
import com.example.sharu.data.local.ChatMessageDao
import com.example.sharu.data.local.ChatMessageEntity
import com.example.sharu.data.local.SessionMemoryDao
import com.example.sharu.data.local.SessionMemoryEntity
import com.example.sharu.data.local.SharuSerializer
import com.example.sharu.data.local.ToolConfigDao
import com.example.sharu.data.local.ToolConfigEntity
import com.example.sharu.data.local.WorkspaceFileDao
import com.example.sharu.data.local.WorkspaceFileEntity
import com.example.sharu.engine.TaskExecutionEngine
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentToolInfo
import com.example.sharu.model.AiConnectionStatus
import com.example.sharu.model.AiProviderConfig
import com.example.sharu.model.SessionMemoryState
import com.example.sharu.model.StepStatus
import com.example.sharu.model.TaskStatus
import com.example.sharu.model.TaskStep
import com.example.sharu.model.ToolAvailability
import com.example.sharu.model.ToolCategory
import com.example.sharu.tools.AgentToolModule
import com.example.sharu.tools.DataAnalysisTool
import com.example.sharu.tools.ImageGenerationTool
import com.example.sharu.tools.SummarizationTool
import com.example.sharu.tools.ToolExecutionInput
import com.example.sharu.tools.ToolExecutionResult
import com.example.sharu.tools.ToolRegistry
import com.example.sharu.tools.VideoGenerationTool
import com.example.sharu.tools.WebResearchTool
import com.example.sharu.workspace.WorkspaceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SharuAgentEngineUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var taskDao: FakeAgentTaskDao
    private lateinit var chatDao: FakeChatMessageDao
    private lateinit var memoryDao: FakeSessionMemoryDao
    private lateinit var workspaceFileDao: FakeWorkspaceFileDao
    private lateinit var toolConfigDao: FakeToolConfigDao
    private lateinit var settingsDao: FakeAgentSettingsDao

    private lateinit var workspaceManager: WorkspaceManager
    private lateinit var toolRegistry: ToolRegistry
    private lateinit var aiRepository: SampleAndConfigurableAiRepository
    private lateinit var scope: CoroutineScope
    private lateinit var engine: TaskExecutionEngine

    @Before
    fun setUp() {
        taskDao = FakeAgentTaskDao()
        chatDao = FakeChatMessageDao()
        memoryDao = FakeSessionMemoryDao()
        workspaceFileDao = FakeWorkspaceFileDao()
        toolConfigDao = FakeToolConfigDao()
        settingsDao = FakeAgentSettingsDao()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        workspaceManager = WorkspaceManager(
            context = null,
            workspaceFileDao = workspaceFileDao,
            customRootDir = tempFolder.newFolder("workspace")
        )
        toolRegistry = ToolRegistry(toolConfigDao)
        aiRepository = SampleAndConfigurableAiRepository(settingsDao)
        runBlocking {
            toolRegistry.ensureSeeded()
            workspaceManager.ensureStarterReadme()
        }
        engine = TaskExecutionEngine(
            taskDao = taskDao,
            chatDao = chatDao,
            memoryDao = memoryDao,
            toolRegistry = toolRegistry,
            workspaceManager = workspaceManager,
            aiRepository = aiRepository,
            scope = scope
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `bilingual language detector recognizes Urdu Roman Urdu and English`() {
        assertEquals(AgentLanguage.URDU, AgentLanguage.detectFromText("براہ کرم رپورٹ بنائیں", AgentLanguage.ENGLISH))
        assertEquals(AgentLanguage.ROMAN_URDU, AgentLanguage.detectFromText("Mera data check karo aur report banao", AgentLanguage.ENGLISH))
        assertEquals(AgentLanguage.ENGLISH, AgentLanguage.detectFromText("Summarize quarterly sales data", AgentLanguage.ENGLISH))
    }

    @Test
    fun `serializer roundtrips task steps with special characters and Urdu cleanly`() {
        val steps = listOf(
            TaskStep(0, "Analyze \"Data\"\nLine2", "Compute\\mean", "data_analysis", StepStatus.COMPLETED, "Mean = 20.0", retryCount = 1, errorMessage = null),
            TaskStep(1, "رپورٹ بنائیں", "Save markdown", "document_creation", StepStatus.FAILED, "", retryCount = 2, errorMessage = "Timeout \"504\"")
        )
        val encoded = SharuSerializer.encodeSteps(steps)
        val decoded = SharuSerializer.decodeSteps(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Analyze \"Data\"\nLine2", decoded[0].title)
        assertEquals("Compute\\mean", decoded[0].description)
        assertEquals(StepStatus.COMPLETED, decoded[0].status)
        assertEquals(1, decoded[0].retryCount)
        assertNull(decoded[0].errorMessage)
        assertEquals("رپورٹ بنائیں", decoded[1].title)
        assertEquals(StepStatus.FAILED, decoded[1].status)
        assertEquals("Timeout \"504\"", decoded[1].errorMessage)

        val listJson = SharuSerializer.encodeStringList(listOf("file1.md", "رپورٹ.txt"))
        assertEquals(listOf("file1.md", "رپورٹ.txt"), SharuSerializer.decodeStringList(listJson))
    }

    @Test
    fun `unconfigured tools report Tool not configured yet and stay disabled`() = runBlocking {
        val tools = toolRegistry.observeTools().first()
        val web = tools.first { it.id == "web_research" }
        val image = tools.first { it.id == "image_generation" }
        val video = tools.first { it.id == "video_generation" }

        assertEquals(ToolAvailability.NOT_CONFIGURED, web.availability)
        assertEquals("Tool not configured yet.", web.statusMessage)
        assertFalse(web.isEnabled)
        assertFalse(image.isEnabled)
        assertFalse(video.isEnabled)

        // Attempting to enable an unconfigured tool must keep it disabled
        toolRegistry.setToolEnabled("web_research", true)
        val updatedWeb = toolRegistry.observeTools().first().first { it.id == "web_research" }
        assertFalse(updatedWeb.isEnabled)

        val execRes = WebResearchTool().execute(
            ToolExecutionInput("SHARU-1", "search web", AgentLanguage.ENGLISH, emptyList(), emptyList()),
            workspaceManager,
            aiRepository
        )
        assertFalse(execRes.success)
        assertEquals("Tool not configured yet.", execRes.output)
        assertEquals("Tool not configured yet.", ImageGenerationTool().info.statusMessage)
        assertEquals("Tool not configured yet.", VideoGenerationTool().info.statusMessage)
    }

    @Test
    fun `planner routes android architecture prompts to app_dev_assistant`() = runBlocking {
        val steps = aiRepository.generateTaskPlan(
            instruction = "Design an Android architecture blueprint",
            language = AgentLanguage.ENGLISH,
            memory = SessionMemoryState()
        )
        assertTrue(steps.any { it.toolId == "app_dev_assistant" })
    }

    @Test
    fun `data analysis and summarization tools compute real local outputs`() = runBlocking {
        val dataTool = DataAnalysisTool()
        val sumTool = SummarizationTool()
        val input = ToolExecutionInput(
            taskId = "SHARU-TEST1",
            instruction = "Analyze numbers 10, 20, 30, 40. First sentence is clear. Second sentence explains totals.",
            language = AgentLanguage.ENGLISH,
            accumulatedOutputs = emptyList(),
            workspaceFilesSnapshot = emptyList()
        )
        val dataResult = dataTool.execute(input, workspaceManager, aiRepository)
        assertTrue(dataResult.success)
        assertTrue(dataResult.output.contains("Sum = 100.0"))
        assertTrue(dataResult.output.contains("Mean = 25.0"))

        val sumResult = sumTool.execute(input, workspaceManager, aiRepository)
        assertTrue(sumResult.success)
        assertTrue(sumResult.output.contains("First sentence is clear"))
    }

    @Test
    fun `task execution creates plan tracks progress generates report and updates session memory`() = runBlocking {
        val observedProgress = mutableListOf<Int>()
        engine.submitTask(
            rawInstruction = "Analyze numbers 15, 25, 35 and create report",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = true
        )

        var ticks = 0
        while (engine.activeTask.value?.status != TaskStatus.COMPLETED && ticks < 80) {
            engine.activeTask.value?.progressPercent?.let { p ->
                if (observedProgress.lastOrNull() != p) observedProgress += p
            }
            delay(50)
            ticks++
        }

        val completed = engine.activeTask.value
        assertNotNull(completed)
        assertTrue(completed!!.id.startsWith("SHARU-"))
        assertEquals(TaskStatus.COMPLETED, completed.status)
        assertEquals(100, completed.progressPercent)
        assertNotNull(completed.completionTime)
        assertTrue(observedProgress.any { it in 1..99 })
        assertTrue(completed.planSteps.size >= 2)
        assertTrue(completed.generatedFiles.isNotEmpty())

        val generatedFile = workspaceManager.observeFiles().first()
            .firstOrNull { it.name == completed.generatedFiles.first() }
        assertNotNull(generatedFile)
        val reportText = workspaceManager.readFileContent(generatedFile!!.id).getOrThrow()
        assertTrue(reportText.contains("Sum = 75.0"))

        val memory = memoryDao.getMemory()
        assertNotNull(memory)
        assertEquals(100, memory!!.currentProgressPercent)
        assertTrue(SharuSerializer.decodeStringList(memory.createdFilesJson).contains(generatedFile.name))
    }

    @Test
    fun `task can be paused and resumed cleanly`() = runBlocking {
        val step1Entered = kotlinx.coroutines.CompletableDeferred<Unit>()
        val releaseStep1 = kotlinx.coroutines.CompletableDeferred<Unit>()
        val slowTool = object : AgentToolModule {
            override val info = AgentToolInfo(
                id = "slow_pause_tool",
                nameEn = "Slow Pause Tool",
                nameUr = "ٹول",
                category = ToolCategory.ANALYTICS,
                description = "Deterministic tool for pause/resume testing",
                availability = ToolAvailability.ACTIVE,
                statusMessage = "Active",
                requiresConfirmation = false,
                isEnabled = true
            )

            override suspend fun execute(
                input: ToolExecutionInput,
                workspaceManager: WorkspaceManager,
                aiRepository: AiRepository
            ): ToolExecutionResult {
                step1Entered.complete(Unit)
                releaseStep1.await()
                return ToolExecutionResult(success = true, output = "Step 1 done")
            }
        }
        val customRegistry = ToolRegistry(FakeToolConfigDao(), extraModules = listOf(slowTool))
        customRegistry.ensureSeeded()
        val fakeAiRepo = object : AiRepository {
            private val cfg = MutableStateFlow(AiProviderConfig())
            override val providerConfig: StateFlow<AiProviderConfig> = cfg
            override suspend fun generateTaskPlan(instruction: String, language: AgentLanguage, memory: SessionMemoryState) =
                listOf(
                    PlannedStepBlueprint("Step 1", "Slow step", "slow_pause_tool"),
                    PlannedStepBlueprint("Step 2", "Analyze", "data_analysis")
                )
            override suspend fun executeAiAssistedStep(toolId: String, instruction: String, language: AgentLanguage, contextSummary: String) =
                AiGenerationResult("ok", false, "Sample", 10)
            override suspend fun generateChatResponse(message: String, language: AgentLanguage, memory: SessionMemoryState) =
                AiGenerationResult("ok", false, "Sample", 10)
            override suspend fun testConnection(endpointUrl: String, model: String) = Result.success("ok")
            override suspend fun updateProviderDraft(providerId: String, providerName: String, endpointUrl: String, selectedModel: String, dailyLimit: Int) {}
        }

        val pauseEngine = TaskExecutionEngine(
            taskDao = taskDao,
            chatDao = chatDao,
            memoryDao = memoryDao,
            toolRegistry = customRegistry,
            workspaceManager = workspaceManager,
            aiRepository = fakeAiRepo,
            scope = scope
        )

        pauseEngine.submitTask(
            rawInstruction = "Run step 1 and step 2",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = false
        )

        step1Entered.await()
        pauseEngine.pauseActiveTask()
        assertEquals(TaskStatus.PAUSED, pauseEngine.activeTask.value?.status)
        releaseStep1.complete(Unit)
        delay(60)
        assertEquals(TaskStatus.PAUSED, pauseEngine.activeTask.value?.status)

        pauseEngine.resumeActiveTask()
        var waitDone = 0
        while (pauseEngine.activeTask.value?.status != TaskStatus.COMPLETED && waitDone < 80) {
            delay(50)
            waitDone++
        }
        assertEquals(TaskStatus.COMPLETED, pauseEngine.activeTask.value?.status)
    }

    @Test
    fun `task cancellation stops active task and marks CANCELLED`() = runBlocking {
        engine.submitTask(
            rawInstruction = "Analyze 1, 2, 3 and create Kotlin code and story and project plan",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = false
        )
        delay(60)
        engine.stopActiveTask()
        delay(60)

        val stopped = engine.activeTask.value
        assertNotNull(stopped)
        assertEquals(TaskStatus.CANCELLED, stopped!!.status)
    }

    @Test
    fun `clarification gate pauses vague instruction and resumes after user reply`() = runBlocking {
        engine.submitTask(
            rawInstruction = "help",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = false
        )

        var wait = 0
        while (engine.pendingClarificationQuestion.value == null && wait < 40) {
            delay(30)
            wait++
        }
        assertEquals(TaskStatus.AWAITING_CLARIFICATION, engine.activeTask.value?.status)
        assertNotNull(engine.pendingClarificationQuestion.value)

        engine.submitClarification("Analyze numbers 10, 20 and create project plan")

        var finishWait = 0
        while (engine.activeTask.value?.status != TaskStatus.COMPLETED && finishWait < 80) {
            delay(50)
            finishWait++
        }
        assertEquals(TaskStatus.COMPLETED, engine.activeTask.value?.status)
        val memory = memoryDao.getMemory()
        assertTrue(SharuSerializer.decodeStringList(memory!!.userCorrectionsJson).isNotEmpty())
    }

    @Test
    fun `safety gate denies sensitive delete instruction cleanly`() = runBlocking {
        engine.submitTask(
            rawInstruction = "Delete important workspace file now",
            preferredLanguage = AgentLanguage.ENGLISH,
            requireSafetyConfirmation = true
        )

        var wait = 0
        while (engine.pendingApproval.value == null && wait < 40) {
            delay(30)
            wait++
        }
        assertEquals(TaskStatus.AWAITING_APPROVAL, engine.activeTask.value?.status)
        assertNotNull(engine.pendingApproval.value)

        engine.resolveApproval(false)
        var endWait = 0
        while (engine.activeTask.value?.status != TaskStatus.CANCELLED && endWait < 40) {
            delay(30)
            endWait++
        }
        assertEquals(TaskStatus.CANCELLED, engine.activeTask.value?.status)
    }

    @Test
    fun `recoverable tool failure is retried automatically and succeeds on retry`() = runBlocking {
        var attempts = 0
        val flakyTool = object : AgentToolModule {
            override val info = AgentToolInfo(
                id = "flaky_test_tool",
                nameEn = "Flaky Test Tool",
                nameUr = "ٹیسٹ ٹول",
                category = ToolCategory.ANALYTICS,
                description = "Simulates a transient recoverable error once",
                availability = ToolAvailability.ACTIVE,
                statusMessage = "Active",
                requiresConfirmation = false,
                isEnabled = true
            )

            override suspend fun execute(
                input: ToolExecutionInput,
                workspaceManager: WorkspaceManager,
                aiRepository: AiRepository
            ): ToolExecutionResult {
                attempts++
                return if (attempts == 1) {
                    ToolExecutionResult(
                        success = false,
                        output = "",
                        errorMessage = "Transient rate limit",
                        isRecoverableError = true
                    )
                } else {
                    ToolExecutionResult(success = true, output = "Recovered on attempt $attempts")
                }
            }
        }

        val customRegistry = ToolRegistry(FakeToolConfigDao(), extraModules = listOf(flakyTool))
        customRegistry.ensureSeeded()
        val fakeAiRepo = object : AiRepository {
            private val cfg = MutableStateFlow(AiProviderConfig())
            override val providerConfig: StateFlow<AiProviderConfig> = cfg
            override suspend fun generateTaskPlan(instruction: String, language: AgentLanguage, memory: SessionMemoryState) =
                listOf(PlannedStepBlueprint("Flaky Step", "Run flaky tool", "flaky_test_tool"))
            override suspend fun executeAiAssistedStep(toolId: String, instruction: String, language: AgentLanguage, contextSummary: String) =
                AiGenerationResult("ok", false, "Sample", 10)
            override suspend fun generateChatResponse(message: String, language: AgentLanguage, memory: SessionMemoryState) =
                AiGenerationResult("ok", false, "Sample", 10)
            override suspend fun testConnection(endpointUrl: String, model: String) = Result.success("ok")
            override suspend fun updateProviderDraft(providerId: String, providerName: String, endpointUrl: String, selectedModel: String, dailyLimit: Int) {}
        }

        val retryEngine = TaskExecutionEngine(
            taskDao = taskDao,
            chatDao = chatDao,
            memoryDao = memoryDao,
            toolRegistry = customRegistry,
            workspaceManager = workspaceManager,
            aiRepository = fakeAiRepo,
            scope = scope
        )
        retryEngine.submitTask("Run flaky check", AgentLanguage.ENGLISH, requireSafetyConfirmation = false)

        var ticks = 0
        while (retryEngine.activeTask.value?.status != TaskStatus.COMPLETED && ticks < 80) {
            delay(50)
            ticks++
        }
        val finished = retryEngine.activeTask.value!!
        assertEquals(TaskStatus.COMPLETED, finished.status)
        assertEquals(1, finished.planSteps.first().retryCount)
        assertEquals(StepStatus.COMPLETED, finished.planSteps.first().status)
        assertEquals("Recovered on attempt 2", finished.planSteps.first().output)
    }

    @Test
    fun `ai provider connection test enforces https and preserves Sample Mode honestly`() = runBlocking {
        val blankRes = aiRepository.testConnection("", "gemini-3.8-flash")
        assertTrue(blankRes.isFailure)
        assertEquals(AiConnectionStatus.SAMPLE_MODE, aiRepository.providerConfig.value.connectionStatus)

        val httpRes = aiRepository.testConnection("http://insecure.example.com", "compatible-backend-model")
        assertTrue(httpRes.isFailure)
        assertEquals(AiConnectionStatus.ERROR, aiRepository.providerConfig.value.connectionStatus)
        assertTrue(aiRepository.providerConfig.value.lastTestMessage.contains("HTTPS"))

        val chat = aiRepository.generateChatResponse("Hello agent", AgentLanguage.ENGLISH, SessionMemoryState())
        assertTrue(chat.isSampleResponse)
        assertTrue(aiRepository.providerConfig.value.requestsUsed >= 1)
    }

    @Test
    fun `workspace manager creates reads and deletes files safely on disk`() = runBlocking {
        val files = workspaceManager.observeFiles().first()
        assertTrue(files.any { it.name == "SHARU_WORKSPACE_GUIDE.md" && it.isProtected })

        val created = workspaceManager.createOrSaveFile("notes.md", "# Studio Notes\nLine 1").getOrThrow()
        val content = workspaceManager.readFileContent(created.id).getOrThrow()
        assertEquals("# Studio Notes\nLine 1", content)

        assertTrue(workspaceManager.deleteFile(created.id).isSuccess)
        assertFalse(workspaceManager.observeFiles().first().any { it.id == created.id })
    }

    @Test
    fun `sharu navigation routes initialize with zero null items`() {
        assertEquals("dashboard", com.example.sharu.ui.SharuRoute.Home.route)
        val compact = com.example.sharu.ui.SharuRoute.compactNavItems
        val rail = com.example.sharu.ui.SharuRoute.railNavItems
        assertEquals(5, compact.size)
        assertEquals(6, rail.size)
        assertTrue(compact.all { it.route.isNotBlank() })
        assertTrue(rail.all { it.route.isNotBlank() })
    }

    private class FakeAgentTaskDao : AgentTaskDao {
        private val flow = MutableStateFlow<List<AgentTaskEntity>>(emptyList())
        override fun observeAllTasks(): Flow<List<AgentTaskEntity>> = flow
        override suspend fun getTaskById(id: String): AgentTaskEntity? = flow.value.firstOrNull { it.id == id }
        override suspend fun upsertTask(task: AgentTaskEntity) {
            flow.value = (flow.value.filterNot { it.id == task.id } + task).sortedByDescending { it.startTime }
        }
        override suspend fun deleteTask(id: String) {
            flow.value = flow.value.filterNot { it.id == id }
        }
        override suspend fun clearAllTasks() {
            flow.value = emptyList()
        }
    }

    private class FakeChatMessageDao : ChatMessageDao {
        private val flow = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
        override fun observeMessages(): Flow<List<ChatMessageEntity>> = flow
        override suspend fun insertMessage(message: ChatMessageEntity) {
            flow.value = (flow.value.filterNot { it.id == message.id } + message).sortedBy { it.timestamp }
        }
        override suspend fun clearMessages() {
            flow.value = emptyList()
        }
    }

    private class FakeSessionMemoryDao : SessionMemoryDao {
        private val flow = MutableStateFlow<SessionMemoryEntity?>(null)
        override fun observeMemory(): Flow<SessionMemoryEntity?> = flow
        override suspend fun getMemory(): SessionMemoryEntity? = flow.value
        override suspend fun upsertMemory(memory: SessionMemoryEntity) {
            flow.value = memory
        }
        override suspend fun clearMemory() {
            flow.value = null
        }
    }

    private class FakeWorkspaceFileDao : WorkspaceFileDao {
        private val flow = MutableStateFlow<List<WorkspaceFileEntity>>(emptyList())
        override fun observeFiles(): Flow<List<WorkspaceFileEntity>> = flow
        override suspend fun getFileById(id: String): WorkspaceFileEntity? = flow.value.firstOrNull { it.id == id }
        override suspend fun upsertFile(file: WorkspaceFileEntity) {
            flow.value = (flow.value.filterNot { it.id == file.id } + file).sortedByDescending { it.updatedAt }
        }
        override suspend fun deleteFile(id: String) {
            flow.value = flow.value.filterNot { it.id == id }
        }
        override suspend fun clearFiles() {
            flow.value = emptyList()
        }
    }

    private class FakeToolConfigDao : ToolConfigDao {
        private val state = MutableStateFlow<List<ToolConfigEntity>>(emptyList())
        override fun observeConfigs(): Flow<List<ToolConfigEntity>> = state
        override suspend fun getConfig(id: String): ToolConfigEntity? = state.value.firstOrNull { it.id == id }
        override suspend fun upsertConfig(config: ToolConfigEntity) {
            state.value = state.value.filterNot { it.id == config.id } + config
        }
        override suspend fun insertMissingConfigs(configs: List<ToolConfigEntity>) {
            val existingIds = state.value.map { it.id }.toSet()
            state.value = state.value + configs.filter { it.id !in existingIds }
        }
    }

    private class FakeAgentSettingsDao : AgentSettingsDao {
        private val state = MutableStateFlow<AgentSettingsEntity?>(null)
        override fun observeSettings(): Flow<AgentSettingsEntity?> = state
        override suspend fun getSettings(): AgentSettingsEntity? = state.value
        override suspend fun upsertSettings(settings: AgentSettingsEntity) {
            state.value = settings
        }
    }
}
