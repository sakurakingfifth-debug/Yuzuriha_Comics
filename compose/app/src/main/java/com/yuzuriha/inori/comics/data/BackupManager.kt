package com.yuzuriha.inori.comics.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Creates and restores the WebDAV backup set used by the Flutter build
 * (images.db, history.db, read_record.db, local_favorites.db).
 */
class BackupManager(
    context: Context,
    private val localFavorites: LocalFavoritesStore,
    private val readingHistory: ReadingHistoryStore,
    private val images: ImagesStore,
) {
    private val appContext = context.applicationContext

    suspend fun createBackupZip(destination: File): Int = withContext(Dispatchers.IO) {
        val workDir = File(appContext.cacheDir, "webdav-backup-work")
        workDir.deleteRecursively()
        if (!workDir.mkdirs() && !workDir.isDirectory) {
            throw IllegalStateException("无法创建临时备份目录")
        }
        try {
            val files = listOf(
                File(workDir, ImagesStore.DB_NAME),
                File(workDir, "history.db"),
                File(workDir, "read_record.db"),
                File(workDir, "local_favorites.db"),
            )
            images.snapshotTo(files[0])
            readingHistory.snapshotHistoryTo(files[1])
            readingHistory.snapshotReadRecordTo(files[2])
            localFavorites.snapshotTo(files[3])
            BackupArchive.createZip(files, destination)
            files.size
        } finally {
            workDir.deleteRecursively()
        }
    }

    suspend fun restoreFromZip(zipFile: File): List<String> = withContext(Dispatchers.IO) {
        if (!zipFile.isFile || zipFile.length() == 0L) throw ApiException("备份文件为空")
        val workDir = File(appContext.cacheDir, "webdav-restore-work")
        workDir.deleteRecursively()
        if (!workDir.mkdirs() && !workDir.isDirectory) {
            throw IllegalStateException("无法创建临时恢复目录")
        }
        try {
            val extracted = BackupArchive.extractZip(zipFile, workDir)
            val required = listOf("history.db", "read_record.db", "local_favorites.db")
            val missing = required.filterNot { it in extracted }
            if (missing.isNotEmpty()) {
                throw ApiException("备份包缺少：${missing.joinToString("、")}")
            }
            extracted.forEach { name ->
                val file = File(workDir, name)
                if (!SqliteBackupUtils.isSqliteFile(file)) {
                    throw ApiException("备份包中的 $name 不是有效的 SQLite 数据库")
                }
            }
            validateTables(File(workDir, "history.db"), listOf("history"))
            validateTables(File(workDir, "read_record.db"), listOf("read_record"))
            validateTables(
                File(workDir, "local_favorites.db"),
                listOf("local_folders", "local_favorite_comics", "local_folder_comic_refs"),
            )
            if ("images.db" in extracted) {
                validateTables(File(workDir, "images.db"), listOf("images"))
            }
            readingHistory.restoreHistoryFrom(File(workDir, "history.db"))
            readingHistory.restoreReadRecordFrom(File(workDir, "read_record.db"))
            localFavorites.restoreFrom(File(workDir, "local_favorites.db"))
            if ("images.db" in extracted) {
                images.restoreFrom(File(workDir, "images.db"))
            }
            extracted
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun validateTables(file: File, tables: List<String>) {
        val database = try {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        } catch (failure: Exception) {
            throw ApiException("${file.name} 无法打开：${failure.message ?: "未知错误"}")
        }
        database.use { db ->
            val existing = mutableSetOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
                while (cursor.moveToNext()) existing += cursor.getString(0)
            }
            val absent = tables.filterNot { it in existing }
            if (absent.isNotEmpty()) {
                throw ApiException("${file.name} 缺少表：${absent.joinToString("、")}")
            }
            val check = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else "unknown"
            }
            if (check != "ok") throw ApiException("${file.name} 校验失败：$check")
        }
    }
}
