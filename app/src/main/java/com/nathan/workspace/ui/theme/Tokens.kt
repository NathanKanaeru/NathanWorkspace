package com.nathan.workspace.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** DESIGN.md v3.0 spacing scale — no arbitrary pixel values anywhere in the app. */
object AppSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val compact = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 32.dp
    val xxl = 48.dp

    /** Minimum touch target, even when the visual element is smaller. */
    val touchTarget = 48.dp
}

/** Icon sizing steps used by buttons, list rows and navigation. */
object AppSizes {
    val iconSmall = 18.dp
    val icon = 24.dp
    val iconLarge = 32.dp
    val iconHero = 48.dp

    /** Skeleton/placeholder blocks. */
    val skeletonLine = 12.dp
    val skeletonCard = 80.dp

    /** Hero panels and empty-state art. */
    val heroArt = 64.dp
}

/**
 * Status vocabulary — fixed hues across both schemes so a green run stays green in dark
 * and light mode. Always pair with [StatusOnForeground] when the colour is the fill.
 */
object AppStatus {
    val queued: Color = StatusQueued
    val running: Color = StatusRunning
    val success: Color = StatusSuccess
    val cancelled: Color = StatusCancelled
    val failure: Color = StatusFailure
    val skipped: Color = Color(0xFFA9AFB8)
    val onForeground: Color = StatusOnForeground

    /** Container fill: the status hue at chip strength, readable in both schemes. */
    fun container(accent: Color): Color = accent.copy(alpha = 0.18f)

    /** Maps a GitHub run status/conclusion pair onto the fixed vocabulary. */
    fun tone(status: String?, conclusion: String?): ChipTone = when {
        !conclusion.isNullOrBlank() -> when (conclusion.lowercase()) {
            "success" -> ChipTone("Sukses", success)
            "failure", "startup_failure", "timed_out" -> ChipTone("Gagal", failure)
            "cancelled" -> ChipTone("Dibatalkan", cancelled)
            "skipped" -> ChipTone("Dilewati", skipped)
            "action_required" -> ChipTone("Perlu tindakan", queued)
            else -> ChipTone(conclusion.replace('_', ' ').replaceFirstChar { it.uppercase() }, skipped)
        }

        status.equals("in_progress", true) -> ChipTone("Berjalan", running)
        status.equals("queued", true) || status.equals("pending", true) ||
            status.equals("requested", true) || status.equals("waiting", true) ->
            ChipTone("Antre", queued)

        status.equals("completed", true) -> ChipTone("Selesai", success)
        else -> ChipTone(status?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: "Tidak diketahui", skipped)
    }
}

/** A status chip's label + accent colour. */
data class ChipTone(val label: String, val accent: Color)
