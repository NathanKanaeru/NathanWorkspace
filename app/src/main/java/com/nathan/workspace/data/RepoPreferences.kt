package com.nathan.workspace.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Repo yang sedang dipantau tab Repo. */
data class RepoTarget(val owner: String, val repo: String) {

    val fullName: String get() = "$owner/$repo"

    companion object {
        /** Bawaan tab Repo: rilis APK dipublikasikan di sini. */
        val Default = RepoTarget("NathanKanaeru", "djava-test")

        /** Menerima "owner/repo", URL GitHub, atau potongan URL. */
        fun parse(input: String): RepoTarget? {
            val cleaned = input.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("github.com/")
                .removeSuffix(".git")
                .trim('/')

            val parts = cleaned.split('/').filter { it.isNotBlank() }
            if (parts.size < 2) return null
            val owner = parts[0].trim()
            val repo = parts[1].trim()
            if (owner.isBlank() || repo.isBlank()) return null
            if (!owner.matches(Regex("[A-Za-z0-9_.-]+"))) return null
            if (!repo.matches(Regex("[A-Za-z0-9_.-]+"))) return null
            return RepoTarget(owner, repo)
        }
    }
}

/**
 * Preferensi tab Repo: repo aktif + riwayat repo yang pernah dibuka, disimpan di
 * `SharedPreferences("repo_target")` dan dipublikasikan sebagai Compose state supaya
 * seluruh layar ikut berubah begitu repo diganti.
 */
object RepoPreferences {
    private const val PREFS_NAME = "repo_target"
    private const val KEY_OWNER = "owner"
    private const val KEY_REPO = "repo"
    private const val KEY_HISTORY = "history"
    private const val HISTORY_SEPARATOR = "\n"
    private const val HISTORY_LIMIT = 8

    private var prefs: SharedPreferences? = null

    var target by mutableStateOf(RepoTarget.Default)
        private set

    var history by mutableStateOf<List<RepoTarget>>(emptyList())
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        val owner = store.getString(KEY_OWNER, null)
        val repo = store.getString(KEY_REPO, null)
        target = if (!owner.isNullOrBlank() && !repo.isNullOrBlank()) {
            RepoTarget(owner, repo)
        } else {
            RepoTarget.Default
        }
        history = store.getString(KEY_HISTORY, null)
            ?.split(HISTORY_SEPARATOR)
            ?.mapNotNull { RepoTarget.parse(it) }
            ?.filter { it != target }
            ?: emptyList()
    }

    /** Menjadikan [next] repo aktif dan menaruh repo sebelumnya di riwayat. */
    fun select(next: RepoTarget) {
        val previous = target
        target = next
        val newHistory = (listOf(previous) + history)
            .filter { it != next }
            .distinct()
            .take(HISTORY_LIMIT)
        history = newHistory
        prefs?.edit()
            ?.putString(KEY_OWNER, next.owner)
            ?.putString(KEY_REPO, next.repo)
            ?.putString(KEY_HISTORY, newHistory.joinToString(HISTORY_SEPARATOR) { it.fullName })
            ?.apply()
    }

    /** Kembali ke bawaan. */
    fun reset() = select(RepoTarget.Default)
}
