package com.nathan.workspace.viewmodel

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import com.nathan.workspace.api.AssetInfo
import com.nathan.workspace.api.GitHubApi
import com.nathan.workspace.api.ReleaseInfo
import com.nathan.workspace.api.RepoInfo
import com.nathan.workspace.core.Format
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.data.RepoTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Tab Repo: rilis dari repo yang dipilih pengguna (`NathanKanaeru/djava-test` secara
 * bawaan) plus unduhan aset lewat DownloadManager.
 *
 * Polling DownloadManager memakai filter ID (bukan seluruh tabel unduhan perangkat) dan
 * membersihkan entri yang hilang, sehingga tidak ada progres yang "nyangkut" setelah
 * unduhan dibatalkan atau dihapus dari sistem.
 */
class RepoViewModel(application: Application) : AndroidViewModel(application) {

    private val _releases = MutableStateFlow<List<ReleaseInfo>>(emptyList())
    val releases: StateFlow<List<ReleaseInfo>> = _releases.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _showAllReleases = MutableStateFlow(false)
    val showAllReleases: StateFlow<Boolean> = _showAllReleases.asStateFlow()

    private val _userRepos = MutableStateFlow<List<RepoInfo>>(emptyList())
    val userRepos: StateFlow<List<RepoInfo>> = _userRepos.asStateFlow()

    private val _isReposLoading = MutableStateFlow(false)
    val isReposLoading: StateFlow<Boolean> = _isReposLoading.asStateFlow()

    private val _isApplyingTarget = MutableStateFlow(false)
    val isApplyingTarget: StateFlow<Boolean> = _isApplyingTarget.asStateFlow()

    private val _targetEvent = MutableStateFlow<TargetEvent?>(null)
    val targetEvent: StateFlow<TargetEvent?> = _targetEvent.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Set<Long>>(emptySet())
    val activeDownloads: StateFlow<Set<Long>> = _activeDownloads.asStateFlow()

    private val _progressMap = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val progressMap: StateFlow<Map<Long, Int>> = _progressMap.asStateFlow()

    private val _speedMap = MutableStateFlow<Map<Long, String>>(emptyMap())
    val speedMap: StateFlow<Map<Long, String>> = _speedMap.asStateFlow()

    private val _downloadErrors = MutableStateFlow<Map<Long, String>>(emptyMap())
    val downloadErrors: StateFlow<Map<Long, String>> = _downloadErrors.asStateFlow()

    private val _completedAssets = MutableStateFlow<Set<Long>>(emptySet())
    val completedAssets: StateFlow<Set<Long>> = _completedAssets.asStateFlow()

    private val dmIdToAsset = mutableMapOf<Long, Long>()
    private val lastBytesMap = mutableMapOf<Long, Long>()
    private val downloadManager: DownloadManager =
        application.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val prefs = application.getSharedPreferences("downloads_repo", Context.MODE_PRIVATE)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var pollingJob: Job? = null

    init {
        restoreActiveDownloads()
        startPolling()
    }

    // ------------------------------------------------------------- unduhan

    private fun restoreActiveDownloads() {
        dmIdToAsset.clear()
        prefs.all.forEach { (key, value) ->
            val dmId = key.toLongOrNull() ?: return@forEach
            val assetId = (value as? Long) ?: (value as? String)?.toLongOrNull() ?: return@forEach
            dmIdToAsset[dmId] = assetId
        }
        _activeDownloads.value = dmIdToAsset.values.toSet()
    }

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                if (dmIdToAsset.isNotEmpty()) pollDownloadManager()
                delay(1000)
            }
        }
    }

    private fun pollDownloadManager() {
        val ids = dmIdToAsset.keys.toLongArray()
        if (ids.isEmpty()) return

        val query = DownloadManager.Query().setFilterById(*ids)
        val cursor: Cursor = try {
            downloadManager.query(query)
        } catch (_: Exception) {
            return
        }

        val seen = mutableSetOf<Long>()
        try {
            if (cursor.moveToFirst()) {
                do {
                    val idIndex = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                    val statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val downloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                    if (idIndex < 0 || statusIndex < 0) continue

                    val dmId = cursor.getLong(idIndex)
                    val assetId = dmIdToAsset[dmId] ?: continue
                    seen.add(dmId)

                    val status = cursor.getInt(statusIndex)
                    val downloaded = if (downloadedIndex >= 0) cursor.getLong(downloadedIndex) else 0L
                    val total = if (totalIndex >= 0) cursor.getLong(totalIndex) else 0L
                    val reason = if (reasonIndex >= 0) cursor.getInt(reasonIndex) else 0

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            _progressMap.value = _progressMap.value + (assetId to 100)
                            _completedAssets.value = _completedAssets.value + assetId
                            removeActiveDownload(dmId)
                        }

                        DownloadManager.STATUS_FAILED -> {
                            _downloadErrors.value = _downloadErrors.value + (assetId to reasonText(reason))
                            removeActiveDownload(dmId)
                        }

                        DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> {
                            val progress = if (total > 0) ((downloaded * 100) / total).toInt() else 0
                            _progressMap.value = _progressMap.value + (assetId to progress)

                            val last = lastBytesMap[dmId] ?: downloaded
                            val delta = (downloaded - last).coerceAtLeast(0)
                            lastBytesMap[dmId] = downloaded
                            _speedMap.value = _speedMap.value + (
                                assetId to "${Format.bytes(downloaded)} / ${Format.bytes(total)} (${Format.bytes(delta)}/s)"
                                )
                        }

                        DownloadManager.STATUS_PENDING -> {
                            _progressMap.value = _progressMap.value + (assetId to 0)
                        }
                    }
                } while (cursor.moveToNext())
            }
        } finally {
            cursor.close()
        }

        // Entri yang sudah tidak ada di DownloadManager (dibatalkan sistem / data dibersihkan)
        (dmIdToAsset.keys - seen).forEach { removeActiveDownload(it) }
    }

    private fun reasonText(reason: Int): String = when (reason) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Ruang penyimpanan tidak cukup"
        DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Penyimpanan tidak ditemukan"
        DownloadManager.ERROR_HTTP_DATA_ERROR -> "Data dari server rusak"
        DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Server menolak unduhan"
        DownloadManager.ERROR_FILE_ERROR -> "Gagal menulis file"
        DownloadManager.ERROR_CANNOT_RESUME -> "Unduhan tidak bisa dilanjutkan"
        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Terlalu banyak pengalihan"
        else -> "Unduhan gagal (kode $reason)"
    }

    private fun saveActiveDownload(dmId: Long, assetId: Long) {
        dmIdToAsset[dmId] = assetId
        prefs.edit().putLong(dmId.toString(), assetId).apply()
        _activeDownloads.value = dmIdToAsset.values.toSet()
    }

    private fun removeActiveDownload(dmId: Long) {
        val assetId = dmIdToAsset.remove(dmId) ?: return
        prefs.edit().remove(dmId.toString()).apply()
        lastBytesMap.remove(dmId)
        _activeDownloads.value = dmIdToAsset.values.toSet()
        _progressMap.value = _progressMap.value - assetId
        _speedMap.value = _speedMap.value - assetId
    }

    fun startDownload(token: String, asset: AssetInfo) {
        try {
            val context = getApplication<Application>()
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            if (dir != null && !dir.exists()) dir.mkdirs()

            File(dir, asset.name).takeIf { it.exists() }?.delete()

            val request = DownloadManager.Request(Uri.parse(asset.browserDownloadUrl))
                .setTitle(asset.name)
                .setDescription("Mengunduh dari ${RepoPreferences.target.fullName}")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, asset.name)
                .addRequestHeader("Authorization", "Bearer $token")
                .addRequestHeader("Accept", "application/octet-stream")

            val downloadId = downloadManager.enqueue(request)
            _downloadErrors.value = _downloadErrors.value - asset.id
            _completedAssets.value = _completedAssets.value - asset.id
            saveActiveDownload(downloadId, asset.id)
            _progressMap.value = _progressMap.value + (asset.id to 0)
            _speedMap.value = _speedMap.value + (asset.id to "Menyiapkan unduhan…")
        } catch (e: Exception) {
            _error.value = "Gagal memulai unduhan: ${e.message}"
        }
    }

    /** Batalkan unduhan aktif (atau hapus file parsial) untuk aset ini. */
    fun cancelDownload(asset: AssetInfo) {
        val dmId = dmIdToAsset.entries.firstOrNull { it.value == asset.id }?.key
        if (dmId != null) {
            runCatching { downloadManager.remove(dmId) }
            removeActiveDownload(dmId)
        }
        downloadedFile(asset)?.delete()
        _progressMap.value = _progressMap.value - asset.id
        _speedMap.value = _speedMap.value - asset.id
        _downloadErrors.value = _downloadErrors.value - asset.id
    }

    fun dismissDownloadError(assetId: Long) {
        _downloadErrors.value = _downloadErrors.value - assetId
    }

    fun consumeCompleted(assetId: Long) {
        _completedAssets.value = _completedAssets.value - assetId
    }

    // ------------------------------------------------------------- repo aktif

    fun refresh(token: String, silent: Boolean = false) {
        if (token.isBlank()) {
            _error.value = "Token tidak tersedia. Silakan masuk ulang."
            return
        }
        val target = RepoPreferences.target
        if (silent) {
            _isRefreshing.value = true
        } else {
            _isLoading.value = true
        }
        scope.launch {
            val result = GitHubApi.getReleases(token, target.owner, target.repo)
            _isLoading.value = false
            _isRefreshing.value = false
            result.fold(
                onSuccess = { list ->
                    _releases.value = list
                    _error.value = null
                },
                onFailure = { e ->
                    _error.value = e.message ?: "Gagal memuat rilis"
                }
            )
        }
    }

    /** Validasi repo lalu jadikan repo aktif dan muat rilisnya. */
    fun applyTarget(token: String, target: RepoTarget) {
        if (token.isBlank()) {
            _targetEvent.value = TargetEvent.Failure("Token tidak tersedia. Silakan masuk ulang.")
            return
        }
        _isApplyingTarget.value = true
        scope.launch {
            val result = GitHubApi.getRepo(token, target.owner, target.repo)
            _isApplyingTarget.value = false
            result.fold(
                onSuccess = { info ->
                    RepoPreferences.select(RepoTarget(info.owner, info.name))
                    _releases.value = emptyList()
                    _targetEvent.value = TargetEvent.Success(info.fullName)
                    refresh(token)
                },
                onFailure = { e ->
                    _targetEvent.value = TargetEvent.Failure(e.message ?: "Repo tidak bisa dibuka")
                }
            )
        }
    }

    fun loadUserRepos(token: String) {
        if (token.isBlank()) {
            _error.value = "Token tidak tersedia. Silakan masuk ulang."
            return
        }
        if (_userRepos.value.isNotEmpty() || _isReposLoading.value) return
        _isReposLoading.value = true
        scope.launch {
            val result = GitHubApi.listUserRepos(token)
            _isReposLoading.value = false
            result.fold(
                onSuccess = { repos -> _userRepos.value = repos },
                onFailure = { e -> _error.value = e.message ?: "Gagal memuat daftar repo" }
            )
        }
    }

    fun reloadUserRepos(token: String) {
        _userRepos.value = emptyList()
        loadUserRepos(token)
    }

    fun setShowAll(show: Boolean) {
        _showAllReleases.value = show
    }

    fun clearError() {
        _error.value = null
    }

    fun clearTargetEvent() {
        _targetEvent.value = null
    }

    // ------------------------------------------------------------- file lokal

    private fun downloadDir(): File? =
        getApplication<Application>().getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)

    fun isDownloaded(asset: AssetInfo): Boolean =
        downloadDir()?.let { File(it, asset.name).exists() } == true

    fun downloadedFile(asset: AssetInfo): File? =
        downloadDir()?.let { File(it, asset.name) }?.takeIf { it.exists() }

    /** Total ukuran file yang sudah diunduh — dipakai kartu Penyimpanan di Profile. */
    fun downloadedBytes(): Long =
        downloadDir()?.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L

    fun downloadedFileCount(): Int =
        downloadDir()?.listFiles()?.count { it.isFile } ?: 0

    fun clearDownloadedFiles(): Int {
        val files = downloadDir()?.listFiles()?.filter { it.isFile } ?: return 0
        val removed = files.count { it.delete() }
        _completedAssets.value = emptySet()
        return removed
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
        pollingJob = null
    }
}

sealed interface TargetEvent {
    data class Success(val fullName: String) : TargetEvent
    data class Failure(val message: String) : TargetEvent
}
