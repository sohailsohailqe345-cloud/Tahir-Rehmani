package com.example.sharu.engine

import com.example.sharu.ai.AiRepository
import com.example.sharu.data.local.AgentTaskDao
import com.example.sharu.data.local.ChatMessageDao
import com.example.sharu.data.local.ChatMessageEntity
import com.example.sharu.data.local.SessionMemoryDao
import com.example.sharu.data.local.SharuSerializer.toDomain
import com.example.sharu.data.local.SharuSerializer.toEntity
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentTask
import com.example.sharu.model.ChatRole
import com.example.sharu.model.PendingApproval
import com.example.sharu.model.SensitiveActionType
import com.example.sharu.model.SessionMemoryState
import com.example.sharu.model.StepStatus
import com.example.sharu.model.TaskStatus
import com.example.sharu.model.TaskStep
import com.example.sharu.model.ToolAvailability
import com.example.sharu.tools.ToolExecutionInput
import com.example.sharu.tools.ToolRegistry
import com.example.sharu.workspace.WorkspaceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class TaskExecutionEngine(
    private val taskDao: AgentTaskDao,
    private val chatDao: ChatMessageDao,
    private val memoryDao: SessionMemoryDao,
    private val toolRegistry: ToolRegistry,
    private val workspaceManager: WorkspaceManager,
    private val aiRepository: AiRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val _activeTask = MutableStateFlow<AgentTask?>(null)
    val activeTask: StateFlow<AgentTask?> = _activeTask.asStateFlow()

    private val _pendingApproval = MutableStateFlow<PendingApproval?>(null)
    val pendingApproval: StateFlow<PendingApproval?> = _pendingApproval.asStateFlow()

    private val _pendingClarificationQuestion = MutableStateFlow<String?>(null)
    val pendingClarificationQuestion: StateFlow<String?> = _pendingClarificationQuestion.asStateFlow()

    private val isPausedFlow = MutableStateFlow(false)
    private var activeJob: Job? = null
    private var approvalDeferred: CompletableDeferred<Boolean>? = null
    private var clarificationDeferred: CompletableDeferred<String>? = null
    private var pauseDeferred: CompletableDeferred<Unit>? = null

    fun submitTask(
        rawInstruction: String,
        preferredLanguage: AgentLanguage,
        requireSafetyConfirmation: Boolean = true,
        onTaskCompletedSpeech: ((String, AgentLanguage) -> Unit)? = null
    ) {
        val instruction = rawInstruction.trim()
        if (instruction.isBlank()) return

        // Cancel any lingering non-terminal job safely
        if (activeJob?.isActive == true) {
            activeJob?.cancel()
        }
        resetInteractiveGates()

        val taskId = "SHARU-${UUID.randomUUID().toString().take(6).uppercase()}"
        val detectedLang = AgentLanguage.detectFromText(instruction, preferredLanguage)
        val startTime = System.currentTimeMillis()

        val initialTask = AgentTask(
            id = taskId,
            instruction = instruction,
            language = detectedLang,
            planSteps = emptyList(),
            currentStepIndex = 0,
            progressPercent = 0,
            startTime = startTime,
            completionTime = null,
            status = TaskStatus.PENDING,
            errorMessage = null,
            finalResult = null,
            generatedFiles = emptyList()
        )
        _activeTask.value = initialTask

        activeJob = scope.launch {
            try {
                taskDao.upsertTask(initialTask.toEntity())
                updateSessionMemory { mem ->
                    mem.copy(
                        currentInstruction = instruction,
                        currentProgressPercent = 5,
                        lastUpdatedAt = System.currentTimeMillis()
                    )
                }

                // 1. Check if instruction needs clarification
                var effectiveInstruction = instruction
                if (needsClarification(instruction)) {
                    val question = buildClarificationQuestion(instruction, detectedLang)
                    updateTaskState(
                        initialTask.copy(status = TaskStatus.AWAITING_CLARIFICATION, progressPercent = 8)
                    )
                    _pendingClarificationQuestion.value = question
                    appendChatMessage(
                        role = ChatRole.CLARIFICATION,
                        content = question,
                        taskId = taskId,
                        isSample = false
                    )
                    val deferred = CompletableDeferred<String>()
                    clarificationDeferred = deferred
                    val userReply = deferred.await().trim()
                    _pendingClarificationQuestion.value = null
                    if (userReply.isNotBlank()) {
                        effectiveInstruction = "$instruction — Clarification: $userReply"
                        updateSessionMemory { mem ->
                            mem.copy(
                                currentInstruction = effectiveInstruction,
                                userCorrections = (mem.userCorrections + userReply).takeLast(10),
                                lastUpdatedAt = System.currentTimeMillis()
                            )
                        }
                    }
                }

                // 2. Safety & Permission Gate check
                val detectedSensitive = detectSensitiveAction(effectiveInstruction)
                if (requireSafetyConfirmation && detectedSensitive != null) {
                    val approved = requestUserApproval(
                        taskId = taskId,
                        actionType = detectedSensitive,
                        details = "Task \"$effectiveInstruction\" requested a sensitive action (${detectedSensitive.titleEn}).",
                        targetResource = effectiveInstruction.take(80)
                    )
                    if (!approved) {
                        val cancelledTask = (_activeTask.value ?: initialTask).copy(
                            status = TaskStatus.CANCELLED,
                            completionTime = System.currentTimeMillis(),
                            errorMessage = "Action denied by user safety permission gate.",
                            finalResult = "Cancelled safely before executing sensitive action."
                        )
                        updateTaskState(cancelledTask)
                        appendChatMessage(
                            role = ChatRole.SYSTEM,
                            content = "Task $taskId cancelled: sensitive action was denied.",
                            taskId = taskId,
                            isSample = false
                        )
                        return@launch
                    }
                }

                // 3. Planning Phase
                val planningTask = (_activeTask.value ?: initialTask).copy(
                    instruction = effectiveInstruction,
                    status = TaskStatus.PLANNING,
                    progressPercent = 15
                )
                updateTaskState(planningTask)
                val memory = loadSessionMemory()
                val planBlueprints = aiRepository.generateTaskPlan(effectiveInstruction, detectedLang, memory)
                val steps = planBlueprints.mapIndexed { idx, bp ->
                    TaskStep(
                        stepIndex = idx,
                        title = bp.title,
                        description = bp.description,
                        toolId = bp.toolId,
                        status = StepStatus.PENDING
                    )
                }.toMutableList()

                var runningTask = planningTask.copy(
                    planSteps = steps.toList(),
                    status = TaskStatus.RUNNING,
                    progressPercent = 20
                )
                updateTaskState(runningTask)

                val accumulatedOutputs = mutableListOf<String>()
                val createdFiles = mutableListOf<String>()
                var anySampleAiUsed = false
                val workspaceSnapshot = workspaceManager.observeFiles().first().map { it.name }

                // 4. Sequential Step Execution with Pause/Resume/Retry
                for (index in steps.indices) {
                    awaitIfPaused(runningTask)

                    val step = steps[index]
                    steps[index] = step.copy(status = StepStatus.RUNNING)
                    runningTask = runningTask.copy(
                        planSteps = steps.toList(),
                        currentStepIndex = index,
                        progressPercent = 20 + ((index * 75) / steps.size.coerceAtLeast(1))
                    )
                    updateTaskState(runningTask)

                    val module = toolRegistry.getModule(step.toolId)
                    val toolsList = toolRegistry.observeTools().first()
                    val toolInfo = toolsList.firstOrNull { it.id == step.toolId }

                    if (module == null || toolInfo == null) {
                        steps[index] = steps[index].copy(
                            status = StepStatus.FAILED,
                            errorMessage = "Tool '${step.toolId}' not found."
                        )
                        continue
                    }

                    if (toolInfo.availability == ToolAvailability.NOT_CONFIGURED) {
                        val unconfiguredMsg = "Tool not configured yet."
                        steps[index] = steps[index].copy(
                            status = StepStatus.SKIPPED,
                            output = unconfiguredMsg,
                            errorMessage = unconfiguredMsg
                        )
                        accumulatedOutputs += "[${toolInfo.nameEn}] $unconfiguredMsg"
                        continue
                    }

                    if (!toolInfo.isEnabled) {
                        val disabledMsg = "Tool '${toolInfo.nameEn}' is disabled in Tool Settings."
                        steps[index] = steps[index].copy(
                            status = StepStatus.SKIPPED,
                            output = disabledMsg
                        )
                        accumulatedOutputs += "[${toolInfo.nameEn}] $disabledMsg"
                        continue
                    }

                    if (requireSafetyConfirmation && toolInfo.requiresConfirmation) {
                        val toolApproved = requestUserApproval(
                            taskId = taskId,
                            actionType = SensitiveActionType.EXTERNAL_ACTION,
                            details = "Allow '${toolInfo.nameEn}' to execute step '${step.title}'?",
                            targetResource = toolInfo.nameEn
                        )
                        if (!toolApproved) {
                            steps[index] = steps[index].copy(
                                status = StepStatus.SKIPPED,
                                output = "Skipped by user confirmation policy."
                            )
                            continue
                        }
                    }

                    var attempt = 0
                    var finalStepResult = module.execute(
                        ToolExecutionInput(
                            taskId = taskId,
                            instruction = effectiveInstruction,
                            language = detectedLang,
                            accumulatedOutputs = accumulatedOutputs.toList(),
                            workspaceFilesSnapshot = workspaceSnapshot
                        ),
                        workspaceManager = workspaceManager,
                        aiRepository = aiRepository
                    )

                    while (!finalStepResult.success && finalStepResult.isRecoverableError && attempt < 2) {
                        attempt++
                        steps[index] = steps[index].copy(
                            status = StepStatus.RETRYING,
                            retryCount = attempt,
                            errorMessage = finalStepResult.errorMessage
                        )
                        runningTask = runningTask.copy(planSteps = steps.toList())
                        updateTaskState(runningTask)
                        delay(350L * attempt)
                        awaitIfPaused(runningTask)
                        finalStepResult = module.execute(
                            ToolExecutionInput(
                                taskId = taskId,
                                instruction = effectiveInstruction,
                                language = detectedLang,
                                accumulatedOutputs = accumulatedOutputs.toList(),
                                workspaceFilesSnapshot = workspaceSnapshot
                            ),
                            workspaceManager = workspaceManager,
                            aiRepository = aiRepository
                        )
                    }

                    if (finalStepResult.success) {
                        toolRegistry.incrementUsage(step.toolId)
                        if (finalStepResult.isSampleAiOutput) anySampleAiUsed = true
                        finalStepResult.createdFileName?.let { createdFiles.add(it) }
                        accumulatedOutputs += finalStepResult.output
                        steps[index] = steps[index].copy(
                            status = StepStatus.COMPLETED,
                            output = finalStepResult.output,
                            retryCount = attempt,
                            errorMessage = null
                        )
                    } else {
                        steps[index] = steps[index].copy(
                            status = StepStatus.FAILED,
                            output = finalStepResult.output,
                            retryCount = attempt,
                            errorMessage = finalStepResult.errorMessage ?: "Step failed"
                        )
                        accumulatedOutputs += "[${toolInfo.nameEn} Error] ${finalStepResult.errorMessage ?: "Failed"}"
                    }

                    val stepProgress = 20 + (((index + 1) * 75) / steps.size.coerceAtLeast(1))
                    runningTask = runningTask.copy(
                        planSteps = steps.toList(),
                        progressPercent = stepProgress.coerceAtMost(95)
                    )
                    updateTaskState(runningTask)
                    updateSessionMemory { mem ->
                        mem.copy(
                            previousSteps = (mem.previousSteps + "${step.title}: ${steps[index].status.label}").takeLast(12),
                            createdFiles = (mem.createdFiles + createdFiles).distinct().takeLast(12),
                            currentProgressPercent = stepProgress,
                            lastUpdatedAt = System.currentTimeMillis()
                        )
                    }
                }

                // 5. Finalize Result & Explanation
                val explanation = buildCompletionSummary(
                    taskId = taskId,
                    instruction = effectiveInstruction,
                    language = detectedLang,
                    steps = steps,
                    createdFiles = createdFiles,
                    anySampleAiUsed = anySampleAiUsed
                )
                val completedTask = runningTask.copy(
                    status = TaskStatus.COMPLETED,
                    progressPercent = 100,
                    completionTime = System.currentTimeMillis(),
                    finalResult = explanation,
                    generatedFiles = createdFiles.distinct()
                )
                updateTaskState(completedTask)
                updateSessionMemory { mem ->
                    mem.copy(
                        currentProgressPercent = 100,
                        createdFiles = (mem.createdFiles + createdFiles).distinct().takeLast(12),
                        lastUpdatedAt = System.currentTimeMillis()
                    )
                }
                appendChatMessage(
                    role = ChatRole.AGENT,
                    content = explanation,
                    taskId = taskId,
                    isSample = anySampleAiUsed,
                    attachedFiles = createdFiles.distinct()
                )
                onTaskCompletedSpeech?.invoke(explanation, detectedLang)
            } catch (ce: CancellationException) {
                val current = _activeTask.value ?: initialTask
                if (current.status != TaskStatus.CANCELLED) {
                    val cancelled = current.copy(
                        status = TaskStatus.CANCELLED,
                        completionTime = System.currentTimeMillis(),
                        errorMessage = "Task stopped by user."
                    )
                    _activeTask.value = cancelled
                    scope.launch(Dispatchers.IO) { taskDao.upsertTask(cancelled.toEntity()) }
                }
                throw ce
            } catch (e: Exception) {
                val current = _activeTask.value ?: initialTask
                val failed = current.copy(
                    status = TaskStatus.FAILED,
                    completionTime = System.currentTimeMillis(),
                    errorMessage = e.localizedMessage ?: "Unexpected execution error"
                )
                updateTaskState(failed)
                appendChatMessage(
                    role = ChatRole.SYSTEM,
                    content = "Task $taskId failed: ${failed.errorMessage}",
                    taskId = taskId,
                    isSample = false
                )
            }
        }
    }

    fun pauseActiveTask() {
        val current = _activeTask.value ?: return
        if (current.status == TaskStatus.RUNNING || current.status == TaskStatus.PLANNING) {
            isPausedFlow.value = true
            pauseDeferred = CompletableDeferred()
            val paused = current.copy(status = TaskStatus.PAUSED)
            _activeTask.value = paused
            scope.launch { taskDao.upsertTask(paused.toEntity()) }
        }
    }

    fun resumeActiveTask() {
        val current = _activeTask.value ?: return
        if (current.status == TaskStatus.PAUSED) {
            isPausedFlow.value = false
            pauseDeferred?.complete(Unit)
            pauseDeferred = null
            val resumed = current.copy(status = TaskStatus.RUNNING)
            _activeTask.value = resumed
            scope.launch { taskDao.upsertTask(resumed.toEntity()) }
        }
    }

    fun stopActiveTask() {
        val current = _activeTask.value ?: return
        if (!current.status.isTerminal) {
            resetInteractiveGates()
            activeJob?.cancel()
            val cancelled = current.copy(
                status = TaskStatus.CANCELLED,
                completionTime = System.currentTimeMillis(),
                errorMessage = "Stopped by user."
            )
            _activeTask.value = cancelled
            scope.launch {
                taskDao.upsertTask(cancelled.toEntity())
                appendChatMessage(
                    role = ChatRole.SYSTEM,
                    content = "Task ${current.id} stopped at ${current.progressPercent}%.",
                    taskId = current.id,
                    isSample = false
                )
            }
        }
    }

    fun resolveApproval(approved: Boolean) {
        _pendingApproval.value = null
        approvalDeferred?.complete(approved)
        approvalDeferred = null
    }

    fun submitClarification(answer: String) {
        _pendingClarificationQuestion.value = null
        clarificationDeferred?.complete(answer)
        clarificationDeferred = null
    }

    fun recordCorrection(correction: String) {
        if (correction.isBlank()) return
        scope.launch {
            updateSessionMemory { mem ->
                mem.copy(
                    userCorrections = (mem.userCorrections + correction.trim()).takeLast(10),
                    lastUpdatedAt = System.currentTimeMillis()
                )
            }
        }
    }

    private suspend fun awaitIfPaused(currentTask: AgentTask) {
        while (isPausedFlow.value) {
            val gate = pauseDeferred ?: CompletableDeferred<Unit>().also { pauseDeferred = it }
            updateTaskState((_activeTask.value ?: currentTask).copy(status = TaskStatus.PAUSED))
            gate.await()
            updateTaskState((_activeTask.value ?: currentTask).copy(status = TaskStatus.RUNNING))
        }
    }

    private suspend fun requestUserApproval(
        taskId: String,
        actionType: SensitiveActionType,
        details: String,
        targetResource: String
    ): Boolean {
        val current = _activeTask.value
        if (current != null) {
            updateTaskState(current.copy(status = TaskStatus.AWAITING_APPROVAL))
        }
        val approval = PendingApproval(
            id = UUID.randomUUID().toString().take(8),
            taskId = taskId,
            actionType = actionType,
            details = details,
            targetResource = targetResource
        )
        _pendingApproval.value = approval
        val deferred = CompletableDeferred<Boolean>()
        approvalDeferred = deferred
        val result = deferred.await()
        val after = _activeTask.value
        if (after != null && result) {
            updateTaskState(after.copy(status = TaskStatus.RUNNING))
        }
        return result
    }

    private fun resetInteractiveGates() {
        isPausedFlow.value = false
        pauseDeferred?.complete(Unit)
        pauseDeferred = null
        approvalDeferred?.cancel()
        approvalDeferred = null
        clarificationDeferred?.cancel()
        clarificationDeferred = null
        _pendingApproval.value = null
        _pendingClarificationQuestion.value = null
    }

    private suspend fun updateTaskState(task: AgentTask) {
        _activeTask.value = task
        taskDao.upsertTask(task.toEntity())
    }

    private suspend fun appendChatMessage(
        role: ChatRole,
        content: String,
        taskId: String?,
        isSample: Boolean,
        attachedFiles: List<String> = emptyList()
    ) {
        chatDao.insertMessage(
            ChatMessageEntity(
                id = UUID.randomUUID().toString(),
                roleName = role.name,
                content = content,
                timestamp = System.currentTimeMillis(),
                taskId = taskId,
                isSampleAiOutput = isSample,
                attachedFilesJson = com.example.sharu.data.local.SharuSerializer.encodeStringList(attachedFiles)
            )
        )
    }

    private suspend fun loadSessionMemory(): SessionMemoryState {
        return memoryDao.getMemory()?.toDomain() ?: SessionMemoryState()
    }

    private suspend fun updateSessionMemory(transform: (SessionMemoryState) -> SessionMemoryState) {
        val updated = transform(loadSessionMemory())
        memoryDao.upsertMemory(updated.toEntity())
    }

    private fun needsClarification(instruction: String): Boolean {
        val words = instruction.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size <= 1 && instruction.length < 12) return true
        val vague = setOf("help", "madad", "start", "run", "test", "do something", "kuch karo")
        return vague.contains(instruction.trim().lowercase())
    }

    private fun buildClarificationQuestion(instruction: String, language: AgentLanguage): String {
        return when (language) {
            AgentLanguage.URDU -> "آپ کی ہدایت \"$instruction\" مختصر ہے۔ براہ کرم وضاحت کریں کہ آپ کون سا کام کروانا چاہتے ہیں (مثلاً: فائل تجزیہ، ڈیٹا اسٹیٹسٹکس، پروجیکٹ پلان یا رپورٹ)؟"
            AgentLanguage.ROMAN_URDU -> "Aap ki hidayat \"$instruction\" mukhtasir hai. Barah-e-karam wazahat karein ke aap kya karwana chahte hain (maslan: data analysis, project plan, code review ya report)?"
            AgentLanguage.ENGLISH -> "Your instruction \"$instruction\" is brief. Could you clarify the specific goal or deliverable you want (e.g., analyze data, review workspace files, or build a project plan)?"
        }
    }

    private fun detectSensitiveAction(instruction: String): SensitiveActionType? {
        val lower = instruction.lowercase()
        return when {
            lower.contains("send email") || lower.contains("send message") || lower.contains("email bhejo") ->
                SensitiveActionType.SEND_MESSAGE_OR_EMAIL
            lower.contains("publish") || lower.contains("post online") ->
                SensitiveActionType.PUBLISH_CONTENT
            lower.contains("delete") || lower.contains("remove file") || lower.contains("حذف") ->
                SensitiveActionType.DELETE_IMPORTANT_FILE
            lower.contains("purchase") || lower.contains("buy") || lower.contains("payment") ->
                SensitiveActionType.MAKE_PURCHASE
            lower.contains("account setting") || lower.contains("password") ->
                SensitiveActionType.CHANGE_ACCOUNT_SETTINGS
            lower.contains("rm -rf") || lower.contains("drop table") || lower.contains("wipe") ->
                SensitiveActionType.DESTRUCTIVE_CODE
            else -> null
        }
    }

    private fun buildCompletionSummary(
        taskId: String,
        instruction: String,
        language: AgentLanguage,
        steps: List<TaskStep>,
        createdFiles: List<String>,
        anySampleAiUsed: Boolean
    ): String {
        val completedCount = steps.count { it.status == StepStatus.COMPLETED }
        val skippedCount = steps.count { it.status == StepStatus.SKIPPED }
        val failedCount = steps.count { it.status == StepStatus.FAILED }
        val filesLine = if (createdFiles.isEmpty()) "None" else createdFiles.joinToString(", ")
        val sampleBanner = if (anySampleAiUsed) {
            "\nNote: AI-generated sections used Sample Mode (enable Firebase AI Logic for live Gemini)."
        } else ""

        return when (language) {
            AgentLanguage.URDU -> """
                ٹاسک $taskId مکمل ہو گیا۔
                ہدایت: $instruction
                مراحل: $completedCount مکمل، $skippedCount غیر فعال/چھوڑے گئے، $failedCount ناکام۔
                تیار کردہ فائلز: $filesLine$sampleBanner
            """.trimIndent()
            AgentLanguage.ROMAN_URDU -> """
                Task $taskId mukammal ho gaya.
                Hidayat: $instruction
                Steps: $completedCount complete, $skippedCount skipped/unconfigured, $failedCount failed.
                Workspace Files: $filesLine$sampleBanner
            """.trimIndent()
            AgentLanguage.ENGLISH -> buildString {
                appendLine("Task $taskId finished ($completedCount/${steps.size} steps completed, $skippedCount skipped, $failedCount failed).")
                appendLine("Generated workspace files: $filesLine")
                steps.filter { it.output.isNotBlank() }.forEach { step ->
                    appendLine("• ${step.title}: ${step.output.take(180)}")
                }
                if (sampleBanner.isNotBlank()) append(sampleBanner)
            }.trim()
        }
    }
}
