package com.yuzuriha.inori.comics.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Reading history compatible with the Flutter client:
 * - `files/history.db` (schema version 3): recently viewed comics.
 * - `files/read_record.db` (schema version 1): per-comic chapter/page progress.
 *
 * Both files live in the application support directory (`files/`) and reuse the
 * Flutter table names, columns and indexes so data survives the application id
 * switch. The legacy Compose `read_progress` map can be migrated once via
 * [migrateLegacy].
 */
class ReadingHistoryStore(context: Context) {
    private val historyHelper = HistoryDbHelper(context.applicationContext)
    private val recordHelper = ReadRecordDbHelper(context.applicationContext)
    private val historyFile = File(context.applicationContext.filesDir, HistoryDbHelper.DB_NAME)
    private val recordFile = File(context.applicationContext.filesDir, ReadRecordDbHelper.DB_NAME)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val historyDb: SQLiteDatabase get() = historyHelper.writableDatabase
    private val recordDb: SQLiteDatabase get() = recordHelper.writableDatabase

    suspend fun touchHistory(comic: Comic): Unit = io {
        if (comic.id.isBlank()) return@io
        val database = historyDb
        val existingId = database.rawQuery(
            "SELECT id FROM history WHERE cid = ? LIMIT 1",
            arrayOf(comic.id),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else null }
        val thumb = comic.thumb
        val values = ContentValues().apply {
            put("cid", comic.id)
            put("title", comic.title)
            put("author", comic.author.orEmpty())
            put("total_views", comic.totalViews)
            put("total_likes", comic.totalLikes)
            put("pages_count", comic.pagesCount)
            put("eps_count", comic.epsCount)
            put("finished", if (comic.finished) 1 else 0)
            put("categories", json.encodeToString(comic.categories))
            put("file_server", thumb?.fileServer.orEmpty())
            put("path", thumb?.path.orEmpty())
            put("original_name", thumb?.originalName.orEmpty())
            put("likes_count", comic.likesCount)
            put("tags", json.encodeToString(comic.tags))
        }
        if (existingId == null) {
            database.insertOrThrow("history", null, values)
        } else {
            database.update("history", values, "id = ?", arrayOf(existingId.toString()))
            database.execSQL(
                "UPDATE history SET updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                arrayOf(existingId),
            )
        }
    }

    suspend fun deleteHistory(cid: String): Unit = io {
        historyDb.delete("history", "cid = ?", arrayOf(cid))
    }

    suspend fun deleteAllHistory(): Unit = io {
        historyDb.delete("history", null, null)
    }

    suspend fun countHistory(): Int = io {
        historyDb.rawQuery("SELECT COUNT(*) FROM history", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    suspend fun queryHistory(page: Int, pageSize: Int = PAGE_SIZE): HistoryPage = io {
        val safePage = page.coerceAtLeast(1)
        val offset = (safePage - 1) * pageSize
        val rawEntries = mutableListOf<Pair<LocalComic, String>>()
        historyDb.rawQuery(
            """
            SELECT *
            FROM history
            ORDER BY updated_at DESC, cid DESC
            LIMIT ? OFFSET ?
            """.trimIndent(),
            arrayOf((pageSize + 1).toString(), offset.toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rawEntries += cursor.toLocalComic() to cursor.string("updated_at")
            }
        }
        val hasMore = rawEntries.size > pageSize
        val pageComics = rawEntries.take(pageSize)
        val records = readRecordsFor(pageComics.map { it.first.cid })
        HistoryPage(
            entries = pageComics.map { (comic, updatedAt) ->
                HistoryEntry(comic = comic, record = records[comic.cid], updatedAt = updatedAt)
            },
            hasMore = hasMore,
            page = safePage,
        )
    }

    suspend fun saveReadRecord(
        cid: String,
        chapterId: String,
        chapterTitle: String,
        pageNo: Int,
    ): Unit = io {
        if (cid.isBlank()) return@io
        val database = recordDb
        val existingId = database.rawQuery(
            "SELECT id FROM read_record WHERE cid = ? LIMIT 1",
            arrayOf(cid),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else null }
        val values = ContentValues().apply {
            put("cid", cid)
            put("chapter_id", chapterId)
            put("chapter_title", chapterTitle)
            put("page_no", pageNo.coerceAtLeast(0))
        }
        if (existingId == null) {
            database.insertOrThrow("read_record", null, values)
        } else {
            database.update("read_record", values, "id = ?", arrayOf(existingId.toString()))
        }
    }

    suspend fun getReadRecord(cid: String): ReadRecord? = io {
        recordDb.rawQuery(
            "SELECT cid, chapter_id, chapter_title, page_no FROM read_record WHERE cid = ? LIMIT 1",
            arrayOf(cid),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                ReadRecord(
                    cid = cursor.getString(0).orEmpty(),
                    chapterId = cursor.getString(1).orEmpty(),
                    chapterTitle = cursor.getString(2).orEmpty(),
                    pageNo = cursor.getInt(3),
                )
            } else {
                null
            }
        }
    }

    suspend fun snapshotHistoryTo(destination: File): Unit = io {
        SqliteBackupUtils.vacuumInto(historyDb, destination)
    }

    suspend fun snapshotReadRecordTo(destination: File): Unit = io {
        SqliteBackupUtils.vacuumInto(recordDb, destination)
    }

    suspend fun restoreHistoryFrom(source: File): Unit = io {
        historyHelper.close()
        SqliteBackupUtils.replaceDatabaseFile(historyFile, source)
    }

    suspend fun restoreReadRecordFrom(source: File): Unit = io {
        recordHelper.close()
        SqliteBackupUtils.replaceDatabaseFile(recordFile, source)
    }

    /**
     * Imports the legacy Compose `read_progress` map into the Flutter-compatible
     * databases. Existing rows are kept untouched. Returns the number of
     * entries processed.
     */
    suspend fun migrateLegacy(readProgress: Map<String, ReadProgress>): Int = io {
        if (readProgress.isEmpty()) return@io 0
        var processed = 0
        val hdb = historyDb
        hdb.beginTransaction()
        try {
            for ((comicId, progress) in readProgress) {
                if (comicId.isBlank()) continue
                val exists = hdb.rawQuery(
                    "SELECT 1 FROM history WHERE cid = ? LIMIT 1",
                    arrayOf(comicId),
                ).use { cursor -> cursor.moveToFirst() }
                if (!exists) {
                    val thumb = progress.thumb
                    val values = ContentValues().apply {
                        put("cid", comicId)
                        put("title", progress.title)
                        put("author", "")
                        put("total_views", 0)
                        putNull("total_likes")
                        put("pages_count", 0)
                        put("eps_count", 0)
                        put("finished", 0)
                        put("categories", "[]")
                        put("file_server", thumb?.fileServer.orEmpty())
                        put("path", thumb?.path.orEmpty())
                        put("original_name", thumb?.originalName.orEmpty())
                        put("likes_count", 0)
                        put("tags", "[]")
                        if (progress.updatedAt > 0L) {
                            val stamp = sqlTimestamp(progress.updatedAt)
                            put("created_at", stamp)
                            put("updated_at", stamp)
                        }
                    }
                    hdb.insertOrThrow("history", null, values)
                }
                val rdb = recordDb
                val hasRecord = rdb.rawQuery(
                    "SELECT 1 FROM read_record WHERE cid = ? LIMIT 1",
                    arrayOf(comicId),
                ).use { cursor -> cursor.moveToFirst() }
                if (!hasRecord) {
                    val values = ContentValues().apply {
                        put("cid", comicId)
                        put("chapter_id", "order:${progress.chapterOrder}")
                        put("chapter_title", "")
                        put("page_no", progress.page.coerceAtLeast(0))
                    }
                    rdb.insertOrThrow("read_record", null, values)
                }
                processed += 1
            }
            hdb.setTransactionSuccessful()
        } finally {
            hdb.endTransaction()
        }
        processed
    }

    private fun readRecordsFor(cids: List<String>): Map<String, ReadRecord> {
        if (cids.isEmpty()) return emptyMap()
        val placeholders = cids.joinToString(",") { "?" }
        val result = mutableMapOf<String, ReadRecord>()
        recordDb.rawQuery(
            "SELECT cid, chapter_id, chapter_title, page_no FROM read_record WHERE cid IN ($placeholders)",
            cids.toTypedArray(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val record = ReadRecord(
                    cid = cursor.getString(0).orEmpty(),
                    chapterId = cursor.getString(1).orEmpty(),
                    chapterTitle = cursor.getString(2).orEmpty(),
                    pageNo = cursor.getInt(3),
                )
                result[record.cid] = record
            }
        }
        return result
    }

    private fun Cursor.toLocalComic(): LocalComic {
        val fileServer = string("file_server")
        val path = string("path")
        val originalName = string("original_name")
        val thumb = if (fileServer.isNotBlank() || path.isNotBlank()) {
            ImageDetail(fileServer = fileServer, path = path, originalName = originalName)
        } else {
            null
        }
        val likesIndex = getColumnIndex("total_likes")
        return LocalComic(
            cid = string("cid"),
            title = string("title"),
            author = getString(getColumnIndexOrThrow("author")),
            totalViews = getInt(getColumnIndexOrThrow("total_views")),
            totalLikes = if (likesIndex < 0 || isNull(likesIndex)) null else getInt(likesIndex),
            pagesCount = getInt(getColumnIndexOrThrow("pages_count")),
            epsCount = getInt(getColumnIndexOrThrow("eps_count")),
            finished = getInt(getColumnIndexOrThrow("finished")) == 1,
            categories = decodeList(string("categories")),
            tags = decodeList(string("tags")),
            thumb = thumb,
            likesCount = getInt(getColumnIndexOrThrow("likes_count")),
        )
    }

    private fun Cursor.string(column: String): String =
        getString(getColumnIndexOrThrow(column)).orEmpty()

    private fun decodeList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private class HistoryDbHelper(context: Context) : SQLiteOpenHelper(
        context,
        File(context.filesDir, DB_NAME).absolutePath,
        null,
        DB_VERSION,
    ) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS history (
                  id INTEGER PRIMARY KEY,
                  cid TEXT UNIQUE NOT NULL,
                  title TEXT NOT NULL,
                  author TEXT,
                  total_views INTEGER DEFAULT 0,
                  total_likes INTEGER,
                  pages_count INTEGER DEFAULT 0,
                  eps_count INTEGER DEFAULT 0,
                  finished INTEGER DEFAULT 0,
                  categories TEXT NOT NULL,
                  file_server TEXT NOT NULL,
                  path TEXT NOT NULL,
                  original_name TEXT NOT NULL,
                  likes_count INTEGER DEFAULT 0,
                  tags TEXT DEFAULT '[]',
                  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_history_updated_at_cid ON history(updated_at DESC, cid DESC)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) {
                db.execSQL("ALTER TABLE history ADD COLUMN tags TEXT DEFAULT '[]'")
            }
            if (oldVersion < 3) {
                db.execSQL("DROP TRIGGER IF EXISTS update_history_timestamp")
                db.execSQL("DROP INDEX IF EXISTS idx_updated_at")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_history_updated_at_cid ON history(updated_at DESC, cid DESC)",
                )
            }
        }

        override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        companion object {
            const val DB_NAME = "history.db"
            const val DB_VERSION = 3
        }
    }

    private class ReadRecordDbHelper(context: Context) : SQLiteOpenHelper(
        context,
        File(context.filesDir, DB_NAME).absolutePath,
        null,
        DB_VERSION,
    ) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS read_record (
                  id INTEGER PRIMARY KEY,
                  cid TEXT UNIQUE NOT NULL,
                  chapter_id TEXT NOT NULL,
                  chapter_title TEXT NOT NULL,
                  page_no INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_read_record_cid ON read_record (cid)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        companion object {
            const val DB_NAME = "read_record.db"
            const val DB_VERSION = 1
        }
    }

    companion object {
        const val PAGE_SIZE = 20

        private fun sqlTimestamp(millis: Long): String {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return format.format(Date(millis))
        }
    }
}
