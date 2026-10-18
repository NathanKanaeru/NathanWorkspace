package com.nathan.workspace.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Tanggal dan ukuran file, semuanya dalam bahasa Indonesia. Satu tempat supaya tidak ada
 * layar yang menulis format sendiri-sendiri.
 */
object Format {

    private val idLocale = Locale.forLanguageTag("id-ID")

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", idLocale)
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", idLocale)

    /** "12,4 MB" / "845 KB". */
    fun bytes(size: Long): String {
        val kb = size / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$size B"
        }
    }

    /** "3 menit lalu" — dipakai riwayat run dan rilis. */
    fun relative(iso: String?): String {
        val instant = parse(iso) ?: return "-"
        val seconds = java.time.Duration.between(instant, Instant.now()).seconds
        return when {
            seconds < 60 -> "baru saja"
            seconds < 3600 -> "${seconds / 60} menit lalu"
            seconds < 86_400 -> "${seconds / 3600} jam lalu"
            seconds < 2_592_000 -> "${seconds / 86_400} hari lalu"
            else -> date(iso)
        }
    }

    fun dateTime(iso: String?): String {
        val instant = parse(iso) ?: return "-"
        return dateTimeFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun date(iso: String?): String {
        val instant = parse(iso) ?: return "-"
        return dateFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    fun time(iso: String?): String {
        val instant = parse(iso) ?: return "-"
        return timeFormatter.format(instant.atZone(ZoneId.systemDefault()))
    }

    /** Durasi antara dua waktu ISO: "1 mnt 24 dtk", "48 dtk". */
    fun duration(startIso: String?, endIso: String?): String? {
        val start = parse(startIso) ?: return null
        val end = parse(endIso) ?: Instant.now()
        val total = java.time.Duration.between(start, end).seconds.coerceAtLeast(0)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return when {
            hours > 0 -> "$hours j $minutes mnt"
            minutes > 0 -> "$minutes mnt $seconds dtk"
            else -> "$seconds dtk"
        }
    }

    private fun parse(iso: String?): Instant? {
        if (iso.isNullOrBlank()) return null
        return try {
            Instant.parse(iso)
        } catch (_: Exception) {
            null
        }
    }
}
