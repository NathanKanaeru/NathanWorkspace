package com.nathan.workspace.core

import android.content.Context

/**
 * One entry point for every piece of UI feedback, so the rules in DESIGN.md stay
 * enforceable: one effect per user action, never on every scroll, never looping.
 */
object Feedback {
    fun init(context: Context) {
        SoundEffects.init(context)
        Haptics.init(context)
    }

    /** Primary buttons, list rows, icon buttons. */
    fun tap() {
        Haptics.tick()
        SoundEffects.play(Sfx.Tap)
    }

    /** Tab / destination changes. */
    fun nav() {
        Haptics.tick()
        SoundEffects.play(Sfx.Nav)
    }

    /** Switches, segmented controls, filter chips. */
    fun toggle(nowOn: Boolean) {
        Haptics.tick()
        SoundEffects.play(if (nowOn) Sfx.ToggleOn else Sfx.ToggleOff)
    }

    /** A workflow finished green, a repo validated, settings saved. */
    fun confirm() {
        Haptics.confirm()
        SoundEffects.play(Sfx.Success)
    }

    /** Failures, blocked navigation, destructive confirmations. */
    fun error() {
        Haptics.reject()
        SoundEffects.play(Sfx.Error)
    }

    /** An asset finished downloading. */
    fun downloadCompleted() {
        Haptics.confirm()
        SoundEffects.play(Sfx.DownloadDone)
    }

    /** Handing an APK to the system installer. */
    fun install() {
        Haptics.confirm()
        SoundEffects.play(Sfx.Install)
    }
}
