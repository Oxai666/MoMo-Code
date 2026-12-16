package com.zaicode.app.interaction.agent

import android.content.Context
import com.zaicode.app.localizedContext
import com.zaicode.app.ai.OpenAiAgent
import com.zaicode.app.ai.WebViewWebAgent
import com.zaicode.app.data.AppSettings
import com.zaicode.app.data.AuditLogStore
import com.zaicode.app.data.BackupManager
import com.zaicode.app.data.ConversationStore
import com.zaicode.app.filetransfer.FileTransferClient
import com.zaicode.app.mcp.McpClientManager
import com.zaicode.app.server.MiniServerManager
import com.zaicode.app.ssh.SshExecutor
import com.zaicode.app.system.SystemCommandExecutor
import com.zaicode.app.tasks.DownloadTaskManager
import com.zaicode.app.tasks.ScheduledTaskManager
import com.zaicode.app.termux.TermuxExecutor
import com.zaicode.app.webdav.WebDavClient
import com.zaicode.app.workspace.GlobalFileManager
import com.zaicode.app.workspace.NativeFileManager
import com.zaicode.app.workspace.WorkspaceManager

/** Owns application-context dependencies; no reference to MainActivity or ChatController. */
internal object DeviceAgentFactory {
    fun create(context: Context, settings: AppSettings, store: ConversationStore, workspaceUri: String? = settings.workspaceUri): OpenAiAgent {
        val app = context.applicationContext
        com.zaicode.app.AppStrings.initialize(app.localizedContext(settings.languageMode))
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
