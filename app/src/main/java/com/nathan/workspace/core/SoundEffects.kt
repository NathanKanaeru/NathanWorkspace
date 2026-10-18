package com.nathan.workspace.core

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.RawRes
import com.nathan.workspace.R
import com.nathan.workspace.data.AppSettings

/**
 * The eight synthesized UI effects (see `tools/generate_sounds.py` and DESIGN.md →
 * `sound`). They play on the sonification stream, so the device's sound-effects volume
 * and silent mode are respected, and one switch turns the whole layer off.
 */
enum class Sfx(@RawRes val resId: Int, val volume: Float) {
    Tap(R.raw.sfx_tap, 0.50f),
    Nav(R.raw.sfx_nav, 0.45f),
    ToggleOn(R.raw.sfx_toggle_on, 0.45f),
    ToggleOff(R.raw.sfx_toggle_off, 0.45f),
    Success(R.raw.sfx_success, 0.55f),
    Error(R.raw.sfx_error, 0.50f),
    DownloadDone(R.raw.sfx_download_done, 0.55f),
    Install(R.raw.sfx_install, 0.50f)
}

object SoundEffects {
    private var pool: SoundPool? = null
    private val sampleIds = HashMap<Sfx, Int>()
    private val loadedIds = HashSet<Int>()

    fun init(context: Context) {
        if (pool != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attributes)
            .build()
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loadedIds.add(sampleId)
        }
        Sfx.entries.forEach { sfx ->
            sampleIds[sfx] = soundPool.load(context.applicationContext, sfx.resId, 1)
        }
        pool = soundPool
    }

    /** No-op while the sound layer is switched off or a sample has not finished loading. */
    fun play(sfx: Sfx) {
        if (!AppSettings.soundEnabled) return
        val soundPool = pool ?: return
        val id = sampleIds[sfx] ?: return
        if (!loadedIds.contains(id)) return
        soundPool.play(id, sfx.volume, sfx.volume, 1, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
        sampleIds.clear()
        loadedIds.clear()
    }
}
