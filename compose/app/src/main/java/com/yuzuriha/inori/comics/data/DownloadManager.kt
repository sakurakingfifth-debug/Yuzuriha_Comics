package com.yuzuriha.inori.comics.data

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * Foreground process download manager. Tasks are persisted to
 * `files/download_tasks.json`; images use the Flutter layout
 * (`<download root>/<comic>/<order>_<chapter>/0001.jpg`). The root is either the
 * app-specific external directory or a user-picked SAF folder (see
 * [DownloadStorage] and [changeStorage]).
 *
 * Only one download runs at a time and downloads survive configuration changes;
 * if the process is killed the running task is restored as paused and can be
 * resumed (already downloaded images are skipped).
 */
class DownloadManager(
    context: Context,
    private val api: PicaApi,
    private val preferences: PreferencesRepository,
) {
    private val appContext = context.applicationContext
    private val _storage = MutableStateFlow<DownloadStorage>(
        LocalDownloadStorage(resolveRootDir(appContext)),
    )
    val storage: DownloadStorage get() = _storage.value
    private val storageFile = File(appContext.filesDir, "download_tasks.json")
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val generations = ConcurrentHashMap<String, Int>()
    private val persistMutex = Mutex()
    private val _tasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()
    private val speedReporter = DownloadSpeedReporter()
    private val _speed = MutableStateFlow(0L)

    /** Bytes per second across active downloads, refreshed once per second. */
    val speed: StateFlow<Long> = _speed.asStateFlow()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    init {
        scope.launch {
            while (isActive) {
                delay(DownloadSpeedUtils.UPDATE_INTERVAL_MS)
                val current = speedReporter.takeWindowBytes()
                if (current > 0L || _speed.value > 0L) {
                    _speed.value = current
                }
            }
        }
        scope.launch {
            val prefs = runCatching { preferences.preferences.first() }.getOrNull()
            if (prefs != null) {
                _storage.value = storageFromPreferences(
                    appContext,
                    prefs.androidDownloadTreeUri,
                    prefs.androidDownloadTreeName,
                )
                runCatching { recoverPendingStorageMigration(prefs.pendingStorageMigration) }
                    .onFailure {
                        AppLog.w("Recover pending download migration failed", it.message ?: "")
                    }
            }
            val stored = readStoredTasks()
            val legacy = if (stored.isEmpty()) importLegacyDownloadTasks() else emptyList()
            val candidates = if (stored.isEmpty()) legacy else stored
            val normalized = candidates.map { task ->
                if (
                    task.status == DownloadStatus.downloading.name ||
                    task.status == DownloadStatus.queued.name
                ) {
                    task.copy(status = DownloadStatus.paused.name)
                } else {
                    task
                }
            }
            _tasks.value = normalized
            if (normalized != stored) persist()
        }
    }

    private fun importLegacyDownloadTasks(): List<DownloadTask> {
        val legacy = runCatching { LegacyDownloadTaskReader.read(appContext) }
            .getOrNull()
            .orEmpty()
        if (legacy.isNotEmpty()) {
            AppLog.i(
                "Imported legacy download tasks",
                "count=${legacy.size} database=${LegacyDownloadTaskReader.DB_NAME}",
            )
        }
        return legacy
    }

    fun enqueue(comic: DownloadComic, chapters: List<DownloadChapter>) {
        if (comic.id.isBlank() || chapters.isEmpty()) return
        _tasks.update { list ->
            val existing = list.firstOrNull { it.comic.id == comic.id }
            val mergedChapters = DownloadUtils.mergeDownloadChapters(
                existing?.chapters.orEmpty(),
                chapters,
            )
            val merged = DownloadTask(
                comic = comic.copy(
                    title = comic.title.ifBlank { existing?.comic?.title.orEmpty() },
                    cover = comic.cover.ifBlank { existing?.comic?.cover.orEmpty() },
                ),
                chapters = mergedChapters,
                status = DownloadStatus.queued.name,
                total = existing?.total ?: 0,
                completed = existing?.completed ?: 0,
                error = "",
                updatedAt = System.currentTimeMillis(),
            )
            (list.filterNot { it.comic.id == comic.id } + merged)
                .sortedByDescending { it.updatedAt }
        }
        schedulePersist()
        startJob(comic.id)
    }

    fun pause(comicId: String) {
        val task = _tasks.value.firstOrNull { it.comic.id == comicId } ?: return
        if (task.status != DownloadStatus.downloading.name && task.status != DownloadStatus.queued.name) {
            return
        }
        generations[comicId] = (generations[comicId] ?: 0) + 1
        jobs.remove(comicId)?.cancel()
        _tasks.update { list ->
            list.map {
                if (it.comic.id == comicId) {
                    it.copy(status = DownloadStatus.paused.name, updatedAt = System.currentTimeMillis())
                } else {
                    it
                }
            }
        }
        schedulePersist()
    }

    fun resume(comicId: String) {
        val task = _tasks.value.firstOrNull { it.comic.id == comicId } ?: return
        if (task.status == DownloadStatus.downloading.name) return
        _tasks.update { list ->
            list.map {
                if (it.comic.id == comicId) {
                    it.copy(
                        status = DownloadStatus.queued.name,
                        error = "",
                        updatedAt = System.currentTimeMillis(),
                    )
                } else {
                    it
                }
            }
        }
        schedulePersist()
        startJob(comicId)
    }

    fun remove(comicId: String) {
        generations[comicId] = (generations[comicId] ?: 0) + 1
        jobs.remove(comicId)?.cancel()
        val task = _tasks.value.firstOrNull { it.comic.id == comicId }
        _tasks.update { list -> list.filterNot { it.comic.id == comicId } }
        generations.remove(comicId)
        schedulePersist()
        if (task != null) {
            scope.launch { deleteTaskFolder(task) }
        }
    }

    /** Local page URLs (`file://` or SAF `content://`) for a chapter, natural-sorted. */
    fun localChapterUrls(comicId: String, order: Int): List<String> {
        val task = _tasks.value.firstOrNull { it.comic.id == comicId } ?: return emptyList()
        val chapter = task.chapters.firstOrNull { it.order == order } ?: return emptyList()
        val comicDirectory = DownloadUtils.comicDirectoryName(task.comic.title)
        val candidates = listOf(
            "$comicDirectory/${DownloadUtils.chapterDirectoryName(chapter.order, chapter.title)}",
            "$comicDirectory/${DownloadUtils.legacyChapterDirectoryName(chapter.title)}",
        )
        return storage.listImageUrls(candidates)
    }

    fun isChapterDownloaded(comicId: String, order: Int): Boolean =
        localChapterUrls(comicId, order).isNotEmpty()

    /** Registers a finished local-import task so it appears in the downloads list. */
    suspend fun addImportedTask(task: DownloadTask) {
        _tasks.update { list ->
            (list.filterNot { it.comic.id == task.comic.id } + task)
                .sortedByDescending { it.updatedAt }
        }
        persist()
    }

    /**
     * Resolves a task cover for Coil. Imported tasks store a path relative to
     * the download root (as Flutter does); network covers pass through.
     */
    fun coverUrl(task: DownloadTask): String {
        val cover = task.comic.cover
        if (cover.isBlank()) return ""
        if (
            cover.startsWith("http://", ignoreCase = true) ||
            cover.startsWith("https://", ignoreCase = true) ||
            cover.startsWith("content://", ignoreCase = true) ||
            cover.startsWith("file://", ignoreCase = true)
        ) {
            return cover
        }
        return storage.contentUriFor(cover).orEmpty()
    }

    /**
     * Checks whether the active download storage is still usable (for a SAF
     * tree this verifies the persisted read/write grant and that the root
     * document is still a directory). Returns null when available, otherwise
     * the user-facing error message.
     */
    suspend fun checkStorageAccess(): String? = withContext(Dispatchers.IO) {
        try {
            _storage.value.ensureReady()
            null
        } catch (failure: Exception) {
            AppLog.w("Current download storage unavailable", failure.message ?: "")
            failure.message ?: "下载位置不可用"
        }
    }

    /**
     * Switches the download root, copying all existing images and directories
     * into the new storage, verifying file count/byte sizes, persisting the
     * Flutter-compatible tree keys, and finally removing the migrated source
     * entries. Active downloads are paused first. On failure the old storage
     * stays active and partial destination entries are removed.
     */
    suspend fun changeStorage(
        newStorage: DownloadStorage,
        onProgress: (StorageMigrationProgress) -> Unit = {},
    ): String = withContext(Dispatchers.IO) {
        val current = _storage.value
        if (current.locationId == newStorage.locationId) {
            if (newStorage !is SafDownloadStorage) {
                return@withContext "当前已使用该下载目录"
            }
            // Mirrors Flutter's _reauthorizeCurrentLocation: re-selecting the
            // same SAF folder refreshes the persisted grant (done by the
            // folder picker callback) and verifies the tree again.
            return@withContext try {
                newStorage.ensureReady()
                _storage.value = newStorage
                preferences.saveDownloadTree(newStorage.treeUri.toString(), newStorage.description)
                AppLog.i("Download storage reauthorized", newStorage.description)
                "下载位置访问权限已恢复"
            } catch (failure: Exception) {
                AppLog.w("Download storage reauthorization failed", failure.message ?: "")
                "无法恢复下载位置访问权限：${failure.message ?: "未知错误"}"
            }
        }
        if (current.conflictsWith(newStorage)) {
            return@withContext "请选择与当前下载目录不同、且互不包含的文件夹"
        }
        try {
            newStorage.ensureReady()
        } catch (failure: Exception) {
            return@withContext "新下载位置不可用：${failure.message ?: "未知错误"}"
        }
        _tasks.value
            .filter {
                it.status == DownloadStatus.downloading.name ||
                    it.status == DownloadStatus.queued.name
            }
            .forEach { pause(it.comic.id) }
        var sourceAvailable = true
        try {
            current.ensureReady()
        } catch (failure: Exception) {
            sourceAvailable = false
            AppLog.w("Current download storage unavailable", failure.message ?: "")
        }
        var result = DownloadStorageMigrator.MigrationResult(0, 0L)
        var pendingJournalWritten = false
        if (sourceAvailable) {
            val folderNames = DownloadStorageMigrator.topLevelNames(current)
            runCatching {
                preferences.savePendingStorageMigration(
                    StorageMigrationJournal.encode(newStorage, folderNames),
                )
                pendingJournalWritten = true
            }.onFailure { AppLog.w("Persist download migration journal failed", it.message ?: "") }
            try {
                result = DownloadStorageMigrator.copyAndVerify(current, newStorage, onProgress)
            } catch (failure: Exception) {
                AppLog.e("Download storage migration failed", failure)
                val cleaned = DownloadStorageMigrator.cleanupDestination(newStorage, folderNames)
                if (cleaned && pendingJournalWritten) {
                    runCatching { preferences.clearPendingStorageMigration() }
                        .onFailure {
                            AppLog.w("Clear download migration journal failed", it.message ?: "")
                        }
                }
                return@withContext "迁移失败，仍使用原下载位置：${failure.message ?: "未知错误"}"
            }
        }
        _storage.value = newStorage
        if (newStorage is SafDownloadStorage) {
            preferences.saveDownloadTree(newStorage.treeUri.toString(), newStorage.description)
        } else {
            preferences.clearDownloadTree()
        }
        if (pendingJournalWritten) {
            runCatching { preferences.clearPendingStorageMigration() }
                .onFailure { AppLog.w("Clear download migration journal failed", it.message ?: "") }
        }
        if (sourceAvailable) {
            DownloadStorageMigrator.cleanupSource(current)
        }
        AppLog.i(
            "Download storage changed",
            "${newStorage.description} files=${result.fileCount} bytes=${result.byteCount}",
        )
        if (sourceAvailable) {
            "下载位置已更新，已迁移 ${result.fileCount} 个文件"
        } else {
            "下载位置已切换，旧文件未迁移"
        }
    }

    private suspend fun recoverPendingStorageMigration(raw: String) {
        if (raw.isBlank()) return
        val journal = StorageMigrationJournal.decode(raw)
        if (journal == null) {
            AppLog.w("Invalid pending download migration journal", "discarding")
            preferences.clearPendingStorageMigration()
            return
        }
        if (StorageMigrationJournal.isCommitted(journal, _storage.value)) {
            preferences.clearPendingStorageMigration()
            AppLog.i("Pending download migration committed", journal.destinationType)
            return
        }
        val destination = storageFromJournal(journal)
        if (destination == null) {
            AppLog.w("Unknown pending download migration destination", journal.destinationType)
            preferences.clearPendingStorageMigration()
            return
        }
        val cleaned = DownloadStorageMigrator.cleanupDestination(destination, journal.folderNames)
        if (cleaned) {
            preferences.clearPendingStorageMigration()
            AppLog.i(
                "Recovered pending download migration",
                "removed ${journal.folderNames.size} destination entries",
            )
        } else {
            AppLog.w("Recover pending download migration failed", "destination cleanup incomplete")
        }
    }

    private fun storageFromJournal(journal: PendingStorageMigrationJournal): DownloadStorage? =
        when (journal.destinationType) {
            PendingStorageMigrationJournal.TYPE_SAF -> runCatching {
                Uri.parse(journal.destinationLocation)
            }.getOrNull()?.let { uri ->
                SafDownloadStorage(
                    appContext,
                    uri,
                    journal.destinationName.ifBlank { "已选择的文件夹" },
                )
            }

            PendingStorageMigrationJournal.TYPE_LOCAL ->
                LocalDownloadStorage(File(journal.destinationLocation))

            else -> null
        }

    private fun startJob(comicId: String) {
        val generation = (generations[comicId] ?: 0) + 1
        generations[comicId] = generation
        jobs.remove(comicId)?.cancel()
        val job = scope.launch {
            try {
                runTask(comicId, generation)
            } catch (_: CancellationException) {
                // Pause/remove/enqueue already updated the task state.
            } finally {
                if (generations[comicId] == generation) {
                    jobs.remove(comicId)
                }
            }
        }
        jobs[comicId] = job
    }

    private fun isCurrent(comicId: String, generation: Int): Boolean =
        generations[comicId] == generation

    private fun updateTaskIfCurrent(
        comicId: String,
        generation: Int,
        transform: (DownloadTask) -> DownloadTask,
    ) {
        if (!isCurrent(comicId, generation)) return
        _tasks.update { list ->
            list.map { if (it.comic.id == comicId) transform(it) else it }
        }
    }

    private suspend fun runTask(comicId: String, generation: Int) {
        val task = _tasks.value.firstOrNull { it.comic.id == comicId } ?: return
        updateTaskIfCurrent(comicId, generation) {
            it.copy(status = DownloadStatus.downloading.name, error = "", updatedAt = System.currentTimeMillis())
        }
        schedulePersist()
        val apiHost = preferences.preferences.first().apiHost
        val orderedChapters = task.chapters.sortedBy { it.order }
        val comicDirectory = DownloadUtils.comicDirectoryName(task.comic.title)
        val plan = mutableListOf<Pair<String, String>>()
        try {
            for (chapter in orderedChapters) {
                currentCoroutineContext().ensureActive()
                if (!isCurrent(comicId, generation)) return
                val images = api.fetchChapterImages(comicId, chapter.order)
                val chapterDirectory = "$comicDirectory/${DownloadUtils.chapterDirectoryName(chapter.order, chapter.title)}"
                images.forEachIndexed { index, image ->
                    plan += image.media.url(apiHost) to
                        "$chapterDirectory/${DownloadUtils.imageFileName(index, image.media.originalName)}"
                }
            }
            val total = plan.size
            var completed = plan.count { storage.fileExists(it.second) }
            updateTaskIfCurrent(comicId, generation) { it.copy(total = total, completed = completed) }
            schedulePersist()
            for ((url, relativePath) in plan) {
                currentCoroutineContext().ensureActive()
                if (!isCurrent(comicId, generation)) return
                if (storage.fileExists(relativePath)) continue
                downloadImage(url, relativePath)
                completed += 1
                updateTaskIfCurrent(comicId, generation) { it.copy(completed = completed) }
                schedulePersist()
            }
            if (!isCurrent(comicId, generation)) return
            updateTaskIfCurrent(comicId, generation) {
                it.copy(
                    status = DownloadStatus.completed.name,
                    total = total,
                    completed = total,
                    error = "",
                    updatedAt = System.currentTimeMillis(),
                )
            }
            persist()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: Exception) {
            Log.w(TAG, "download failed comic=$comicId", failure)
            if (isCurrent(comicId, generation)) {
                updateTaskIfCurrent(comicId, generation) {
                    it.copy(
                        status = DownloadStatus.error.name,
                        error = failure.message ?: "下载失败",
                        updatedAt = System.currentTimeMillis(),
                    )
                }
                persist()
            }
        }
    }

    private suspend fun downloadImage(url: String, relativePath: String) {
        if (url.isBlank()) throw ApiException("图片地址为空")
        val tempDir = File(appContext.cacheDir, "download_tmp")
        if (!tempDir.exists() && !tempDir.mkdirs()) throw ApiException("无法创建下载临时目录")
        val temp = File(tempDir, "dl_${System.nanoTime()}.part")
        val call = client.newCall(Request.Builder().url(url).build())
        try {
            val response = suspendCancellableCoroutine { continuation ->
                continuation.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        continuation.resumeWithException(e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        continuation.resume(response)
                    }
                })
            }
            response.use { result ->
                if (!result.isSuccessful) throw ApiException("图片下载失败（${result.code}）")
                val body = result.body ?: throw ApiException("图片响应为空")
                val coroutineContext = currentCoroutineContext()
                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (read > 0) {
                                output.write(buffer, 0, read)
                                speedReporter.addBytes(read.toLong())
                            }
                        }
                    }
                }
            }
            if (temp.length() <= 0L) throw ApiException("图片内容为空")
            storage.writeFile(relativePath, temp)
        } finally {
            temp.delete()
        }
    }

    private fun deleteTaskFolder(task: DownloadTask) {
        try {
            storage.deleteDirectory(DownloadUtils.comicDirectoryName(task.comic.title))
        } catch (failure: Exception) {
            Log.w(TAG, "delete download folder failed", failure)
        }
    }

    private fun schedulePersist() {
        scope.launch { persist() }
    }

    private suspend fun persist() {
        persistMutex.withLock {
            runCatching {
                val raw = json.encodeToString(_tasks.value)
                val temp = File(storageFile.parentFile, storageFile.name + ".tmp")
                temp.writeText(raw)
                if (!temp.renameTo(storageFile)) {
                    temp.copyTo(storageFile, overwrite = true)
                    temp.delete()
                }
            }.onFailure { Log.w(TAG, "persist download tasks failed", it) }
        }
    }

    private fun readStoredTasks(): List<DownloadTask> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            json.decodeFromString<List<DownloadTask>>(storageFile.readText())
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val TAG = "DownloadManager"

        fun resolveRootDir(context: Context): File {
            val base = context.getExternalFilesDir(null) ?: context.filesDir
            return File(base, "downloads")
        }

        fun storageFromPreferences(context: Context, uri: String, name: String): DownloadStorage {
            if (uri.isNotBlank()) {
                val parsed = runCatching { Uri.parse(uri) }.getOrNull()
                if (parsed != null) {
                    return SafDownloadStorage(
                        context.applicationContext,
                        parsed,
                        name.ifBlank { "已选择的文件夹" },
                    )
                }
            }
            return LocalDownloadStorage(resolveRootDir(context.applicationContext))
        }
    }
}
