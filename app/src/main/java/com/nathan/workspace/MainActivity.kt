package com.nathan.workspace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.core.RunNotifier
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.WebViewSettings
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.data.WorkflowPreferences
import com.nathan.workspace.data.WebBookmarks
import com.nathan.workspace.ui.MainScreen
import com.nathan.workspace.ui.theme.NathanWorkspaceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppSettings.init(this)
        RepoPreferences.init(this)
        WorkflowPreferences.init(this)
        WebBookmarks.init(this)
        WebViewSettings.init(this)
        Feedback.init(this)
        RunNotifier.ensureChannel(this)
        setContent {
            NathanWorkspaceTheme {
                MainScreen()
            }
        }
    }
}
