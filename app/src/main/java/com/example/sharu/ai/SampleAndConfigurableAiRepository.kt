package com.example.sharu.ai

import com.example.sharu.data.local.AgentSettingsDao
import com.example.sharu.data.local.AgentSettingsEntity
import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AiConnectionStatus
import com.example.sharu.model.AiProviderConfig
import com.example.sharu.model.SessionMemoryState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class SampleAndConfigurableAiRepository(
    private val settingsDao: AgentSettingsDao
) : AiRepository {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val _providerConfig = MutableStateFlow(AiProviderConfig())
    override val providerConfig: StateFlow<AiProviderConfig> = _providerConfig.asStateFlow()

    suspend fun loadFromSettings() {
        val saved = settingsDao.getSettings()
        if (saved != null) {
            _providerConfig.value = AiProviderConfig(
                providerId = saved.providerId,
                providerName = saved.providerName,
                endpointUrl = saved.endpointUrl,
                selectedModel = saved.selectedModel,
                connectionStatus = AiConnectionStatus.fromName(saved.connectionStatusName),
                lastTestMessage = saved.lastTestMessage,
                lastTestedAt = saved.lastTestedAt,
                requestsUsed = saved.requestsUsed,
                dailyLimit = saved.dailyLimit,
                tokensEstimated = saved.tokensEstimated
            )
        }
    }

    override suspend fun updateProviderDraft(
        providerId: String,
        providerName: String,
        endpointUrl: String,
        selectedModel: String,
        dailyLimit: Int
    ) {
        val current = _providerConfig.value
        val newStatus = if (endpointUrl.isBlank()) {
            AiConnectionStatus.SAMPLE_MODE
        } else {
            AiConnectionStatus.NOT_CONFIGURED
        }
        val updated = current.copy(
            providerId = providerId,
            providerName = providerName,
            endpointUrl = endpointUrl.trim(),
            selectedModel = selectedModel,
            dailyLimit = dailyLimit.coerceIn(5, 5000),
            connectionStatus = newStatus,
            lastTestMessage = if (endpointUrl.isBlank()) {
                "Firebase AI Logic was declined. Cloud AI calls return labeled Sample Mode responses."
            } else {
                "Endpoint updated. Tap 'Test Connection' to verify backend reachability."
            }
        )
        _providerConfig.value = updated
        persistProviderConfig(updated)
    }

    override suspend fun testConnection(endpointUrl: String, model: String): Result<String> =
        withContext(Dispatchers.IO) {
            val trimmed = endpointUrl.trim()
            if (trimmed.isBlank()) {
                val msg = "No backend URL configured. Cloud Gemini requires Firebase AI Logic; currently operating in Sample Mode."
                updateStatus(AiConnectionStatus.SAMPLE_MODE, msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }
            if (!trimmed.startsWith("https://")) {
                val msg = "Invalid endpoint URL. Only secure HTTPS backend proxy URLs are permitted."
                updateStatus(AiConnectionStatus.ERROR, msg)
                return@withContext Result.failure(IllegalArgumentException(msg))
            }

            updateStatus(AiConnectionStatus.TESTING, "Probing $trimmed ...")
            try {
                val request = Request.Builder()
                    .url(trimmed)
                    .get()
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val code = response.code
                    if (response.isSuccessful) {
                        val msg = "Verified HTTP $code from backend endpoint ($model)."
                        updateStatus(AiConnectionStatus.CONNECTED, msg)
                        Result.success(msg)
                    } else {
                        val msg = "Backend responded with HTTP $code. Cloud inference remains in Sample Mode."
                        updateStatus(AiConnectionStatus.ERROR, msg)
                        Result.failure(IllegalStateException(msg))
                    }
                }
            } catch (e: Exception) {
                val msg = "Connection failed: ${e.localizedMessage ?: "Network unreachable"}"
                updateStatus(AiConnectionStatus.ERROR, msg)
                Result.failure(e)
            }
        }

    override suspend fun generateTaskPlan(
        instruction: String,
        language: AgentLanguage,
        memory: SessionMemoryState
    ): List<PlannedStepBlueprint> {
        delay(220)
        val lower = instruction.lowercase()
        val steps = mutableListOf<PlannedStepBlueprint>()

        if (lower.contains("analyze") || lower.contains("data") || lower.contains("csv") || lower.contains("numbers") || lower.contains("تجزیہ")) {
            steps += PlannedStepBlueprint(
                title = when (language) {
                    AgentLanguage.URDU -> "ڈیٹا اور میٹرکس کا تجزیہ"
                    AgentLanguage.ROMAN_URDU -> "Data aur metrics ka tajziya"
                    AgentLanguage.ENGLISH -> "Analyze input data & statistics"
                },
                description = "Run DataAnalysisTool on provided values or workspace datasets",
                toolId = "data_analysis"
            )
        }

        if (lower.contains("file") || lower.contains("read") || lower.contains("فائل") || lower.contains("workspace")) {
            steps += PlannedStepBlueprint(
                title = when (language) {
                    AgentLanguage.URDU -> "ورک اسپیس فائلز کا مطالعہ"
                    AgentLanguage.ROMAN_URDU -> "Workspace files check karna"
                    AgentLanguage.ENGLISH -> "Inspect & analyze workspace files"
                },
                description = "Scan workspace documents and extract key structure",
                toolId = "file_analysis"
            )
        }

        if (lower.contains("app dev") || lower.contains("android") || lower.contains("architecture") || lower.contains("ایپ")) {
            steps += PlannedStepBlueprint(
                title = "App Development Architecture Guidance (Sample Mode)",
                description = "Provide Jetpack Compose & MVVM recommendations",
                toolId = "app_dev_assistant"
            )
        }

        if (lower.contains("code") || lower.contains("kotlin") || lower.contains("compose") || lower.contains("کوڈ")) {
            val isReview = lower.contains("review") || lower.contains("audit") || lower.contains("bug") || lower.contains("check")
            steps += PlannedStepBlueprint(
                title = if (isReview) "Static Code Review & Safety Audit" else "Generate Code Blueprint (Sample Mode)",
                description = if (isReview) "Scan code for security/quality issues" else "Draft structured Kotlin/Compose module",
                toolId = if (isReview) "code_review" else "code_generation"
            )
        }

        if (lower.contains("translat") || lower.contains("urdu") || lower.contains("ترجمہ") || lower.contains("tarjuma")) {
            steps += PlannedStepBlueprint(
                title = when (language) {
                    AgentLanguage.URDU -> "اردو اور انگریزی ترجمہ"
                    AgentLanguage.ROMAN_URDU -> "Urdu / English tarjuma"
                    AgentLanguage.ENGLISH -> "Bilingual Translation (Sample Mode)"
                },
                description = "Translate instruction content across Urdu, Roman Urdu, and English",
                toolId = "translation"
            )
        }

        if (lower.contains("summar") || lower.contains("khulasa") || lower.contains("خلاصہ")) {
            steps += PlannedStepBlueprint(
                title = "Extractive & Structured Summarization",
                description = "Summarize key points concisely",
                toolId = "summarization"
            )
        }

        if (lower.contains("story") || lower.contains("کہانی") || lower.contains("kahani")) {
            steps += PlannedStepBlueprint(
                title = "Story Generation (Sample Mode)",
                description = "Compose structured narrative draft",
                toolId = "story_generation"
            )
        }

        if (lower.contains("web") || lower.contains("search") || lower.contains("research") || lower.contains("تلاش")) {
            steps += PlannedStepBlueprint(
                title = "Web Research Check",
                description = "Verify web research tool availability",
                toolId = "web_research"
            )
        }

        if (lower.contains("image") || lower.contains("picture") || lower.contains("تصویر")) {
            steps += PlannedStepBlueprint(
                title = "Image Generation Check",
                description = "Verify image generation provider availability",
                toolId = "image_generation"
            )
        }

        if (lower.contains("video") || lower.contains("ویڈیو")) {
            steps += PlannedStepBlueprint(
                title = "Video Generation Check",
                description = "Verify video generation provider availability",
                toolId = "video_generation"
            )
        }

        if (steps.isEmpty() || lower.contains("plan") || lower.contains("project") || lower.contains("roadmap")) {
            steps += PlannedStepBlueprint(
                title = when (language) {
                    AgentLanguage.URDU -> "پروجیکٹ پلان اور مراحل کی ترتیب"
                    AgentLanguage.ROMAN_URDU -> "Project plan aur steps tayyar karna"
                    AgentLanguage.ENGLISH -> "Build structured project execution plan"
                },
                description = "Break instruction into actionable milestones",
                toolId = "project_management"
            )
        }

        // Always conclude by packaging a downloadable workspace report
        steps += PlannedStepBlueprint(
            title = when (language) {
                AgentLanguage.URDU -> "رپورٹ اور فائل ورک اسپیس میں محفوظ کریں"
                AgentLanguage.ROMAN_URDU -> "Report aur results workspace mein save karna"
                AgentLanguage.ENGLISH -> "Create downloadable workspace report"
            },
            description = "Compile task outputs into a Markdown report in workspace",
            toolId = "document_creation"
        )

        return steps
    }

    override suspend fun executeAiAssistedStep(
        toolId: String,
        instruction: String,
        language: AgentLanguage,
        contextSummary: String
    ): AiGenerationResult {
        delay(300)
        recordUsage(estimatedTokens = 180)
        val notice = "Sample Mode: Cloud Gemini AI features require Firebase AI Logic."

        val body = when (toolId) {
            "code_generation" -> """
                [Sample Mode Output — Connect Firebase AI Logic for live Gemini code generation]
                
                // Suggested Kotlin Compose Architecture for: ${instruction.take(80)}
                data class FeatureUiState(
                    val isLoading: Boolean = false,
                    val items: List<String> = emptyList(),
                    val error: String? = null
                )
                
                // Note: Enable Firebase AI Logic in AI Studio to generate full custom implementations dynamically.
            """.trimIndent()

            "story_generation" -> when (language) {
                AgentLanguage.URDU -> """
                    [سیمپل موڈ — لائیو Gemini AI کے لیے Firebase فعال کریں]
                    
                    عنوان: سنہری خوابوں کا سفر
                    لاہور کی پُرسکون رات میں، ایک نوجوان ڈویلپر نے اپنے چھوٹے سے کمرے میں بیٹھ کر "شارو اے آئی" کا پہلا ماڈل تیار کیا۔ محنت اور لگن نے اس کے خواب کو حقیقت میں بدل دیا۔
                """.trimIndent()
                AgentLanguage.ROMAN_URDU -> """
                    [Sample Mode — Live Gemini AI ke liye Firebase enable karein]
                    
                    Kahani ka Khaka: "${instruction.take(60)}"
                    Raat ke sannate mein ek developer ne apni mehnat se aik naya AI nizam tayyar kiya jo Urdu aur English dono samajhta tha.
                """.trimIndent()
                AgentLanguage.ENGLISH -> """
                    [Sample Mode Output — Connect Firebase AI Logic for live creative generation]
                    
                    Title: The Obsidian & Gold Horizon
                    Prompt focus: ${instruction.take(80)}
                    In a quiet studio illuminated only by amber monitors, the autonomous agent compiled its final blueprint—turning complexity into clarity one verified step at a time.
                """.trimIndent()
            }

            "translation" -> """
                [Sample Mode Translation Output — Connect Firebase AI Logic for full neural translation]
                
                Source Input: ${instruction.take(140)}
                • English: Task understood and prepared for execution in Sharu AI Studio.
                • اردو: آپ کی ہدایت سمجھ لی گئی ہے اور شارو اے آئی اسٹوڈیو میں عملدرآمد کے لیے تیار ہے۔
                • Roman Urdu: Aap ki hidayat samajh li gayi hai aur Sharu AI Studio mein tayyar hai.
            """.trimIndent()

            "app_dev_assistant" -> """
                [Sample Mode App Dev Guidance — Connect Firebase AI Logic for live architecture synthesis]
                
                Recommended Android Stack for "${instruction.take(70)}":
                1. UI: Jetpack Compose Material 3 + adaptive NavigationRail/NavigationBar.
                2. State: ViewModel + StateFlow + collectAsStateWithLifecycle().
                3. Persistence: Room (local) or Firebase Firestore (cloud sync when enabled).
                4. Security: Store keys in AI Studio Secrets / BuildConfig, never hardcode.
            """.trimIndent()

            else -> """
                [Sample Mode AI Response — Firebase AI Logic not enabled]
                Processed instruction: ${instruction.take(120)}
                Context summary: ${contextSummary.take(160)}
            """.trimIndent()
        }

        return AiGenerationResult(
            text = body,
            isSampleResponse = true,
            notice = notice,
            estimatedTokens = 180
        )
    }

    override suspend fun generateChatResponse(
        message: String,
        language: AgentLanguage,
        memory: SessionMemoryState
    ): AiGenerationResult {
        delay(180)
        recordUsage(estimatedTokens = 95)
        val notice = "Sample Mode: Cloud Gemini AI features require Firebase AI Logic."
        val memoryContext = if (memory.currentInstruction.isNotBlank()) {
            "Active context: \"${memory.currentInstruction.take(50)}\" (${memory.currentProgressPercent}%)"
        } else {
            "Session memory ready."
        }

        val reply = when (language) {
            AgentLanguage.URDU -> """
                [سیمپل موڈ — لائیو Gemini AI کے لیے Firebase درکار ہے]
                
                آپ کا پیغام موصول ہوا: "$message"
                میری سیشن میموری: $memoryContext
                
                آپ "Start Task" دبا کر ملٹی اسٹیپ ٹاسک چلا سکتے ہیں جس میں مقامی فائل تجزیہ، ڈیٹا اسٹیٹسٹکس اور رپورٹ جنریشن حقیقی طور پر کام کرتے ہیں۔
            """.trimIndent()

            AgentLanguage.ROMAN_URDU -> """
                [Sample Mode — Cloud Gemini AI ke liye Firebase enable karna zaroori hai]
                
                Aap ka paigham mil gaya: "$message"
                Session Memory: $memoryContext
                
                Aap "Start Task" dabaa kar step-by-step task chala sakte hain. Local file analysis, data analysis, code audit aur workspace reports bilkul real kaam karte hain!
            """.trimIndent()

            AgentLanguage.ENGLISH -> """
                [Sample Mode — Cloud Gemini AI features require Firebase]
                
                Received: "$message"
                Session context: $memoryContext
                
                Use "Start Task" to run the multi-step execution engine. Local tools (File Analysis, Document Creation, Data Analysis, Static Code Review, Project Management, and Voice) are fully active.
            """.trimIndent()
        }

        return AiGenerationResult(
            text = reply,
            isSampleResponse = true,
            notice = notice,
            estimatedTokens = 95
        )
    }

    private suspend fun updateStatus(status: AiConnectionStatus, message: String) {
        val updated = _providerConfig.value.copy(
            connectionStatus = status,
            lastTestMessage = message,
            lastTestedAt = System.currentTimeMillis()
        )
        _providerConfig.value = updated
        persistProviderConfig(updated)
    }

    private suspend fun recordUsage(estimatedTokens: Int) {
        val current = _providerConfig.value
        val updated = current.copy(
            requestsUsed = current.requestsUsed + 1,
            tokensEstimated = current.tokensEstimated + estimatedTokens
        )
        _providerConfig.value = updated
        persistProviderConfig(updated)
    }

    private suspend fun persistProviderConfig(config: AiProviderConfig) {
        val existing = settingsDao.getSettings()
        val entity = (existing ?: AgentSettingsEntity(
            id = 1,
            preferredLanguage = AgentLanguage.ENGLISH.name,
            voiceConversationMode = false,
            autoSpeakResponses = false,
            requireApprovalForSensitiveActions = true,
            providerId = config.providerId,
            providerName = config.providerName,
            endpointUrl = config.endpointUrl,
            selectedModel = config.selectedModel,
            connectionStatusName = config.connectionStatus.name,
            lastTestMessage = config.lastTestMessage,
            lastTestedAt = config.lastTestedAt,
            requestsUsed = config.requestsUsed,
            dailyLimit = config.dailyLimit,
            tokensEstimated = config.tokensEstimated
        )).copy(
            providerId = config.providerId,
            providerName = config.providerName,
            endpointUrl = config.endpointUrl,
            selectedModel = config.selectedModel,
            connectionStatusName = config.connectionStatus.name,
            lastTestMessage = config.lastTestMessage,
            lastTestedAt = config.lastTestedAt,
            requestsUsed = config.requestsUsed,
            dailyLimit = config.dailyLimit,
            tokensEstimated = config.tokensEstimated
        )
        settingsDao.upsertSettings(entity)
    }
}
