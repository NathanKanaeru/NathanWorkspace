package com.nathan.workspace.ui.login

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nathan.workspace.R
import com.nathan.workspace.api.GitHubApi
import com.nathan.workspace.core.AppIntents
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.ui.components.AppButton
import com.nathan.workspace.ui.components.AppButtonStyle
import com.nathan.workspace.ui.components.AppCard
import com.nathan.workspace.ui.components.AppOutlinedChip
import com.nathan.workspace.ui.components.AppSecureField
import com.nathan.workspace.ui.components.AppTextDialog
import com.nathan.workspace.ui.components.ChipRow
import com.nathan.workspace.ui.components.HGap
import com.nathan.workspace.ui.components.MorphShape
import com.nathan.workspace.ui.components.VGap
import com.nathan.workspace.ui.theme.AppMotion
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus
import com.nathan.workspace.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

/**
 * Layar masuk: token GitHub disimpan di `SharedPreferences("app")` setelah divalidasi ke
 * `/user`. Kalau token sudah ada, layar ini langsung meneruskan ke [com.nathan.workspace.MainActivity].
 *
 * Hint format token hanya hint — validasi akhir tetap ke server. Pesan error dipetakan
 * dari [GitHubApi.validateToken] supaya spesifik (401 / 403 / tanpa jaringan).
 */
@Composable
fun LoginScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val appPrefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val clipboardManager = remember {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }
    val reducedMotion = LocalReducedMotion.current
    // Pola yang sama dengan MainScreen: layar lebar (landscape / tablet) pakai hero yang
    // lebih ringkas supaya tidak makan setengah layar.
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp >= 600 || configuration.screenHeightDp < 600

    LaunchedEffect(Unit) {
        val savedToken = appPrefs.getString("github_token", null)
        if (!savedToken.isNullOrBlank()) onAuthenticated()
    }

    var token by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var scopeDialog by remember { mutableStateOf<String?>(null) }
    var showSteps by rememberSaveable { mutableStateOf(false) }

    // Validasi format live — hanya hint, bukan blokir.
    val trimmedToken = token.trim()
    val formatLooksOk = trimmedToken.startsWith("ghp_") ||
        trimmedToken.startsWith("github_pat_")
    val formatHint: String = when {
        error != null -> error.orEmpty()
        trimmedToken.isBlank() -> "ghp_… atau github_pat_…"
        formatLooksOk -> "Format token terlihat benar"
        else -> "Biasanya diawali ghp_ atau github_pat_"
    }

    val submit: () -> Unit = submit@{
        if (isLoading) return@submit
        val value = token.trim()
        if (value.isBlank()) {
            error = "Token tidak boleh kosong"
            Feedback.error()
        } else {
            focusManager.clearFocus()
            isLoading = true
            error = null
            scope.launch {
                val result = GitHubApi.validateToken(value)
                isLoading = false
                result.fold(
                    onSuccess = { info ->
                        appPrefs.edit()
                            .putString("github_token", value)
                            .putString("github_login", info.login)
                            .putString("github_name", info.name)
                            .putString("github_avatar", info.avatarUrl)
                            .putString("github_bio", info.bio)
                            .putString("github_repos", info.publicRepos.toString())
                            .putString("github_followers", info.followers.toString())
                            .putString("github_joined", info.createdAt)
                            .apply()
                        Feedback.confirm()
                        onAuthenticated()
                    },
                    onFailure = { e ->
                        error = mapLoginError(e.message)
                        Feedback.error()
                    }
                )
            }
        }
    }

    // Entrance stagger berurutan (logo → judul → subtitle → kartu → fitur), pola yang
    // sama dengan WorkflowScreen: delay per index maks 300ms, durasi 350ms, dan 0 saat
    // reduced motion aktif.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val heroSize = 64.dp
    val heroIconSize = 34.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = AppSpacing.lg,
                    vertical = AppSpacing.md
                )
        ) {
            Spacer(Modifier.height(AppSpacing.sm))

            StaggerItem(index = 0, entered = entered, reducedMotion = reducedMotion) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.compact)
                ) {
                    Box(
                        modifier = Modifier
                            .size(heroSize)
                            .clip(AppShapeTokens.hero)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer,
                                AppShapeTokens.hero
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_github_mark),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(heroIconSize)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nathan Workspace",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Workflow, rilis, dan remote desktop GitHub.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(AppSpacing.lg))

            // Kartu masuk.
            StaggerItem(index = 3, entered = entered, reducedMotion = reducedMotion) {
                AppCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(AppSpacing.md)
                ) {
                    Text(
                        text = "Masuk",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    VGap(AppSpacing.xs)
                    Text(
                        text = "Gunakan Personal Access Token GitHub.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    VGap(AppSpacing.compact)
                    AppSecureField(
                        value = token,
                        onValueChange = {
                            token = it
                            if (error != null) error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Token GitHub",
                        placeholder = "ghp_…",
                        supportingText = formatHint,
                        isError = error != null,
                        enabled = !isLoading,
                        imeAction = ImeAction.Done,
                        onImeAction = { submit() }
                    )
                    VGap(AppSpacing.sm)
                    // Slot trailing AppSecureField sudah dipakai tombol tampil/sembunyi,
                    // jadi tempel + bersihkan diletakkan sebagai baris tombol di bawah field.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        AppButton(
                            text = "Tempel",
                            onClick = {
                                val pasted = runCatching {
                                    clipboardManager.primaryClip?.getItemAt(0)
                                        ?.text?.toString()?.trim().orEmpty()
                                }.getOrDefault("")
                                if (pasted.isNotBlank()) {
                                    token = pasted
                                    error = null
                                } else {
                                    error = "Clipboard kosong atau bukan teks"
                                    Feedback.error()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            style = AppButtonStyle.Tonal,
                            icon = Icons.Rounded.ContentPaste,
                            enabled = !isLoading
                        )
                        AppButton(
                            text = "Hapus",
                            onClick = {
                                token = ""
                                error = null
                            },
                            modifier = Modifier.weight(1f),
                            style = AppButtonStyle.Tonal,
                            icon = Icons.Rounded.Clear,
                            enabled = !isLoading && token.isNotEmpty()
                        )
                    }
                    VGap(AppSpacing.md)
                    AppButton(
                        text = "Masuk",
                        onClick = { submit() },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.AutoMirrored.Rounded.Login,
                        loading = isLoading
                    )
                    VGap(AppSpacing.sm)
                    Text(
                        text = "Scope",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    VGap(AppSpacing.xs)
                    ChipRow {
                        AppOutlinedChip(
                            label = "repo",
                            leadingIcon = Icons.Rounded.Download,
                            onClick = { scopeDialog = "repo" }
                        )
                        AppOutlinedChip(
                            label = "workflow",
                            leadingIcon = Icons.Rounded.PlayCircle,
                            onClick = { scopeDialog = "workflow" }
                        )
                        AppOutlinedChip(
                            label = "read:user",
                            leadingIcon = Icons.Rounded.Key,
                            onClick = { scopeDialog = "read:user" }
                        )
                    }
                    VGap(AppSpacing.xs)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                AppIntents.openUrl(
                                    context,
                                    "https://github.com/settings/tokens/new?scopes=repo,workflow&description=Nathan%20Workspace"
                                )
                            }
                        ) {
                            Text(
                                text = "Buat token",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        TextButton(onClick = { showSteps = !showSteps }) {
                            Text(
                                text = "Panduan",
                                style = MaterialTheme.typography.labelLarge
                            )
                            HGap(AppSpacing.xs)
                            Icon(
                                imageVector = if (showSteps) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    val stepsDuration = if (reducedMotion) 0 else AppMotion.Medium2
                    AnimatedVisibility(
                        visible = showSteps,
                        enter = fadeIn(
                            animationSpec = AppMotion.value(durationMillis = stepsDuration)
                        ) + expandVertically(
                            animationSpec = AppMotion.value(durationMillis = stepsDuration)
                        ),
                        exit = fadeOut(
                            animationSpec = AppMotion.value(durationMillis = stepsDuration)
                        ) + shrinkVertically(
                            animationSpec = AppMotion.value(durationMillis = stepsDuration)
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            VGap(AppSpacing.xs)
                            StepRow(
                                number = "1",
                                text = "Buka github.com/settings/tokens."
                            )
                            StepRow(
                                number = "2",
                                text = "Pilih Generate new token."
                            )
                            StepRow(
                                number = "3",
                                text = "Centang repo, workflow, read:user. Salin tokennya."
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(AppSpacing.md))

            StaggerItem(index = 4, entered = entered, reducedMotion = reducedMotion) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = AppStatus.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Token tersimpan di perangkat dan hanya dikirim ke api.github.com.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(AppSpacing.md))
        }
    }

    scopeDialog?.let { key ->
        val (title, text) = when (key) {
            "repo" -> "Scope repo" to
                "Dibutuhkan untuk membaca repo dan rilisnya, termasuk mengunduh APK dari rilis."
            "workflow" -> "Scope workflow" to
                "Dibutuhkan untuk membaca dan menjalankan workflow GitHub Actions."
            else -> "Scope read:user" to
                "Dibutuhkan untuk menampilkan profil GitHub kamu (nama, avatar, dan info akun)."
        }
        AppTextDialog(
            title = title,
            text = text,
            onDismiss = { scopeDialog = null }
        )
    }
}

/**
 * Satu langkah entrance stagger, pola yang sama dengan daftar run di WorkflowScreen:
 * delay per index (maks 300ms) + durasi 350ms, keduanya 0 saat reduced motion aktif.
 */
@Composable
private fun StaggerItem(
    index: Int,
    entered: Boolean,
    reducedMotion: Boolean,
    content: @Composable () -> Unit
) {
    val delay = if (reducedMotion) 0 else (index * 40).coerceAtMost(160)
    val duration = if (reducedMotion) 0 else AppMotion.Medium1
    AnimatedVisibility(
        visible = entered,
        enter = fadeIn(
            animationSpec = AppMotion.value(durationMillis = duration, delayMillis = delay)
        ) + slideInVertically(
            initialOffsetY = { it / 4 },
            animationSpec = AppMotion.value(durationMillis = duration, delayMillis = delay)
        ),
        exit = ExitTransition.None
    ) {
        content()
    }
}

/** Pesan error mentah dari [GitHubApi.validateToken] → pesan spesifik berbahasa Indonesia. */
private fun mapLoginError(raw: String?): String {
    val msg = raw.orEmpty()
    return when {
        msg.contains("Token tidak valid") ->
            "Token tidak valid atau sudah kedaluwarsa"
        msg.contains("Terlalu banyak") || msg.contains("429") ->
            "Terlalu banyak permintaan ke GitHub. Coba lagi beberapa saat lagi."
        msg.contains("Akses ditolak") ->
            "Token kurang izin: repo, workflow, read:user."
        msg.contains("Gagal terhubung") ||
            msg.contains("Unable to resolve host") ||
            msg.contains("UnknownHost") ||
            msg.contains("Network is unreachable") ||
            msg.contains("Failed to connect") ->
            "Tidak ada koneksi. Coba lagi."
        msg.isBlank() -> "Gagal memvalidasi token"
        else -> msg
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StepRow(number: String, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}
