package com.yuzuriha.inori.comics.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Mirrors Flutter's `ComicReadRecord` stored in `read_record.db`. */
data class ReadRecord(
    val cid: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val pageNo: Int = 0,
)

data class HistoryEntry(
    val comic: LocalComic,
    val record: ReadRecord?,
    val updatedAt: String = "",
)

data class HistoryPage(
    val entries: List<HistoryEntry> = emptyList(),
    val hasMore: Boolean = false,
    val page: Int = 1,
)

object ReadingHistoryUtils {
    /**
     * Locates the chapter (and page) to open for a saved read record. Matches
     * the Flutter behavior (`chapterId` match, otherwise first chapter) plus
     * the `order:<n>` legacy ids produced when migrating older Compose data.
     */
    fun resolveStartChapter(chapters: List<Chapter>, record: ReadRecord?): Pair<Chapter, Int>? {
        val ordered = chapters.sortedBy { it.order }
        if (ordered.isEmpty()) return null
        if (record == null || record.chapterId.isBlank()) return ordered.first() to 0
        val id = record.chapterId
        val target = ordered.firstOrNull { it.uid == id || (it.id.isNotBlank() && it.id == id) }
            ?: ordered.firstOrNull { id == "order:${it.order}" }
            ?: ordered.first()
        return target to record.pageNo.coerceAtLeast(0)
    }

    fun progressLabel(record: ReadRecord?): String {
        if (record == null) return "尚未开始阅读"
        val page = "第 ${record.pageNo.coerceAtLeast(0) + 1} 页"
        val title = record.chapterTitle.trim()
        return if (title.isEmpty()) page else "$title · $page"
    }

    /** Mirrors Flutter's detail ReadStatusBar: `上次阅读到{chapterTitle} P{pageNo+1}`. */
    fun detailReadStatusLabel(record: ReadRecord): String =
        "上次阅读到${record.chapterTitle} P${record.pageNo.coerceAtLeast(0) + 1}"

    /** SQLite CURRENT_TIMESTAMP values are UTC `yyyy-MM-dd HH:mm:ss` strings. */
    fun formatHistoryTimestamp(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date: Date = parser.parse(raw) ?: return@runCatching raw.take(16)
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(date)
        }.getOrElse { raw.take(16) }
    }
}
