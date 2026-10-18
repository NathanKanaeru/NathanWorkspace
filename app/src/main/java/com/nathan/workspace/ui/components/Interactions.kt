package com.nathan.workspace.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.LocalReducedMotion
import com.nathan.workspace.ui.theme.motionSpatial

/** Which sound/haptic twins a tap should fire — see DESIGN.md → `sound`. */
enum class FeedbackKind {
    None,
    Tap,
    Nav,
    ToggleOn,
    Confirm,
    Error
}

internal fun FeedbackKind.fire() {
    when (this) {
        FeedbackKind.None -> Unit
        FeedbackKind.Tap -> Feedback.tap()
        FeedbackKind.Nav -> Feedback.nav()
        FeedbackKind.ToggleOn -> Feedback.toggle(nowOn = true)
        FeedbackKind.Confirm -> Feedback.confirm()
        FeedbackKind.Error -> Feedback.error()
    }
}

/**
 * The app's standard press: the surface dips to 0.97 and springs back while the ripple
 * runs inside the same shape. Spatial motion, so it collapses under reduced motion.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = motionSpatial(),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clickable + ripple + press-scale + optional feedback sound in one call, clipped to
 * [shape] so the ripple never escapes the surface.
 */
fun Modifier.appClickable(
    onClick: () -> Unit,
    shape: Shape = AppShapeTokens.card,
    feedback: FeedbackKind = FeedbackKind.Tap,
    enabled: Boolean = true,
    pressScale: Boolean = true,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val rippleColor = MaterialTheme.colorScheme.primary
    val press = if (pressScale) Modifier.pressScale(source) else Modifier
    this
        .clip(shape)
        .then(press)
        .clickable(
            interactionSource = source,
            indication = ripple(bounded = true, color = rippleColor.copy(alpha = 0.12f)),
            enabled = enabled
        ) {
            feedback.fire()
            onClick()
        }
}

/**
 * Loading placeholder wash. Under reduced motion it becomes a plain tonal block instead
 * of a moving highlight.
 */
@Composable
fun Modifier.shimmer(shape: Shape = AppShapeTokens.skeleton): Modifier {
    val reduced = LocalReducedMotion.current
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val clipped = this.clip(shape)
    if (reduced) return clipped.background(base, shape)

    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1400, easing = LinearEasing)),
        label = "shimmerProgress"
    )
    return clipped.drawWithCache {
        val start = Offset(-size.width + progress * size.width * 2f, 0f)
        val end = Offset(progress * size.width * 2f, size.height)
        val brush = Brush.linearGradient(listOf(base, highlight, base), start = start, end = end)
        onDrawBehind { drawRect(brush) }
    }
}

/** A quiet skeleton line, sized like the text it stands in for. */
@Composable
fun SkeletonLine(
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    shape: Shape = RoundedCornerShape(percent = 50)
) {
    Box(modifier.height(height).shimmer(shape))
}
