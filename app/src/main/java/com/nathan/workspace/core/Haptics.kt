package com.nathan.workspace.core

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.nathan.workspace.data.AppSettings

/**
 * Haptic twins of the UI sounds — light, never buzzy. Uses platform predefined effects
 * so the device's own haptic tuning is respected.
 */
object Haptics {
    private var vibrator: Vibrator? = null

    fun init(context: Context) {
        if (vibrator != null) return
        val appContext = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /** Small tick for taps, tab changes and toggles. */
    fun tick() = predefined(VibrationEffect.EFFECT_TICK, fallbackDuration = 12L)

    /** Slightly firmer confirmation for success and completed downloads. */
    fun confirm() = predefined(VibrationEffect.EFFECT_CLICK, fallbackDuration = 18L)

    /** Double pulse for errors and destructive confirms. */
    fun reject() = predefined(VibrationEffect.EFFECT_DOUBLE_CLICK, fallbackDuration = 30L)

    private fun predefined(effectId: Int, fallbackDuration: Long) {
        if (!AppSettings.hapticsEnabled) return
        val device = vibrator ?: return
        if (!device.hasVibrator()) return
        runCatching { device.vibrate(VibrationEffect.createPredefined(effectId)) }
            .onFailure {
                runCatching {
                    device.vibrate(
                        VibrationEffect.createOneShot(fallbackDuration, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
            }
    }
}
