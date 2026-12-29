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
        .header("User-Agent", "NathanWorkspace-Android/4.4")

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

    /**
     * Menjalankan workflow terpilih pada [ref] dengan [inputs] sesuai konteks repo.
     * Body dibangun dengan Gson JsonObject supaya nilai input apa pun ter-escape aman.
     */
    suspend fun triggerWorkflow(
        token: String,
        owner: String = OWNER,
        repo: String = REPO,
        workflow: String = WORKFLOW,
        ref: String = "main",
        inputs: Map<String, String> = emptyMap()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JsonObject().apply {
                addProperty("ref", ref.ifBlank { "main" })
                if (inputs.isNotEmpty()) {
                    add("inputs", JsonObject().apply {
                        inputs.forEach { (name, value) -> addProperty(name, value) }
                    })
                }
            }
            val body = payload.toString().toRequestBody(jsonMediaType)
            val response = authRequest(
                "$API_BASE/repos/$owner/$repo/actions/workflows/$workflow/dispatches",
                token
            ).post(body).build().let { client.newCall(it).execute() }
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val detail = response.body?.string().orEmpty()
                val message = try {
                    JsonParser.parseString(detail).asJsonObject.get("message").safeString()
                } catch (_: Exception) {
                    ""
                }
                Result.failure(
                    Exception(
                        if (message.isNotBlank()) {
                            "Menjalankan workflow ditolak GitHub: $message"
                        } else {
                            httpMessage(response.code, "Menjalankan workflow")
                        }
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal menjalankan workflow: ${e.message}"))
        }
    }

    /** Daftar workflow Actions pada satu repo — untuk pemilih repo workflow. */
    suspend fun listWorkflows(
        token: String,
        owner: String,
        repo: String
    ): Result<List<WorkflowInfo>> = withContext(Dispatchers.IO) {
        try {
            val url = "$API_BASE/repos/$owner/$repo/actions/workflows?per_page=100"
            val response = authRequest(url, token).build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(
                    Exception(httpMessage(response.code, "Workflow $owner/$repo"))
                )
            }
            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
            val arr = json.getAsJsonArray("workflows")
                ?: return@withContext Result.failure(Exception("Tidak ada field workflows"))
            Result.success(
                arr.map { it.asJsonObject }.map { obj ->
                    val path = obj.get("path").safeString()
                    WorkflowInfo(
                        id = obj.get("id").safeLong(),
                        name = obj.get("name").safeString().ifBlank { path.substringAfterLast('/') },
                        path = path,
                        fileName = path.substringAfterLast('/'),
                        state = obj.get("state").safeString(),
                        htmlUrl = obj.get("html_url").safeString()
                    )
                }.sortedBy { it.name.lowercase() }
            )
        } catch (e: Exception) {
            Result.failure(Exception("Gagal memuat workflow: ${e.message}"))
        }
    }

    /**
     * Membaca file workflow dan menentukan apakah ia bisa dijalankan manual
     * (`workflow_dispatch`) beserta inputnya. Dipakai sebelum target diganti,
     * supaya repo/workflow yang tidak cocok tidak pernah menjadi target aktif.
     */
    suspend fun getWorkflowDispatch(
        token: String,
        owner: String,
        repo: String,
        workflowPath: String
    ): Result<WorkflowDispatchInfo> = withContext(Dispatchers.IO) {
        try {
            val url = "$API_BASE/repos/$owner/$repo/contents/$workflowPath"
            val response = authRequest(url, token).build().let { client.newCall(it).execute() }
            val body = response.body?.string()
            if (!response.isSuccessful || body.isNullOrBlank()) {
                return@withContext Result.failure(
                    Exception(httpMessage(response.code, "File workflow $workflowPath"))
                )
            }
            val json = parseJson(body).getOrElse { return@withContext Result.failure(it) }
            val encoded = json.get("content").safeString().replace("\n", "")
            val yaml = try {
                String(java.util.Base64.getMimeDecoder().decode(encoded), Charsets.UTF_8)
            } catch (_: Exception) {
                return@withContext Result.failure(Exception("File workflow tidak bisa dibaca"))
            }
            Result.success(parseWorkflowDispatch(yaml))
        } catch (e: Exception) {
            Result.failure(Exception("Gagal membaca workflow: ${e.message}"))
        }
    }

    /**
     * Parser YAML seperlunya untuk blok `on.workflow_dispatch.inputs`.
     * Hanya membaca nama input + description/required/default/type; struktur
     * lain di file workflow tidak disentuh.
     */
    private fun parseWorkflowDispatch(yaml: String): WorkflowDispatchInfo {
        val lines = yaml.lines()
        var dispatchIndent: Int? = null
        var inputsIndent: Int? = null
        var currentName: String? = null
        var currentIndent = Int.MAX_VALUE
        val found = linkedMapOf<String, MutableMap<String, String>>()

        fun indentOf(line: String): Int = line.takeWhile { it == ' ' }.length
        fun unquote(value: String): String =
            value.trim().removeSurrounding("\"").removeSurrounding("'")

        for (raw in lines) {
            if (raw.isBlank() || raw.trimStart().startsWith("#")) continue
            val indent = indentOf(raw)
            val content = raw.trim()

            if (dispatchIndent == null) {
                if (content == "workflow_dispatch:" || content.startsWith("workflow_dispatch:")) {
                    dispatchIndent = indent
                    // Bentuk ringkas: on: [workflow_dispatch] / workflow_dispatch: (tanpa input)
                    if (content.removePrefix("workflow_dispatch:").trim().isNotEmpty()) {
                        return WorkflowDispatchInfo(isDispatchable = true, inputs = emptyList())
                    }
                } else if (content.contains("workflow_dispatch") &&
                    (content.startsWith("on:") || content.startsWith("on :"))
                ) {
                    return WorkflowDispatchInfo(isDispatchable = true, inputs = emptyList())
                }
                continue
            }

            val base = dispatchIndent
            if (indent <= base) break

            if (inputsIndent == null) {
                if (content == "inputs:") inputsIndent = indent
                continue
            }

            val inputsBase = inputsIndent
            if (indent <= inputsBase) break

            val key = content.substringBefore(':').trim()
            val value = content.substringAfter(':', "").trim()
            if (currentName == null || indent <= currentIndent) {
                if (key.isNotBlank() && value.isEmpty()) {
                    currentName = key
                    currentIndent = indent
                    found.getOrPut(key) { mutableMapOf() }
                }
            } else {
                currentName?.let { name ->
                    if (key in setOf("description", "required", "default", "type")) {
                        found.getOrPut(name) { mutableMapOf() }[key] = unquote(value)
                    }
                }
            }
        }

        if (dispatchIndent == null) {
            return WorkflowDispatchInfo(isDispatchable = false, inputs = emptyList())
        }
        return WorkflowDispatchInfo(
            isDispatchable = true,
            inputs = found.map { (name, attrs) ->
                WorkflowInputInfo(
                    name = name,
                    description = attrs["description"].orEmpty(),
                    required = attrs["required"]?.equals("true", ignoreCase = true) == true,
                    defaultValue = attrs["default"].orEmpty(),
                    type = attrs["type"].orEmpty().ifBlank { "string" }
                )
            }
        )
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

data class WorkflowInfo(
    val id: Long,
    val name: String,
    val path: String,
    val fileName: String,
    val state: String = "",
    val htmlUrl: String = ""
)

data class WorkflowInputInfo(
    val name: String = "",
    val description: String = "",
    val required: Boolean = false,
    val defaultValue: String = "",
    val type: String = "string"
)

data class WorkflowDispatchInfo(
    val isDispatchable: Boolean,
    val inputs: List<WorkflowInputInfo> = emptyList()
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
