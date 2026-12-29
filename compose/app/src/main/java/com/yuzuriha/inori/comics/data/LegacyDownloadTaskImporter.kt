package com.yuzuriha.inori.comics.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class LegacyTaskRow(
    val id: String,
    val total: Int,
    val completed: Int,
    val status: String,
    val source: String,
    val createdAt: String?,
    val lastChapterAddedAt: String?,
)

data class LegacyComicRow(
    val id: String,
    val title: String,
    val cover: String,
)

data class LegacyChapterRow(
    val id: String,
    val title: String,
    val order: Int,
    val taskId: String,
)

/**
 * Pure mapping from the Flutter 1.2.21 `download_task.db` schema to Compose's
 * [DownloadTask]. Mirrors `DownloadTaskHelper.getAll()`: tasks are joined with
 * `download_comic` (tasks without a comic row are skipped), chapters are ordered
 * by `chapter_order`, the timestamp is `MAX(download_chapter.created_at)` with
 * `download_task.created_at` as fallback (UTC in the Flutter database).
 */
object LegacyDownloadTaskMapper {
    fun parseTimestamp(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        val withoutZ = trimmed.removeSuffix("Z").removeSuffix("z")
        try {
            return LocalDateTime.parse(withoutZ.replace(' ', 'T'))
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli()
        } catch (_: Exception) {
            // Fall through to an offset-aware parse below.
        }
        return runCatching { OffsetDateTime.parse(trimmed).toInstant().toEpochMilli() }
            .getOrDefault(0L)
    }

    fun normalizeStatus(status: String?): String = when (status?.trim()) {
        DownloadStatus.completed.name -> DownloadStatus.completed.name
        DownloadStatus.paused.name -> DownloadStatus.paused.name
        DownloadStatus.error.name -> DownloadStatus.error.name
        // Interrupted active tasks are restored as paused (same as JSON init).
        DownloadStatus.downloading.name,
        DownloadStatus.queued.name,
        -> DownloadStatus.paused.name

        else -> DownloadStatus.paused.name
    }

    fun normalizeSource(source: String?): String =
        if (source?.trim() == DownloadSource.IMPORT) DownloadSource.IMPORT else DownloadSource.DOWNLOAD

    fun map(
        task: LegacyTaskRow,
        comic: LegacyComicRow?,
        chapters: List<LegacyChapterRow>,
    ): DownloadTask? {
        if (comic == null) return null
        val updatedAt = maxOf(
            parseTimestamp(task.lastChapterAddedAt),
            parseTimestamp(task.createdAt),
        )
        return DownloadTask(
            comic = DownloadComic(
                id = task.id.ifBlank { comic.id },
                title = comic.title,
                cover = comic.cover,
            ),
            chapters = chapters
                .sortedBy { it.order }
                .map { chapter ->
                    DownloadChapter(
                        id = chapter.id,
                        title = chapter.title,
                        order = chapter.order,
                    )
                },
            status = normalizeStatus(task.status),
            total = task.total.coerceAtLeast(0),
            completed = task.completed.coerceAtLeast(0),
            error = "",
            updatedAt = updatedAt,
            source = normalizeSource(task.source),
        )
    }

    fun mapAll(
        tasks: List<LegacyTaskRow>,
        comics: List<LegacyComicRow>,
        chapters: List<LegacyChapterRow>,
    ): List<DownloadTask> {
        val comicsById = comics.associateBy { it.id }
        val chaptersByTask = chapters.groupBy { it.taskId }
        return tasks.mapNotNull { task ->
            map(task, comicsById[task.id], chaptersByTask[task.id].orEmpty())
        }
    }
}

/** Reads the Flutter `files/download_task.db` without modifying it. */
object LegacyDownloadTaskReader {
    const val DB_NAME = "download_task.db"

    fun read(context: Context): List<DownloadTask> {
        val dbFile = File(context.filesDir, DB_NAME)
        if (!dbFile.isFile) return emptyList()
        val database = try {
            SQLiteDatabase.openDatabase(
                dbFile.path,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            )
        } catch (failure: Exception) {
            AppLog.w("Open legacy download database failed", failure.message ?: "")
            return emptyList()
        }
        database.use { db ->
            return try {
                readFromDatabase(db)
            } catch (failure: Exception) {
                AppLog.w("Read legacy download database failed", failure.message ?: "")
                emptyList()
            }
        }
    }

    private fun readFromDatabase(db: SQLiteDatabase): List<DownloadTask> {
        val taskColumns = tableColumns(db, "download_task")
        if (taskColumns.isEmpty()) return emptyList()
        val hasSource = "source" in taskColumns
        val hasCreatedAt = "created_at" in taskColumns
        val taskSql = buildString {
            append("SELECT t.id, t.total, t.completed, t.status")
            if (hasSource) append(", t.source") else append(", 'download' AS source")
            if (hasCreatedAt) append(", t.created_at") else append(", NULL AS created_at")
            append(
                ", (SELECT MAX(ch.created_at) FROM download_chapter ch " +
                    "WHERE ch.task_id = t.id) AS last_chapter_added_at",
            )
            append(" FROM download_task t")
            if (hasCreatedAt) append(" ORDER BY t.created_at ASC")
        }
        val tasks = mutableListOf<LegacyTaskRow>()
        db.rawQuery(taskSql, null).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow("id")
            val totalIdx = cursor.getColumnIndexOrThrow("total")
            val completedIdx = cursor.getColumnIndexOrThrow("completed")
            val statusIdx = cursor.getColumnIndexOrThrow("status")
            val sourceIdx = cursor.getColumnIndexOrThrow("source")
            val createdIdx = cursor.getColumnIndexOrThrow("created_at")
            val lastIdx = cursor.getColumnIndexOrThrow("last_chapter_added_at")
            while (cursor.moveToNext()) {
                tasks += LegacyTaskRow(
                    id = cursor.getString(idIdx).orEmpty(),
                    total = cursor.getInt(totalIdx),
                    completed = cursor.getInt(completedIdx),
                    status = cursor.getString(statusIdx).orEmpty(),
                    source = cursor.getString(sourceIdx).orEmpty(),
                    createdAt = if (cursor.isNull(createdIdx)) null else cursor.getString(createdIdx),
                    lastChapterAddedAt = if (cursor.isNull(lastIdx)) null else cursor.getString(lastIdx),
                )
            }
        }
        if (tasks.isEmpty()) return emptyList()
        val comics = mutableListOf<LegacyComicRow>()
        if (tableColumns(db, "download_comic").isNotEmpty()) {
            db.rawQuery("SELECT id, title, cover FROM download_comic", null).use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow("id")
                val titleIdx = cursor.getColumnIndexOrThrow("title")
                val coverIdx = cursor.getColumnIndexOrThrow("cover")
                while (cursor.moveToNext()) {
                    comics += LegacyComicRow(
                        id = cursor.getString(idIdx).orEmpty(),
                        title = cursor.getString(titleIdx).orEmpty(),
                        cover = cursor.getString(coverIdx).orEmpty(),
                    )
                }
            }
        }
        val chapters = mutableListOf<LegacyChapterRow>()
        if (tableColumns(db, "download_chapter").isNotEmpty()) {
            db.rawQuery(
                "SELECT id, title, chapter_order, task_id FROM download_chapter ORDER BY chapter_order ASC",
                null,
            ).use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow("id")
                val titleIdx = cursor.getColumnIndexOrThrow("title")
                val orderIdx = cursor.getColumnIndexOrThrow("chapter_order")
                val taskIdx = cursor.getColumnIndexOrThrow("task_id")
                while (cursor.moveToNext()) {
                    chapters += LegacyChapterRow(
                        id = cursor.getString(idIdx).orEmpty(),
                        title = cursor.getString(titleIdx).orEmpty(),
                        order = cursor.getInt(orderIdx),
                        taskId = cursor.getString(taskIdx).orEmpty(),
                    )
                }
            }
        }
        return LegacyDownloadTaskMapper.mapAll(tasks, comics, chapters)
    }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val columns = mutableSetOf<String>()
        try {
            db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                if (nameIdx >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(nameIdx)?.let { columns += it }
                    }
                }
            }
        } catch (_: Exception) {
            // Table may not exist in older database versions.
        }
        return columns
    }
}
