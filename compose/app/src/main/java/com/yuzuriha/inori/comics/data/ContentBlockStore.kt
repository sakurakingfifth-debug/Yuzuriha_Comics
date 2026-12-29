package com.yuzuriha.inori.comics.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Tag and title-keyword blocking stored in the same SQLite databases the
 * Flutter build uses: `files/tag_block.db` and `files/word_block.db`
 * (schema version 1, tables `tag_block(tag)` / `word_block(word)`).
 */
class ContentBlockStore(context: Context) {
    private val tagHelper = BlockDbHelper(context.applicationContext, "tag_block.db", "tag_block", "tag")
    private val wordHelper = BlockDbHelper(context.applicationContext, "word_block.db", "word_block", "word")

    suspend fun tags(): List<String> = io { query(tagHelper.writableDatabase, "tag_block") }

    suspend fun words(): List<String> = io { query(wordHelper.writableDatabase, "word_block") }

    suspend fun insertTag(tag: String): Unit = io {
        insert(tagHelper.writableDatabase, "tag_block", "tag", tag)
    }

    suspend fun deleteTag(tag: String): Unit = io {
        tagHelper.writableDatabase.delete("tag_block", "tag = ?", arrayOf(tag))
    }

    suspend fun insertWord(word: String): Unit = io {
        insert(wordHelper.writableDatabase, "word_block", "word", word)
    }

    suspend fun deleteWord(word: String): Unit = io {
        wordHelper.writableDatabase.delete("word_block", "word = ?", arrayOf(word))
    }

    private fun query(database: SQLiteDatabase, table: String): List<String> {
        val result = mutableListOf<String>()
        database.rawQuery("SELECT * FROM $table", null).use { cursor ->
            while (cursor.moveToNext()) {
                val value = cursor.getString(1)
                if (!value.isNullOrEmpty()) result += value
            }
        }
        return result
    }

    private fun insert(database: SQLiteDatabase, table: String, column: String, value: String) {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return
        val values = ContentValues().apply { put(column, trimmed) }
        database.insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private class BlockDbHelper(
        context: Context,
        dbName: String,
        private val table: String,
        private val column: String,
    ) : SQLiteOpenHelper(context, File(context.filesDir, dbName).absolutePath, null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS $table (id INTEGER PRIMARY KEY, $column TEXT UNIQUE NOT NULL)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}

data class ContentBlocks(
    val blacklist: Set<String> = emptySet(),
    val blockedTags: Set<String> = emptySet(),
    val blockedWords: List<String> = emptyList(),
) {
    fun matches(doc: Doc): Boolean {
        if (doc.tags.any { it in blockedTags }) return false
        if (doc.categories.any { it in blacklist }) return false
        if (blockedWords.any { word -> word.isNotBlank() && doc.title.contains(word) }) return false
        return true
    }

    fun filter(docs: List<Doc>): List<Doc> = docs.filter(::matches)
}
