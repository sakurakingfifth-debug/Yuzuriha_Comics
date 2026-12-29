package com.yuzuriha.inori.comics.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class LocalFolder(
    val id: Int,
    val name: String,
    val sortOrder: Double = 0.0,
    val comicCount: Int = 0,
    val favorited: Boolean = false,
)

data class LocalComic(
    val cid: String,
    val title: String,
    val author: String?,
    val totalViews: Int = 0,
    val totalLikes: Int? = null,
    val pagesCount: Int = 0,
    val epsCount: Int = 0,
    val finished: Boolean = false,
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val thumb: ImageDetail? = null,
    val likesCount: Int = 0,
) {
    fun toDoc(): Doc = Doc(
        uid = cid,
        title = title,
        author = author.orEmpty(),
        totalViews = totalViews,
        totalLikes = totalLikes,
        likesCount = likesCount,
        pagesCount = pagesCount,
        epsCount = epsCount,
        finished = finished,
        categories = categories,
        tags = tags,
        thumb = thumb,
        id = cid,
    )
}

/**
 * SQLite store for the local favorites feature. Uses the same file path
 * (`files/local_favorites.db`), schema, indexes, triggers and foreign keys as
 * the Flutter build so folders created by the Flutter app stay readable after
 * switching application ids.
 */
class LocalFavoritesStore(context: Context) {
    private val helper = LocalFavoritesDbHelper(context.applicationContext)
    private val dbFile = File(context.applicationContext.filesDir, LocalFavoritesDbHelper.DB_NAME)
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val database: SQLiteDatabase get() = helper.writableDatabase

    suspend fun getFoldersWithCount(): List<LocalFolder> = io {
        database.rawQuery(
            """
            SELECT f.*, COUNT(r.comic_cid) AS comic_count
            FROM local_folders f
            LEFT JOIN local_folder_comic_refs r ON f.id = r.folder_id
            GROUP BY f.id
            ORDER BY f.sort_order, f.id
            """.trimIndent(),
            null,
        ).use { cursor -> cursor.toFolders() }
    }

    suspend fun getFoldersByComic(cid: String): List<LocalFolder> = io {
        database.rawQuery(
            """
            SELECT
              f.*,
              COUNT(r.comic_cid) AS comic_count,
              CASE
                WHEN EXISTS (
                  SELECT 1 FROM local_folder_comic_refs x
                  WHERE x.folder_id = f.id AND x.comic_cid = ?
                )
                THEN 1 ELSE 0
              END AS favorited
            FROM local_folders f
            LEFT JOIN local_folder_comic_refs r ON f.id = r.folder_id
            GROUP BY f.id
            ORDER BY f.sort_order, f.id
            """.trimIndent(),
            arrayOf(cid),
        ).use { cursor -> cursor.toFolders() }
    }

    suspend fun getFavoritedComicCount(): Int = io {
        database.rawQuery("SELECT COUNT(*) FROM local_favorite_comics", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    suspend fun getComics(folderId: Int?): List<LocalComic> = io {
        if (folderId == null) {
            database.rawQuery(
                "SELECT * FROM local_favorite_comics ORDER BY updated_at DESC",
                null,
            ).use { cursor -> cursor.toComics() }
        } else {
            database.rawQuery(
                """
                SELECT c.*
                FROM local_favorite_comics c
                INNER JOIN local_folder_comic_refs r ON r.comic_cid = c.cid
                WHERE r.folder_id = ?
                ORDER BY r.created_at DESC
                """.trimIndent(),
                arrayOf(folderId.toString()),
            ).use { cursor -> cursor.toComics() }
        }
    }

    suspend fun createFolder(name: String): Boolean = io {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@io false
        val conflict = database.rawQuery(
            "SELECT 1 FROM local_folders WHERE name = ? LIMIT 1",
            arrayOf(trimmed),
        ).use { cursor -> cursor.moveToFirst() }
        if (conflict) return@io false
        val nextOrder = database.rawQuery(
            "SELECT COALESCE(MAX(sort_order), -1) + 1 AS next_order FROM local_folders",
            null,
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getDouble(0) else 0.0
        }
        val values = ContentValues().apply {
            put("name", trimmed)
            put("sort_order", nextOrder)
        }
        database.insertOrThrow("local_folders", null, values) != -1L
    }

    suspend fun deleteFolder(id: Int) {
        io { database.delete("local_folders", "id = ?", arrayOf(id.toString())) }
    }

    suspend fun renameFolder(id: Int, name: String): Boolean = io {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@io false
        val values = ContentValues().apply { put("name", trimmed) }
        val rows = database.updateWithOnConflict(
            "local_folders",
            values,
            "id = ?",
            arrayOf(id.toString()),
            SQLiteDatabase.CONFLICT_IGNORE,
        )
        rows > 0
    }

    suspend fun updateFolderOrder(orderedFolderIds: List<Int>) {
        if (orderedFolderIds.isEmpty()) return
        io {
            database.beginTransaction()
            try {
                orderedFolderIds.forEachIndexed { index, id ->
                    val values = ContentValues().apply { put("sort_order", index.toDouble()) }
                    database.update("local_folders", values, "id = ?", arrayOf(id.toString()))
                }
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
        }
    }

    suspend fun addComicToFolder(comic: Comic, folderId: Int) {
        io { addComicInternal(comic, folderId) }
    }

    suspend fun removeComicFromFolder(cid: String, folderId: Int) {
        io {
            database.delete(
                "local_folder_comic_refs",
                "folder_id = ? AND comic_cid = ?",
                arrayOf(folderId.toString(), cid),
            )
        }
    }

    /** Adds the comic when missing, removes it otherwise. Returns true when added. */
    suspend fun toggleComicInFolder(comic: Comic, folderId: Int): Boolean = io {
        val exists = database.rawQuery(
            "SELECT 1 FROM local_folder_comic_refs WHERE folder_id = ? AND comic_cid = ? LIMIT 1",
            arrayOf(folderId.toString(), comic.id),
        ).use { cursor -> cursor.moveToFirst() }
        if (exists) {
            database.delete(
                "local_folder_comic_refs",
                "folder_id = ? AND comic_cid = ?",
                arrayOf(folderId.toString(), comic.id),
            )
            false
        } else {
            addComicInternal(comic, folderId)
            true
        }
    }

    suspend fun snapshotTo(destination: File): Unit = io {
        SqliteBackupUtils.vacuumInto(database, destination)
    }

    suspend fun restoreFrom(source: File): Unit = io {
        helper.close()
        SqliteBackupUtils.replaceDatabaseFile(dbFile, source)
    }

    private fun addComicInternal(comic: Comic, folderId: Int) {
        if (comic.id.isBlank()) return
        database.beginTransaction()
        try {
            val existingId = database.rawQuery(
                "SELECT id FROM local_favorite_comics WHERE cid = ? LIMIT 1",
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
                put("likes_count", comic.likesCount)
                put("tags", json.encodeToString(comic.tags))
                if (existingId == null || thumb != null) {
                    put("file_server", thumb?.fileServer.orEmpty())
                    put("path", thumb?.path.orEmpty())
                    put("original_name", thumb?.originalName.orEmpty())
                }
            }
            if (existingId == null) {
                database.insertOrThrow("local_favorite_comics", null, values)
            } else {
                database.update("local_favorite_comics", values, "id = ?", arrayOf(existingId.toString()))
            }
            val ref = ContentValues().apply {
                put("folder_id", folderId)
                put("comic_cid", comic.id)
            }
            database.insertWithOnConflict(
                "local_folder_comic_refs",
                null,
                ref,
                SQLiteDatabase.CONFLICT_IGNORE,
            )
            database.setTransactionSuccessful()
        } finally {
            database.endTransaction()
        }
    }

    private fun Cursor.toFolders(): List<LocalFolder> {
        val result = mutableListOf<LocalFolder>()
        while (moveToNext()) {
            val favoritedIndex = getColumnIndex("favorited")
            result += LocalFolder(
                id = getInt(getColumnIndexOrThrow("id")),
                name = string("name"),
                sortOrder = getDouble(getColumnIndexOrThrow("sort_order")),
                comicCount = runCatching { getInt(getColumnIndexOrThrow("comic_count")) }.getOrDefault(0),
                favorited = favoritedIndex >= 0 && getInt(favoritedIndex) == 1,
            )
        }
        return result
    }

    private fun Cursor.toComics(): List<LocalComic> {
        val result = mutableListOf<LocalComic>()
        while (moveToNext()) {
            val totalLikesIndex = getColumnIndexOrThrow("total_likes")
            val fileServer = string("file_server")
            val path = string("path")
            val originalName = string("original_name")
            val thumb = if (fileServer.isNotBlank() || path.isNotBlank()) {
                ImageDetail(fileServer = fileServer, path = path, originalName = originalName)
            } else {
                null
            }
            result += LocalComic(
                cid = string("cid"),
                title = string("title"),
                author = getString(getColumnIndexOrThrow("author")),
                totalViews = int("total_views"),
                totalLikes = if (isNull(totalLikesIndex)) null else getInt(totalLikesIndex),
                pagesCount = int("pages_count"),
                epsCount = int("eps_count"),
                finished = int("finished") == 1,
                categories = decodeList(string("categories")),
                tags = decodeList(string("tags")),
                thumb = thumb,
                likesCount = int("likes_count"),
            )
        }
        return result
    }

    private fun Cursor.string(column: String): String =
        getString(getColumnIndexOrThrow(column)).orEmpty()

    private fun Cursor.int(column: String): Int = getInt(getColumnIndexOrThrow(column))

    private fun decodeList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private class LocalFavoritesDbHelper(context: Context) : SQLiteOpenHelper(
        context,
        File(context.filesDir, DB_NAME).absolutePath,
        null,
        DB_VERSION,
    ) {
        override fun onConfigure(db: SQLiteDatabase) {
            db.setForeignKeyConstraintsEnabled(true)
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS local_folders (
                  id INTEGER PRIMARY KEY,
                  name TEXT UNIQUE NOT NULL,
                  parent_id INTEGER,
                  sort_order REAL DEFAULT 0,
                  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                  FOREIGN KEY (parent_id) REFERENCES local_folders(id)
                    ON DELETE CASCADE
                    ON UPDATE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_local_folders_parent_id ON local_folders(parent_id)")
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS update_local_folders_timestamp
                AFTER UPDATE ON local_folders
                BEGIN
                  UPDATE local_folders SET updated_at = CURRENT_TIMESTAMP WHERE id = OLD.id;
                END
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS local_favorite_comics (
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
                "CREATE INDEX IF NOT EXISTS idx_local_favorite_comics_cid ON local_favorite_comics(cid)",
            )
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS update_local_favorite_comics_timestamp
                AFTER UPDATE ON local_favorite_comics
                BEGIN
                  UPDATE local_favorite_comics SET updated_at = CURRENT_TIMESTAMP WHERE id = OLD.id;
                END
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS local_folder_comic_refs (
                  folder_id INTEGER NOT NULL,
                  comic_cid TEXT NOT NULL,
                  sort_order REAL DEFAULT 0,
                  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
                  PRIMARY KEY (folder_id, comic_cid),
                  FOREIGN KEY (folder_id) REFERENCES local_folders(id) ON DELETE CASCADE,
                  FOREIGN KEY (comic_cid) REFERENCES local_favorite_comics(cid) ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_refs_comic_id ON local_folder_comic_refs(comic_cid)")
            db.execSQL(
                """
                CREATE TRIGGER IF NOT EXISTS cleanup_unused_comics
                AFTER DELETE ON local_folder_comic_refs
                BEGIN
                  DELETE FROM local_favorite_comics
                  WHERE cid = OLD.comic_cid
                  AND NOT EXISTS (
                    SELECT 1 FROM local_folder_comic_refs WHERE comic_cid = OLD.comic_cid
                  );
                END
                """.trimIndent(),
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        companion object {
            const val DB_NAME = "local_favorites.db"
            const val DB_VERSION = 1
        }
    }
}
