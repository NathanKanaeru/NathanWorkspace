package com.nathan.workspace.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.nathan.workspace.ui.theme.AppPolygons
import com.nathan.workspace.ui.theme.AppSizes
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.LocalReducedMotion

/**
 * Empty state with the expressive polygon treatment: the shape scales and fades in, and
 * morphs whenever [polygon] changes (e.g. from "idle" to "failure" after a request fails).
 * The copy always explains what to do next.
 */
@Composable
fun ExpressiveEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    polygon: RoundedPolygon = AppPolygons.idle,
    accent: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null
) {
    val reduced = LocalReducedMotion.current
    val entrance = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(polygon) {
        if (!reduced && entrance.value < 1f) {
            entrance.animateTo(1f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f))
        } else if (reduced) {
            entrance.snapTo(1f)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.compact)
    ) {
        MorphShape(
            polygon = polygon,
            modifier = Modifier
                .size(AppSizes.heroArt)
                .graphicsLayer {
                    val value = entrance.value
                    alpha = value
                    scaleX = 0.88f + 0.12f * value
                    scaleY = 0.88f + 0.12f * value
                },
            color = accent.copy(alpha = 0.18f),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = accent
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        if (action != null) {
            action()
        }
    }
}
