package com.example.sharu.data.local

import com.example.sharu.model.AgentLanguage
import com.example.sharu.model.AgentTask
import com.example.sharu.model.SessionMemoryState
import com.example.sharu.model.StepStatus
import com.example.sharu.model.TaskStatus
import com.example.sharu.model.TaskStep

object SharuSerializer {

    fun encodeSteps(steps: List<TaskStep>): String {
        val sb = StringBuilder("[")
        steps.forEachIndexed { idx, step ->
            if (idx > 0) sb.append(',')
            sb.append('{')
            sb.append("\"stepIndex\":").append(step.stepIndex).append(',')
            sb.append("\"title\":\"").append(escapeJson(step.title)).append("\",")
            sb.append("\"description\":\"").append(escapeJson(step.description)).append("\",")
            sb.append("\"toolId\":\"").append(escapeJson(step.toolId)).append("\",")
            sb.append("\"status\":\"").append(escapeJson(step.status.name)).append("\",")
            sb.append("\"output\":\"").append(escapeJson(step.output)).append("\",")
            sb.append("\"retryCount\":").append(step.retryCount)
            if (step.errorMessage != null) {
                sb.append(",\"errorMessage\":\"").append(escapeJson(step.errorMessage)).append("\"")
            }
            sb.append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeSteps(json: String): List<TaskStep> {
        if (json.isBlank()) return emptyList()
        return try {
            val parsed = MiniJsonParser(json).parseValue() as? List<*> ?: return emptyList()
            parsed.mapIndexedNotNull { idx, item ->
                val obj = item as? Map<*, *> ?: return@mapIndexedNotNull null
                TaskStep(
                    stepIndex = (obj["stepIndex"] as? Number)?.toInt() ?: idx,
                    title = (obj["title"] as? String) ?: "Step ${idx + 1}",
                    description = (obj["description"] as? String) ?: "",
                    toolId = (obj["toolId"] as? String) ?: "project_management",
                    status = StepStatus.fromName((obj["status"] as? String) ?: "PENDING"),
                    output = (obj["output"] as? String) ?: "",
                    retryCount = (obj["retryCount"] as? Number)?.toInt() ?: 0,
                    errorMessage = obj["errorMessage"] as? String
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeStringList(items: List<String>): String {
        val sb = StringBuilder("[")
        items.forEachIndexed { idx, item ->
            if (idx > 0) sb.append(',')
            sb.append('"').append(escapeJson(item)).append('"')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return try {
            val parsed = MiniJsonParser(json).parseValue() as? List<*> ?: return emptyList()
            parsed.mapNotNull { it as? String }.filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun AgentTaskEntity.toDomain(): AgentTask = AgentTask(
        id = id,
        instruction = instruction,
        language = AgentLanguage.fromName(languageName),
        planSteps = decodeSteps(planStepsJson),
        currentStepIndex = currentStepIndex,
        progressPercent = progressPercent,
        startTime = startTime,
        completionTime = completionTime,
        status = TaskStatus.fromName(statusName),
        errorMessage = errorMessage,
        finalResult = finalResult,
        generatedFiles = decodeStringList(generatedFilesJson)
    )

    fun AgentTask.toEntity(): AgentTaskEntity = AgentTaskEntity(
        id = id,
        instruction = instruction,
        languageName = language.name,
        planStepsJson = encodeSteps(planSteps),
        currentStepIndex = currentStepIndex,
        progressPercent = progressPercent,
        startTime = startTime,
        completionTime = completionTime,
        statusName = status.name,
        errorMessage = errorMessage,
        finalResult = finalResult,
        generatedFilesJson = encodeStringList(generatedFiles)
    )

    fun SessionMemoryEntity.toDomain(): SessionMemoryState = SessionMemoryState(
        currentInstruction = currentInstruction,
        previousSteps = decodeStringList(previousStepsJson),
        createdFiles = decodeStringList(createdFilesJson),
        userCorrections = decodeStringList(userCorrectionsJson),
        currentProgressPercent = currentProgressPercent,
        lastUpdatedAt = lastUpdatedAt
    )

    fun SessionMemoryState.toEntity(): SessionMemoryEntity = SessionMemoryEntity(
        id = 1,
        currentInstruction = currentInstruction,
        previousStepsJson = encodeStringList(previousSteps),
        createdFilesJson = encodeStringList(createdFiles),
        userCorrectionsJson = encodeStringList(userCorrections),
        currentProgressPercent = currentProgressPercent,
        lastUpdatedAt = lastUpdatedAt
    )

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u%04x".format(ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '${src[pos]}' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            pos++ // '{'
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                require(pos < src.length && src[pos] == ':') { "Expected ':' at $pos" }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                } else {
                    throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // '['
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                } else {
                    throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
            return list
        }

        private fun parseString(): String {
            require(pos < src.length && src[pos] == '"') { "Expected '\"' at $pos" }
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(pos < src.length) { "Unterminated escape" }
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                require(pos + 4 <= src.length) { "Bad unicode escape" }
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "0123456789.-+eE") {
                pos++
            }
            val token = src.substring(start, pos)
            return if (token.contains('.') || token.contains('e') || token.contains('E')) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }

        private fun expectLiteral(lit: String) {
            require(src.startsWith(lit, pos)) { "Expected $lit at $pos" }
            pos += lit.length
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }
    }
}
