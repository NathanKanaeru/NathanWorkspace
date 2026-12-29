package com.nathan.workspace

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.data.WorkflowPreferences
import com.nathan.workspace.ui.login.LoginScreen
import com.nathan.workspace.ui.theme.NathanWorkspaceTheme

class LoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppSettings.init(this)
        RepoPreferences.init(this)
        WorkflowPreferences.init(this)
        Feedback.init(this)
        setContent {
            NathanWorkspaceTheme {
                LoginScreen(
                    onAuthenticated = {
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    }
                )
            }
        }
    }
}
