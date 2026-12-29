package com.nathan.workspace.ui.webview

import android.os.Bundle
import android.webkit.SslErrorHandler
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nathan.workspace.data.WebViewSettings

/** Error pemuatan halaman (misalnya halaman tidak ditemukan / tidak ada koneksi). */
data class WebLoadError(val message: String, val httpCode: Int? = null)

/** Info error sertifikat SSL; handler disimpan terpisah di [WebViewHolder.sslErrorHandler]. */
data class SslErrorInfo(val url: String, val primaryError: Int)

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

    /** Error pemuatan halaman terakhir; null kalau tidak ada error. */
    var loadError by mutableStateOf<WebLoadError?>(null)
        internal set

    /** Error sertifikat SSL terakhir; null kalau tidak ada error. */
    var sslError by mutableStateOf<SslErrorInfo?>(null)
        internal set

    /** Handler SSL yang menunggu keputusan; dibatalkan oleh [resolveSslError]. */
    var sslErrorHandler: SslErrorHandler? = null
        internal set

    fun clearLoadError() {
        loadError = null
    }

    /** Mencatat error SSL dan menyimpan handler-nya untuk dibatalkan nanti. */
    fun reportSslError(handler: SslErrorHandler, url: String, primaryError: Int) {
        sslErrorHandler = handler
        sslError = SslErrorInfo(url = url, primaryError = primaryError)
    }

    /**
     * Selalu membatalkan koneksi SSL yang bermasalah — tidak pernah ada jalur
     * proceed. Idempotent: aman dipanggil dua kali.
     */
    fun resolveSslError() {
        sslErrorHandler?.cancel()
        sslErrorHandler = null
        sslError = null
    }

    /**
     * Menerapkan mode desktop: memakai User-Agent desktop, atau mengembalikan
     * User-Agent bawaan sistem saat mode desktop dimatikan.
     */
    fun applyDesktopMode(webView: WebView?, desktop: Boolean) {
        webView?.settings?.userAgentString =
            if (desktop) WebViewSettings.DESKTOP_USER_AGENT else null
    }

    /** Memperbesar tampilan halaman. */
    fun zoomIn(webView: WebView?) {
        webView?.zoomIn()
    }

    /** Memperkecil tampilan halaman. */
    fun zoomOut(webView: WebView?) {
        webView?.zoomOut()
    }

    /**
     * Mengembalikan skala tampilan ke bawaan: skala kembali default saat
     * halaman dimuat ulang.
     */
    fun resetZoom(webView: WebView?) {
        webView?.setInitialScale(0)
        webView?.reload()
    }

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
