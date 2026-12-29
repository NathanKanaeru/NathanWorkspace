package com.nathan.workspace.api

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object GitHubApi {
    private const val API_BASE = "https://api.github.com"

    /** Target workflow (tab Workflow) — tetap seperti sebelumnya. */
    const val OWNER = "BagasZkyn"
    const val REPO = "studentcolab"
    const val WORKFLOW = "student.yml"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    // ---------------------------------------------------------------- helpers

    private fun JsonElement?.safeString(): String {
        if (this == null || isJsonNull) return ""
        return asString
    }

    private fun JsonElement?.safeLong(): Long {
        if (this == null || isJsonNull) return 0L
        return try {
            asLong
        } catch (_: Exception) {
            0L
        }
    }

    private fun JsonElement?.safeInt(): Int {
        if (this == null || isJsonNull) return 0
        return try {
            asInt
        } catch (_: Exception) {
            0
        }
    }

    private fun JsonElement?.safeBoolean(): Boolean {
        if (this == null || isJsonNull) return false
        return try {
            asBoolean
        } catch (_: Exception) {
            false
        }
    }

    private fun authRequest(url: String, token: String) = Request.Builder()
        .url(url)
        .header("Authorization", "Bearer $token")
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "NathanWorkspace-Android/4.3")

    private fun parseJson(body: String): Result<JsonObject> {
        return try {
            val parsed = JsonParser.parseString(body)
            if (!parsed.isJsonObject) {
                Result.failure(Exception("Respon bukan JSON object: ${body.take(200)}"))
            } else {
                Result.success(parsed.asJsonObject)
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal parse JSON: ${body.take(200)}"))
        }
    }

    /** Kode HTTP → pesan bahasa Indonesia. */
    private fun httpMessage(code: Int, what: String): String = when (code) {
        401 -> "Token tidak valid atau kedaluwarsa"
        403 -> "Akses ditolak GitHub (403) — cek izin token"
        404 -> "$what tidak ditemukan (404)"
        409 -> "Repo kosong atau belum punya commit (409)"
        422 -> "Permintaan ditolak GitHub (422)"
        429 -> "Terlalu banyak permintaan ke GitHub (429)"
        in 500..599 -> "Server GitHub bermasalah ($code)"
        else -> "$what gagal (kode $code)"
    }

    private fun parseWorkflowRun(obj: JsonObject) = WorkflowRunInfo(
        id = obj.get("id").safeLong(),
        status = obj.get("status").safeString().ifBlank { "unknown" },
        conclusion = obj.get("conclusion").safeString().ifBlank { null },
        createdAt = obj.get("created_at").safeString(),
        updatedAt = obj.get("updated_at").safeString(),
        htmlUrl = obj.get("html_url").safeString(),
        runNumber = obj.get("run_number").safeInt(),
        displayTitle = obj.get("display_title").safeString(),
        headBranch = obj.get("head_branch").safeString(),
        headSha = obj.get("head_sha").safeString(),
        actorLogin = obj.get("actor")?.let { if (it.isJsonObject) it.asJsonObject.get("login").safeString() else "" }
            ?: ""
    )

    private fun parseRepo(obj: JsonObject) = RepoInfo(
        id = obj.get("id").safeLong(),
        fullName = obj.get("full_name").safeString(),
        name = obj.get("name").safeString(),
        owner = obj.get("owner")?.let { if (it.isJsonObject) it.asJsonObject.get("login").safeString() else "" }
            ?: "",
        description = obj.get("description").safeString(),
        isPrivate = obj.get("private").safeBoolean(),
        defaultBranch = obj.get("default_branch").safeString(),
        updatedAt = obj.get("updated_at").safeString(),
        htmlUrl = obj.get("html_url").safeString(),
        language = obj.get("language").safeString(),
        stars = obj.get("stargazers_count").safeInt(),
        hasReleases = true
    )

    // ---------------------------------------------------------------- auth

    suspend fun validateToken(token: String): Result<UserInfo> = withContext(Dispatchers.IO) {
        try {
            val request = authRequest("$API_BASE/user", token).build()
            val response = client.newCall(request).execute()
            val body = response.body?.string()
            val code = response.code

            if (!response.isSuccessful) {
                val msg = when (code) {
                    401 -> "Token tidak valid"
                    403 -> "Akses ditolak"
                    else -> httpMessage(code, "Validasi token")
                }
                return@withContext Result.failure(Exception(msg))
            }
            if (body.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Respon kosong (200 OK, body kosong)"))
            }

            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }

            Result.success(
                UserInfo(
                    login = json.get("login").safeString(),
                    name = json.get("name").safeString(),
                    avatarUrl = json.get("avatar_url").safeString(),
                    publicRepos = json.get("public_repos").safeInt(),
                    followers = json.get("followers").safeInt(),
                    following = json.get("following").safeInt(),
                    bio = json.get("bio").safeString(),
                    htmlUrl = json.get("html_url").safeString(),
                    createdAt = json.get("created_at").safeString()
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung: ${e.message}"))
        }
    }

    // ---------------------------------------------------------------- repo

    /** Detail satu repo — dipakai untuk memvalidasi repo yang dipilih pengguna. */
    suspend fun getRepo(token: String, owner: String, repo: String): Result<RepoInfo> =
        withContext(Dispatchers.IO) {
            try {
                val response = authRequest("$API_BASE/repos/$owner/$repo", token)
                    .build().let { client.newCall(it).execute() }
                val body = response.body?.string()
                if (!response.isSuccessful || body.isNullOrBlank()) {
                    return@withContext Result.failure(Exception(httpMessage(response.code, "Repo $owner/$repo")))
                }
                val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
                Result.success(parseRepo(json))
            } catch (e: Exception) {
                Result.failure(Exception("Gagal terhubung: ${e.message}"))
            }
        }

    /** Daftar repo yang bisa diakses token — untuk pemilih repo. */
    suspend fun listUserRepos(token: String, perPage: Int = 100): Result<List<RepoInfo>> =
        withContext(Dispatchers.IO) {
            try {
                val url = "$API_BASE/user/repos?per_page=$perPage&sort=updated&affiliation=owner,collaborator,organization_member"
                val response = authRequest(url, token).build().let { client.newCall(it).execute() }
                val body = response.body?.string()
                if (!response.isSuccessful || body.isNullOrBlank()) {
                    return@withContext Result.failure(Exception(httpMessage(response.code, "Daftar repo")))
                }
                val parsed = JsonParser.parseString(body)
                if (!parsed.isJsonArray) {
                    return@withContext Result.failure(Exception("Respon bukan array: ${body.take(200)}"))
                }
                val repos = parsed.asJsonArray.map { parseRepo(it.asJsonObject) }
                    .sortedByDescending { it.updatedAt }
                Result.success(repos)
            } catch (e: Exception) {
                Result.failure(Exception("Gagal terhubung: ${e.message}"))
            }
        }

    // ---------------------------------------------------------------- releases

    suspend fun getReleases(
        token: String,
        owner: String,
        repo: String,
        perPage: Int = 10
    ): Result<List<ReleaseInfo>> = withContext(Dispatchers.IO) {
        try {
            val url = "$API_BASE/repos/$owner/$repo/releases?per_page=$perPage"
            val response = authRequest(url, token).build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(
                    Exception(httpMessage(response.code, "Rilis $owner/$repo"))
                )
            }

            val parsed = JsonParser.parseString(body)
            if (!parsed.isJsonArray) {
                return@withContext Result.failure(Exception("Respon bukan array: ${body.take(200)}"))
            }
            val releases = parsed.asJsonArray.map { it.asJsonObject }.map { obj ->
                val assetsArr = obj.getAsJsonArray("assets")
                val assets = assetsArr?.map { it.asJsonObject }?.map { asset ->
                    AssetInfo(
                        id = asset.get("id").safeLong(),
                        name = asset.get("name").safeString(),
                        size = asset.get("size").safeLong(),
                        downloadCount = asset.get("download_count").safeInt(),
                        browserDownloadUrl = asset.get("browser_download_url").safeString(),
                        contentType = asset.get("content_type").safeString()
                    )
                } ?: emptyList()

                ReleaseInfo(
                    id = obj.get("id").safeLong(),
                    tagName = obj.get("tag_name").safeString(),
                    name = obj.get("name").safeString(),
                    body = obj.get("body").safeString(),
                    publishedAt = obj.get("published_at").safeString().ifBlank {
                        obj.get("created_at").safeString()
                    },
                    htmlUrl = obj.get("html_url").safeString(),
                    isPrerelease = obj.get("prerelease").safeBoolean(),
                    isDraft = obj.get("draft").safeBoolean(),
                    assets = assets
                )
            }
            Result.success(releases)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal memuat rilis: ${e.message}"))
        }
    }

    // ---------------------------------------------------------------- workflow

    suspend fun triggerWorkflow(
        token: String,
        code: String,
        owner: String = OWNER,
        repo: String = REPO,
        workflow: String = WORKFLOW
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val escapedCode = code.replace("\\", "\\\\").replace("\"", "\\\"")
            val body = """{"ref":"main","inputs":{"student_code":"$escapedCode"}}"""
                .toRequestBody(jsonMediaType)
            val response = authRequest(
                "$API_BASE/repos/$owner/$repo/actions/workflows/$workflow/dispatches",
                token
            ).post(body).build().let { client.newCall(it).execute() }
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(httpMessage(response.code, "Menjalankan workflow")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menjalankan workflow: ${e.message}"))
        }
    }

    suspend fun getLatestRun(
        token: String,
        owner: String = OWNER,
        repo: String = REPO,
        workflow: String = WORKFLOW
    ): Result<WorkflowRunInfo> = withContext(Dispatchers.IO) {
        try {
            val url = "$API_BASE/repos/$owner/$repo/actions/workflows/$workflow/runs?per_page=1"
            val response = authRequest(url, token).build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(Exception(httpMessage(response.code, "Run terakhir")))
            }

            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
            val runs = json.getAsJsonArray("workflow_runs")
                ?: return@withContext Result.failure(Exception("Tidak ada field workflow_runs"))
            if (runs.size() == 0) return@withContext Result.failure(Exception("Belum ada run"))

            Result.success(parseWorkflowRun(runs[0].asJsonObject))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal ambil run terakhir: ${e.message}"))
        }
    }

    suspend fun listRuns(
        token: String,
        perPage: Int = 20,
        owner: String = OWNER,
        repo: String = REPO,
        workflow: String = WORKFLOW
    ): Result<List<WorkflowRunInfo>> = withContext(Dispatchers.IO) {
        try {
            val url = "$API_BASE/repos/$owner/$repo/actions/workflows/$workflow/runs?per_page=$perPage"
            val response = authRequest(url, token).build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(Exception(httpMessage(response.code, "Riwayat workflow")))
            }

            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
            val arr = json.getAsJsonArray("workflow_runs")
                ?: return@withContext Result.failure(Exception("Tidak ada field workflow_runs"))
            Result.success(arr.map { parseWorkflowRun(it.asJsonObject) })
        } catch (e: Exception) {
            Result.failure(Exception("Gagal memuat riwayat: ${e.message}"))
        }
    }

    suspend fun getRun(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<WorkflowRunInfo> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId", token)
                .build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(Exception(httpMessage(response.code, "Run #$runId")))
            }
            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
            Result.success(parseWorkflowRun(json))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal ambil run: ${e.message}"))
        }
    }

    suspend fun getRunLogs(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId/logs", token)
                .build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body == null) {
                return@withContext Result.failure(Exception(httpMessage(response.code, "Log run")))
            }
            Result.success(body)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal ambil log: ${e.message}"))
        }
    }

    suspend fun cancelRun(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId/cancel", token)
                .post("".toRequestBody(jsonMediaType)).build().let { client.newCall(it).execute() }
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(httpMessage(response.code, "Membatalkan run")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal membatalkan run: ${e.message}"))
        }
    }

    suspend fun deleteRunLogs(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId/logs", token)
                .delete().build().let { client.newCall(it).execute() }
            if (response.isSuccessful || response.code == 204) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(httpMessage(response.code, "Menghapus log")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menghapus log: ${e.message}"))
        }
    }

    suspend fun deleteRun(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId", token)
                .delete().build().let { client.newCall(it).execute() }
            if (response.isSuccessful || response.code == 204) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(httpMessage(response.code, "Menghapus run")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menghapus run: ${e.message}"))
        }
    }

    suspend fun rerunFailedJobs(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId/rerun-failed-jobs", token)
                .post("".toRequestBody(jsonMediaType)).build().let { client.newCall(it).execute() }
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(httpMessage(response.code, "Menjalankan ulang job yang gagal")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menjalankan ulang job yang gagal: ${e.message}"))
        }
    }

    suspend fun rerunRun(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/runs/$runId/rerun", token)
                .post("".toRequestBody(jsonMediaType)).build().let { client.newCall(it).execute() }
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(httpMessage(response.code, "Menjalankan ulang run")))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menjalankan ulang run: ${e.message}"))
        }
    }

    suspend fun getRunJobs(
        token: String,
        runId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<List<JobInfo>> = withContext(Dispatchers.IO) {
        try {
            val url = "$API_BASE/repos/$owner/$repo/actions/runs/$runId/jobs"
            val response = authRequest(url, token).build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(Exception(httpMessage(response.code, "Job run")))
            }

            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
            val arr = json.getAsJsonArray("jobs")
                ?: return@withContext Result.failure(Exception("Tidak ada field jobs"))
            val jobs = arr.map { it.asJsonObject }.map { obj ->
                val stepsArr = obj.getAsJsonArray("steps")
                val steps = stepsArr?.map { it.asJsonObject }?.map { step ->
                    StepInfo(
                        name = step.get("name").safeString(),
                        status = step.get("status").safeString(),
                        conclusion = step.get("conclusion").safeString().ifBlank { null },
                        number = step.get("number").safeInt()
                    )
                } ?: emptyList()

                JobInfo(
                    id = obj.get("id").safeLong(),
                    name = obj.get("name").safeString(),
                    status = obj.get("status").safeString(),
                    conclusion = obj.get("conclusion").safeString().ifBlank { null },
                    startedAt = obj.get("started_at").safeString(),
                    completedAt = obj.get("completed_at").safeString(),
                    steps = steps
                )
            }
            Result.success(jobs)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal memuat job: ${e.message}"))
        }
    }

    suspend fun getJobLogs(
        token: String,
        jobId: Long,
        owner: String = OWNER,
        repo: String = REPO
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = authRequest("$API_BASE/repos/$owner/$repo/actions/jobs/$jobId/logs", token)
                .build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body == null) {
                return@withContext Result.failure(Exception(httpMessage(response.code, "Log job")))
            }
            Result.success(body)
        } catch (e: Exception) {
            Result.failure(Exception("Gagal ambil log job: ${e.message}"))
        }
    }
}

data class UserInfo(
    val login: String,
    val name: String,
    val avatarUrl: String,
    val publicRepos: Int = 0,
    val followers: Int = 0,
    val following: Int = 0,
    val bio: String = "",
    val htmlUrl: String = "",
    val createdAt: String = ""
)

data class WorkflowRunInfo(
    val id: Long,
    val status: String,
    val conclusion: String?,
    val createdAt: String,
    val updatedAt: String,
    val htmlUrl: String,
    val runNumber: Int = 0,
    val displayTitle: String = "",
    val headBranch: String = "",
    val headSha: String = "",
    val actorLogin: String = ""
) {
    val isActive: Boolean get() = status == "in_progress" || status == "queued" || status == "pending"
}

data class JobInfo(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?,
    val startedAt: String,
    val completedAt: String,
    val steps: List<StepInfo>
)

data class StepInfo(
    val name: String,
    val status: String,
    val conclusion: String?,
    val number: Int
)

data class ReleaseInfo(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val publishedAt: String,
    val htmlUrl: String,
    val isPrerelease: Boolean = false,
    val isDraft: Boolean = false,
    val assets: List<AssetInfo>
)

data class AssetInfo(
    val id: Long,
    val name: String,
    val size: Long,
    val downloadCount: Int,
    val browserDownloadUrl: String,
    val contentType: String
) {
    val isApk: Boolean get() = name.lowercase().endsWith(".apk")
}

data class RepoInfo(
    val id: Long,
    val fullName: String,
    val name: String,
    val owner: String,
    val description: String,
    val isPrivate: Boolean,
    val defaultBranch: String,
    val updatedAt: String,
    val htmlUrl: String,
    val language: String,
    val stars: Int,
    val hasReleases: Boolean = true
)
