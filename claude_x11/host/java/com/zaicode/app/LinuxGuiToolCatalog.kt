package com.zaicode.app

internal fun x11AgentToolCatalog(): List<AgentToolInfo> = listOf(AgentToolInfo(
    "linux_gui", uiText(com.zaicode.x11.R.string.x11_title),
    uiText(com.zaicode.x11.R.string.x11_tool_description),
))
