package com.nathan.workspace.ui.webview

import android.os.SystemClock
import android.view.KeyEvent
import android.webkit.WebView

/**
 * Mengirim key event NYATA ke [WebView] lewat `dispatchKeyEvent`, bukan
 * `evaluateJavascript` — Chrome Remote Desktop butuh event keyboard asli
 * (misalnya Ctrl+Alt+Del) supaya diteruskan ke komputer remote.
 *
 * Semua fungsi di sini HANYA boleh dipanggil dari main thread
 * (onClick Compose sudah berjalan di main thread).
 */
object WebKeySender {

    /**
     * Mengirim satu tombol: `ACTION_DOWN` lalu `ACTION_UP` dengan meta state
     * yang diberikan. WebView difokuskan dulu supaya event diterima.
     */
    fun sendKey(webView: WebView, keyCode: Int, metaState: Int = 0) {
        webView.requestFocus()
        val now = SystemClock.uptimeMillis()
        webView.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        webView.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    /**
     * Mengirim kombinasi tombol (misalnya Ctrl+Alt+Del): setiap modifier
     * ditekan dulu (DOWN) dengan keyCode modifier yang sesuai, lalu tombol
     * utama DOWN dan UP dengan gabungan semua flag, lalu setiap modifier
     * dilepas (UP) dalam urutan terbalik. Flag yang tidak dikenal diabaikan.
     */
    fun sendCombo(webView: WebView, keyCode: Int, vararg modifiers: Int) {
        webView.requestFocus()
        val pressed = modifiers.filter { metaToKeyCode(it) != null }
        val combined = pressed.fold(0) { acc, meta -> acc or meta }
        val now = SystemClock.uptimeMillis()

        // Tekan setiap modifier; metaState berisi flag yang sudah ditekan.
        var held = 0
        for (meta in pressed) {
            held = held or meta
            val modifierKeyCode = metaToKeyCode(meta) ?: continue
            webView.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, modifierKeyCode, 0, held))
        }

        // Tombol utama DOWN lalu UP dengan gabungan semua flag.
        webView.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, combined))
        webView.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, combined))

        // Lepas setiap modifier dalam urutan terbalik; metaState berisi
        // flag yang masih ditekan setelah modifier ini dilepas.
        for (meta in pressed.asReversed()) {
            held = held and meta.inv()
            val modifierKeyCode = metaToKeyCode(meta) ?: continue
            webView.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, modifierKeyCode, 0, held))
        }
    }

    /** Memetakan flag meta ke keyCode tombol modifier yang sesuai. */
    private fun metaToKeyCode(metaState: Int): Int? = when (metaState) {
        KeyEvent.META_CTRL_ON -> KeyEvent.KEYCODE_CTRL_LEFT
        KeyEvent.META_ALT_ON -> KeyEvent.KEYCODE_ALT_LEFT
        KeyEvent.META_SHIFT_ON -> KeyEvent.KEYCODE_SHIFT_LEFT
        KeyEvent.META_META_ON -> KeyEvent.KEYCODE_META_LEFT
        else -> null
    }
}
