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
    private const val KEY_OLED_BLACK = "oled_black"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
    private const val KEY_NOTIFY_RUN_FINISHED = "notify_run_finished"
    private const val KEY_TRIGGERED_RUNS = "triggered_runs_total"

    private var prefs: SharedPreferences? = null

    var themeMode by mutableStateOf(AppThemeMode.System)
        private set

    /** True-black surfaces in dark mode (Profil → Tampilan). No effect in light mode. */
    var oledBlack by mutableStateOf(false)
        private set

    var soundEnabled by mutableStateOf(true)
        private set

    var hapticsEnabled by mutableStateOf(true)
        private set

    var keepScreenOn by mutableStateOf(false)
        private set

    /** Notifikasi sistem saat run yang dipantau selesai (Profil → Notifikasi). */
    var notifyRunFinished by mutableStateOf(true)
        private set

    /** Total run yang pernah dipicu dari aplikasi (Profil → Ringkasan aktivitas). */
    var triggeredRunsTotal by mutableStateOf(0)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        themeMode = AppThemeMode.fromId(store.getString(KEY_THEME, null))
        oledBlack = store.getBoolean(KEY_OLED_BLACK, false)
        soundEnabled = store.getBoolean(KEY_SOUND, true)
        hapticsEnabled = store.getBoolean(KEY_HAPTICS, true)
        keepScreenOn = store.getBoolean(KEY_KEEP_SCREEN_ON, false)
        notifyRunFinished = store.getBoolean(KEY_NOTIFY_RUN_FINISHED, true)
        triggeredRunsTotal = store.getInt(KEY_TRIGGERED_RUNS, 0)
    }

    fun selectTheme(mode: AppThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString(KEY_THEME, mode.id)?.apply()
    }

    fun updateOledBlack(enabled: Boolean) {
        oledBlack = enabled
        prefs?.edit()?.putBoolean(KEY_OLED_BLACK, enabled)?.apply()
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

    fun updateNotifyRunFinished(enabled: Boolean) {
        notifyRunFinished = enabled
        prefs?.edit()?.putBoolean(KEY_NOTIFY_RUN_FINISHED, enabled)?.apply()
    }

    /** Dipanggil saat trigger workflow berhasil; penghitung tidak pernah berkurang. */
    fun recordTriggeredRun() {
        triggeredRunsTotal += 1
        prefs?.edit()?.putInt(KEY_TRIGGERED_RUNS, triggeredRunsTotal)?.apply()
    }

    /** Dipakai pemulihan cadangan: menimpa seluruh nilai tampilan/suara/notifikasi. */
    fun restoreFromBackup(
        theme: AppThemeMode?,
        oled: Boolean?,
        sound: Boolean?,
        haptics: Boolean?,
        keepScreen: Boolean?,
        notifyFinished: Boolean?
    ) {
        if (theme != null) themeMode = theme
        if (oled != null) oledBlack = oled
        if (sound != null) soundEnabled = sound
        if (haptics != null) hapticsEnabled = haptics
        if (keepScreen != null) keepScreenOn = keepScreen
        if (notifyFinished != null) notifyRunFinished = notifyFinished
        prefs?.edit()
            ?.putString(KEY_THEME, themeMode.id)
            ?.putBoolean(KEY_OLED_BLACK, oledBlack)
            ?.putBoolean(KEY_SOUND, soundEnabled)
            ?.putBoolean(KEY_HAPTICS, hapticsEnabled)
            ?.putBoolean(KEY_KEEP_SCREEN_ON, keepScreenOn)
            ?.putBoolean(KEY_NOTIFY_RUN_FINISHED, notifyRunFinished)
            ?.apply()
    }
}
