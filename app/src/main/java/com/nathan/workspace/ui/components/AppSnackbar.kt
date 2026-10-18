package com.nathan.workspace.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus

/** Snackbar tone: carries meaning through the action colour, never through movement. */
enum class AppSnackbarTone { Neutral, Success, Error }

/** Snackbar payload used by every screen, so messages read and behave the same way. */
data class AppSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    val tone: AppSnackbarTone = AppSnackbarTone.Neutral
) : SnackbarVisuals

/**
 * Shows a message on the app's inverse surface. Errors tint the action red, successes
 * green; the text itself stays neutral so it is always legible.
 */
suspend fun SnackbarHostState.showAppSnackbar(
    message: String,
    tone: AppSnackbarTone = AppSnackbarTone.Neutral,
    actionLabel: String? = null,
    withDismissAction: Boolean = false,
    duration: SnackbarDuration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long
): SnackbarResult = showSnackbar(
    AppSnackbarVisuals(
        message = message,
        actionLabel = actionLabel,
        withDismissAction = withDismissAction,
        duration = duration,
        tone = tone
    )
)

/** Convenience wrappers that also fire the matching sound/haptic twins. */
suspend fun SnackbarHostState.showErrorSnackbar(
    message: String,
    actionLabel: String? = null
): SnackbarResult {
    com.nathan.workspace.core.Feedback.error()
    return showAppSnackbar(message, tone = AppSnackbarTone.Error, actionLabel = actionLabel)
}

suspend fun SnackbarHostState.showSuccessSnackbar(
    message: String,
    actionLabel: String? = null
): SnackbarResult {
    com.nathan.workspace.core.Feedback.confirm()
    return showAppSnackbar(message, tone = AppSnackbarTone.Success, actionLabel = actionLabel)
}

@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val visuals = data.visuals as? AppSnackbarVisuals
        val tone = visuals?.tone ?: AppSnackbarTone.Neutral
        val actionColor: Color = when (tone) {
            AppSnackbarTone.Neutral -> MaterialTheme.colorScheme.inversePrimary
            AppSnackbarTone.Success -> AppStatus.success
            AppSnackbarTone.Error -> MaterialTheme.colorScheme.error
        }
        Snackbar(
            snackbarData = data,
            modifier = Modifier.padding(AppSpacing.md),
            shape = AppShapeTokens.chip,
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            actionColor = actionColor,
            actionContentColor = actionColor,
            dismissActionContentColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.7f)
        )
    }
}
