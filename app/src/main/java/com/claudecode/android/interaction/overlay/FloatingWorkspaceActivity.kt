package com.claudecode.android.interaction.overlay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import com.claudecode.android.data.AppSettings
import com.claudecode.android.AppStrings
import com.claudecode.android.localizedContext
import com.claudecode.android.interaction.session.DeviceTaskCoordinator
import com.claudecode.android.workspace.WorkspaceManager
import com.claudecode.android.workspace.rememberWorkspacePicker
import org.json.JSONObject

/** Owns workspace selection in the main process. */
class FloatingWorkspaceActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(newBase.localizedContext(AppSettings(newBase).languageMode))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppStrings.initialize(this)
        setContent {
            MaterialTheme {
                val picker = rememberWorkspacePicker(onDismiss = { finish() }) { uri ->
                    val workspace = WorkspaceManager(this, AppSettings(this)).persistWorkspace(uri)
                    DeviceTaskCoordinator.configure(this, JSONObject().put("workspace", workspace).toString())
                    finish()
                }
                LaunchedEffect(Unit) { if (savedInstanceState == null) picker() }
            }
        }
    }
}
