package com.claudecode.x11

import android.content.Context

object GuiToolSpec {
    fun text(context: Context): String = context.assets.open("claude_x11/GUI_TOOL_SPEC.md").bufferedReader().use { it.readText() }
}
