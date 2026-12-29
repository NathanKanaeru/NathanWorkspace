package com.nathan.workspace.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.nathan.workspace.api.GitHubApi
import com.nathan.workspace.api.JobInfo
import com.nathan.workspace.api.WorkflowRunInfo
import com.nathan.workspace.core.RunNotifier
import com.nathan.workspace.data.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Tab Workflow: riwayat run + polling.
 *
 * Polling mewarisi rentang sebelumnya (4 detik saat ada run aktif, 10 detik saat idle)
 * tetapi sekarang juga menerbitkan [completedEvent] ketika sebuah run yang tadinya aktif
 * selesai — itulah pemicu suara/haptic dan snackbar "run selesai" di layar mana pun.
 */
class WorkflowViewModel(application: Application) : AndroidViewModel(application) {

    private val _runs = MutableStateFlow<List<WorkflowRunInfo>>(emptyList())
    val runs: StateFlow<List<WorkflowRunInfo>> = _runs.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isTriggering = MutableStateFlow(false)
    val isTriggering: StateFlow<Boolean> = _isTriggering.asStateFlow()

    private val _isRerunning = MutableStateFlow(false)
    val isRerunning: StateFlow<Boolean> = _isRerunning.asStateFlow()

    private val _rerunEvent = MutableStateFlow<RerunEvent?>(null)
    val rerunEvent: StateFlow<RerunEvent?> = _rerunEvent.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _triggerEvent = MutableStateFlow<TriggerEvent?>(null)
    val triggerEvent: StateFlow<TriggerEvent?> = _triggerEvent.asStateFlow()

    private val _completedEvent = MutableStateFlow<RunCompletionEvent?>(null)
    val completedEvent: StateFlow<RunCompletionEvent?> = _completedEvent.asStateFlow()

    /** Job per run — dimuat on-demand dari JobsSheet, bukan dari polling. */
    private val _jobs = MutableStateFlow<List<JobInfo>>(emptyList())
    val jobs: StateFlow<List<JobInfo>> = _jobs.asStateFlow()

    private val _jobsLoading = MutableStateFlow(false)
    val jobsLoading: StateFlow<Boolean> = _jobsLoading.asStateFlow()

    private val _jobsError = MutableStateFlow<String?>(null)
    val jobsError: StateFlow<String?> = _jobsError.asStateFlow()

    /** Log per job id — hanya job yang dibuka yang dimuat. */
    private val _jobLogs = MutableStateFlow<Map<Long, String>>(emptyMap())
    val jobLogs: StateFlow<Map<Long, String>> = _jobLogs.asStateFlow()

    /** Id job yang log-nya sedang dimuat. */
    private val _jobLogsLoading = MutableStateFlow<Set<Long>>(emptySet())
    val jobLogsLoading: StateFlow<Set<Long>> = _jobLogsLoading.asStateFlow()

    private var jobsRunId: Long? = null

    private var pollingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)
    private var previouslyActive = emptySet<Long>()

    fun startPolling(token: String) {
        if (token.isBlank()) return
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                fetchRuns(token, background = true)
                val hasActive = _runs.value.any { it.isActive }
                delay(if (hasActive) 4_000L else 10_000L)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun refreshRuns(token: String) {
        scope.launch { fetchRuns(token, background = false) }
    }

    /** Pull-to-refresh: berbeda dari refresh biasa karena punya state sendiri. */
    fun pullRefresh(token: String) {
        if (token.isBlank()) return
        _isRefreshing.value = true
        scope.launch {
            fetchRuns(token, background = true)
            _isRefreshing.value = false
        }
    }

    private suspend fun fetchRuns(token: String, background: Boolean) {
        if (!background) _isLoading.value = true

        val result = GitHubApi.listRuns(token, perPage = 20)
        result.fold(
            onSuccess = { fetched ->
                detectCompletions(fetched)
                _runs.value = fetched
                _error.value = null
            },
            onFailure = { e ->
                if (!background) _error.value = e.message ?: "Gagal memuat riwayat"
            }
        )

        if (!background) _isLoading.value = false
    }

    private fun detectCompletions(fetched: List<WorkflowRunInfo>) {
        if (previouslyActive.isNotEmpty()) {
            val finished = fetched.firstOrNull { run ->
                run.id in previouslyActive && run.status == "completed"
            }
            if (finished != null) {
                val success = finished.conclusion == "success"
                _completedEvent.value = RunCompletionEvent(
                    runId = finished.id,
                    runNumber = finished.runNumber,
                    success = success,
                    conclusion = finished.conclusion
                )
                // Notifikasi sistem sekali per run — hanya bila sakelarnya menyala.
                if (AppSettings.notifyRunFinished) {
                    RunNotifier.notifyRunFinished(
                        getApplication(),
                        finished.runNumber,
                        success,
                        finished.conclusion
                    )
                }
            }
        }
        previouslyActive = fetched.filter { it.isActive }.map { it.id }.toSet()
    }

    fun startRun(code: String, token: String) {
        if (token.isBlank()) {
            _triggerEvent.value = TriggerEvent.Failure("Token tidak tersedia. Silakan masuk ulang.")
            return
        }
        if (code.isBlank()) return
        _isTriggering.value = true
        scope.launch {
            val result = GitHubApi.triggerWorkflow(token, code)
            result.fold(
                onSuccess = {
                    _error.value = null
                    _triggerEvent.value = TriggerEvent.Success
                    AppSettings.recordTriggeredRun()
                    delay(2000)
                    fetchRuns(token, background = true)
                },
                onFailure = { e ->
                    _triggerEvent.value = TriggerEvent.Failure(e.message ?: "Gagal menjalankan workflow")
                }
            )
            _isTriggering.value = false
        }
    }

    fun cancelRun(token: String, runId: Long) {
        scope.launch {
            val result = GitHubApi.cancelRun(token, runId)
            if (result.isSuccess) {
                delay(1000)
                fetchRuns(token, background = false)
            } else {
                _error.value = result.exceptionOrNull()?.message ?: "Gagal membatalkan run"
            }
        }
    }

    fun deleteRun(token: String, runId: Long) {
        scope.launch {
            val result = GitHubApi.deleteRun(token, runId)
            if (result.isSuccess) {
                _runs.value = _runs.value.filter { it.id != runId }
            } else {
                _error.value = result.exceptionOrNull()?.message ?: "Gagal menghapus run"
            }
        }
    }

    /** Jalankan ulang hanya job yang gagal dari run yang sudah selesai. */
    fun rerunFailedJobs(token: String, runId: Long) {
        if (token.isBlank()) {
            _rerunEvent.value = RerunEvent.Failure("Token tidak tersedia. Silakan masuk ulang.")
            return
        }
        _isRerunning.value = true
        scope.launch {
            val result = GitHubApi.rerunFailedJobs(token, runId)
            result.fold(
                onSuccess = {
                    _rerunEvent.value = RerunEvent.Success("Job yang gagal dijalankan ulang")
                    delay(1000)
                    fetchRuns(token, background = true)
                },
                onFailure = { e ->
                    _rerunEvent.value = RerunEvent.Failure(e.message ?: "Gagal menjalankan ulang job yang gagal")
                }
            )
            _isRerunning.value = false
        }
    }

    /** Jalankan ulang seluruh run dari awal. */
    fun rerunRun(token: String, runId: Long) {
        if (token.isBlank()) {
            _rerunEvent.value = RerunEvent.Failure("Token tidak tersedia. Silakan masuk ulang.")
            return
        }
        _isRerunning.value = true
        scope.launch {
            val result = GitHubApi.rerunRun(token, runId)
            result.fold(
                onSuccess = {
                    _rerunEvent.value = RerunEvent.Success("Run dijalankan ulang")
                    delay(1000)
                    fetchRuns(token, background = true)
                },
                onFailure = { e ->
                    _rerunEvent.value = RerunEvent.Failure(e.message ?: "Gagal menjalankan ulang run")
                }
            )
            _isRerunning.value = false
        }
    }

    fun consumeRerunEvent() {
        _rerunEvent.value = null
    }

    fun deleteRunLogs(token: String, runId: Long) {
        scope.launch {
            val result = GitHubApi.deleteRunLogs(token, runId)
            if (result.isFailure) {
                _error.value = result.exceptionOrNull()?.message ?: "Gagal menghapus log"
            } else {
                _error.value = "Log run #$runId dihapus"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun consumeTriggerEvent() {
        _triggerEvent.value = null
    }

    fun consumeCompletedEvent() {
        _completedEvent.value = null
    }

    suspend fun fetchLogs(token: String, runId: Long): String {
        val jobsResult = GitHubApi.getRunJobs(token, runId)
        val jobs = jobsResult.getOrNull() ?: return jobsResult.exceptionOrNull()?.message
            ?: "Log tidak bisa dimuat"
        return buildLogsString(jobs, token)
    }

    private suspend fun buildLogsString(jobs: List<JobInfo>, token: String): String {
        if (jobs.isEmpty()) return "Belum ada job untuk run ini."
        val sb = StringBuilder()
        for (job in jobs) {
            val jobIcon = when (job.status) {
                "completed" -> if (job.conclusion == "success") "\u2713" else "\u2717"
                "in_progress" -> "\u25B6"
                else -> "\u25CB"
            }
            val jobStatus = job.status.uppercase().replace("_", " ")
            sb.appendLine("$jobIcon JOB: ${job.name} [$jobStatus]")
            if (job.conclusion != null && job.conclusion != "success") {
                sb.appendLine("  Kesimpulan: ${job.conclusion.uppercase()}")
            }

            for (step in job.steps) {
                val stepIcon = when (step.status) {
                    "completed" -> if (step.conclusion == "success") "\u2713" else "\u2717"
                    "in_progress" -> "\u25B6"
                    else -> "\u25CB"
                }
                val stepConclusion = step.conclusion?.uppercase()
                    ?: step.status.uppercase().replace("_", " ")
                sb.appendLine("  $stepIcon Langkah ${step.number}: ${step.name} [$stepConclusion]")
            }

            if (job.status == "completed" || job.status == "in_progress") {
                GitHubApi.getJobLogs(token, job.id).onSuccess { logText ->
                    if (logText.isNotBlank()) {
                        val truncated = logText.take(2000)
                        sb.appendLine("  --- Log ---")
                        truncated.lines().forEach { sb.appendLine("  $it") }
                        if (logText.length > 2000) {
                            sb.appendLine("  ... (${logText.length - 2000} byte lagi)")
                        }
                        sb.appendLine("  --- Selesai ---")
                    }
                }
            }
            sb.appendLine()
        }
        return sb.toString()
    }

    fun loadJobs(token: String, runId: Long) {
        if (token.isBlank()) return
        if (jobsRunId == runId && _jobs.value.isNotEmpty() && !_jobsLoading.value) return
        jobsRunId = runId
        _jobsLoading.value = true
        _jobsError.value = null
        scope.launch {
            val result = GitHubApi.getRunJobs(token, runId)
            result.fold(
                onSuccess = { fetched ->
                    _jobs.value = fetched
                    _jobsError.value = null
                },
                onFailure = { e ->
                    _jobs.value = emptyList()
                    _jobsError.value = e.message ?: "Gagal memuat job"
                }
            )
            _jobsLoading.value = false
        }
    }

    fun loadJobLogs(token: String, jobId: Long) {
        if (token.isBlank()) return
        if (jobId in _jobLogs.value || jobId in _jobLogsLoading.value) return
        _jobLogsLoading.value = _jobLogsLoading.value + jobId
        scope.launch {
            val result = GitHubApi.getJobLogs(token, jobId)
            result.fold(
                onSuccess = { logText ->
                    _jobLogs.value = _jobLogs.value + (jobId to logText)
                },
                onFailure = { e ->
                    _jobLogs.value = _jobLogs.value + (jobId to "Gagal memuat log: ${e.message ?: "kesalahan tidak diketahui"}")
                }
            )
            _jobLogsLoading.value = _jobLogsLoading.value - jobId
        }
    }

    fun clearJobs() {
        jobsRunId = null
        _jobs.value = emptyList()
        _jobsLoading.value = false
        _jobsError.value = null
        _jobLogs.value = emptyMap()
        _jobLogsLoading.value = emptySet()
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }
}

/** Hasil dispatch workflow: sukses atau pesan gagal untuk snackbar. */
sealed interface TriggerEvent {
    data object Success : TriggerEvent
    data class Failure(val message: String) : TriggerEvent
}

/** Run yang tadinya aktif kini selesai — pemicu suara/notifikasi. */
data class RunCompletionEvent(
    val runId: Long,
    val runNumber: Int,
    val success: Boolean,
    val conclusion: String?
)

/** Hasil rerun: sukses atau pesan gagal untuk snackbar. */
sealed interface RerunEvent {
    data class Success(val message: String) : RerunEvent
    data class Failure(val message: String) : RerunEvent
}
