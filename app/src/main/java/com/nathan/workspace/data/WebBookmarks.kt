package com.nathan.workspace.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Satu bookmark tab Web: judul yang tampil di chip + URL yang dibuka saat diketuk. */
data class WebBookmark(val title: String, val url: String) {

    /** Identitas unik bookmark: URL-nya (dedupe juga berdasarkan ini). */
    val id: String get() = url
}

/**
 * Bookmark tab Web, disimpan di `SharedPreferences("web_bookmarks")` sebagai JSON dan
 * dipublikasikan sebagai Compose state supaya baris bookmark ikut berubah begitu
 * bookmark ditambah atau dihapus.
 *
 * Saat pertama kali dibuka (belum ada data tersimpan), daftar diisi satu bookmark
 * bawaan: Chrome Remote Desktop. Kalau pengguna menghapus semua bookmark, daftar
 * tetap kosong — bawaan tidak dimunculkan lagi.
 */
object WebBookmarks {
    private const val PREFS_NAME = "web_bookmarks"
    private const val KEY_BOOKMARKS = "bookmarks"

    /** Bookmark bawaan saat pertama kali. */
    val DefaultBookmark = WebBookmark(
        title = "Chrome Remote Desktop",
        url = "https://remotedesktop.google.com/access"
    )

    private val gson = Gson()
    private val listType = object : TypeToken<List<WebBookmark>>() {}.type

    private var prefs: SharedPreferences? = null

    var bookmarks by mutableStateOf<List<WebBookmark>>(emptyList())
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        bookmarks = if (store.contains(KEY_BOOKMARKS)) {
            readStored(store)
        } else {
            // Pertama kali: simpan bookmark bawaan supaya tetap ada setelah restart.
            val seeded = listOf(DefaultBookmark)
            writeStored(store, seeded)
            seeded
        }
    }

    /** Apakah [url] sudah ada di daftar bookmark. */
    fun isBookmarked(url: String): Boolean {
        val normalized = normalize(url)
        return normalized.isNotBlank() && bookmarks.any { normalize(it.url) == normalized }
    }

    /**
     * Menambah bookmark baru. Mengembalikan `false` (tanpa mengubah apa pun) kalau
     * URL sudah ada di daftar, `true` kalau berhasil ditambah.
     */
    fun add(title: String, url: String): Boolean {
        val cleanUrl = normalize(url)
        if (cleanUrl.isBlank()) return false
        if (isBookmarked(cleanUrl)) return false
        val cleanTitle = title.trim().ifBlank { cleanUrl }
        val updated = bookmarks + WebBookmark(title = cleanTitle, url = cleanUrl)
        bookmarks = updated
        persist()
        return true
    }

    /** Menghapus bookmark dengan URL tersebut; tidak terjadi apa-apa kalau tidak ada. */
    fun remove(url: String) {
        val normalized = normalize(url)
        if (normalized.isBlank()) return
        val updated = bookmarks.filter { normalize(it.url) != normalized }
        if (updated.size == bookmarks.size) return
        bookmarks = updated
        persist()
    }

    /**
     * Mengganti seluruh daftar (dipakai pemulihan cadangan). Entri tidak valid
     * dibuang; daftar kosong berarti benar-benar kosong, bukan kembali ke bawaan.
     */
    fun replace(list: List<WebBookmark>) {
        val cleaned = list
            .filter { it.url.isNotBlank() }
            .map { it.copy(title = it.title.trim().ifBlank { it.url.trim() }, url = it.url.trim()) }
            .distinctBy { normalize(it.url) }
        bookmarks = cleaned
        persist()
    }

    private fun normalize(url: String): String = url.trim()

    private fun readStored(store: SharedPreferences): List<WebBookmark> {
        val raw = store.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val parsed: List<WebBookmark>? = gson.fromJson(raw, listType)
            parsed
                ?.filter { it.url.isNotBlank() }
                ?.map { it.copy(title = it.title.trim().ifBlank { it.url.trim() }, url = it.url.trim()) }
                ?.distinctBy { normalize(it.url) }
                ?: emptyList()
        }.getOrElse { emptyList() }
    }

    private fun writeStored(store: SharedPreferences, list: List<WebBookmark>) {
        runCatching {
            store.edit().putString(KEY_BOOKMARKS, gson.toJson(list)).apply()
        }
    }

    private fun persist() {
        val store = prefs ?: return
        writeStored(store, bookmarks)
    }
}
