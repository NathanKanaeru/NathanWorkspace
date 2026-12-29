package com.nathan.workspace.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.AppThemeMode

/**
 * The app theme: DESIGN.md v4.0 tokens wrapped in standard Material 3.
 *
 * (Dulu Material 3 Expressive via `MaterialExpressiveTheme` + `MotionScheme.expressive()` —
 * dihapus saat downgrade ke compileSdk 36, karena API ekspresif itu hanya ada di
 * material3 1.5.x yang menuntut compileSdk 37. Animasi tetap memakai token
 * [motionSpatial] / [motionEffects] / [motionValue] dari `Motion.kt`.)
 *
 * Mode gelap punya varian true-black (`OledColors`) untuk layar OLED, diaktifkan
 * lewat sakelar "Hitam pekat (OLED)" di Profil → Tampilan (`AppSettings.oledBlack`).
 */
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

    val colorScheme = when {
        dark && AppSettings.oledBlack -> OledColors
        dark -> DarkColors
        else -> LightColors
    }

    val reducedMotion = rememberSystemReducedMotion()

    ApplySystemBarAppearance(dark)

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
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
