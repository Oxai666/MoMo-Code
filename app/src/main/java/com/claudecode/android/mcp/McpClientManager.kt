package com.claudecode.android.mcp

import android.content.Context
import com.claudecode.android.data.AppSettings
import com.claudecode.android.data.McpServerConfig
import com.claudecode.android.data.McpToolDefinition
import org.json.JSONObject

data class McpCallResult(val serverName: String, val toolName: String, val content: String)

class McpClientManager(context: Context, private val settings: AppSettings) {
    private val client = McpHttpClient()

    suspend fun testAndRefreshTools(server: McpServerConfig): Result<List<McpToolDefinition>> = runCatching {
        client.listTools(server).also { tools ->
            val current = settings.mcpServers().firstOrNull { it.id == server.id }
            require(current != null && current.copy(tools = emptyList(), enabled = true) == server.copy(tools = emptyList(), enabled = true)) {
                "MCP configuration changed while fetching tools. Fetch again using the saved configuration."
            }
            settings.updateMcpServerTools(server.id, tools)
        }
    }

    suspend fun callTool(server: McpServerConfig, tool: McpToolDefinition, arguments: JSONObject): McpCallResult =
        McpCallResult(server.name, tool.name, client.callTool(server, tool, arguments).toString())

    fun invalidate(serverId: String) { client.invalidate(serverId) }
}
