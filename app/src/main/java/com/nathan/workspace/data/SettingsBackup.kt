package com.nathan.workspace.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.nathan.workspace.api.WorkflowInputInfo
import java.io.File

/**
 * Cadangan pengaturan aplikasi (Profil → Cadangan).
 *
 * File JSON berisi tema, sakelar suara/getaran/layar/notifikasi, repo aktif,
 * bookmark Web, dan riwayat unduhan. Token GitHub TIDAK PERNAH ditulis ke file
 * cadangan — dan saat pemulihan, kunci apa pun yang bernama token sengaja
 * diabaikan, supaya file cadangan dari mana pun tidak bisa menyuntikkan token.
 */
object SettingsBackup {
    const val BACKUP_VERSION = 1
    const val BACKUP_FILE_NAME = "nathan-workspace-backup.json"

    private val gson = Gson()
    private val bookmarkListType = object : TypeToken<List<WebBookmark>>() {}.type
    private val historyListType = object : TypeToken<List<DownloadHistoryEntry>>() {}.type
    private val workflowInputListType = object : TypeToken<List<WorkflowInputInfo>>() {}.type

    /** Menulis cadangan ke cache lalu mengembalikan file-nya (null bila gagal). */
    fun export(context: Context): File? {
        return runCatching {
            val root = JsonObject().apply {
                addProperty("app", "nathan-workspace")
                addProperty("version", BACKUP_VERSION)
                add(
                    "settings",
                    JsonObject().apply {
                        addProperty("theme_mode", AppSettings.themeMode.id)
                        addProperty("oled_black", AppSettings.oledBlack)
                        addProperty("sound_enabled", AppSettings.soundEnabled)
                        addProperty("haptics_enabled", AppSettings.hapticsEnabled)
                        addProperty("keep_screen_on", AppSettings.keepScreenOn)
                        addProperty("notify_run_finished", AppSettings.notifyRunFinished)
                    }
                )
                addProperty("repo_target", RepoPreferences.target.fullName)
                add(
                    "workflow_target",
                    JsonObject().apply {
                        val target = WorkflowPreferences.target
                        addProperty("owner", target.owner)
                        addProperty("repo", target.repo)
                        addProperty("workflow_file", target.workflowFile)
                        addProperty("workflow_name", target.workflowName)
                        addProperty("ref", target.ref)
                        add("inputs", gson.toJsonTree(target.inputs, workflowInputListType))
                    }
                )
                add("bookmarks", gson.toJsonTree(WebBookmarks.bookmarks, bookmarkListType))
                add("download_history", gson.toJsonTree(DownloadHistory.entries.value, historyListType))
            }
            val dir = File(context.cacheDir, "downloads").apply { mkdirs() }
            val file = File(dir, BACKUP_FILE_NAME)
            file.writeText(gson.toJson(root))
            file
        }.getOrNull()
    }

    /**
     * Memulihkan dari isi file JSON. Mengembalikan pesan Bahasa Indonesia untuk
     * snackbar: sukses (dengan rincian bagian yang diterapkan) atau alasan gagal.
     */
    fun restore(context: Context, jsonText: String): String {
        val root = runCatching { JsonParser.parseString(jsonText) }
            .getOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
            ?: return "File cadangan tidak bisa dibaca"
        if (root.stringOrNull("app") != "nathan-workspace") return "Bukan file cadangan Nathan Workspace"
        if (root.intOrNull("version") != BACKUP_VERSION) return "Versi file cadangan tidak didukung"

        var applied = 0
        val settings = root.objOrNull("settings")
        if (settings != null) {
            AppSettings.restoreFromBackup(
                theme = settings.stringOrNull("theme_mode")?.let { AppThemeMode.fromId(it) },
                oled = settings.boolOrNull("oled_black"),
                sound = settings.boolOrNull("sound_enabled"),
                haptics = settings.boolOrNull("haptics_enabled"),
                keepScreen = settings.boolOrNull("keep_screen_on"),
                notifyFinished = settings.boolOrNull("notify_run_finished")
            )
            applied++
        }
        root.stringOrNull("repo_target")?.let { RepoTarget.parse(it) }?.let {
            RepoPreferences.select(it)
            applied++
        }
        root.objOrNull("workflow_target")?.let { obj ->
            val owner = obj.stringOrNull("owner").orEmpty()
            val repo = obj.stringOrNull("repo").orEmpty()
            val workflowFile = obj.stringOrNull("workflow_file").orEmpty()
            if (owner.isNotBlank() && repo.isNotBlank() && workflowFile.isNotBlank()) {
                val inputs = obj.arrayOrNull("inputs")?.let { array ->
                    runCatching {
                        gson.fromJson<List<WorkflowInputInfo>>(array, workflowInputListType)
                    }.getOrNull()
                } ?: emptyList()
                WorkflowPreferences.select(
                    WorkflowTarget(
                        owner = owner,
                        repo = repo,
                        workflowFile = workflowFile,
                        workflowName = obj.stringOrNull("workflow_name").orEmpty()
                            .ifBlank { workflowFile },
                        ref = obj.stringOrNull("ref").orEmpty().ifBlank { "main" },
                        inputs = inputs
                    )
                )
                applied++
            }
        }
        root.arrayOrNull("bookmarks")?.let { array ->
            runCatching {
                val list: List<WebBookmark> = gson.fromJson(array, bookmarkListType)
                WebBookmarks.replace(list)
                applied++
            }
        }
        root.arrayOrNull("download_history")?.let { array ->
            runCatching {
                val list: List<DownloadHistoryEntry> = gson.fromJson(array, historyListType)
                DownloadHistory.replace(list)
                applied++
            }
        }
        return if (applied == 0) {
            "Tidak ada pengaturan yang bisa dipulihkan dari file ini"
        } else {
            "Pengaturan dipulihkan ($applied bagian)"
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun JsonObject.boolOrNull(key: String): Boolean? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean

    private fun JsonObject.intOrNull(key: String): Int? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt

    private fun JsonObject.objOrNull(key: String): JsonObject? =
        get(key)?.takeIf { it.isJsonObject }?.asJsonObject

    private fun JsonObject.arrayOrNull(key: String) =
        get(key)?.takeIf { it.isJsonArray }?.asJsonArray
}
