package com.nathan.workspace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.ui.MainScreen
import com.nathan.workspace.ui.theme.NathanWorkspaceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppSettings.init(this)
        RepoPreferences.init(this)
        Feedback.init(this)
        setContent {
            NathanWorkspaceTheme {
                MainScreen()
            }
        }
    }
}
