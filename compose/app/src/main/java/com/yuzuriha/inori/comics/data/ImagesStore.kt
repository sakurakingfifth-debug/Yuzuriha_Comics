package com.yuzuriha.inori.comics.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Companion store for Flutter's `files/images.db` (image size cache). The
 * native reader does not use the cache yet, but WebDAV backups exchange the
 * same four database files with the Flutter build.
 */
class ImagesStore(context: Context) {
    private val appContext = context.applicationContext
    private val dbFile = File(appContext.filesDir, DB_NAME)
    private val helper = ImagesDbHelper(appContext)

    suspend fun snapshotTo(destination: File): Unit = withContext(Dispatchers.IO) {
        SqliteBackupUtils.vacuumInto(helper.writableDatabase, destination)
    }

    suspend fun restoreFrom(source: File): Unit = withContext(Dispatchers.IO) {
        helper.close()
        SqliteBackupUtils.replaceDatabaseFile(dbFile, source)
    }

    private class ImagesDbHelper(context: Context) : SQLiteOpenHelper(
        context,
        File(context.filesDir, DB_NAME).absolutePath,
        null,
        1,
    ) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS images (
                  id INTEGER PRIMARY KEY,
                  cid TEXT NOT NULL,
                  image_id TEXT NOT NULL,
                  width INTEGER NOT NULL,
                  height INTEGER NOT NULL,
                  UNIQUE(cid, image_id)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_images_cid_image_id ON images (cid, image_id)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    companion object {
        const val DB_NAME = "images.db"
    }
}
