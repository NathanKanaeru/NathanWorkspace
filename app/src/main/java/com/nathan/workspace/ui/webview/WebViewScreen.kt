package com.nathan.workspace.ui.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.nathan.workspace.core.AppIntents
import com.nathan.workspace.ui.components.AppIconButton
import com.nathan.workspace.ui.components.AppIconButtonStyle
import com.nathan.workspace.ui.components.AppSnackbarHost
import com.nathan.workspace.ui.components.AppSnackbarTone
import com.nathan.workspace.ui.components.AppWavyProgress
import com.nathan.workspace.ui.components.FeedbackKind
import com.nathan.workspace.ui.components.showAppSnackbar
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing

/**
 * Tab Web: Chrome Remote Desktop di dalam aplikasi.
 *
 * Toolbar sengaja minimal — kembali, maju, muat ulang, beranda, keyboard, dan buka di
 * browser. Baris tombol pintasan lama (kirim ESC/TAB/Enter/panah secara manual) dihapus
 * karena keyboard sistem sudah menangani semuanya; yang tersisa hanya tombol keyboard
 * untuk memunculkan papan ketik saat CRD menahan fokus.
 */
@Composable
fun WebViewScreen(
    holder: WebViewHolder,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val webView = remember { holder.webView ?: createWebView(context, holder).also { holder.webView = it } }

    // Simpan state WebView saat aplikasi berhenti supaya sesi CRD tidak hilang.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) holder.captureState()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(webView) {
        webView.onResume()
        onDispose {
            webView.onPause()
            holder.captureState()
        }
    }

    // Navigasi ke host di luar daftar diizinkan: tawarkan buka di browser.
    val blocked = holder.blockedUrl
    LaunchedEffect(blocked) {
        val url = blocked ?: return@LaunchedEffect
        val result = snackbarHostState.showAppSnackbar(
            message = "Tautan di luar Chrome Remote Desktop diblokir",
            tone = AppSnackbarTone.Neutral,
            actionLabel = "Buka di Browser"
        )
        if (result == SnackbarResult.ActionPerformed) {
            AppIntents.openUrl(context, url)
        }
        holder.consumeBlockedUrl()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .statusBarsPadding()
    ) {
        WebToolbar(
            holder = holder,
            onHome = {
                holder.webView?.loadUrl(CRD_HOME)
            },
            onReload = {
                val view = holder.webView
                if (holder.isLoading) view?.stopLoading() else view?.reload()
            },
            onOpenExternal = {
                val url = holder.currentUrl.ifBlank { CRD_HOME }
                AppIntents.openUrl(context, url)
            },
            onShowKeyboard = {
                val view = holder.webView
                if (view != null) {
                    view.requestFocus()
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
                }
            }
        )

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    // Pindahkan dari induk lama kalau tab ini baru saja dipasang ulang.
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView
                }
            )

            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(AppSpacing.md)
            )
        }
    }
}

@Composable
private fun WebToolbar(
    holder: WebViewHolder,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onOpenExternal: () -> Unit,
    onShowKeyboard: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = AppShapeTokens.card,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm)
    ) {
        Column(modifier = Modifier.padding(vertical = AppSpacing.xs)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    enabled = holder.canGoBack,
                    onClick = { holder.webView?.goBack() }
                )
                AppIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Maju",
                    enabled = holder.canGoForward,
                    onClick = { holder.webView?.goForward() }
                )
                AppIconButton(
                    icon = if (holder.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = if (holder.isLoading) "Hentikan" else "Muat ulang",
                    onClick = onReload
                )
                AppIconButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = "Beranda CRD",
                    onClick = onHome
                )
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = hostLabel(holder.currentUrl),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = holder.pageTitle.ifBlank { "Chrome Remote Desktop" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = AppSpacing.xs)
                        )
                    }
                }
                AppIconButton(
                    icon = Icons.Rounded.Keyboard,
                    contentDescription = "Tampilkan keyboard",
                    style = AppIconButtonStyle.Tonal,
                    feedback = FeedbackKind.None,
                    onClick = onShowKeyboard
                )
                AppIconButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Buka di browser",
                    onClick = onOpenExternal
                )
            }

            if (holder.isLoading) {
                AppWavyProgress(
                    progress = holder.progress.coerceIn(0, 100) / 100f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs)
                )
            }
        }
    }
}

private fun createWebView(context: Context, holder: WebViewHolder): WebView {
    val webView = WebView(context)
    webView.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        loadWithOverviewMode = true
        useWideViewPort = true
        builtInZoomControls = true
        displayZoomControls = false
        javaScriptCanOpenWindowsAutomatically = true
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        cacheMode = WebSettings.LOAD_DEFAULT
    }

    webView.setBackgroundColor(Color.TRANSPARENT)
    webView.isFocusable = true
    webView.isFocusableInTouchMode = true

    runCatching {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            holder.progress = newProgress
            holder.isLoading = newProgress < 100
        }

        override fun onReceivedTitle(view: WebView?, title: String?) {
            holder.pageTitle = title.orEmpty()
        }
    }

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val url = request?.url?.toString() ?: return false
            return if (isAllowedUrl(url)) {
                false
            } else {
                holder.blockedUrl = url
                true
            }
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
            holder.isLoading = true
            holder.progress = 0
            holder.updateNavigationState(view, url)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            holder.isLoading = false
            holder.progress = 100
            holder.updateNavigationState(view, url)
            view?.requestFocus()
        }

        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
            holder.updateNavigationState(view, url)
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame == true) {
                holder.isLoading = false
                holder.progress = 100
            }
        }
    }

    if (holder.savedBundle.isEmpty) {
        webView.loadUrl(CRD_HOME)
    } else {
        webView.restoreState(holder.savedBundle)
        webView.loadUrl(holder.currentUrl.ifBlank { CRD_HOME })
    }

    holder.currentUrl = CRD_HOME
    return webView
}

/** Hanya host CRD dan alur masuk Google yang boleh dibuka di dalam aplikasi. */
private fun isAllowedUrl(url: String): Boolean {
    if (url.startsWith("about:") || url.startsWith("data:") || url.startsWith("blob:")) return true
    val host = runCatching { Uri.parse(url).host }.getOrNull() ?: return false
    return host == CRD_HOST ||
        host.endsWith(".$CRD_HOST") ||
        host.endsWith(".google.com") ||
        host.endsWith(".youtube.com") ||
        host.endsWith(".googleusercontent.com") ||
        host.endsWith(".gstatic.com") ||
        host.endsWith(".googleapis.com")
}

private fun hostLabel(url: String): String {
    if (url.isBlank()) return CRD_HOST
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
    val host = uri.host ?: return url
    val path = uri.path.orEmpty().ifBlank { "/" }
    return host + path
}

private const val CRD_HOME = "https://remotedesktop.google.com/access"
private const val CRD_HOST = "remotedesktop.google.com"
