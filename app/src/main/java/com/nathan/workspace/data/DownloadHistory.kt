package com.nathan.workspace.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** Satu unduhan aset yang selesai, dicatat tab Repo. */
data class DownloadHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val assetName: String = "",
    val repoFullName: String = "",
    val sizeBytes: Long = 0L,
    val finishedAtMillis: Long = 0L,
    val status: String = STATUS_DONE
) {
    companion object {
        const val STATUS_DONE = "selesai"
    }
}

/**
 * Riwayat unduhan tab Repo: daftar entri yang disimpan di
 * `SharedPreferences("downloads_history")` sebagai JSON dan dipublikasikan sebagai
 * [StateFlow] supaya layar ikut berubah begitu ada unduhan selesai atau entri dihapus.
 *
 * Polanya meniru [RepoPreferences]: satu object, satu file prefs, batas entri, dan semua
 * baca/tulis JSON dibungkus agar data rusak tidak pernah membuat aplikasi crash.
 */
object DownloadHistory {
    private const val PREFS_NAME = "downloads_history"
    private const val KEY_ENTRIES = "entries"
    private const val HISTORY_LIMIT = 50

    private val gson = Gson()
    private val listType = object : TypeToken<List<DownloadHistoryEntry>>() {}.type

    private var prefs: SharedPreferences? = null

    private val _entries = MutableStateFlow<List<DownloadHistoryEntry>>(emptyList())
    val entries: StateFlow<List<DownloadHistoryEntry>> = _entries.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _entries.value = loadFromPrefs()
    }

    private fun loadFromPrefs(): List<DownloadHistoryEntry> {
        val raw = runCatching { prefs?.getString(KEY_ENTRIES, null) }.getOrNull()
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val parsed: List<DownloadHistoryEntry>? = gson.fromJson(raw, listType)
            (parsed ?: emptyList())
                .filter { it.id.isNotBlank() && it.assetName.isNotBlank() }
                .take(HISTORY_LIMIT)
        }.getOrDefault(emptyList())
    }

    private fun save(entries: List<DownloadHistoryEntry>) {
        _entries.value = entries
        runCatching {
            prefs?.edit()?.putString(KEY_ENTRIES, gson.toJson(entries))?.apply()
        }
    }

    /** Menambah entri baru di paling atas; hanya 50 entri terbaru yang disimpan. */
    fun add(entry: DownloadHistoryEntry) {
        val cleaned = entry.copy(
            assetName = entry.assetName.ifBlank { "Aset tidak dikenal" },
            status = DownloadHistoryEntry.STATUS_DONE
        )
        save((listOf(cleaned) + _entries.value).take(HISTORY_LIMIT))
    }

    /** Menghapus satu entri berdasarkan id-nya. */
    fun remove(id: String) {
        if (_entries.value.none { it.id == id }) return
        save(_entries.value.filter { it.id != id })
    }

    /** Menghapus seluruh riwayat. File yang sudah diunduh tidak ikut terhapus. */
    fun clear() {
        save(emptyList())
    }

    /** Mengganti seluruh riwayat (dipakai pemulihan cadangan). */
    fun replace(entries: List<DownloadHistoryEntry>) {
        val cleaned = entries
            .filter { it.id.isNotBlank() && it.assetName.isNotBlank() }
            .take(HISTORY_LIMIT)
        save(cleaned)
    }
}
