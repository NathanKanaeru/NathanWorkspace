package com.nathan.workspace.ui.webview

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.nathan.workspace.core.AppIntents
import com.nathan.workspace.data.WebBookmark
import com.nathan.workspace.data.WebBookmarks
import com.nathan.workspace.data.WebViewSettings
import com.nathan.workspace.ui.components.AppButton
import com.nathan.workspace.ui.components.AppButtonStyle
import com.nathan.workspace.ui.components.AppCard
import com.nathan.workspace.ui.components.AppConfirmSheet
import com.nathan.workspace.ui.components.AppDivider
import com.nathan.workspace.ui.components.AppIconButton
import com.nathan.workspace.ui.components.AppIconButtonStyle
import com.nathan.workspace.ui.components.AppSnackbarHost
import com.nathan.workspace.ui.components.AppSnackbarTone
import com.nathan.workspace.ui.components.AppWavyProgress
import com.nathan.workspace.ui.components.FeedbackKind
import com.nathan.workspace.ui.components.appClickable
import com.nathan.workspace.ui.components.showAppSnackbar
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.FullPillShape
import kotlinx.coroutines.launch

/**
 * Tab Web: Chrome Remote Desktop di dalam aplikasi.
 *
 * Toolbar minimal — kembali, maju, muat ulang, beranda, keyboard, dan buka di browser —
 * plus menu overflow (⋮) untuk mode desktop, layar penuh, zoom, bar pintasan, muat ulang,
 * dan buka di browser. Di bawah toolbar ada baris bookmark, lalu WebView, lalu bar
 * pintasan keyboard (tombol modifier sticky, kombo, navigasi, F1–F12) untuk mengendalikan
 * sesi CRD tanpa keyboard fisik. Gagal muat menampilkan kartu error dengan "Coba lagi" /
 * "Buka di browser"; sertifikat bermasalah menampilkan dialog konfirmasi dan TIDAK
 * pernah dilanjutkan di dalam aplikasi.
 */
@Composable
fun WebViewScreen(
    holder: WebViewHolder,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    // Preferensi WebView (mode desktop, bar pintasan) harus sudah terbaca SEBELUM
    // WebView dibuat, karena createWebView menerapkannya saat pembuatan.
    WebViewSettings.init(context)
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

    val fullscreen = WebViewSettings.fullscreen
    val shortcutBarVisible = WebViewSettings.shortcutBarVisible

    BackHandler(enabled = fullscreen || holder.canGoBack) {
        when {
            fullscreen -> WebViewSettings.updateFullscreen(false)
            holder.canGoBack -> holder.webView?.goBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Saat layar penuh, status bar tetap tampil dan tombol keluar yang
            // menanggung padding status bar-nya sendiri.
            .then(if (fullscreen) Modifier else Modifier.statusBarsPadding())
    ) {
        if (!fullscreen) {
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

            BookmarkRow(
                holder = holder,
                snackbarHostState = snackbarHostState
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    // Pindahkan dari induk lama kalau tab ini baru saja dipasang ulang.
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView
                }
            )

            if (holder.isLoading) {
                AppWavyProgress(
                    progress = holder.progress.coerceIn(0, 100) / 100f,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                )
            }

            // Overlay error: kartu di tengah saat halaman gagal dimuat. WebView di
            // belakangnya tetap hidup — "Coba lagi" hanya me-reload, bukan membuat ulang.
            val loadError = holder.loadError
            if (loadError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AppSpacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    AppCard(
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Halaman gagal dimuat",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = loadError.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = AppSpacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                            ) {
                                AppButton(
                                    text = "Coba lagi",
                                    onClick = {
                                        holder.clearLoadError()
                                        holder.webView?.reload()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                AppButton(
                                    text = "Buka di browser",
                                    onClick = {
                                        AppIntents.openUrl(context, holder.currentUrl.ifBlank { CRD_HOME })
                                    },
                                    style = AppButtonStyle.Tonal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Layar penuh: hanya tombol keluar yang mengambang di pojok kanan atas.
            // Status bar sistem TIDAK disembunyikan.
            if (fullscreen) {
                AppIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Keluar dari layar penuh",
                    style = AppIconButtonStyle.Filled,
                    onClick = { WebViewSettings.updateFullscreen(false) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(AppSpacing.sm)
                )
            }

            AppSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(AppSpacing.md)
            )
        }

        if (shortcutBarVisible) {
            ShortcutBar(webView = webView)
        }
    }

    // Dialog SSL: sertifikat bermasalah tidak pernah dilanjutkan di dalam aplikasi.
    // "Buka di browser" menyerahkan URL ke browser sistem; "Batal" menutup dialog.
    val sslError = holder.sslError
    if (sslError != null) {
        val host = runCatching { Uri.parse(sslError.url).host }
            .getOrNull().orEmpty().ifBlank { sslError.url }
        AppConfirmSheet(
            title = "Koneksi tidak aman",
            message = "Situs $host memakai sertifikat yang bermasalah: " +
                "${sslErrorText(sslError.primaryError)}. " +
                "Koneksi ini tidak dibuka di dalam aplikasi — jangan masukkan kata sandi " +
                "atau data penting di situs ini.",
            confirmLabel = "Buka di browser",
            dismissLabel = "Batal",
            onConfirm = {
                val url = holder.sslError?.url.orEmpty()
                holder.resolveSslError()
                if (url.isNotBlank()) AppIntents.openUrl(context, url)
            },
            onDismiss = { holder.resolveSslError() }
        )
    }
}

/** Kalimat Bahasa Indonesia untuk tiap jenis kesalahan sertifikat SSL. */
private fun sslErrorText(primaryError: Int): String = when (primaryError) {
    SslError.SSL_EXPIRED -> "Sertifikat sudah kedaluwarsa"
    SslError.SSL_IDMISMATCH -> "Nama sertifikat tidak cocok"
    SslError.SSL_NOTYETVALID -> "Sertifikat belum berlaku"
    SslError.SSL_UNTRUSTED -> "Sertifikat tidak dipercaya"
    SslError.SSL_DATE_INVALID -> "Tanggal sertifikat tidak valid"
    else -> "Sertifikat tidak dapat diverifikasi"
}

/**
 * Baris bookmark di bawah toolbar: chip per bookmark (ketuk untuk membuka, tombol X
 * untuk menghapus) plus tombol tambah di ujung. Baris ini hanya Column di atas Box
 * WebView — AndroidView/factory tidak disentuh, jadi WebView tidak kehilangan state
 * saat pindah tab.
 */
@Composable
private fun BookmarkRow(
    holder: WebViewHolder,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    val bookmarks = WebBookmarks.bookmarks
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(bookmarks, key = { it.id }) { bookmark ->
            BookmarkChip(
                bookmark = bookmark,
                onOpen = { holder.webView?.loadUrl(bookmark.url) },
                onDelete = { WebBookmarks.remove(bookmark.url) }
            )
        }
        item {
            AppIconButton(
                icon = Icons.Rounded.BookmarkAdd,
                contentDescription = "Tambah bookmark",
                style = AppIconButtonStyle.Tonal,
                onClick = {
                    val url = holder.currentUrl.ifBlank { CRD_HOME }
                    if (WebBookmarks.isBookmarked(url)) {
                        scope.launch {
                            snackbarHostState.showAppSnackbar(
                                message = "Sudah di-bookmark",
                                tone = AppSnackbarTone.Neutral
                            )
                        }
                    } else {
                        val title = holder.pageTitle.ifBlank {
                            runCatching { Uri.parse(url).host }.getOrNull().orEmpty().ifBlank { url }
                        }
                        WebBookmarks.add(title, url)
                        scope.launch {
                            snackbarHostState.showAppSnackbar(
                                message = "Bookmark disimpan",
                                tone = AppSnackbarTone.Success
                            )
                        }
                    }
                }
            )
        }
    }
}

/** Chip bookmark: judul (maks. 1 baris, ellipsis) + tombol X kecil untuk menghapus. */
@Composable
private fun BookmarkChip(
    bookmark: WebBookmark,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .appClickable(onClick = onOpen, shape = FullPillShape, feedback = FeedbackKind.Tap)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FullPillShape)
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
    ) {
        Text(
            text = bookmark.title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 210.dp)
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(FullPillShape)
                .appClickable(
                    onClick = onDelete,
                    shape = FullPillShape,
                    feedback = FeedbackKind.Tap,
                    pressScale = false
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hapus bookmark ${bookmark.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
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
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = AppSpacing.xs, vertical = AppSpacing.xs)) {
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
                    icon = if (holder.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = if (holder.isLoading) "Hentikan" else "Muat ulang",
                    onClick = onReload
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
                    feedback = FeedbackKind.None,
                    onClick = onShowKeyboard
                )
                // Menu overflow: mode desktop, layar penuh, zoom, bar pintasan,
                // muat ulang, buka di browser. Semua item menutup menu saat diketuk.
                Box {
                    AppIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Menu lainnya",
                        onClick = { menuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Maju") },
                            enabled = holder.canGoForward,
                            onClick = {
                                menuExpanded = false
                                holder.webView?.goForward()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Beranda CRD") },
                            onClick = {
                                menuExpanded = false
                                onHome()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mode desktop") },
                            onClick = {
                                menuExpanded = false
                                val baru = !WebViewSettings.desktopMode
                                WebViewSettings.updateDesktopMode(baru)
                                holder.applyDesktopMode(holder.webView, baru)
                                holder.webView?.reload()
                            },
                            trailingIcon = {
                                if (WebViewSettings.desktopMode) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Layar penuh") },
                            onClick = {
                                menuExpanded = false
                                WebViewSettings.updateFullscreen(true)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Perbesar") },
                            onClick = {
                                menuExpanded = false
                                holder.zoomIn(holder.webView)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Perkecil") },
                            onClick = {
                                menuExpanded = false
                                holder.zoomOut(holder.webView)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Reset zoom") },
                            onClick = {
                                menuExpanded = false
                                holder.resetZoom(holder.webView)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bar pintasan") },
                            onClick = {
                                menuExpanded = false
                                WebViewSettings.updateShortcutBarVisible(!WebViewSettings.shortcutBarVisible)
                            },
                            trailingIcon = {
                                if (WebViewSettings.shortcutBarVisible) {
                                    Icon(Icons.Rounded.Check, contentDescription = null)
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Buka di browser") },
                            onClick = {
                                menuExpanded = false
                                onOpenExternal()
                            }
                        )
                    }
                }
            }

        }
    }
}

/**
 * Bar pintasan keyboard untuk sesi CRD.
 *
 * Baris 1: tombol modifier sticky (Ctrl/Alt/Shift/Win) — ketuk untuk mengunci satu
 * modifier, lalu ketuk satu tombol lain untuk mengirim keduanya bersamaan; modifier
 * otomatis lepas sesudah terkirim — plus kombo langsung Ctrl+Alt+Del dan Alt+Tab
 * yang tidak memakai atau mengubah modifier sticky. Baris 2: tombol edit dan
 * navigasi. Baris 3: F1–F12. Semua tombol mengirim lewat [WebKeySender] ke WebView.
 */
@Composable
private fun ShortcutBar(webView: WebView?) {
    var stickyMeta by remember { mutableStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }

    // Kirim satu keycode dengan modifier sticky yang sedang terkunci, lalu lepas
    // semua modifier supaya ketukan berikutnya kembali polos.
    fun kirim(code: Int) {
        val view = webView ?: return
        WebKeySender.sendKey(view, code, stickyMeta)
        stickyMeta = 0
    }

    fun toggleMeta(flag: Int) {
        stickyMeta = if (stickyMeta and flag != 0) {
            stickyMeta and flag.inv()
        } else {
            stickyMeta or flag
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        AppDivider(startInset = 0.dp)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    KeyChip(
                        label = "Ctrl",
                        active = stickyMeta and KeyEvent.META_CTRL_ON != 0,
                        onClick = { toggleMeta(KeyEvent.META_CTRL_ON) }
                    )
                    KeyChip(
                        label = "Alt",
                        active = stickyMeta and KeyEvent.META_ALT_ON != 0,
                        onClick = { toggleMeta(KeyEvent.META_ALT_ON) }
                    )
                    KeyChip(
                        label = "Shift",
                        active = stickyMeta and KeyEvent.META_SHIFT_ON != 0,
                        onClick = { toggleMeta(KeyEvent.META_SHIFT_ON) }
                    )
                    KeyChip(
                        label = "Win",
                        active = stickyMeta and KeyEvent.META_META_ON != 0,
                        onClick = { toggleMeta(KeyEvent.META_META_ON) }
                    )
                    KeyChip(label = "Esc", onClick = { kirim(KeyEvent.KEYCODE_ESCAPE) })
                    Spacer(modifier = Modifier.weight(1f))
                    AppIconButton(
                        icon = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Ringkas bar pintasan" else "Perluas bar pintasan",
                        onClick = { expanded = !expanded }
                    )
                }
                if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    KeyChip(
                        label = "Ctrl+Alt+Del",
                        onClick = {
                            val view = webView ?: return@KeyChip
                            WebKeySender.sendCombo(
                                view,
                                KeyEvent.KEYCODE_DEL,
                                KeyEvent.META_CTRL_ON,
                                KeyEvent.META_ALT_ON
                            )
                        }
                    )
                    KeyChip(label = "Tab", onClick = { kirim(KeyEvent.KEYCODE_TAB) })
                    KeyChip(label = "Enter", onClick = { kirim(KeyEvent.KEYCODE_ENTER) })
                    KeyChip(
                        label = "Alt+Tab",
                        onClick = {
                            val view = webView ?: return@KeyChip
                            WebKeySender.sendCombo(
                                view,
                                KeyEvent.KEYCODE_TAB,
                                KeyEvent.META_ALT_ON
                            )
                        }
                    )
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    items(navKeys, key = { it.first }) { (label, code) ->
                        KeyChip(label = label, onClick = { kirim(code) })
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    items(12) { index ->
                        KeyChip(
                            label = "F${index + 1}",
                            onClick = { kirim(KeyEvent.KEYCODE_F1 + index) }
                        )
                    }
                }
                }
            }
        }
    }
}

/** Chip tombol keyboard: pill 40dp, menyala saat aktif (modifier terkunci). */
@Composable
private fun KeyChip(
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        shape = AppShapeTokens.nestedCard,
        modifier = Modifier
            .height(44.dp)
            .appClickable(onClick = onClick, shape = AppShapeTokens.nestedCard, feedback = FeedbackKind.Tap)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

/** Tombol baris 2 bar pintasan: label tampil + keycode Android yang dikirim. */
private val navKeys = listOf(
    "Esc" to KeyEvent.KEYCODE_ESCAPE,
    "Tab" to KeyEvent.KEYCODE_TAB,
    "Enter" to KeyEvent.KEYCODE_ENTER,
    "Spasi" to KeyEvent.KEYCODE_SPACE,
    "Backspace" to KeyEvent.KEYCODE_DEL,
    "Delete" to KeyEvent.KEYCODE_FORWARD_DEL,
    "↑" to KeyEvent.KEYCODE_DPAD_UP,
    "↓" to KeyEvent.KEYCODE_DPAD_DOWN,
    "←" to KeyEvent.KEYCODE_DPAD_LEFT,
    "→" to KeyEvent.KEYCODE_DPAD_RIGHT,
    "Home" to KeyEvent.KEYCODE_MOVE_HOME,
    "End" to KeyEvent.KEYCODE_MOVE_END,
    "PgUp" to KeyEvent.KEYCODE_PAGE_UP,
    "PgDn" to KeyEvent.KEYCODE_PAGE_DOWN
)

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

    // Kelancaran: komposisi hardware, tanpa overscroll dan tanpa scrollbar WebView,
    // zoom teks tetap 100% supaya zoom halaman hanya dikendalikan zoomIn/zoomOut.
    webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
    webView.overScrollMode = View.OVER_SCROLL_NEVER
    webView.isVerticalScrollBarEnabled = false
    webView.isHorizontalScrollBarEnabled = false
    webView.settings.textZoom = 100

    // Terapkan mode desktop yang tersimpan sebelum halaman pertama dimuat.
    holder.applyDesktopMode(webView, WebViewSettings.desktopMode)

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
            holder.clearLoadError()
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
                holder.loadError = WebLoadError(
                    message = "Tidak dapat memuat halaman: ${error?.description ?: "kesalahan jaringan"}"
                )
                holder.isLoading = false
                holder.progress = 100
            }
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: WebResourceResponse?
        ) {
            if (request?.isForMainFrame == true) {
                val code = errorResponse?.statusCode
                holder.loadError = WebLoadError(
                    message = "Halaman gagal dimuat (HTTP ${code ?: "?"})",
                    httpCode = code
                )
                holder.isLoading = false
            }
        }

        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?
        ) {
            // TIDAK PERNAH handler.proceed(): sertifikat bermasalah selalu dibatalkan
            // dan diserahkan ke dialog konfirmasi lewat holder.
            val sslHandler = handler ?: return
            val sslError = error ?: return
            holder.reportSslError(sslHandler, sslError.url.orEmpty(), sslError.primaryError)
        }
    }

    // Pulihkan sesi tersimpan tanpa menimpa URL-nya: restoreState sudah memulihkan
    // halaman + riwayat; loadUrl sesudahnya akan membuang sesi CRD yang dipulihkan.
    if (holder.savedBundle.isEmpty) {
        webView.loadUrl(CRD_HOME)
        holder.currentUrl = CRD_HOME
    } else {
        webView.restoreState(holder.savedBundle)
        holder.updateNavigationState(webView, webView.url)
    }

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
