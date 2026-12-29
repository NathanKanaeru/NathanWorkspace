package com.nathan.workspace.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.nathan.workspace.ui.theme.AppMotion
import com.nathan.workspace.ui.theme.LocalReducedMotion
import com.nathan.workspace.ui.theme.toPath

/**
 * DESIGN.md v3.0: shape as a state. Draws an expressive polygon and, whenever [polygon]
 * changes, morphs from the previous one to the new one instead of cross-fading. Shape
 * never carries meaning alone — every caller also changes the colour.
 *
 * The morph is a spatial transition, so it becomes an instant swap under reduced motion.
 */
@Composable
fun MorphShape(
    polygon: RoundedPolygon,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primaryContainer,
    contentAlignment: Alignment = Alignment.Center,
    content: (@Composable BoxScope.() -> Unit)? = null
) {
    val reduced = LocalReducedMotion.current
    var from by remember { mutableStateOf(polygon) }
    var to by remember { mutableStateOf(polygon) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(polygon) {
        if (to !== polygon) {
            from = to
            to = polygon
            progress.snapTo(0f)
            if (reduced) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = AppMotion.Medium4,
                        easing = AppMotion.EmphasizedDecelerate
                    )
                )
            }
        }
    }

    val morph = remember(from, to) { if (from === to) null else Morph(from, to) }
    val staticPath = polygon.toPath()
    val workingPath = remember { Path() }

    Box(modifier = modifier, contentAlignment = contentAlignment) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val path = if (morph == null) {
                staticPath
            } else {
                morphToPath(morph, progress.value.coerceIn(0f, 1f), workingPath)
                workingPath
            }
            val scale = size.minDimension / 2f
            withTransform({
                translate(size.width / 2f, size.height / 2f)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                drawPath(path = path, color = color)
            }
        }
        if (content != null) {
            Box(modifier = Modifier.matchParentSize(), contentAlignment = contentAlignment) { content() }
        }
    }
}

/** Expressive icon container: a morphing polygon behind a Material icon. */
@Composable
fun MorphIcon(
    polygon: RoundedPolygon,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    MorphShape(
        polygon = polygon,
        modifier = modifier,
        color = containerColor,
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}

/**
 * Morph → [Path], dulu `androidx.compose.material3.toPath` (material3 1.5.x).
 * Menginterpolasi kubik morph pada [progress] lalu menulisnya ke [out].
 */
private fun morphToPath(morph: Morph, progress: Float, out: Path) {
    out.rewind()
    val cubics = morph.asCubics(progress)
    if (cubics.isEmpty()) return
    val first = cubics.first()
    out.moveTo(first.anchor0X, first.anchor0Y)
    for (cubic in cubics) {
        out.cubicTo(
            cubic.control0X, cubic.control0Y,
            cubic.control1X, cubic.control1Y,
            cubic.anchor1X, cubic.anchor1Y
        )
    }
    out.close()
}
