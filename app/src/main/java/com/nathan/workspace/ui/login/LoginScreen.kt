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
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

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
    val formatHint: String? = when {
        error != null -> null // Error server mengambil tempat supportingText.
        trimmedToken.isBlank() -> null
        formatLooksOk -> "Format token terlihat benar"
        else -> "Token biasanya diawali ghp_ atau github_pat_"
    }

    val submit: () -> Unit = {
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

    val heroSize = if (isWide) 96.dp else 128.dp
    val heroIconSize = if (isWide) 44.dp else 56.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = AppSpacing.lg,
                    vertical = if (isWide) AppSpacing.sm else AppSpacing.lg
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(if (isWide) AppSpacing.xs else AppSpacing.lg))

            // 0 — Hero: logo lebih besar dengan cincin + glow halus dari warna aksen.
            StaggerItem(index = 0, entered = entered, reducedMotion = reducedMotion) {
                Box(
                    modifier = Modifier.size(heroSize + AppSpacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                CircleShape
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                CircleShape
                            )
                    )
                    MorphShape(
                        polygon = AppPolygons.idle,
                        modifier = Modifier.size(heroSize),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_github_mark),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(heroIconSize)
                        )
                    }
                }
            }

            VGap(if (isWide) AppSpacing.sm else AppSpacing.md)

            // 1 — Judul.
            StaggerItem(index = 1, entered = entered, reducedMotion = reducedMotion) {
                Text(
                    text = "Nathan Workspace",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
            VGap(AppSpacing.xs)

            // 2 — Subtitle.
            StaggerItem(index = 2, entered = entered, reducedMotion = reducedMotion) {
                Text(
                    text = "Kendalikan workflow, rilis, dan remote desktop GitHub dari satu tempat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(if (isWide) AppSpacing.md else AppSpacing.lg))

            // 3 — Kartu masuk.
            StaggerItem(index = 3, entered = entered, reducedMotion = reducedMotion) {
                AppCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(AppSpacing.md)
                ) {
                    Text(
                        text = "Masuk dengan token",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    VGap(AppSpacing.sm)
                    AppSecureField(
                        value = token,
                        onValueChange = {
                            token = it
                            if (error != null) error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Personal Access Token",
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
                                }
                            },
                            modifier = Modifier.weight(1f),
                            style = AppButtonStyle.Tonal,
                            icon = Icons.Rounded.ContentPaste,
                            enabled = !isLoading
                        )
                        AppButton(
                            text = "Bersihkan",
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
                    if (error != null) {
                        VGap(AppSpacing.sm)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppShapeTokens.card)
                                .background(
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                                    AppShapeTokens.card
                                )
                                .padding(AppSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = error.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { submit() }) {
                                Text(text = "Coba lagi")
                            }
                        }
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
                        text = "Izin yang dibutuhkan:",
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
                    TextButton(
                        onClick = {
                            AppIntents.openUrl(
                                context,
                                "https://github.com/settings/tokens/new?scopes=repo,workflow&description=Nathan%20Workspace"
                            )
                        }
                    ) {
                        Text(
                            text = "Buat token baru di GitHub",
                            style = MaterialTheme.typography.labelLarge,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                    TextButton(
                        onClick = { showSteps = !showSteps },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (showSteps) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        HGap(AppSpacing.xs)
                        Text(
                            text = "Cara membuat token",
                            style = MaterialTheme.typography.labelLarge
                        )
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
                                text = "Buka github.com/settings/tokens di browser."
                            )
                            StepRow(
                                number = "2",
                                text = "Ketuk Generate new token, lalu pilih jenis token."
                            )
                            StepRow(
                                number = "3",
                                text = "Centang scope repo, workflow, dan read:user, lalu salin tokennya."
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (isWide) AppSpacing.md else AppSpacing.lg))

            // 4 — Fitur + baris keamanan.
            StaggerItem(index = 4, entered = entered, reducedMotion = reducedMotion) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    FeatureRow(Icons.Rounded.PlayCircle, "Jalankan workflow dan baca lognya langsung dari HP")
                    FeatureRow(Icons.Rounded.Download, "Pantau rilis repo dan pasang APK terbaru")
                    FeatureRow(Icons.Rounded.Language, "Remote desktop Chrome di dalam aplikasi")
                    VGap(AppSpacing.sm)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(
                            AppSpacing.sm,
                            Alignment.CenterHorizontally
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = AppStatus.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Token hanya tersimpan di perangkat ini dan hanya dikirim ke api.github.com.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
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
    val delay = if (reducedMotion) 0 else (index * 60).coerceAtMost(300)
    val duration = if (reducedMotion) 0 else AppMotion.Medium3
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
            "Token tidak valid atau sudah dicadangkan"
        msg.contains("Terlalu banyak") || msg.contains("429") ->
            "Terlalu banyak permintaan ke GitHub. Coba lagi beberapa saat lagi."
        msg.contains("Akses ditolak") ->
            "Token kurang izin (butuh repo, workflow, read:user)"
        msg.contains("Gagal terhubung") ||
            msg.contains("Unable to resolve host") ||
            msg.contains("UnknownHost") ||
            msg.contains("Network is unreachable") ||
            msg.contains("Failed to connect") ->
            "Tidak ada koneksi. Periksa jaringan lalu coba lagi."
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
