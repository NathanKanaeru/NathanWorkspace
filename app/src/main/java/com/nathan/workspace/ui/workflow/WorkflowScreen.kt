package com.nathan.workspace.ui.workflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.graphics.shapes.RoundedPolygon
import com.nathan.workspace.api.JobInfo
import com.nathan.workspace.api.WorkflowRunInfo
import com.nathan.workspace.core.AppIntents
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.core.Format
import com.nathan.workspace.ui.components.AnimatedCount
import com.nathan.workspace.ui.components.AppBottomSheet
import com.nathan.workspace.ui.components.AppButton
import com.nathan.workspace.ui.components.AppButtonStyle
import com.nathan.workspace.ui.components.AppCard
import com.nathan.workspace.ui.components.AppChip
import com.nathan.workspace.ui.components.AppConfirmSheet
import com.nathan.workspace.ui.components.AppHeroCard
import com.nathan.workspace.ui.components.AppIconButton
import com.nathan.workspace.ui.components.AppIconButtonStyle
import com.nathan.workspace.ui.components.AppIndeterminateWavyProgress
import com.nathan.workspace.ui.components.AppListRow
import com.nathan.workspace.ui.components.AppScreenScaffold
import com.nathan.workspace.ui.components.AppSectionHeader
import com.nathan.workspace.ui.components.AppSnackbarTone
import com.nathan.workspace.ui.components.AppTextField
import com.nathan.workspace.ui.components.ChipRow
import com.nathan.workspace.ui.components.ExpressiveEmptyState
import com.nathan.workspace.ui.components.FeedbackKind
import com.nathan.workspace.ui.components.LivePill
import com.nathan.workspace.ui.components.MorphIcon
import com.nathan.workspace.ui.components.SkeletonCard
import com.nathan.workspace.ui.components.SkeletonLine
import com.nathan.workspace.ui.components.SkeletonRow
import com.nathan.workspace.ui.components.StatTile
import com.nathan.workspace.ui.components.StatusChip
import com.nathan.workspace.ui.components.VGap
import com.nathan.workspace.ui.components.showAppSnackbar
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus
import com.nathan.workspace.ui.theme.AppMotion
import com.nathan.workspace.ui.theme.LocalReducedMotion
import com.nathan.workspace.viewmodel.RerunEvent
import com.nathan.workspace.viewmodel.TriggerEvent
import com.nathan.workspace.viewmodel.WorkflowViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tab Workflow: satu kartu hero untuk run yang sedang berjalan, satu sheet untuk menempa
 * kode CRD, lalu riwayat run dengan aksi (log, batalkan, hapus) di bottom sheet.
 */
@Composable
fun WorkflowScreen(
    viewModel: WorkflowViewModel,
    token: String,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runs by viewModel.runs.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val isTriggering by viewModel.isTriggering.collectAsState()
    val isRerunning by viewModel.isRerunning.collectAsState()
    val rerunEvent by viewModel.rerunEvent.collectAsState()
    val errorMessage by viewModel.error.collectAsState()
    val triggerEvent by viewModel.triggerEvent.collectAsState()
    val reducedMotion = LocalReducedMotion.current

    var showCodeSheet by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    var logsRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var jobsRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var manageRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDeleteRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDeleteLogsRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmCancelRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmRerunFailedRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmRerunAllRunId by rememberSaveable { mutableStateOf<Long?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(RunFilter.Semua) }

    val activeRun = runs.firstOrNull { it.isActive }
    val latestRun = activeRun ?: runs.firstOrNull()
    val logsRun = runs.firstOrNull { it.id == logsRunId }
    val jobsRun = runs.firstOrNull { it.id == jobsRunId }
    val manageRun = runs.firstOrNull { it.id == manageRunId }
    val deleteRun = runs.firstOrNull { it.id == confirmDeleteRunId }
    val deleteLogsRun = runs.firstOrNull { it.id == confirmDeleteLogsRunId }

    // Statistik dari run yang sudah dimuat — tanpa request tambahan.
    val successCount = runs.count { it.conclusion == "success" }
    val failedCount = runs.count {
        it.status == "completed" && it.conclusion != null && it.conclusion != "success"
    }
    val activeCount = runs.count { it.isActive }
    val finishedCount = successCount + failedCount
    val successRate = if (finishedCount > 0) successCount * 100 / finishedCount else 0

    // Filter + pencarian dari daftar yang sudah dimuat.
    val filteredRuns = remember(runs, searchQuery, selectedFilter) {
        val query = searchQuery.trim().lowercase()
        runs.filter { run ->
            val matchesFilter = when (selectedFilter) {
                RunFilter.Semua -> true
                RunFilter.Berjalan -> run.isActive
                RunFilter.Sukses -> run.conclusion == "success"
                RunFilter.Gagal -> run.status == "completed" &&
                    (run.conclusion == "failure" || run.conclusion == "timed_out")
                RunFilter.Dibatalkan -> run.conclusion == "cancelled"
            }
            val matchesQuery = query.isEmpty() ||
                run.runNumber.toString().contains(query) ||
                run.displayTitle.lowercase().contains(query) ||
                run.headBranch.lowercase().contains(query) ||
                run.headSha.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }

    /** Salin tautan run lalu beri tahu lewat snackbar. */
    fun copyRunLink(run: WorkflowRunInfo) {
        AppIntents.copyText(context, "Tautan run", run.htmlUrl)
        Feedback.tap()
        scope.launch {
            snackbarHostState.showAppSnackbar(
                message = "Tautan run #${run.runNumber} disalin",
                tone = AppSnackbarTone.Success
            )
        }
    }

    // Pesan error/sukses dari ViewModel.
    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        val isInfo = message.contains("dihapus")
        snackbarHostState.showAppSnackbar(
            message = message,
            tone = if (isInfo) AppSnackbarTone.Success else AppSnackbarTone.Error
        )
        // Saat daftar masih kosong, pesan dipertahankan untuk blok error inline
        // ("Coba lagi") di bawah; kalau tidak, snackbar saja sudah cukup.
        if (runs.isNotEmpty()) viewModel.clearError()
    }

    // Hasil rerun (job gagal / seluruh run).
    LaunchedEffect(rerunEvent) {
        when (val event = rerunEvent) {
            null -> Unit
            is RerunEvent.Success -> {
                Feedback.confirm()
                snackbarHostState.showAppSnackbar(
                    message = event.message,
                    tone = AppSnackbarTone.Success
                )
                viewModel.consumeRerunEvent()
            }

            is RerunEvent.Failure -> {
                Feedback.error()
                snackbarHostState.showAppSnackbar(
                    message = event.message,
                    tone = AppSnackbarTone.Error
                )
                viewModel.consumeRerunEvent()
            }
        }
    }

    // Hasil dispatch workflow.
    LaunchedEffect(triggerEvent) {
        when (val event = triggerEvent) {
            null -> Unit
            TriggerEvent.Success -> {
                Feedback.confirm()
                showCodeSheet = false
                code = ""
                snackbarHostState.showAppSnackbar(
                    message = "Workflow dijalankan. Menunggu run baru muncul…",
                    tone = AppSnackbarTone.Success
                )
                viewModel.consumeTriggerEvent()
            }

            is TriggerEvent.Failure -> {
                Feedback.error()
                snackbarHostState.showAppSnackbar(
                    message = event.message,
                    tone = AppSnackbarTone.Error
                )
                viewModel.consumeTriggerEvent()
            }
        }
    }

    AppScreenScaffold(
        title = "Workflow",
        subtitle = "BagasZkyn/studentcolab · student.yml",
        snackbarHostState = snackbarHostState,
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.pullRefresh(token) },
        actions = {
            AppIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Muat ulang riwayat",
                onClick = { viewModel.refreshRuns(token) },
                modifier = Modifier.size(48.dp)
            )
        }
    ) { inner, scrollModifier ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(scrollModifier),
            contentPadding = PaddingValues(
                start = AppSpacing.lg,
                end = AppSpacing.lg,
                top = inner.calculateTopPadding() + AppSpacing.sm,
                bottom = inner.calculateBottomPadding() + AppSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
        ) {
            if (isLoading && runs.isEmpty()) {
                items(3) {
                    SkeletonCard()
                }
            }

            if (errorMessage != null && runs.isEmpty() && !isLoading) {
                item {
                    AppCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentPadding = PaddingValues(AppSpacing.md)
                    ) {
                        Text(
                            text = "Gagal memuat riwayat",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        VGap(AppSpacing.xs)
                        Text(
                            text = errorMessage ?: "Terjadi kesalahan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        VGap(AppSpacing.sm)
                        AppButton(
                            text = "Coba lagi",
                            onClick = { viewModel.refreshRuns(token) },
                            icon = Icons.Rounded.Refresh,
                            feedback = FeedbackKind.None
                        )
                    }
                }
            }

            if (runs.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            StatTile(
                                label = "Total",
                                value = runs.size.toString(),
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.History,
                                animatedValue = runs.size
                            )
                            StatTile(
                                label = "Sukses",
                                value = successCount.toString(),
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Check,
                                accent = AppStatus.success,
                                animatedValue = successCount
                            )
                            StatTile(
                                label = "Gagal",
                                value = failedCount.toString(),
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Close,
                                accent = AppStatus.failure,
                                animatedValue = failedCount
                            )
                            StatTile(
                                label = "Berjalan",
                                value = activeCount.toString(),
                                modifier = Modifier.weight(1f),
                                icon = Icons.Rounded.Schedule,
                                accent = AppStatus.running,
                                animatedValue = activeCount
                            )
                        }
                        AppCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(
                                horizontal = AppSpacing.md,
                                vertical = AppSpacing.sm
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
                            ) {
                                Text(
                                    text = "Tingkat keberhasilan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                AnimatedCount(
                                    value = successRate,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "%",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "($successCount dari $finishedCount selesai)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                HeroRunCard(
                    run = latestRun,
                    isActive = activeRun != null,
                    onLogs = { latestRun?.let { logsRunId = it.id } },
                    onOpenInBrowser = { latestRun?.let { AppIntents.openUrl(context, it.htmlUrl) } },
                    onCopyLink = { latestRun?.let { copyRunLink(it) } },
                    onCancel = { latestRun?.let { confirmCancelRunId = it.id } },
                    onStart = { showCodeSheet = true }
                )
            }

            item {
                AppCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(AppSpacing.md)
                ) {
                    AppButton(
                        text = "Jalankan workflow",
                        onClick = { showCodeSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.PlayArrow,
                        loading = isTriggering
                    )
                    VGap(AppSpacing.sm)
                    Text(
                        text = "Tempel kode akses CRD satu baris, lalu jalankan. Kode dikirim sebagai input workflow `student_code`.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                AppTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Cari run…",
                    leadingIcon = Icons.Rounded.Search,
                    singleLine = true
                )
            }

            item {
                ChipRow {
                    for (filter in RunFilter.entries) {
                        AppChip(
                            label = filter.label,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter }
                        )
                    }
                }
            }

            item {
                AppSectionHeader(
                    title = "Riwayat",
                    subtitle = "${filteredRuns.size} dari ${runs.size} run",
                    action = {
                        AppIconButton(
                            icon = Icons.Rounded.History,
                            contentDescription = "Segarkan",
                            style = AppIconButtonStyle.Tonal,
                            onClick = { viewModel.refreshRuns(token) },
                            modifier = Modifier.size(48.dp)
                        )
                    }
                )
            }

            if (runs.isEmpty() && !isLoading) {
                item {
                    ExpressiveEmptyState(
                        title = "Belum ada run",
                        message = "Jalankan workflow pertama untuk melihat riwayatnya di sini.",
                        polygon = AppPolygons.idle,
                        icon = Icons.Rounded.Bolt,
                        action = {
                            AppButton(
                                text = "Jalankan sekarang",
                                onClick = { showCodeSheet = true },
                                icon = Icons.Rounded.PlayArrow
                            )
                        }
                    )
                }
            } else if (filteredRuns.isEmpty() && !isLoading) {
                item {
                    ExpressiveEmptyState(
                        title = "Tidak ada run yang cocok",
                        message = "Coba kata kunci lain atau ubah filter yang dipilih.",
                        polygon = AppPolygons.idle,
                        icon = Icons.Rounded.Search,
                        action = {
                            AppButton(
                                text = "Hapus filter",
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = RunFilter.Semua
                                },
                                style = AppButtonStyle.Tonal,
                                feedback = FeedbackKind.None
                            )
                        }
                    )
                }
            } else {
                itemsIndexed(filteredRuns, key = { _, run -> run.id }) { index, run ->
                    val delay = if (reducedMotion) 0 else (index * 60).coerceAtMost(450)
                    val duration = if (reducedMotion) 0 else AppMotion.Medium3
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(
                            animationSpec = AppMotion.value(
                                durationMillis = duration,
                                delayMillis = delay
                            )
                        ) + slideInVertically(
                            initialOffsetY = { it / 4 },
                            animationSpec = AppMotion.value(
                                durationMillis = duration,
                                delayMillis = delay
                            )
                        ),
                        exit = ExitTransition.None,
                        modifier = Modifier.animateItem()
                    ) {
                        RunCard(
                            run = run,
                            onOpen = { logsRunId = run.id },
                            onManage = { manageRunId = run.id },
                            onOpenInBrowser = { AppIntents.openUrl(context, run.htmlUrl) }
                        )
                    }
                }
            }
        }
    }

    if (showCodeSheet) {
        CodeSheet(
            code = code,
            onCodeChange = { code = it },
            isTriggering = isTriggering,
            onDismiss = { if (!isTriggering) showCodeSheet = false },
            onRun = {
                val value = code.trim()
                if (value.isNotBlank()) viewModel.startRun(value, token)
            }
        )
    }

    logsRun?.let { run ->
        LogsSheet(
            run = run,
            token = token,
            viewModel = viewModel,
            onDismiss = { logsRunId = null }
        )
    }

    jobsRun?.let { run ->
        JobsSheet(
            run = run,
            token = token,
            viewModel = viewModel,
            isRerunning = isRerunning,
            onRerunFailed = { confirmRerunFailedRunId = run.id },
            onRerunAll = { confirmRerunAllRunId = run.id },
            onDismiss = { jobsRunId = null }
        )
    }

    manageRun?.let { run ->
        AppBottomSheet(
            onDismissRequest = { manageRunId = null },
            title = "Kelola run #${run.runNumber}",
            subtitle = "Status: ${run.status}" + (run.conclusion?.let { " · $it" } ?: ""),
            leadingIcon = Icons.Rounded.MoreVert
        ) {
            AppListRow(
                title = "Lihat job",
                subtitle = "Job, langkah, dan log per job",
                leading = { RowIcon(AppPolygons.scan, Icons.Rounded.Work) },
                onClick = {
                    manageRunId = null
                    jobsRunId = run.id
                }
            )
            AppListRow(
                title = "Lihat log",
                subtitle = "Job dan langkah dari run ini",
                leading = { RowIcon(AppPolygons.idle, Icons.Rounded.Terminal) },
                onClick = {
                    manageRunId = null
                    logsRunId = run.id
                }
            )
            AppListRow(
                title = "Buka di GitHub",
                subtitle = "Lihat detail run di browser",
                leading = {
                    RowIcon(AppPolygons.scan, Icons.AutoMirrored.Rounded.OpenInNew)
                },
                onClick = {
                    AppIntents.openUrl(context, run.htmlUrl)
                    manageRunId = null
                }
            )
            AppListRow(
                title = "Salin tautan",
                subtitle = "Salin tautan run ke papan klip",
                leading = { RowIcon(AppPolygons.export, Icons.Rounded.ContentCopy) },
                onClick = {
                    copyRunLink(run)
                    manageRunId = null
                }
            )
            if (run.status == "completed") {
                if (run.conclusion != "success") {
                    AppListRow(
                        title = "Jalankan ulang yang gagal",
                        subtitle = "Hanya job yang gagal yang diulang",
                        leading = { RowIcon(AppPolygons.running, Icons.Rounded.Replay) },
                        onClick = {
                            confirmRerunFailedRunId = run.id
                            manageRunId = null
                        }
                    )
                }
                AppListRow(
                    title = "Jalankan ulang semua",
                    subtitle = "Seluruh job dijalankan ulang dari awal",
                    leading = { RowIcon(AppPolygons.running, Icons.Rounded.Replay) },
                    onClick = {
                        confirmRerunAllRunId = run.id
                        manageRunId = null
                    }
                )
            }
            if (run.isActive) {
                AppListRow(
                    title = "Batalkan run",
                    subtitle = "Hentikan run yang sedang berjalan",
                    leading = { RowIcon(AppPolygons.failure, Icons.Rounded.Cancel) },
                    onClick = {
                        confirmCancelRunId = run.id
                        manageRunId = null
                    }
                )
            }
            AppListRow(
                title = "Hapus log",
                subtitle = "Log run dihapus, riwayat tetap ada",
                leading = { RowIcon(AppPolygons.idle, Icons.Rounded.Delete) },
                onClick = {
                    confirmDeleteLogsRunId = run.id
                    manageRunId = null
                }
            )
            AppListRow(
                title = "Hapus run",
                subtitle = "Tindakan ini tidak bisa dibatalkan",
                leading = { RowIcon(AppPolygons.failure, Icons.Rounded.Delete) },
                onClick = {
                    confirmDeleteRunId = run.id
                    manageRunId = null
                }
            )
        }
    }

    val rerunFailedRun = runs.firstOrNull { it.id == confirmRerunFailedRunId }
    if (rerunFailedRun != null) {
        AppConfirmSheet(
            title = "Jalankan ulang job yang gagal?",
            message = "Hanya job yang gagal dari run #${rerunFailedRun.runNumber} yang dijalankan ulang. Job yang sukses tidak diulang.",
            confirmLabel = "Jalankan ulang",
            dismissLabel = "Batal",
            leadingIcon = Icons.Rounded.Replay,
            onConfirm = {
                viewModel.rerunFailedJobs(token, rerunFailedRun.id)
                confirmRerunFailedRunId = null
                jobsRunId = null
                manageRunId = null
            },
            onDismiss = { confirmRerunFailedRunId = null }
        )
    }

    val rerunAllRun = runs.firstOrNull { it.id == confirmRerunAllRunId }
    if (rerunAllRun != null) {
        AppConfirmSheet(
            title = "Jalankan ulang run #${rerunAllRun.runNumber}?",
            message = "Seluruh job dijalankan ulang dari awal. Run yang lama tetap tersimpan di riwayat.",
            confirmLabel = "Jalankan ulang",
            dismissLabel = "Batal",
            leadingIcon = Icons.Rounded.Replay,
            onConfirm = {
                viewModel.rerunRun(token, rerunAllRun.id)
                confirmRerunAllRunId = null
                jobsRunId = null
                manageRunId = null
            },
            onDismiss = { confirmRerunAllRunId = null }
        )
    }

    val cancelRun = runs.firstOrNull { it.id == confirmCancelRunId }
    if (cancelRun != null) {
        AppConfirmSheet(
            title = "Batalkan run #${cancelRun.runNumber}?",
            message = "Run yang dibatalkan tidak bisa dilanjutkan lagi. Kamu bisa menjalankan ulang kapan saja.",
            confirmLabel = "Batalkan",
            dismissLabel = "Biarkan",
            destructive = true,
            leadingIcon = Icons.Rounded.Cancel,
            onConfirm = {
                viewModel.cancelRun(token, cancelRun.id)
                confirmCancelRunId = null
            },
            onDismiss = { confirmCancelRunId = null }
        )
    }

    if (deleteRun != null) {
        AppConfirmSheet(
            title = "Hapus run #${deleteRun.runNumber}?",
            message = "Run beserta seluruh job dan lognya akan dihapus dari GitHub.",
            confirmLabel = "Hapus run",
            destructive = true,
            leadingIcon = Icons.Rounded.Delete,
            onConfirm = {
                viewModel.deleteRun(token, deleteRun.id)
                confirmDeleteRunId = null
            },
            onDismiss = { confirmDeleteRunId = null }
        )
    }

    if (deleteLogsRun != null) {
        AppConfirmSheet(
            title = "Hapus log run #${deleteLogsRun.runNumber}?",
            message = "Log akan dihapus dari GitHub. Riwayat run tetap tersimpan.",
            confirmLabel = "Hapus log",
            destructive = true,
            leadingIcon = Icons.Rounded.Delete,
            onConfirm = {
                viewModel.deleteRunLogs(token, deleteLogsRun.id)
                confirmDeleteLogsRunId = null
            },
            onDismiss = { confirmDeleteLogsRunId = null }
        )
    }
}

/** Filter daftar riwayat — state lokal layar, bukan request baru. */
private enum class RunFilter(val label: String) {
    Semua("Semua"),
    Berjalan("Berjalan"),
    Sukses("Sukses"),
    Gagal("Gagal"),
    Dibatalkan("Dibatalkan")
}

@Composable
private fun RowIcon(polygon: RoundedPolygon, icon: ImageVector) {
    MorphIcon(
        polygon = polygon,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        },
        modifier = Modifier.size(40.dp)
    )
}

@Composable
private fun HeroRunCard(
    run: WorkflowRunInfo?,
    isActive: Boolean,
    onLogs: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onCancel: () -> Unit,
    onStart: () -> Unit
) {
    val tone = AppStatus.tone(run?.status, run?.conclusion)
    AppHeroCard(
        accent = tone.accent,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            MorphIcon(
                polygon = when {
                    isActive -> AppPolygons.running
                    run?.conclusion == "success" -> AppPolygons.success
                    run?.conclusion == null -> AppPolygons.idle
                    else -> AppPolygons.failure
                },
                icon = {
                    Icon(
                        imageVector = if (isActive) Icons.Rounded.Schedule else Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = tone.accent,
                        modifier = Modifier.size(24.dp)
                    )
                },
                modifier = Modifier.size(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        run == null -> "Belum ada run"
                        isActive -> "Run #${run.runNumber} berjalan"
                        else -> "Run #${run.runNumber}"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        run == null -> "Jalankan workflow untuk memulai"
                        isActive -> "Dimulai ${Format.relative(run.createdAt)}"
                        else -> "${Format.relative(run.createdAt)} · ${Format.duration(run.createdAt, run.updatedAt) ?: "-"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (run != null) {
                StatusChip(tone = tone)
            }
        }

        if (isActive) {
            VGap(AppSpacing.md)
            AppIndeterminateWavyProgress()
            VGap(AppSpacing.sm)
            LivePill(label = "Berjalan sekarang", accent = AppStatus.running)
        }

        VGap(AppSpacing.md)

        if (run == null) {
            AppButton(
                text = "Jalankan workflow",
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.PlayArrow
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                AppButton(
                    text = "Lihat log",
                    onClick = onLogs,
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Terminal,
                    feedback = FeedbackKind.Tap
                )
                AppIconButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Buka di GitHub",
                    style = AppIconButtonStyle.Tonal,
                    onClick = onOpenInBrowser,
                    modifier = Modifier.size(48.dp)
                )
                AppIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    contentDescription = "Salin tautan run",
                    style = AppIconButtonStyle.Tonal,
                    onClick = onCopyLink,
                    modifier = Modifier.size(48.dp)
                )
                if (isActive) {
                    AppIconButton(
                        icon = Icons.Rounded.Cancel,
                        contentDescription = "Batalkan run",
                        style = AppIconButtonStyle.Tonal,
                        feedback = FeedbackKind.Error,
                        onClick = onCancel,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RunCard(
    run: WorkflowRunInfo,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onManage: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    val tone = AppStatus.tone(run.status, run.conclusion)
    AppCard(
        modifier = modifier,
        onClick = onOpen,
        contentPadding = PaddingValues(AppSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Run #${run.runNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = run.displayTitle.ifBlank { run.headBranch.ifBlank { "workflow_dispatch" } },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusChip(tone = tone)
        }

        VGap(AppSpacing.sm)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${Format.relative(run.createdAt)} · ${Format.duration(run.createdAt, run.updatedAt) ?: "-"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AppIconButton(
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Buka di GitHub",
                onClick = onOpenInBrowser,
                modifier = Modifier.size(48.dp)
            )
            AppIconButton(
                icon = Icons.Rounded.Terminal,
                contentDescription = "Lihat log",
                onClick = onOpen,
                modifier = Modifier.size(48.dp)
            )
            AppIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = "Kelola run",
                onClick = onManage,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}

@Composable
private fun CodeSheet(
    code: String,
    onCodeChange: (String) -> Unit,
    isTriggering: Boolean,
    onDismiss: () -> Unit,
    onRun: () -> Unit
) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        title = "Jalankan workflow",
        subtitle = "BagasZkyn/studentcolab · student.yml",
        leadingIcon = Icons.Rounded.Bolt
    ) {
        AppTextField(
            value = code,
            onValueChange = onCodeChange,
            modifier = Modifier.fillMaxWidth(),
            label = "Kode akses CRD",
            placeholder = "Tempel kode akses komputer di sini…",
            supportingText = "Kode ini dikirim ke workflow sebagai input `student_code`.",
            enabled = !isTriggering,
            singleLine = false,
            minLines = 4,
            maxLines = 8,
            textStyle = MaterialTheme.typography.bodyMedium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            AppButton(
                text = "Batal",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = AppButtonStyle.Tonal,
                feedback = FeedbackKind.None,
                enabled = !isTriggering
            )
            AppButton(
                text = "Jalankan",
                onClick = onRun,
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.PlayArrow,
                loading = isTriggering,
                enabled = code.isNotBlank()
            )
        }
    }
}

@Composable
private fun LogsSheet(
    run: WorkflowRunInfo,
    token: String,
    viewModel: WorkflowViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var logs by remember(run.id) { mutableStateOf<String?>(null) }
    var isLoading by remember(run.id) { mutableStateOf(true) }
    var loadedAt by remember(run.id) { mutableStateOf(0L) }

    LaunchedEffect(run.id, loadedAt) {
        isLoading = true
        logs = viewModel.fetchLogs(token, run.id)
        isLoading = false
    }

    // Run yang masih berjalan: log ikut diperbarui tiap 6 detik.
    LaunchedEffect(run.id, run.isActive) {
        while (run.isActive) {
            delay(6_000)
            loadedAt = System.currentTimeMillis()
        }
    }

    AppBottomSheet(
        onDismissRequest = onDismiss,
        title = "Log run #${run.runNumber}",
        subtitle = "Diperbarui ${Format.relative(run.updatedAt)}",
        leadingIcon = Icons.Rounded.Terminal
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 420.dp)
        ) {
            when {
                isLoading && logs == null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.9f))
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.7f))
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.85f))
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.6f))
                    }
                }

                else -> {
                    Text(
                        text = logs ?: "Log tidak tersedia.",
                        style = com.nathan.workspace.ui.theme.AppCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        if (isLoading && logs != null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            AppButton(
                text = "Salin log",
                onClick = {
                    AppIntents.copyText(context, "Log run #${run.runNumber}", logs.orEmpty())
                    Feedback.tap()
                },
                modifier = Modifier.weight(1f),
                style = AppButtonStyle.Tonal,
                icon = Icons.Rounded.ContentCopy,
                enabled = !logs.isNullOrBlank(),
                feedback = FeedbackKind.None
            )
            AppButton(
                text = "Segarkan",
                onClick = { loadedAt = System.currentTimeMillis() },
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Refresh,
                feedback = FeedbackKind.None
            )
        }
    }
}

@Composable
private fun JobsSheet(
    run: WorkflowRunInfo,
    token: String,
    viewModel: WorkflowViewModel,
    isRerunning: Boolean,
    onRerunFailed: () -> Unit,
    onRerunAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val jobs by viewModel.jobs.collectAsState()
    val jobsLoading by viewModel.jobsLoading.collectAsState()
    val jobsError by viewModel.jobsError.collectAsState()
    val jobLogs by viewModel.jobLogs.collectAsState()
    val jobLogsLoading by viewModel.jobLogsLoading.collectAsState()
    var expandedJobId by remember(run.id) { mutableStateOf<Long?>(null) }

    LaunchedEffect(run.id) {
        viewModel.loadJobs(token, run.id)
    }

    // Log hanya dimuat untuk job yang dibuka.
    LaunchedEffect(expandedJobId) {
        val jobId = expandedJobId ?: return@LaunchedEffect
        viewModel.loadJobLogs(token, jobId)
    }

    DisposableEffect(run.id) {
        onDispose { viewModel.clearJobs() }
    }

    AppBottomSheet(
        onDismissRequest = onDismiss,
        title = "Job run #${run.runNumber}",
        subtitle = if (jobs.isEmpty()) null else "${jobs.size} job",
        leadingIcon = Icons.Rounded.Work
    ) {
        when {
            jobsLoading && jobs.isEmpty() -> {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    repeat(3) { SkeletonRow() }
                }
            }

            jobsError != null -> {
                Text(
                    text = jobsError ?: "Gagal memuat job",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppButton(
                    text = "Coba lagi",
                    onClick = { viewModel.loadJobs(token, run.id) },
                    style = AppButtonStyle.Tonal,
                    icon = Icons.Rounded.Refresh,
                    feedback = FeedbackKind.None
                )
            }

            jobs.isEmpty() -> {
                Text(
                    text = "Belum ada job untuk run ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    for (job in jobs) {
                        JobCard(
                            job = job,
                            expanded = expandedJobId == job.id,
                            logText = jobLogs[job.id],
                            logLoading = job.id in jobLogsLoading,
                            onToggle = {
                                expandedJobId = if (expandedJobId == job.id) null else job.id
                            },
                            onCopyLog = {
                                AppIntents.copyText(
                                    context,
                                    "Log job ${job.name}",
                                    jobLogs[job.id].orEmpty()
                                )
                                Feedback.tap()
                            }
                        )
                    }
                }
            }
        }

        if (run.status == "completed") {
            VGap(AppSpacing.sm)
            if (run.conclusion != "success") {
                AppButton(
                    text = "Jalankan ulang yang gagal",
                    onClick = onRerunFailed,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Rounded.Replay,
                    loading = isRerunning,
                    feedback = FeedbackKind.None
                )
                VGap(AppSpacing.sm)
            }
            AppButton(
                text = "Jalankan ulang semua",
                onClick = onRerunAll,
                modifier = Modifier.fillMaxWidth(),
                style = AppButtonStyle.Tonal,
                icon = Icons.Rounded.Replay,
                loading = isRerunning,
                feedback = FeedbackKind.None
            )
        }
    }
}

@Composable
private fun JobCard(
    job: JobInfo,
    expanded: Boolean,
    logText: String?,
    logLoading: Boolean,
    onToggle: () -> Unit,
    onCopyLog: () -> Unit
) {
    val tone = AppStatus.tone(job.status, job.conclusion)
    val doneSteps = job.steps.count { it.status == "completed" }
    val durationText = when (job.status) {
        "completed" -> Format.duration(job.startedAt, job.completedAt) ?: "-"
        "in_progress" -> "Berjalan"
        else -> "Menunggu"
    }
    val stepsText = if (job.steps.isNotEmpty()) " · $doneSteps/${job.steps.size} langkah" else ""

    AppCard(
        onClick = onToggle,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentPadding = PaddingValues(AppSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$durationText$stepsText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusChip(tone = tone)
        }

        if (expanded) {
            VGap(AppSpacing.sm)
            when {
                logLoading && logText == null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.9f))
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.65f))
                        SkeletonLine(modifier = Modifier.fillMaxWidth(0.8f))
                    }
                }

                logText != null -> {
                    val shown = logText.take(2000)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 320.dp)
                    ) {
                        Text(
                            text = shown,
                            style = com.nathan.workspace.ui.theme.AppCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                        )
                    }
                    if (logText.length > 2000) {
                        VGap(AppSpacing.xs)
                        Text(
                            text = "… (${logText.length - 2000} karakter lagi tidak ditampilkan)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    VGap(AppSpacing.sm)
                    AppButton(
                        text = "Salin log",
                        onClick = onCopyLog,
                        style = AppButtonStyle.Tonal,
                        icon = Icons.Rounded.ContentCopy,
                        enabled = logText.isNotBlank(),
                        feedback = FeedbackKind.None
                    )
                }
            }
        }
    }
}
