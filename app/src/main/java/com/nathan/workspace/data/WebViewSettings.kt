package com.nathan.workspace.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Pengaturan tab Web, disimpan di `SharedPreferences("webview_settings")` dan
 * dipublikasikan sebagai Compose state supaya layar Web ikut berubah begitu
 * pengaturannya diubah.
 *
 * Mengikuti pola [AppSettings]: singleton tanpa DI, `init` idempotent, dan
 * setiap setter memperbarui state lalu menyimpan ke prefs. Pengecualian:
 * [fullscreen] hanya berlaku untuk sesi ini (tidak disimpan) supaya layar
 * tidak nyangkut dalam mode layar penuh setelah aplikasi dimulai ulang.
 */
object WebViewSettings {
    const val PREFS_NAME = "webview_settings"

    private const val KEY_DESKTOP_MODE = "desktop_mode"
    private const val KEY_SHORTCUT_BAR_VISIBLE = "shortcut_bar_visible"

    /** User-Agent desktop (Chrome Windows) untuk mode desktop. */
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private var prefs: SharedPreferences? = null

    /** Mode desktop aktif: halaman diminta dengan User-Agent desktop. */
    var desktopMode by mutableStateOf(false)
        private set

    /** Bar shortcut terlihat di layar Web. */
    var shortcutBarVisible by mutableStateOf(true)
        private set

    /** Layar penuh aktif — hanya untuk sesi ini, tidak disimpan ke prefs. */
    var fullscreen by mutableStateOf(false)

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        desktopMode = store.getBoolean(KEY_DESKTOP_MODE, false)
        shortcutBarVisible = store.getBoolean(KEY_SHORTCUT_BAR_VISIBLE, true)
    }

    /** Mengaktifkan/menonaktifkan mode desktop, lalu menyimpan pilihannya. */
    fun updateDesktopMode(enabled: Boolean) {
        desktopMode = enabled
        prefs?.edit()?.putBoolean(KEY_DESKTOP_MODE, enabled)?.apply()
    }

    /** Menampilkan/menyembunyikan bar shortcut, lalu menyimpan pilihannya. */
    fun updateShortcutBarVisible(visible: Boolean) {
        shortcutBarVisible = visible
        prefs?.edit()?.putBoolean(KEY_SHORTCUT_BAR_VISIBLE, visible)?.apply()
    }

    /** Mengaktifkan/menonaktifkan layar penuh (hanya sesi ini, tidak disimpan). */
    fun updateFullscreen(enabled: Boolean) {
        fullscreen = enabled
    }
}
