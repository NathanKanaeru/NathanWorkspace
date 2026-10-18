package com.nathan.workspace.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.AppStatus
import com.nathan.workspace.ui.theme.ChipTone
import com.nathan.workspace.ui.theme.FullPillShape
import com.nathan.workspace.ui.theme.LocalReducedMotion

/**
 * Status vocabulary chip: fixed hue per state, a morphing expressive polygon as the
 * glyph, and a slow pulse while a run is in progress. The label always carries the
 * meaning — the colour and the shape only reinforce it.
 */
@Composable
fun StatusChip(
    tone: ChipTone,
    modifier: Modifier = Modifier,
    showGlyph: Boolean = true
) {
    val accent = readableAccent(tone.accent)
    val container = tone.accent.copy(alpha = if (isDarkScheme()) 0.18f else 0.16f)
    Row(
        modifier = modifier
            .clip(FullPillShape)
            .background(container, FullPillShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showGlyph) {
            MorphShape(
                polygon = polygonFor(tone),
                modifier = Modifier.size(11.dp),
                color = accent
            )
        }
        if (tone.accent == AppStatus.running) {
            PulsingDot(color = accent)
        }
        Text(
            text = tone.label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Plain chip: filters, tags, repo sources. Selectable variants get the tonal fill. */
@Composable
fun AppChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val base = if (onClick != null) {
        modifier.appClickable(
            onClick = onClick,
            shape = AppShapeTokens.chip,
            feedback = FeedbackKind.ToggleOn
        )
    } else {
        modifier
    }
    Row(
        modifier = base
            .clip(AppShapeTokens.chip)
            .background(container, AppShapeTokens.chip)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .defaultMinSize(minHeight = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(16.dp), tint = contentColor)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Outlined chip used for "not selected yet" choices. */
@Composable
fun AppOutlinedChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null
) {
    val base = if (onClick != null) {
        modifier.appClickable(onClick = onClick, shape = FullPillShape, feedback = FeedbackKind.ToggleOn)
    } else {
        modifier
    }
    Row(
        modifier = base
            .clip(FullPillShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FullPillShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Small dot used for "live" indicators (running workflow, active download). */
@Composable
fun PulsingDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 8.dp
) {
    val reduced = LocalReducedMotion.current
    val alpha = if (reduced) {
        0.8f
    } else {
        val transition = rememberInfiniteTransition(label = "pulse")
        val value by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        value
    }
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(FullPillShape)
            .background(color, FullPillShape)
    )
}

/** Neutral glyph shown when there is nothing to report yet. */
@Composable
fun NeutralDot(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 8.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(FullPillShape)
            .background(MaterialTheme.colorScheme.outline, FullPillShape)
    )
}

@Composable
internal fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/**
 * Status hues are fixed across schemes, so in light mode they are blended toward
 * `onSurface` to stay legible as text.
 */
@Composable
internal fun readableAccent(accent: Color): Color =
    if (isDarkScheme()) accent else lerp(accent, MaterialTheme.colorScheme.onSurface, 0.45f)

private fun polygonFor(tone: ChipTone): RoundedPolygon = when (tone.accent) {
    AppStatus.running -> AppPolygons.running
    AppStatus.success -> AppPolygons.success
    AppStatus.failure -> AppPolygons.failure
    AppStatus.cancelled -> AppPolygons.export
    else -> AppPolygons.idle
}

/** Row of chips that wraps to the next line — used for repo sources and filters. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChipRow(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.FlowRowScope.() -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        content = content
    )
}
