package com.nathan.workspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus
import com.nathan.workspace.ui.theme.LocalReducedMotion

/**
 * The loading indicator: a standard circular spinner. It replaces
 * `CircularProgressIndicator` everywhere except inside buttons, where the pill needs a
 * 18dp spinner.
 *
 * (Dulu `LoadingIndicator` Material 3 Expressive dengan poligon yang bermorfosis —
 * dihapus saat downgrade ke compileSdk 36, karena API itu hanya ada di material3 1.5.x
 * yang menuntut compileSdk 37.)
 */
@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    CircularProgressIndicator(
        modifier = modifier,
        color = color
    )
}

/** Loading indicator inside a tonal pill — for inline "sedang memuat" states. */
@Composable
fun AppLoadingPill(
    message: String = "Memuat…",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(AppShapeTokens.button)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, AppShapeTokens.button)
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                strokeWidth = 2.dp
            )
        }
        Text(
            text = message,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Determinate bar — download and workflow progress. */
@Composable
fun AppWavyProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
        color = color,
        trackColor = trackColor
    )
}

/** Indeterminate bar — used while a request is in flight. */
@Composable
fun AppIndeterminateWavyProgress(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    LinearProgressIndicator(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
        color = color,
        trackColor = trackColor
    )
}

/** Content-shaped skeletons: cards and rows, stable in height so nothing jumps. */
@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    rows: Int = 3
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
            SkeletonLine(modifier = Modifier.fillMaxWidth(0.55f), height = 16.dp)
            repeat(rows) { index ->
                SkeletonLine(
                    modifier = Modifier.fillMaxWidth(if (index % 2 == 0) 0.9f else 0.72f),
                    height = 12.dp
                )
            }
        }
    }
}

/** A single skeleton row: icon square + two lines. */
@Composable
fun SkeletonRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .shimmer(AppShapeTokens.nestedCard)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            SkeletonLine(modifier = Modifier.fillMaxWidth(0.65f), height = 14.dp)
            SkeletonLine(modifier = Modifier.fillMaxWidth(0.4f), height = 10.dp)
        }
    }
}

/** Full-screen loader used when a screen has no data to shape yet. */
@Composable
fun AppFullScreenLoading(
    message: String = "Memuat…",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        AppLoadingIndicator()
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Compact inline spinner + label used inside cards. */
@Composable
fun InlineLoading(
    message: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val reduced = LocalReducedMotion.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        if (reduced) {
            PulsingDot(color = tint)
        } else {
            AppLoadingIndicator(modifier = Modifier.size(24.dp), color = tint)
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Progress with a status hue, used by the download rows. */
@Composable
fun StatusProgress(
    progress: Float,
    status: String?,
    modifier: Modifier = Modifier
) {
    val color = when {
        status.equals("failed", true) -> AppStatus.failure
        progress >= 1f -> AppStatus.success
        else -> MaterialTheme.colorScheme.primary
    }
    AppWavyProgress(progress = progress, modifier = modifier, color = color)
}

/** Vertical breathing room used between stacked sections. */
@Composable
fun SectionGap(height: Dp = AppSpacing.lg) {
    Spacer(Modifier.height(height).width(0.dp))
}
