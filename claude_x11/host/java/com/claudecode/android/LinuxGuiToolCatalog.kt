package com.claudecode.android

internal fun x11AgentToolCatalog(): List<AgentToolInfo> = listOf(AgentToolInfo(
    "linux_gui", uiText(com.claudecode.x11.R.string.x11_title),
    uiText(com.claudecode.x11.R.string.x11_tool_description),
))
