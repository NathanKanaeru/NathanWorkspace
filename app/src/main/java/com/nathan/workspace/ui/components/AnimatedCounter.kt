package com.nathan.workspace.ui.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nathan.workspace.ui.theme.AppMotion
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.LocalReducedMotion

/**
 * Counts up to [value] instead of snapping to it. Used for run counts and download
 * totals, where the number *changing* is the information.
 */
@Composable
fun AnimatedCount(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = LocalContentColor.current
) {
    val reduced = LocalReducedMotion.current
    val animated by animateIntAsState(
        targetValue = value,
        animationSpec = if (reduced) {
            snap()
        } else {
            tween(durationMillis = AppMotion.Long2, easing = AppMotion.EmphasizedDecelerate)
        },
        label = "animatedCount"
    )
    Text(
        text = animated.toString(),
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Compact stat block: icon, value, label. The building block of the profile header. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    animatedValue: Int? = null
) {
    Column(
        modifier = modifier
            .clip(AppShapeTokens.card)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, AppShapeTokens.card)
            .padding(AppSpacing.md),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (animatedValue != null) {
            AnimatedCount(
                value = animatedValue,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Animated "live" banner: a dot, a label and an elapsed-percentage feel. */
@Composable
fun LivePill(
    label: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .clip(AppShapeTokens.button)
            .background(accent.copy(alpha = 0.16f), AppShapeTokens.button)
            .padding(horizontal = AppSpacing.sm, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PulsingDot(color = accent)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1
        )
        if (trailing != null) trailing()
    }
}

/** Neutral spacer used to keep rows aligned when one side is stateful. */
@Composable
fun FlexSpacer(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth())
}
