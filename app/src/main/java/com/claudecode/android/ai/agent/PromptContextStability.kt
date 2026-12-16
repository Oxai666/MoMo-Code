package com.claudecode.android.ai

import com.claudecode.android.data.ChatMessage
import org.json.JSONArray
import org.json.JSONObject

internal const val RUNTIME_CONTEXT_ROLE = "runtime_context"

internal fun buildRuntimeContextSnapshot(
    memoryPrompt: String,
    activeSkillsPrompt: String,
    subAgentAssignment: String?,
): String {
    val payload = JSONObject()
    if (memoryPrompt.isNotBlank()) payload.put("memory", "CLAUDE_USER_MEMORY_V1\n$memoryPrompt")
    if (activeSkillsPrompt.isNotBlank() && !activeSkillsPrompt.contains("enabled_skills=[]")) {
        payload.put("active_skills", "CLAUDE_ACTIVE_SKILLS_V1\n$activeSkillsPrompt")
    }
    if (!subAgentAssignment.isNullOrBlank()) payload.put("sub_agent_assignment", subAgentAssignment)
    if (payload.length() == 0) return ""
    return "CLAUDE_RUNTIME_CONTEXT_SNAPSHOT_V1\n" + canonicalPromptJson(payload)
}

internal fun shouldAppendRuntimeContext(
    messages: List<ChatMessage>,
    compressedThroughMessageId: Long,
    snapshot: String,
): Boolean {
    val retained = messages.asReversed().firstOrNull {
        it.id > compressedThroughMessageId && it.role == RUNTIME_CONTEXT_ROLE
    }
    return retained?.content != snapshot
}

internal fun canonicalToolDefinitions(definitions: JSONArray): JSONArray {
    val sorted = buildList {
        for (index in 0 until definitions.length()) {
            definitions.optJSONObject(index)?.let(::add)
        }
    }.sortedWith(
        compareBy<JSONObject> { it.optJSONObject("function")?.optString("name").orEmpty() }
            .thenBy { canonicalPromptJson(it) },
    )
    return JSONArray().also { output -> sorted.forEach(output::put) }
}

internal fun canonicalPromptJson(value: Any?): String {
    return when (value) {
        null, JSONObject.NULL -> "null"
        is JSONObject -> value.keys().asSequence().sorted().joinToString(prefix = "{", postfix = "}") { key ->
            "${JSONObject.quote(key)}:${canonicalPromptJson(value.opt(key))}"
        }
        is JSONArray -> (0 until value.length()).joinToString(prefix = "[", postfix = "]") { index ->
            canonicalPromptJson(value.opt(index))
        }
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        else -> JSONObject.quote(value.toString())
    }
}
