package com.yuzuriha.inori.comics.data

import android.database.sqlite.SQLiteDatabase
import java.io.File

/** Shared helpers for consistent SQLite snapshots and database file swaps. */
object SqliteBackupUtils {
    fun vacuumInto(database: SQLiteDatabase, destination: File) {
        destination.parentFile?.mkdirs()
        if (destination.exists()) destination.delete()
        val escaped = destination.absolutePath.replace("'", "''")
        database.execSQL("VACUUM INTO '$escaped'")
        if (!destination.isFile || destination.length() <= 0L) {
            throw IllegalStateException("数据库快照为空：${destination.name}")
        }
    }

    fun replaceDatabaseFile(dbFile: File, source: File) {
        val siblings = listOf(
            dbFile,
            File(dbFile.path + "-wal"),
            File(dbFile.path + "-shm"),
            File(dbFile.path + "-journal"),
        )
        siblings.forEach { if (it.exists()) it.delete() }
        source.copyTo(dbFile, overwrite = true)
    }

    fun isSqliteFile(file: File): Boolean {
        if (!file.isFile || file.length() < 100L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val header = ByteArray(16)
                val read = stream.read(header)
                read == 16 && String(header, Charsets.US_ASCII) == "SQLite format 3\u0000"
            }
        }.getOrDefault(false)
    }
}
