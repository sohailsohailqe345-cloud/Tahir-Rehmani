package com.example.sharu.model

enum class ToolAvailability(val badgeEn: String, val badgeUr: String) {
    ACTIVE("Active", "فعال"),
    SAMPLE_MODE_FIREBASE_REQUIRED("Sample Mode (Firebase AI)", "سیمپل موڈ"),
    NOT_CONFIGURED("Tool not configured yet.", "ابھی سیٹ اپ نہیں")
}

enum class ToolCategory(val label: String) {
    WORKSPACE("Workspace & Files"),
    ENGINEERING("Code & App Dev"),
    INTELLIGENCE("Language & Content"),
    ANALYTICS("Data & Management"),
    MEDIA_AND_WEB("Web & Media")
}

data class AgentToolInfo(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val category: ToolCategory,
    val description: String,
    val availability: ToolAvailability,
    val statusMessage: String,
    val requiresConfirmation: Boolean,
    val isEnabled: Boolean,
    val usageCount: Int = 0
)

enum class AiConnectionStatus(val label: String, val urduLabel: String) {
    NOT_CONFIGURED("Not Configured", "کنفیگر نہیں"),
    SAMPLE_MODE("Sample Mode (No Firebase)", "سیمپل موڈ"),
    TESTING("Testing Connection...", "جانچ جاری ہے"),
    CONNECTED("Connected & Verified", "کنیکٹ اور تصدیق شدہ"),
    ERROR("Connection Error", "کنکشن خرابی");

    companion object {
        fun fromName(raw: String): AiConnectionStatus =
            entries.firstOrNull { it.name == raw } ?: SAMPLE_MODE
    }
}

data class AiProviderConfig(
    val providerId: String = "sharu_sample",
    val providerName: String = "Sharu Local / Sample AI Engine",
    val endpointUrl: String = "",
    val selectedModel: String = "gemini-3.8-flash (Firebase Required)",
    val connectionStatus: AiConnectionStatus = AiConnectionStatus.SAMPLE_MODE,
    val lastTestMessage: String = "Firebase setup was declined. AI features run in clearly labeled Sample Mode unless a compatible backend endpoint is configured and tested.",
    val lastTestedAt: Long? = null,
    val requestsUsed: Int = 0,
    val dailyLimit: Int = 50,
    val tokensEstimated: Int = 0
)

enum class ChatRole {
    USER,
    AGENT,
    SYSTEM,
    CLARIFICATION;

    companion object {
        fun fromName(raw: String): ChatRole =
            entries.firstOrNull { it.name == raw } ?: AGENT
    }
}

data class ChatMessage(
    val id: String,
    val role: ChatRole,
    val content: String,
    val timestamp: Long,
    val taskId: String? = null,
    val isSampleAiOutput: Boolean = false,
    val attachedFiles: List<String> = emptyList()
)

data class SessionMemoryState(
    val currentInstruction: String = "",
    val previousSteps: List<String> = emptyList(),
    val createdFiles: List<String> = emptyList(),
    val userCorrections: List<String> = emptyList(),
    val currentProgressPercent: Int = 0,
    val lastUpdatedAt: Long = System.currentTimeMillis()
)

data class WorkspaceFile(
    val id: String,
    val name: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val contentPreview: String,
    val createdByTaskId: String?,
    val isProtected: Boolean,
    val updatedAt: Long
)
