package com.nathan.workspace.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Theme preference exposed in Profile → Tema. */
enum class AppThemeMode(val id: String, val label: String) {
    System("system", "Sistem"),
    Dark("dark", "Gelap"),
    Light("light", "Terang");

    companion object {
        fun fromId(id: String?): AppThemeMode = entries.firstOrNull { it.id == id } ?: System
    }
}

/**
 * App-wide preferences backed by `SharedPreferences("settings")` and exposed as Compose
 * state, so toggling a switch in Profile immediately re-themes the app.
 *
 * Deliberately a singleton with Compose state: this project has no DI container, and the
 * values are read from the theme (activity level) as well as from screens.
 */
object AppSettings {
    const val PREFS_NAME = "settings"

    private const val KEY_THEME = "theme_mode"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"

    private var prefs: SharedPreferences? = null

    var themeMode by mutableStateOf(AppThemeMode.System)
        private set

    var soundEnabled by mutableStateOf(true)
        private set

    var hapticsEnabled by mutableStateOf(true)
        private set

    var keepScreenOn by mutableStateOf(false)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        themeMode = AppThemeMode.fromId(store.getString(KEY_THEME, null))
        soundEnabled = store.getBoolean(KEY_SOUND, true)
        hapticsEnabled = store.getBoolean(KEY_HAPTICS, true)
        keepScreenOn = store.getBoolean(KEY_KEEP_SCREEN_ON, false)
    }

    fun selectTheme(mode: AppThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString(KEY_THEME, mode.id)?.apply()
    }

    fun setSound(enabled: Boolean) {
        soundEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_SOUND, enabled)?.apply()
    }

    fun setHaptics(enabled: Boolean) {
        hapticsEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_HAPTICS, enabled)?.apply()
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        keepScreenOn = enabled
        prefs?.edit()?.putBoolean(KEY_KEEP_SCREEN_ON, enabled)?.apply()
    }
}
