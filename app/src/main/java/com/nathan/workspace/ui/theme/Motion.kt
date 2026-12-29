package com.nathan.workspace.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * DESIGN.md v3.0 motion tokens.
 *
 * Every animation in the app must communicate a state change that already exists in the
 * data — nothing animates to look alive. Every token below has an instant twin via
 * [motionSpatial], [motionEffects] and [motionValue], which collapse to a snap when the
 * system asks for reduced motion.
 */
object AppMotion {
    const val Short1 = 50
    const val Short2 = 100
    const val Short3 = 150
    const val Short4 = 200
    const val Medium1 = 220
    const val Medium2 = 260
    const val Medium3 = 300
    const val Medium4 = 320
    const val Long1 = 360
    const val Long2 = 400

    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val StandardDecelerate: Easing = CubicBezierEasing(0f, 0f, 0f, 1f)
    val StandardAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** Spatial: anything that changes bounds, position or shape. */
    fun <T> spatial(dampingRatio: Float = 0.85f, stiffness: Float = 520f): FiniteAnimationSpec<T> =
        spring(dampingRatio = dampingRatio, stiffness = stiffness)

    /** Effects: colour, alpha, elevation — must never overshoot. */
    fun <T> effects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)

    fun <T> value(
        durationMillis: Int = Medium2,
        delayMillis: Int = 0,
        easing: Easing = Standard
    ): FiniteAnimationSpec<T> = tween(durationMillis = durationMillis, delayMillis = delayMillis, easing = easing)
}

/** True when the platform animation scales are switched off. */
val LocalReducedMotion = compositionLocalOf { false }

fun systemReducedMotion(context: Context): Boolean {
    val resolver = context.contentResolver
    val animator = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    val transition = Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
    return animator == 0f || transition == 0f
}

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { systemReducedMotion(context) }
}

/** Spatial spec with a reduced-motion twin. */
@Composable
fun <T> motionSpatial(dampingRatio: Float = 0.85f, stiffness: Float = 520f): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else AppMotion.spatial(dampingRatio, stiffness)

/** Effects spec with a reduced-motion twin. */
@Composable
fun <T> motionEffects(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else AppMotion.effects()

/** Tween spec with a reduced-motion twin. */
@Composable
fun <T> motionValue(
    durationMillis: Int = AppMotion.Medium2,
    delayMillis: Int = 0,
    easing: Easing = AppMotion.Standard
): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else AppMotion.value(durationMillis, delayMillis, easing)

/** Duration helper: collapses to 0 ms under reduced motion. */
@Composable
fun motionDuration(millis: Int): Int = if (LocalReducedMotion.current) 0 else millis
