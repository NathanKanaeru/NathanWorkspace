package com.nathan.workspace.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.AppThemeMode

/**
 * The app theme: DESIGN.md v3.0 tokens wrapped in Material 3 **Expressive**.
 *
 * `MaterialExpressiveTheme` supplies the motion scheme used by every M3 component, so
 * buttons, sheets, nav bars and chips animate with the expressive springs by default —
 * the app only has to ask for the spec it wants through `motionSpatial()` /
 * `motionEffects()` / `motionValue()`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NathanWorkspaceTheme(
    themeMode: AppThemeMode = AppSettings.themeMode,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        AppThemeMode.System -> isSystemInDarkTheme()
        AppThemeMode.Dark -> true
        AppThemeMode.Light -> false
    }

    val reducedMotion = rememberSystemReducedMotion()
    val motionScheme = remember { MotionScheme.expressive() }

    ApplySystemBarAppearance(dark)

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialExpressiveTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            motionScheme = motionScheme,
            shapes = AppShapes,
            typography = AppTypography,
            content = content
        )
    }
}

/** Keeps the status/navigation bar icons legible against the current surface. */
@Composable
fun ApplySystemBarAppearance(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val activity = view.context.findActivity() ?: return
    SideEffect {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
