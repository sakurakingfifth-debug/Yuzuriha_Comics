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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
 * `files/download_tasks.json`, images to the same directory layout the Flutter
 * build used (`<externalFilesDir>/downloads/<comic>/<order>_<chapter>/0001.jpg`).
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
    val rootDir: File = resolveRootDir(appContext)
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
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    init {
        scope.launch {
            val stored = readStoredTasks()
            val normalized = stored.map { task ->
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

    /** Local page paths (absolute) for a downloaded chapter, natural-sorted. */
    fun localChapterImages(comicId: String, order: Int): List<String> {
        val task = _tasks.value.firstOrNull { it.comic.id == comicId } ?: return emptyList()
        val chapter = task.chapters.firstOrNull { it.order == order } ?: return emptyList()
        val candidates = listOf(
            File(
                rootDir,
                DownloadUtils.comicDirectoryName(task.comic.title) + File.separator +
                    DownloadUtils.chapterDirectoryName(chapter.order, chapter.title),
            ),
            File(
                rootDir,
                DownloadUtils.comicDirectoryName(task.comic.title) + File.separator +
                    DownloadUtils.legacyChapterDirectoryName(chapter.title),
            ),
        )
        for (directory in candidates) {
            val files = DownloadUtils.listImageFiles(directory)
            if (files.isNotEmpty()) return files.map { it.absolutePath }
        }
        return emptyList()
    }

    fun isChapterDownloaded(comicId: String, order: Int): Boolean =
        localChapterImages(comicId, order).isNotEmpty()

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
        val file = File(rootDir, cover)
        return if (file.exists()) Uri.fromFile(file).toString() else ""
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
        val plan = mutableListOf<Pair<String, File>>()
        try {
            for (chapter in orderedChapters) {
                currentCoroutineContext().ensureActive()
                if (!isCurrent(comicId, generation)) return
                val images = api.fetchChapterImages(comicId, chapter.order)
                val chapterDirectory = File(
                    File(rootDir, DownloadUtils.comicDirectoryName(task.comic.title)),
                    DownloadUtils.chapterDirectoryName(chapter.order, chapter.title),
                )
                images.forEachIndexed { index, image ->
                    plan += image.media.url(apiHost) to File(
                        chapterDirectory,
                        DownloadUtils.imageFileName(index, image.media.originalName),
                    )
                }
            }
            val total = plan.size
            var completed = plan.count { it.second.exists() && it.second.length() > 0L }
            updateTaskIfCurrent(comicId, generation) { it.copy(total = total, completed = completed) }
            schedulePersist()
            for ((url, file) in plan) {
                currentCoroutineContext().ensureActive()
                if (!isCurrent(comicId, generation)) return
                if (file.exists() && file.length() > 0L) continue
                downloadImage(url, file)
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

    private suspend fun downloadImage(url: String, target: File) {
        if (url.isBlank()) throw ApiException("图片地址为空")
        val parent = target.parentFile ?: throw ApiException("无法创建下载目录")
        if (!parent.exists() && !parent.mkdirs()) throw ApiException("无法创建下载目录")
        val temp = File(parent, target.name + ".part")
        if (temp.exists()) temp.delete()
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
                body.byteStream().use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (temp.length() <= 0L) throw ApiException("图片内容为空")
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
        } catch (failure: Exception) {
            temp.delete()
            throw failure
        }
    }

    private fun deleteTaskFolder(task: DownloadTask) {
        try {
            val root = rootDir.canonicalFile
            val directory = File(root, DownloadUtils.comicDirectoryName(task.comic.title)).canonicalFile
            if (directory.path.startsWith(root.path + File.separator)) {
                directory.deleteRecursively()
            }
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
    }
}
