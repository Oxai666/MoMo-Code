package com.zaicode.app.interaction.overlay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import com.zaicode.app.data.AppSettings
import com.zaicode.app.AppStrings
import com.zaicode.app.localizedContext
import com.zaicode.app.interaction.session.DeviceTaskCoordinator
import com.zaicode.app.workspace.WorkspaceManager
import com.zaicode.app.workspace.rememberWorkspacePicker
import org.json.JSONObject

/** Owns workspace selection in the main process. */
class FloatingWorkspaceActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(newBase.localizedContext(AppSettings.get(newBase).languageMode))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppStrings.initialize(this)
        setContent {
            MaterialTheme {
                val picker = rememberWorkspacePicker(onDismiss = { finish() }) { uri ->
                    val workspace = WorkspaceManager(this, AppSettings.get(this)).persistWorkspace(uri)
                    DeviceTaskCoordinator.configure(this, JSONObject().put("workspace", workspace).toString())
                    finish()
                }
                LaunchedEffect(Unit) { if (savedInstanceState == null) picker() }
            }
        }
    }
}
