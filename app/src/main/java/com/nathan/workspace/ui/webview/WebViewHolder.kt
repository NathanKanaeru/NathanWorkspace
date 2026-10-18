package com.nathan.workspace.ui.webview

import android.os.Bundle
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Menyimpan satu instance [WebView] untuk seluruh umur aplikasi.
 *
 * Instance-nya sengaja tidak dibuat ulang saat pengguna pindah tab: halaman CRD tetap di
 * tempatnya, hanya status (URL, tombol maju/mundur, progres) yang dipublikasikan sebagai
 * Compose state supaya toolbar ikut berubah.
 */
class WebViewHolder {
    var webView: WebView? = null
    var savedBundle: Bundle = Bundle()

    /** URL yang sedang dibuka. */
    var currentUrl by mutableStateOf("")
        internal set

    var pageTitle by mutableStateOf("")
        internal set

    var canGoBack by mutableStateOf(false)
        internal set

    var canGoForward by mutableStateOf(false)
        internal set

    var progress by mutableIntStateOf(0)
        internal set

    var isLoading by mutableStateOf(false)
        internal set

    /** Diisi oleh WebViewClient saat navigasi ditolak; layar menampilkan snackbar. */
    var blockedUrl by mutableStateOf<String?>(null)
        internal set

    fun consumeBlockedUrl(): String? {
        val url = blockedUrl
        blockedUrl = null
        return url
    }

    fun updateNavigationState(webView: WebView?, url: String?) {
        currentUrl = url ?: webView?.url.orEmpty()
        canGoBack = webView?.canGoBack() ?: false
        canGoForward = webView?.canGoForward() ?: false
    }

    fun captureState() {
        webView?.saveState(savedBundle)
    }
}

private val WebViewHolderSaver = Saver<WebViewHolder, Bundle>(
    save = { holder ->
        holder.captureState()
        holder.savedBundle
    },
    restore = { bundle ->
        WebViewHolder().apply { savedBundle = bundle }
    }
)

@Composable
fun rememberWebViewHolder(): WebViewHolder {
    return rememberSaveable(saver = WebViewHolderSaver) { WebViewHolder() }
}
