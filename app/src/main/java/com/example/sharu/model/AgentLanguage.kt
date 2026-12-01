package com.example.sharu.model

enum class AgentLanguage(
    val displayName: String,
    val urduLabel: String,
    val bcp47Tag: String
) {
    ENGLISH("English", "انگریزی", "en-US"),
    URDU("Urdu (اردو)", "اردو", "ur-PK"),
    ROMAN_URDU("Roman Urdu", "رومن اردو", "en-US");

    companion object {
        fun fromName(raw: String): AgentLanguage =
            entries.firstOrNull { it.name == raw } ?: ENGLISH

        fun detectFromText(text: String, preferred: AgentLanguage): AgentLanguage {
            val hasArabicUrduChars = text.any { it in '\u0600'..'\u06FF' }
            if (hasArabicUrduChars) return URDU
            val lower = text.lowercase()
            val romanUrduHints = listOf(
                "karo", "karen", "karna", "banao", "likho", "samjhao", "mujhe",
                "mera", "meri", "aap", "kya", "hai", "hain", "aur", "liye",
                "tarjuma", "khulasa", "file", "bnado", "check karo", "shuru",
                "band", "madad", "urdu mein", "roman urdu"
            )
            if (romanUrduHints.any { hint -> lower.contains(hint) }) {
                return ROMAN_URDU
            }
            return preferred
        }
    }
}
