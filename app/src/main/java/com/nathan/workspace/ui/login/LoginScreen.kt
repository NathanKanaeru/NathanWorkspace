package com.nathan.workspace.ui.login

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PlayCircle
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nathan.workspace.R
import com.nathan.workspace.api.GitHubApi
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.ui.components.AppButton
import com.nathan.workspace.ui.components.AppCard
import com.nathan.workspace.ui.components.AppSecureField
import com.nathan.workspace.ui.components.ChipRow
import com.nathan.workspace.ui.components.AppOutlinedChip
import com.nathan.workspace.ui.components.MorphShape
import com.nathan.workspace.ui.components.VGap
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

/**
 * Layar masuk: token GitHub disimpan di `SharedPreferences("app")` setelah divalidasi ke
 * `/user`. Kalau token sudah ada, layar ini langsung meneruskan ke [com.nathan.workspace.MainActivity].
 */
@Composable
fun LoginScreen(onAuthenticated: () -> Unit) {
    val context = LocalContext.current
    val appPrefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val reducedMotion = LocalReducedMotion.current

    LaunchedEffect(Unit) {
        val savedToken = appPrefs.getString("github_token", null)
        if (!savedToken.isNullOrBlank()) onAuthenticated()
    }

    var token by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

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
                        error = e.message ?: "Gagal memvalidasi token"
                        Feedback.error()
                    }
                )
            }
        }
    }

    // Animasi masuk: kartu naik sedikit saat layar pertama kali tampil.
    val entrance = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            entrance.animateTo(1f, animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f))
        }
    }
    val cardModifier = Modifier
        .fillMaxWidth()
        .alpha(entrance.value)
        .scale(0.96f + 0.04f * entrance.value)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(AppSpacing.lg))

            MorphShape(
                polygon = AppPolygons.idle,
                modifier = Modifier.size(112.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_github_mark),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(48.dp)
                )
            }

            VGap(AppSpacing.md)

            Text(
                text = "Nathan Workspace",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            VGap(AppSpacing.xs)
            Text(
                text = "Kendalikan workflow, rilis, dan remote desktop GitHub dari satu tempat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(AppSpacing.lg))

            Box(modifier = cardModifier) {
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
                        label = "Personal Access Token",
                        placeholder = "ghp_…",
                        supportingText = error,
                        isError = error != null,
                        enabled = !isLoading,
                        imeAction = ImeAction.Done,
                        onImeAction = { submit() }
                    )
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
                        AppOutlinedChip(label = "repo", leadingIcon = Icons.Rounded.Download)
                        AppOutlinedChip(label = "workflow", leadingIcon = Icons.Rounded.PlayCircle)
                        AppOutlinedChip(label = "read:user", leadingIcon = Icons.Rounded.Key)
                    }
                    VGap(AppSpacing.xs)
                    TextButton(
                        onClick = {
                            context.openUrl("https://github.com/settings/tokens/new?scopes=repo,workflow&description=Nathan%20Workspace")
                        }
                    ) {
                        Text(
                            text = "Buat token baru di GitHub",
                            style = MaterialTheme.typography.labelLarge,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }
            }

            Spacer(Modifier.height(AppSpacing.lg))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                FeatureRow(Icons.Rounded.PlayCircle, "Jalankan workflow dan baca lognya langsung dari HP")
                FeatureRow(Icons.Rounded.Download, "Pantau rilis repo dan pasang APK terbaru")
                FeatureRow(Icons.Rounded.Language, "Remote desktop Chrome di dalam aplikasi")
            }

            Spacer(Modifier.height(AppSpacing.md))

            Text(
                text = "Token disimpan hanya di perangkat ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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

private fun Context.openUrl(url: String) {
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
