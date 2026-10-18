package com.nathan.workspace.ui.repo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nathan.workspace.api.AssetInfo
import com.nathan.workspace.api.ReleaseInfo
import com.nathan.workspace.core.AppIntents
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.core.Format
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.data.RepoTarget
import com.nathan.workspace.ui.components.AppBottomSheet
import com.nathan.workspace.ui.components.AppButton
import com.nathan.workspace.ui.components.AppButtonStyle
import com.nathan.workspace.ui.components.AppCard
import com.nathan.workspace.ui.components.AppChip
import com.nathan.workspace.ui.components.AppHeroCard
import com.nathan.workspace.ui.components.AppIconButton
import com.nathan.workspace.ui.components.AppIconButtonStyle
import com.nathan.workspace.ui.components.AppListRow
import com.nathan.workspace.ui.components.AppOutlinedChip
import com.nathan.workspace.ui.components.AppScreenScaffold
import com.nathan.workspace.ui.components.AppSectionHeader
import com.nathan.workspace.ui.components.AppSnackbarTone
import com.nathan.workspace.ui.components.AppTextField
import com.nathan.workspace.ui.components.AppWavyProgress
import com.nathan.workspace.ui.components.ChipRow
import com.nathan.workspace.ui.components.ExpressiveEmptyState
import com.nathan.workspace.ui.components.FeedbackKind
import com.nathan.workspace.ui.components.HGap
import com.nathan.workspace.ui.components.InlineLoading
import com.nathan.workspace.ui.components.MorphIcon
import com.nathan.workspace.ui.components.VGap
import com.nathan.workspace.ui.components.showAppSnackbar
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus
import com.nathan.workspace.viewmodel.RepoViewModel
import com.nathan.workspace.viewmodel.TargetEvent
import kotlinx.coroutines.launch

/**
 * Tab Repo: rilis dari repo yang dipantau (bawaan `NathanKanaeru/djava-test`) plus unduhan
 * dan pemasangan APK.
 *
 * Repo bisa diganti lewat sheet pemilih: ketik manual `owner/repo`, pilih dari repo yang
 * bisa diakses token, atau pilih dari riwayat repo yang pernah dipakai.
 */
@Composable
fun RepoScreen(
    viewModel: RepoViewModel,
    token: String,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val releases by viewModel.releases.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val errorMessage by viewModel.error.collectAsState()
    val showAll by viewModel.showAllReleases.collectAsState()
    val activeDownloads by viewModel.activeDownloads.collectAsState()
    val progressMap by viewModel.progressMap.collectAsState()
    val speedMap by viewModel.speedMap.collectAsState()
    val downloadErrors by viewModel.downloadErrors.collectAsState()
    val completedAssets by viewModel.completedAssets.collectAsState()
    val targetEvent by viewModel.targetEvent.collectAsState()
    val target = RepoPreferences.target

    var showRepoSsheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showAppSnackbar(message = message, tone = AppSnackbarTone.Error)
        viewModel.clearError()
    }

    LaunchedEffect(targetEvent) {
        when (val event = targetEvent) {
            null -> Unit
            is TargetEvent.Success -> {
                Feedback.confirm()
                showRepoSsheet = false
                snackbarHostState.showAppSnackbar(
                    message = "Repo aktif: ${event.fullName}",
                    tone = AppSnackbarTone.Success
                )
                viewModel.clearTargetEvent()
            }

            is TargetEvent.Failure -> {
                Feedback.error()
                snackbarHostState.showAppSnackbar(
                    message = event.message,
                    tone = AppSnackbarTone.Error
                )
                viewModel.clearTargetEvent()
            }
        }
    }

    LaunchedEffect(completedAssets) {
        val assetId = completedAssets.firstOrNull() ?: return@LaunchedEffect
        val asset = releases.asSequence().flatMap { it.assets }.firstOrNull { it.id == assetId }
        Feedback.downloadCompleted()
        snackbarHostState.showAppSnackbar(
            message = "Unduhan selesai: ${asset?.name ?: "aset"}",
            tone = AppSnackbarTone.Success
        )
        viewModel.consumeCompleted(assetId)
    }

    LaunchedEffect(downloadErrors) {
        val entry = downloadErrors.entries.firstOrNull() ?: return@LaunchedEffect
        Feedback.error()
        snackbarHostState.showAppSnackbar(
            message = entry.value,
            tone = AppSnackbarTone.Error
        )
        viewModel.dismissDownloadError(entry.key)
    }

    AppScreenScaffold(
        title = "Repo",
        subtitle = target.fullName,
        snackbarHostState = snackbarHostState,
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh(token, silent = true) },
        actions = {
            AppIconButton(
                icon = Icons.Rounded.SwapHoriz,
                contentDescription = "Ganti repo",
                onClick = { showRepoSsheet = true }
            )
            AppIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Muat ulang rilis",
                onClick = { viewModel.refresh(token) }
            )
        }
    ) { inner, scrollModifier ->
        val visible = if (showAll) releases else releases.take(3)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .then(scrollModifier),
            contentPadding = PaddingValues(
                start = AppSpacing.lg,
                end = AppSpacing.lg,
                top = inner.calculateTopPadding() + AppSpacing.sm,
                bottom = inner.calculateBottomPadding() + AppSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
        ) {
            item {
                RepoTargetCard(
                    target = target,
                    releaseCount = releases.size,
                    latestTag = releases.firstOrNull()?.tagName.orEmpty(),
                    onSwitch = { showRepoSsheet = true },
                    onOpenInBrowser = {
                        AppIntents.openUrl(context, "https://github.com/${target.fullName}/releases")
                    }
                )
            }

            item {
                AppSectionHeader(
                    title = "Rilis",
                    subtitle = if (releases.isEmpty()) {
                        "Belum ada rilis"
                    } else {
                        "${releases.size} rilis terbaru"
                    },
                    action = {
                        AppIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Muat ulang",
                            onClick = { viewModel.refresh(token) }
                        )
                    }
                )
            }

            when {
                isLoading && releases.isEmpty() -> item {
                    InlineLoading(message = "Memuat rilis ${target.fullName}…")
                }

                releases.isEmpty() -> item {
                    ExpressiveEmptyState(
                        title = "Tidak ada rilis",
                        message = "${target.fullName} belum punya rilis yang dipublikasikan. " +
                            "Kalau repo ini privat, pastikan token punya izin `repo`.",
                        polygon = AppPolygons.idle,
                        icon = Icons.Rounded.Tag,
                        action = {
                            AppButton(
                                text = "Coba repo lain",
                                onClick = { showRepoSsheet = true },
                                icon = Icons.Rounded.SwapHoriz
                            )
                        }
                    )
                }

                else -> {
                    items(visible, key = { it.id }) { release ->
                        ReleaseCard(
                            release = release,
                            modifier = Modifier.animateItem(),
                            isDownloaded = { asset -> viewModel.isDownloaded(asset) },
                            progressOf = { asset -> progressMap[asset.id] },
                            speedOf = { asset -> speedMap[asset.id] },
                            isActive = { asset -> asset.id in activeDownloads },
                            onDownload = { asset -> viewModel.startDownload(token, asset) },
                            onCancel = { asset -> viewModel.cancelDownload(asset) },
                            onInstall = { asset ->
                                val file = viewModel.downloadedFile(asset)
                                if (file == null) {
                                    scope.launch {
                                        snackbarHostState.showAppSnackbar(
                                            message = "File belum ada, unduh dulu.",
                                            tone = AppSnackbarTone.Error
                                        )
                                    }
                                } else {
                                    Feedback.install()
                                    val ok = AppIntents.installApk(context, file)
                                    if (!ok) {
                                        scope.launch {
                                            snackbarHostState.showAppSnackbar(
                                                message = "Tidak bisa membuka pemasang paket",
                                                tone = AppSnackbarTone.Error
                                            )
                                        }
                                    }
                                }
                            },
                            onShare = { asset ->
                                viewModel.downloadedFile(asset)?.let { file ->
                                    AppIntents.shareFile(context, file, asset.contentType)
                                }
                            },
                            onOpenInBrowser = { release ->
                                AppIntents.openUrl(context, release.htmlUrl)
                            }
                        )
                    }

                    if (releases.size > 3) {
                        item {
                            AppButton(
                                text = if (showAll) "Tampilkan lebih sedikit" else "Tampilkan semua (${releases.size})",
                                onClick = {
                                    Feedback.toggle(!showAll)
                                    viewModel.setShowAll(!showAll)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                style = AppButtonStyle.Tonal,
                                icon = if (showAll) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                feedback = FeedbackKind.None
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRepoSsheet) {
        RepoPickerSheet(
            token = token,
            viewModel = viewModel,
            onDismiss = { showRepoSsheet = false }
        )
    }
}

@Composable
private fun RepoTargetCard(
    target: RepoTarget,
    releaseCount: Int,
    latestTag: String,
    onSwitch: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    AppHeroCard(accent = MaterialTheme.colorScheme.primary) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            MorphIcon(
                polygon = AppPolygons.scan,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier.size(44.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = target.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        releaseCount == 0 -> "Memantau rilis repo ini"
                        latestTag.isNotBlank() -> "$releaseCount rilis · terbaru $latestTag"
                        else -> "$releaseCount rilis"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        VGap(AppSpacing.md)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            AppButton(
                text = "Ganti repo",
                onClick = onSwitch,
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.SwapHoriz
            )
            AppIconButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Buka rilis di GitHub",
                style = AppIconButtonStyle.Tonal,
                onClick = onOpenInBrowser
            )
        }
    }
}

@Composable
private fun ReleaseCard(
    release: ReleaseInfo,
    modifier: Modifier = Modifier,
    isDownloaded: (AssetInfo) -> Boolean,
    progressOf: (AssetInfo) -> Int?,
    speedOf: (AssetInfo) -> String?,
    isActive: (AssetInfo) -> Boolean,
    onDownload: (AssetInfo) -> Unit,
    onCancel: (AssetInfo) -> Unit,
    onInstall: (AssetInfo) -> Unit,
    onShare: (AssetInfo) -> Unit,
    onOpenInBrowser: (ReleaseInfo) -> Unit
) {
    var expanded by rememberSaveable(release.id) { mutableStateOf(false) }

    AppCard(modifier = modifier, contentPadding = PaddingValues(AppSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = release.tagName.ifBlank { release.name },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (release.isPrerelease) {
                        HGap(AppSpacing.xs)
                        AppOutlinedChip(label = "pre")
                    }
                }
                Text(
                    text = buildString {
                        append(Format.relative(release.publishedAt))
                        append(" · ")
                        append(Format.date(release.publishedAt))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppIconButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Buka rilis di GitHub",
                onClick = { onOpenInBrowser(release) }
            )
        }

        if (release.body.isNotBlank()) {
            VGap(AppSpacing.sm)
            Text(
                text = release.body.trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
            if (!expanded) {
                AppButton(
                    text = "Selengkapnya",
                    onClick = {
                        Feedback.tap()
                        expanded = true
                    },
                    style = AppButtonStyle.Text,
                    feedback = FeedbackKind.None
                )
            }
        }

        if (release.assets.isNotEmpty()) {
            VGap(AppSpacing.sm)
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                release.assets.forEach { asset ->
                    AssetRow(
                        asset = asset,
                        downloaded = isDownloaded(asset),
                        progress = progressOf(asset),
                        speed = speedOf(asset),
                        active = isActive(asset),
                        onDownload = { onDownload(asset) },
                        onCancel = { onCancel(asset) },
                        onInstall = { onInstall(asset) },
                        onShare = { onShare(asset) }
                    )
                }
            }
        } else {
            VGap(AppSpacing.sm)
            Text(
                text = "Rilis ini tidak punya file lampiran.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AssetRow(
    asset: AssetInfo,
    downloaded: Boolean,
    progress: Int?,
    speed: String?,
    active: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onShare: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xs)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(
                    imageVector = if (downloaded) Icons.Rounded.Check else Icons.Rounded.Download,
                    contentDescription = null,
                    tint = if (downloaded) AppStatus.success else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(Format.bytes(asset.size))
                            append(" · ")
                            append("${asset.downloadCount}x diunduh")
                            if (statusText(active, downloaded, progress) != null) {
                                append(" · ")
                                append(statusText(active, downloaded, progress))
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when {
                    active -> AppIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Batalkan unduhan",
                        feedback = FeedbackKind.Error,
                        onClick = onCancel
                    )

                    downloaded && asset.isApk -> {
                        AppIconButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = "Bagikan file",
                            onClick = onShare
                        )
                        AppButton(
                            text = "Pasang",
                            onClick = onInstall,
                            icon = Icons.Rounded.InstallMobile
                        )
                    }

                    downloaded -> AppButton(
                        text = "Buka",
                        onClick = onShare,
                        style = AppButtonStyle.Tonal,
                        icon = Icons.Rounded.Share,
                        feedback = FeedbackKind.None
                    )

                    else -> AppIconButton(
                        icon = Icons.Rounded.Download,
                        contentDescription = "Unduh ${asset.name}",
                        style = AppIconButtonStyle.Tonal,
                        onClick = onDownload
                    )
                }
            }

            if (active) {
                VGap(AppSpacing.xs)
                AppWavyProgress(progress = (progress ?: 0).coerceIn(0, 100) / 100f)
                if (!speed.isNullOrBlank()) {
                    Text(
                        text = speed,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun statusText(active: Boolean, downloaded: Boolean, progress: Int?): String? = when {
    active -> "Mengunduh ${progress ?: 0}%"
    downloaded -> "Siap dipasang"
    else -> null
}

@Composable
private fun RepoPickerSheet(
    token: String,
    viewModel: RepoViewModel,
    onDismiss: () -> Unit
) {
    val userRepos by viewModel.userRepos.collectAsState()
    val isReposLoading by viewModel.isReposLoading.collectAsState()
    val isApplying by viewModel.isApplyingTarget.collectAsState()

    var manual by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }

    val current = RepoPreferences.target
    val history = RepoPreferences.history
    val parsed = RepoTarget.parse(manual)

    LaunchedEffect(Unit) { viewModel.loadUserRepos(token) }

    AppBottomSheet(
        onDismissRequest = onDismiss,
        title = "Pilih repo",
        subtitle = "Rilis APK dibaca dari repo ini",
        leadingIcon = Icons.Rounded.Folder
    ) {
        AppTextField(
            value = manual,
            onValueChange = { manual = it },
            modifier = Modifier.fillMaxWidth(),
            label = "Owner/repo",
            placeholder = RepoTarget.Default.fullName,
            supportingText = if (manual.isNotBlank() && parsed == null) {
                "Format: owner/repo atau tautan GitHub"
            } else {
                "Contoh: ${RepoTarget.Default.fullName}"
            },
            isError = manual.isNotBlank() && parsed == null,
            leadingIcon = Icons.Rounded.Link
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            AppButton(
                text = "Kembalikan bawaan",
                onClick = {
                    Feedback.toggle(false)
                    viewModel.applyTarget(token, RepoTarget.Default)
                },
                modifier = Modifier.weight(1f),
                style = AppButtonStyle.Tonal,
                enabled = !isApplying && current != RepoTarget.Default,
                feedback = FeedbackKind.None
            )
            AppButton(
                text = "Pakai",
                onClick = { parsed?.let { viewModel.applyTarget(token, it) } },
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Check,
                enabled = parsed != null,
                loading = isApplying
            )
        }

        if (history.isNotEmpty()) {
            AppSectionHeader(title = "Riwayat", subtitle = "Repo yang pernah dibuka")
            ChipRow {
                history.forEach { item ->
                    AppOutlinedChip(
                        label = item.fullName,
                        leadingIcon = Icons.Rounded.History,
                        onClick = { viewModel.applyTarget(token, item) }
                    )
                }
            }
        }

        AppSectionHeader(
            title = "Repo dari token",
            subtitle = if (userRepos.isEmpty()) {
                "Memuat daftar repo…"
            } else {
                "${userRepos.size} repo terbaru"
            },
            action = {
                AppIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Muat ulang daftar repo",
                    onClick = { viewModel.reloadUserRepos(token) }
                )
            }
        )

        AppTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = "Cari repo",
            placeholder = "nama repo atau owner",
            singleLine = true
        )

        when {
            isReposLoading && userRepos.isEmpty() -> InlineLoading(message = "Mengambil repo dari token…")

            userRepos.isEmpty() -> Text(
                text = "Belum ada repo yang bisa dibaca. Pastikan token punya izin `repo`.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            else -> {
                val filtered = remember(userRepos, query) {
                    if (query.isBlank()) {
                        userRepos
                    } else {
                        userRepos.filter {
                            it.fullName.contains(query.trim(), ignoreCase = true) ||
                                it.description.contains(query.trim(), ignoreCase = true)
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = "Tidak ada repo yang cocok dengan \"$query\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(filtered.take(60), key = { it.id }) { repo ->
                            AppListRow(
                                title = repo.fullName,
                                subtitle = repo.description.ifBlank {
                                    listOfNotNull(
                                        repo.language.takeIf { it.isNotBlank() },
                                        "diperbarui ${Format.relative(repo.updatedAt)}"
                                    ).joinToString(" · ")
                                },
                                supportText = if (repo.isPrivate) "Privat" else "Publik",
                                leading = {
                                    MorphIcon(
                                        polygon = if (repo.fullName == current.fullName) {
                                            AppPolygons.success
                                        } else {
                                            AppPolygons.idle
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (repo.fullName == current.fullName) {
                                                    Icons.Rounded.Check
                                                } else {
                                                    Icons.Rounded.Folder
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        modifier = Modifier.size(36.dp)
                                    )
                                },
                                onClick = {
                                    viewModel.applyTarget(token, RepoTarget(repo.owner, repo.name))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
