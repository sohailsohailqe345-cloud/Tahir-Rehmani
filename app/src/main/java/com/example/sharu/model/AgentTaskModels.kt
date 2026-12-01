package com.example.sharu.model

enum class TaskStatus(val label: String, val urduLabel: String, val isTerminal: Boolean) {
    PENDING("Pending", "زیر التواء", false),
    PLANNING("Planning", "منصوبہ بندی", false),
    RUNNING("Running", "جاری ہے", false),
    PAUSED("Paused", "روکا گیا", false),
    AWAITING_APPROVAL("Awaiting Approval", "اجازت درکار", false),
    AWAITING_CLARIFICATION("Needs Clarification", "وضاحت درکار", false),
    COMPLETED("Completed", "مکمل", true),
    FAILED("Failed", "ناکام", true),
    CANCELLED("Cancelled", "منسوخ", true);

    companion object {
        fun fromName(raw: String): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class StepStatus(val label: String) {
    PENDING("Pending"),
    RUNNING("Running"),
    RETRYING("Retrying"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    SKIPPED("Skipped");

    companion object {
        fun fromName(raw: String): StepStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class TaskStep(
    val stepIndex: Int,
    val title: String,
    val description: String,
    val toolId: String,
    val status: StepStatus = StepStatus.PENDING,
    val output: String = "",
    val retryCount: Int = 0,
    val errorMessage: String? = null
)

data class AgentTask(
    val id: String,
    val instruction: String,
    val language: AgentLanguage,
    val planSteps: List<TaskStep>,
    val currentStepIndex: Int,
    val progressPercent: Int,
    val startTime: Long,
    val completionTime: Long?,
    val status: TaskStatus,
    val errorMessage: String?,
    val finalResult: String?,
    val generatedFiles: List<String> = emptyList()
)

enum class SensitiveActionType(
    val titleEn: String,
    val titleUr: String,
    val descriptionEn: String
) {
    SEND_MESSAGE_OR_EMAIL(
        "Send Message / Email",
        "پیغام یا ای میل بھیجیں",
        "Sending external messages or emails requires explicit confirmation."
    ),
    PUBLISH_CONTENT(
        "Publish Content",
        "مواد شائع کریں",
        "Publishing content externally requires your approval."
    ),
    DELETE_IMPORTANT_FILE(
        "Delete Important File",
        "اہم فائل حذف کریں",
        "Deleting or overwriting a protected workspace file requires confirmation."
    ),
    MAKE_PURCHASE(
        "Make Purchase / Transaction",
        "خریداری یا ادائیگی",
        "Financial or purchase actions are blocked without explicit permission."
    ),
    CHANGE_ACCOUNT_SETTINGS(
        "Change Account Settings",
        "اکاؤنٹ سیٹنگز تبدیل کریں",
        "Modifying account or security settings requires confirmation."
    ),
    EXTERNAL_ACTION(
        "External Network Action",
        "بیرونی نیٹ ورک ایکشن",
        "Calling an external endpoint or service requires your permission."
    ),
    DESTRUCTIVE_CODE(
        "Run Potentially Destructive Code",
        "حساس کوڈ یا تبدیلی",
        "Executing destructive file or code operations requires confirmation."
    )
}

data class PendingApproval(
    val id: String,
    val taskId: String,
    val actionType: SensitiveActionType,
    val details: String,
    val targetResource: String,
    val createdAt: Long = System.currentTimeMillis()
)
