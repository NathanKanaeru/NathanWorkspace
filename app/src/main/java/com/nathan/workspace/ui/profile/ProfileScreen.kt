package com.nathan.workspace.ui.profile

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nathan.workspace.BuildConfig
import com.nathan.workspace.LoginActivity
import com.nathan.workspace.R
import com.nathan.workspace.core.AppIntents
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.core.Format
import com.nathan.workspace.core.rememberRemoteAvatar
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.AppThemeMode
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.ui.components.AppButton
import com.nathan.workspace.ui.components.AppButtonStyle
import com.nathan.workspace.ui.components.AppConfirmSheet
import com.nathan.workspace.ui.components.AppHeroCard
import com.nathan.workspace.ui.components.AppIconButton
import com.nathan.workspace.ui.components.AppIconButtonStyle
import com.nathan.workspace.ui.components.AppKeyValueRow
import com.nathan.workspace.ui.components.AppListRow
import com.nathan.workspace.ui.components.AppScreenScaffold
import com.nathan.workspace.ui.components.AppSectionCard
import com.nathan.workspace.ui.components.AppSnackbarTone
import com.nathan.workspace.ui.components.AppSwitchRow
import com.nathan.workspace.ui.components.AppTextDialog
import com.nathan.workspace.ui.components.FeedbackKind
import com.nathan.workspace.ui.components.MorphIcon
import com.nathan.workspace.ui.components.RowChevron
import com.nathan.workspace.ui.components.StatTile
import com.nathan.workspace.ui.components.VGap
import com.nathan.workspace.ui.components.appClickable
import com.nathan.workspace.ui.components.showAppSnackbar
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus
import com.nathan.workspace.ui.theme.FullPillShape
import com.nathan.workspace.ui.theme.motionSpatial
import com.nathan.workspace.viewmodel.RepoViewModel
import com.nathan.workspace.viewmodel.WorkflowViewModel
import kotlinx.coroutines.launch

/**
 * Tab Profil: identitas GitHub, ringkasan aktivitas, pengaturan tema/suara/getaran,
 * penyimpanan, repo yang dipantau, dan keluar.
 */
@Composable
fun ProfileScreen(
    workflowViewModel: WorkflowViewModel,
    repoViewModel: RepoViewModel,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    val login = prefs.getString("github_login", "").orEmpty()
    val name = prefs.getString("github_name", "").orEmpty()
    val bio = prefs.getString("github_bio", "").orEmpty()
    val avatarUrl = prefs.getString("github_avatar", "").orEmpty()
    val joined = prefs.getString("github_joined", "").orEmpty()
    val publicRepos = prefs.getString("github_repos", "0")?.toIntOrNull() ?: 0
    val followers = prefs.getString("github_followers", "0")?.toIntOrNull() ?: 0
    val following = prefs.getString("github_following", "0")?.toIntOrNull() ?: 0

    val runs by workflowViewModel.runs.collectAsState()
    val releases by repoViewModel.releases.collectAsState()

    var storageRefresh by remember { mutableIntStateOf(0) }
    val storage = remember(storageRefresh) {
        repoViewModel.downloadedFileCount() to repoViewModel.downloadedBytes()
    }

    var showLicenses by remember { mutableStateOf(false) }
    var showLogout by remember { mutableStateOf(false) }
    var showClearDownloads by remember { mutableStateOf(false) }

    val successCount = runs.count { it.conclusion == "success" }
    val failureCount = runs.count {
        it.conclusion == "failure" || it.conclusion == "timed_out" || it.conclusion == "startup_failure"
    }
    val avatar = rememberRemoteAvatar(avatarUrl)

    AppScreenScaffold(
        title = "Profil",
        subtitle = if (login.isBlank()) "Belum masuk" else "@$login",
        snackbarHostState = snackbarHostState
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
            item {
                AppHeroCard(accent = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatar != null) {
                                Image(
                                    bitmap = avatar,
                                    contentDescription = "Avatar $login",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_github_mark),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name.ifBlank { login.ifBlank { "Pengguna GitHub" } },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (login.isBlank()) "Token belum tersimpan" else "@$login",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (joined.isNotBlank()) {
                                Text(
                                    text = "Bergabung ${Format.date(joined)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (bio.isNotBlank()) {
                        VGap(AppSpacing.sm)
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    VGap(AppSpacing.md)
                    AppButton(
                        text = "Buka profil GitHub",
                        onClick = {
                            AppIntents.openUrl(
                                context,
                                if (login.isBlank()) "https://github.com" else "https://github.com/$login"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        style = AppButtonStyle.Tonal,
                        feedback = FeedbackKind.None
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    StatTile(
                        label = "Repo",
                        value = publicRepos.toString(),
                        icon = Icons.Rounded.Folder,
                        animatedValue = publicRepos,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Pengikut",
                        value = followers.toString(),
                        icon = Icons.Rounded.Person,
                        animatedValue = followers,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Mengikuti",
                        value = following.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        animatedValue = following,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                AppSectionCard(
                    title = "Ringkasan aktivitas",
                    subtitle = "Dari data yang sedang ditampilkan aplikasi"
                ) {
                    AppKeyValueRow(
                        label = "Run dipantau",
                        value = runs.size.toString(),
                        leading = { RowLeading(Icons.Rounded.Bolt, AppStatus.running) }
                    )
                    AppKeyValueRow(
                        label = "Run sukses",
                        value = successCount.toString(),
                        leading = { RowLeading(Icons.Rounded.CheckCircle, AppStatus.success) },
                        valueColor = AppStatus.success
                    )
                    AppKeyValueRow(
                        label = "Run gagal",
                        value = failureCount.toString(),
                        leading = { RowLeading(Icons.Rounded.Bolt, AppStatus.failure) },
                        valueColor = if (failureCount > 0) AppStatus.failure else MaterialTheme.colorScheme.onSurface
                    )
                    AppKeyValueRow(
                        label = "Rilis repo aktif",
                        value = releases.size.toString(),
                        leading = { RowLeading(Icons.Rounded.Folder, MaterialTheme.colorScheme.primary) }
                    )
                    AppKeyValueRow(
                        label = "Unduhan tersimpan",
                        value = "${storage.first} file · ${Format.bytes(storage.second)}",
                        leading = { RowLeading(Icons.Rounded.Download, MaterialTheme.colorScheme.primary) },
                        monospace = false
                    )
                }
            }

            item {
                AppSectionCard(
                    title = "Tampilan",
                    subtitle = "Tema mengikuti sistem secara bawaan"
                ) {
                    ThemeSegmentedControl(
                        selected = AppSettings.themeMode,
                        onSelect = { mode ->
                            Feedback.toggle(mode != AppThemeMode.System)
                            AppSettings.selectTheme(mode)
                        }
                    )
                    VGap(AppSpacing.sm)
                    Text(
                        text = "Mode gelap memakai palet utama aplikasi; mode terang memakai " +
                            "padanan terangnya dengan kontras yang sama.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                AppSectionCard(
                    title = "Suara & getaran",
                    subtitle = "Umpan balik halus untuk setiap aksi"
                ) {
                    AppSwitchRow(
                        title = "Efek suara",
                        subtitle = "Bunyi pendek saat tombol, navigasi, dan unduhan",
                        checked = AppSettings.soundEnabled,
                        leading = { RowLeading(Icons.Rounded.VolumeUp, MaterialTheme.colorScheme.primary) },
                        onCheckedChange = { enabled ->
                            AppSettings.setSound(enabled)
                            Feedback.toggle(enabled)
                        }
                    )
                    AppSwitchRow(
                        title = "Getaran",
                        subtitle = "Haptik halus mengikuti aksi yang sama",
                        checked = AppSettings.hapticsEnabled,
                        leading = { RowLeading(Icons.Rounded.Vibration, MaterialTheme.colorScheme.primary) },
                        onCheckedChange = { enabled ->
                            AppSettings.setHaptics(enabled)
                            Feedback.toggle(enabled)
                        }
                    )
                    AppListRow(
                        title = "Uji umpan balik",
                        subtitle = "Mainkan suara sukses dan getaran sekali",
                        leading = { RowLeading(Icons.Rounded.Bolt, AppStatus.success) },
                        onClick = { Feedback.confirm() }
                    )
                }
            }

            item {
                AppSectionCard(
                    title = "Layar",
                    subtitle = "Memantau run lebih nyaman tanpa layar mati"
                ) {
                    AppSwitchRow(
                        title = "Layar selalu menyala",
                        subtitle = "Aktif selama aplikasi terbuka",
                        checked = AppSettings.keepScreenOn,
                        leading = { RowLeading(Icons.Rounded.WbSunny, MaterialTheme.colorScheme.primary) },
                        onCheckedChange = { enabled ->
                            AppSettings.updateKeepScreenOn(enabled)
                            Feedback.toggle(enabled)
                        }
                    )
                }
            }

            item {
                AppSectionCard(
                    title = "Penyimpanan",
                    subtitle = "APK dan aset rilis yang tersimpan di perangkat"
                ) {
                    AppKeyValueRow(
                        label = "Ukuran terpakai",
                        value = Format.bytes(storage.second),
                        leading = { RowLeading(Icons.Rounded.Storage, MaterialTheme.colorScheme.primary) }
                    )
                    AppKeyValueRow(
                        label = "Jumlah file",
                        value = "${storage.first} file",
                        leading = { RowLeading(Icons.Rounded.Download, MaterialTheme.colorScheme.primary) }
                    )
                    VGap(AppSpacing.sm)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        AppButton(
                            text = "Hapus unduhan",
                            onClick = { showClearDownloads = true },
                            modifier = Modifier.weight(1f),
                            style = AppButtonStyle.Outlined,
                            icon = Icons.Rounded.Delete,
                            enabled = storage.first > 0,
                            feedback = FeedbackKind.None
                        )
                        AppButton(
                            text = "Hitung ulang",
                            onClick = {
                                storageRefresh++
                                Feedback.tap()
                            },
                            modifier = Modifier.weight(1f),
                            style = AppButtonStyle.Tonal,
                            icon = Icons.Rounded.Refresh,
                            feedback = FeedbackKind.None
                        )
                    }
                }
            }

            item {
                AppSectionCard(
                    title = "Repo yang dipantau",
                    subtitle = "Dipakai tab Repo untuk membaca rilis"
                ) {
                    AppKeyValueRow(
                        label = "Repo aktif",
                        value = RepoPreferences.target.fullName,
                        leading = { RowLeading(Icons.Rounded.Folder, MaterialTheme.colorScheme.primary) },
                        monospace = true
                    )
                    Text(
                        text = "Ganti repo dari tombol di tab Repo, atau ketik manual / pilih dari " +
                            "daftar repo yang bisa diakses token.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                AppSectionCard(title = "Tentang") {
                    AppListRow(
                        title = "Lisensi open source",
                        subtitle = "Inter, AndroidX, Compose, OkHttp, Gson",
                        leading = { RowLeading(Icons.Rounded.Description, MaterialTheme.colorScheme.primary) },
                        trailing = { RowChevron() },
                        onClick = { showLicenses = true }
                    )
                    AppListRow(
                        title = "Versi aplikasi",
                        subtitle = "Nathan Workspace v${BuildConfig.VERSION_NAME}",
                        leading = { RowLeading(Icons.Rounded.Info, MaterialTheme.colorScheme.primary) }
                    )
                    AppListRow(
                        title = "Keluar",
                        subtitle = "Token dihapus dari perangkat ini",
                        leading = { RowLeading(Icons.AutoMirrored.Rounded.Logout, AppStatus.failure) },
                        trailing = { RowChevron() },
                        onClick = { showLogout = true }
                    )
                }
            }

            item {
                Text(
                    text = "Nathan Workspace v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showLicenses) {
        AppTextDialog(
            title = "Lisensi open source",
            text = LICENSES_TEXT,
            onDismiss = { showLicenses = false }
        )
    }

    if (showClearDownloads) {
        AppConfirmSheet(
            title = "Hapus unduhan?",
            message = "Semua file hasil unduhan (${storage.first} file, ${Format.bytes(storage.second)}) " +
                "akan dihapus dari penyimpanan aplikasi.",
            confirmLabel = "Hapus",
            destructive = true,
            leadingIcon = Icons.Rounded.Delete,
            onConfirm = {
                val removed = repoViewModel.clearDownloadedFiles()
                storageRefresh++
                showClearDownloads = false
                scope.launch {
                    snackbarHostState.showAppSnackbar(
                        message = if (removed == 0) "Tidak ada file yang dihapus" else "$removed file dihapus",
                        tone = AppSnackbarTone.Success
                    )
                }
            },
            onDismiss = { showClearDownloads = false }
        )
    }

    if (showLogout) {
        AppConfirmSheet(
            title = "Keluar dari akun?",
            message = "Token dan data sesi akan dihapus dari perangkat ini. Pengaturan tema, " +
                "suara, dan getaran tetap tersimpan.",
            confirmLabel = "Keluar",
            destructive = true,
            leadingIcon = Icons.AutoMirrored.Rounded.Logout,
            onConfirm = {
                showLogout = false
                context.logout()
            },
            onDismiss = { showLogout = false }
        )
    }
}

@Composable
private fun RowLeading(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color
) {
    MorphIcon(
        polygon = AppPolygons.idle,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = Modifier.size(36.dp)
    )
}

/** Pemilih tema: tiga segmen dengan indikator yang meluncur mulus. */
@Composable
private fun ThemeSegmentedControl(
    selected: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit
) {
    val options = AppThemeMode.entries
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(FullPillShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = motionSpatial(),
            label = "themeIndicator"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxSize()
                .padding(AppSpacing.xs)
                .clip(FullPillShape)
                .background(MaterialTheme.colorScheme.primary)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(FullPillShape)
                        .appClickable(
                            feedback = FeedbackKind.ToggleOn,
                            onClick = { if (!isSelected) onSelect(option) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

private fun Context.logout() {
    getSharedPreferences("app", Context.MODE_PRIVATE).edit().clear().apply()
    getSharedPreferences("workflow", Context.MODE_PRIVATE).edit().clear().apply()
    getSharedPreferences("downloads_repo", Context.MODE_PRIVATE).edit().clear().apply()
    val intent = Intent(this, LoginActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    startActivity(intent)
    (this as? Activity)?.finishAffinity()
}

private val LICENSES_TEXT = """
Nathan Workspace memakai komponen open source berikut:

AndroidX & Jetpack Compose (Apache 2.0)
Material 3 Expressive (Apache 2.0)
OkHttp (Apache 2.0)
Gson (Apache 2.0)

Font Inter (SIL Open Font License 1.1)
Font Inter dikemas di folder res/font. Salinan lisensinya ada di
licenses/Inter-OFL.txt di dalam repo proyek.

Ikon: Material Symbols/Icons (Apache 2.0).

Aplikasi ini memakai GitHub REST API untuk membaca workflow, rilis, dan
informasi pengguna. Token disimpan hanya di perangkat ini.
""".trimIndent()
