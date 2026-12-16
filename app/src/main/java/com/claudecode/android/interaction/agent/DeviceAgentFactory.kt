package com.claudecode.android.interaction.agent

import android.content.Context
import com.claudecode.android.localizedContext
import com.claudecode.android.ai.OpenAiAgent
import com.claudecode.android.ai.WebViewWebAgent
import com.claudecode.android.data.AppSettings
import com.claudecode.android.data.AuditLogStore
import com.claudecode.android.data.BackupManager
import com.claudecode.android.data.ConversationStore
import com.claudecode.android.filetransfer.FileTransferClient
import com.claudecode.android.mcp.McpClientManager
import com.claudecode.android.server.MiniServerManager
import com.claudecode.android.ssh.SshExecutor
import com.claudecode.android.system.SystemCommandExecutor
import com.claudecode.android.tasks.DownloadTaskManager
import com.claudecode.android.tasks.ScheduledTaskManager
import com.claudecode.android.termux.TermuxExecutor
import com.claudecode.android.webdav.WebDavClient
import com.claudecode.android.workspace.GlobalFileManager
import com.claudecode.android.workspace.NativeFileManager
import com.claudecode.android.workspace.WorkspaceManager

/** Owns application-context dependencies; no reference to MainActivity or ChatController. */
internal object DeviceAgentFactory {
    fun create(context: Context, settings: AppSettings, store: ConversationStore, workspaceUri: String? = settings.workspaceUri): OpenAiAgent {
        val app = context.applicationContext
        com.claudecode.android.AppStrings.initialize(app.localizedContext(settings.languageMode))
        val workspace = WorkspaceManager(app, settings).apply { setActiveWorkspaceUri(workspaceUri) }
        val nativeFiles = NativeFileManager(app, workspace)
        val globalFiles = GlobalFileManager()
        return OpenAiAgent(
            context = app, settings = settings, conversationStore = store,
            nativeFileManager = nativeFiles, globalFileManager = globalFiles,
            termuxExecutor = TermuxExecutor(app, AuditLogStore(app)), workspaceManager = workspace,
            webAgent = WebViewWebAgent(app, settings), mcpClientManager = McpClientManager(app, settings),
            sshExecutor = SshExecutor(settings), systemCommandExecutor = SystemCommandExecutor(app, settings),
            webDavClient = WebDavClient(), fileTransferClient = FileTransferClient(app),
            backupManager = BackupManager(app, settings, store),
            miniServerManager = MiniServerManager(app, settings, workspace),
            downloadTaskManager = DownloadTaskManager.getInstance(app, settings, nativeFiles, globalFiles),
            scheduledTaskManager = ScheduledTaskManager.getInstance(app),
        )
    }
}
