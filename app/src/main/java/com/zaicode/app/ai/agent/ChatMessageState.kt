package com.zaicode.app.ai

import com.zaicode.app.data.ChatMessage
import org.json.JSONObject

internal const val LOCAL_REQUEST_ERROR_KEY = "_claude_local_request_error"

internal fun ChatMessage.isLocalRequestErrorMessage(): Boolean {
    if (role != "assistant") return false
    val raw = rawJson?.takeIf { it.isNotBlank() }?.let { runCatching { JSONObject(it) }.getOrNull() }
    if (raw?.optBoolean(LOCAL_REQUEST_ERROR_KEY, false) == true) return true
    if (!rawJson.isNullOrBlank()) return false
    val normalized = content.trimStart()
    return normalized.startsWith("Request interrupted") ||
        normalized.startsWith("请求中断：") ||
        normalized.startsWith("請求中斷：")
}

internal fun ChatMessage.isEmptyAssistantPlaceholder(): Boolean {
    return role == "assistant" && content.isBlank() && thinking.isBlank() && rawJson.isNullOrBlank()
}

fun ChatMessage.toRecord(): ChatRecord = ChatRecord(
    id = id,
    role = role,
    content = if (role == "assistant") cleanGeneratedText(content) else content,
    thinking = if (role == "assistant") cleanGeneratedText(thinking) else thinking,
    profileId = profileId,
    model = model,
    createdAt = createdAt,
    tokensPerSecond = tokensPerSecond,
    deepSeekCacheHitRate = deepSeekCacheHitRate,
    toolCallId = toolCallId,
    rawJson = rawJson,
)



internal val DEVICE_WORKSPACE_TOOLS = setOf(
    "list_directory", "read_file", "read_file_lines", "write_file", "edit_file", "append_file",
    "create_folder", "delete_file_or_folder", "rename_move", "search_files", "get_file_info",
    "global_list_directory", "global_read_file", "global_read_file_lines", "global_write_file", "global_edit_file",
    "global_append_file", "global_create_folder", "global_delete_file_or_folder", "global_rename_move", "global_search_files",
    "web_search", "read_web_page", "mark_web_sources", "create_chart", "get_circuit_symbols", "get_current_time", "get_current_location",
    "get_device_hardware_info", "list_installed_apps", "set_todo_list", "update_todo_item", "list_skill_files", "read_skill_file"
)
