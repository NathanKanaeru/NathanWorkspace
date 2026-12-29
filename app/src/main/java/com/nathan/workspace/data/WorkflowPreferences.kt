package com.nathan.workspace.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.nathan.workspace.api.WorkflowInputInfo

/**
 * Target tab Workflow: repo + file workflow + ref yang dipilih pengguna.
 *
 * [inputs] adalah spesifikasi `workflow_dispatch.inputs` dari file workflow terpilih,
 * supaya sheet "Jalankan workflow" menyesuaikan konteks repo (mis. `student_code`
 * untuk studentcolab, input lain untuk repo lain, atau tanpa input sama sekali).
 */
data class WorkflowTarget(
    val owner: String,
    val repo: String,
    val workflowFile: String,
    val workflowName: String,
    val ref: String,
    val inputs: List<WorkflowInputInfo> = emptyList()
) {
    val fullName: String get() = "$owner/$repo"
    val label: String get() = "$fullName · $workflowFile"
    val repoTarget: RepoTarget get() = RepoTarget(owner, repo)

    companion object {
        /** Bawaan lama: tetap studentcolab supaya perilaku lama tidak berubah. */
        val Default = WorkflowTarget(
            owner = "BagasZkyn",
            repo = "studentcolab",
            workflowFile = "student.yml",
            workflowName = "student",
            ref = "main",
            inputs = listOf(
                WorkflowInputInfo(
                    name = "student_code",
                    description = "Kode akses CRD",
                    required = true,
                    defaultValue = "",
                    type = "string"
                )
            )
        )
    }
}

/**
 * Preferensi tab Workflow: target aktif + riwayat target yang pernah dipakai,
 * disimpan di `SharedPreferences("workflow_target")` dan dipublikasikan sebagai
 * Compose state supaya layar, polling, dan sheet ikut berubah begitu diganti.
 */
object WorkflowPreferences {
    private const val PREFS_NAME = "workflow_target"
    private const val KEY_TARGET = "target"
    private const val KEY_HISTORY = "history"
    private const val FIELD_SEPARATOR = "\u001F"
    private const val HISTORY_SEPARATOR = "\n"
    private const val HISTORY_LIMIT = 8

    private val gson = Gson()
    private var prefs: SharedPreferences? = null

    var target by mutableStateOf(WorkflowTarget.Default)
        private set

    var history by mutableStateOf<List<WorkflowTarget>>(emptyList())
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = store
        target = decode(store.getString(KEY_TARGET, null)) ?: WorkflowTarget.Default
        history = store.getString(KEY_HISTORY, null)
            ?.split(HISTORY_SEPARATOR)
            ?.mapNotNull { decode(it) }
            ?.filter { !it.sameWorkflowAs(target) }
            ?: emptyList()
    }

    /** Menjadikan [next] target aktif dan menaruh target sebelumnya di riwayat. */
    fun select(next: WorkflowTarget) {
        val previous = target
        target = next
        val newHistory = (listOf(previous) + history)
            .filter { !it.sameWorkflowAs(next) }
            .distinctBy { "${it.fullName}/${it.workflowFile}" }
            .take(HISTORY_LIMIT)
        history = newHistory
        prefs?.edit()
            ?.putString(KEY_TARGET, encode(next))
            ?.putString(KEY_HISTORY, newHistory.joinToString(HISTORY_SEPARATOR) { encode(it) })
            ?.apply()
    }

    /** Kembali ke bawaan studentcolab. */
    fun reset() = select(WorkflowTarget.Default)

    private fun WorkflowTarget.sameWorkflowAs(other: WorkflowTarget): Boolean =
        owner.equals(other.owner, ignoreCase = true) &&
            repo.equals(other.repo, ignoreCase = true) &&
            workflowFile.equals(other.workflowFile, ignoreCase = true)

    private fun encode(target: WorkflowTarget): String = listOf(
        target.owner,
        target.repo,
        target.workflowFile,
        target.workflowName,
        target.ref,
        gson.toJson(target.inputs)
    ).joinToString(FIELD_SEPARATOR)

    private fun decode(raw: String?): WorkflowTarget? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(FIELD_SEPARATOR)
        if (parts.size < 5) return null
        val inputs = if (parts.size >= 6 && parts[5].isNotBlank()) {
            try {
                val type = object : TypeToken<List<WorkflowInputInfo>>() {}.type
                gson.fromJson<List<WorkflowInputInfo>>(parts[5], type) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
        return WorkflowTarget(
            owner = parts[0],
            repo = parts[1],
            workflowFile = parts[2],
            workflowName = parts[3],
            ref = parts[4].ifBlank { "main" },
            inputs = inputs
        )
    }
}
