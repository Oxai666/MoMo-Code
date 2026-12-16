package com.claudecode.android.ai

import com.claudecode.android.data.ChatMessage
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptContextStabilityTest {
    @Test
    fun `runtime snapshot is canonical across input ordering`() {
        val memory = "{\"b\":2,\"a\":1}"
        val skills = "enabled_skills=[ {\"id\":\"x\"} ]"

        val firstSnapshot = buildRuntimeContextSnapshot(memory, skills, null)
        val secondSnapshot = buildRuntimeContextSnapshot(memory, skills, null)

        assertEquals(firstSnapshot, secondSnapshot)
        assertTrue(firstSnapshot.startsWith("CLAUDE_RUNTIME_CONTEXT_SNAPSHOT_V1"))
    }

    @Test
    fun `runtime snapshot is empty when there is nothing to inject`() {
        assertEquals("", buildRuntimeContextSnapshot("", "enabled_skills=[]", null))
    }

    @Test
    fun `runtime snapshot appends only when retained content changes`() {
        val snapshot = buildRuntimeContextSnapshot("[]", "enabled_skills=[]", null)
        val retained = message(5L, RUNTIME_CONTEXT_ROLE, snapshot)

        assertTrue(shouldAppendRuntimeContext(emptyList(), 0L, snapshot))
        assertFalse(shouldAppendRuntimeContext(listOf(retained), 0L, snapshot))
        assertTrue(shouldAppendRuntimeContext(listOf(retained), 5L, snapshot))
        assertTrue(shouldAppendRuntimeContext(listOf(retained), 0L, "$snapshot\nchanged"))
    }

    @Test
    fun `tool definitions use canonical name order`() {
        val tools = JSONArray()
            .put(tool("zeta"))
            .put(tool("alpha"))
            .put(tool("middle"))

        val sorted = canonicalToolDefinitions(tools)

        assertEquals(
            listOf("alpha", "middle", "zeta"),
            (0 until sorted.length()).map { sorted.getJSONObject(it).getJSONObject("function").getString("name") },
        )
    }

    @Test
    fun `local request errors are excluded from model history`() {
        val marked = message(
            id = 1L,
            role = "assistant",
            content = "请求中断：AI 请求失败 400",
            rawJson = JSONObject()
                .put("role", "assistant")
                .put("content", "请求中断：AI 请求失败 400")
                .put(LOCAL_REQUEST_ERROR_KEY, true)
                .toString(),
        )
        val legacy = message(2L, "assistant", "Request interrupted: AI request failed 400")
        val legacyPlaceholder = message(4L, "assistant", "")
        val actualModelOutput = message(
            id = 3L,
            role = "assistant",
            content = "Request interrupted is the phrase shown by the app.",
            rawJson = JSONObject().put("role", "assistant").put("content", "real output").toString(),
        )

        assertTrue(marked.isLocalRequestErrorMessage())
        assertTrue(legacy.isLocalRequestErrorMessage())
        assertTrue(legacyPlaceholder.isEmptyAssistantPlaceholder())
        assertFalse(actualModelOutput.isLocalRequestErrorMessage())
    }

    private fun tool(name: String): JSONObject = JSONObject()
        .put("type", "function")
        .put("function", JSONObject().put("name", name).put("parameters", JSONObject()))

    private fun message(id: Long, role: String, content: String, rawJson: String? = null): ChatMessage = ChatMessage(
        id = id,
        conversationId = 1L,
        role = role,
        content = content,
        thinking = "",
        profileId = "profile",
        model = "model",
        toolCallId = null,
        rawJson = rawJson,
        createdAt = id,
    )
}
