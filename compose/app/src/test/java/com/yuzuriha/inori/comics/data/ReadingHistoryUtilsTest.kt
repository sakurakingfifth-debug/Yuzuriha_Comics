package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingHistoryUtilsTest {
    private val chapters = listOf(
        Chapter(uid = "ch-2", id = "id-2", title = "第2话", order = 2),
        Chapter(uid = "ch-1", id = "id-1", title = "第1话", order = 1),
    )

    @Test
    fun resolvesChapterByUidOrId() {
        val byUid = ReadingHistoryUtils.resolveStartChapter(
            chapters,
            ReadRecord("c", "ch-2", "第2话", 3),
        )!!
        assertEquals("ch-2", byUid.first.uid)
        assertEquals(3, byUid.second)
        val byId = ReadingHistoryUtils.resolveStartChapter(
            chapters,
            ReadRecord("c", "id-1", "第1话", 1),
        )!!
        assertEquals("ch-1", byId.first.uid)
        assertEquals(1, byId.second)
    }

    @Test
    fun resolvesLegacyOrderIdsAndFallsBackToFirstChapter() {
        val legacy = ReadingHistoryUtils.resolveStartChapter(
            chapters,
            ReadRecord("c", "order:2", "", 4),
        )!!
        assertEquals("ch-2", legacy.first.uid)
        assertEquals(4, legacy.second)
        val fallback = ReadingHistoryUtils.resolveStartChapter(
            chapters,
            ReadRecord("c", "missing", "", 2),
        )!!
        assertEquals("ch-1", fallback.first.uid)
        assertEquals(2, fallback.second)
    }

    @Test
    fun returnsFirstChapterWithoutRecordOrEmptyChapters() {
        val first = ReadingHistoryUtils.resolveStartChapter(chapters, null)!!
        assertEquals("ch-1", first.first.uid)
        assertEquals(0, first.second)
        assertNull(ReadingHistoryUtils.resolveStartChapter(emptyList(), null))
    }

    @Test
    fun formatsProgressLabels() {
        assertEquals("尚未开始阅读", ReadingHistoryUtils.progressLabel(null))
        assertEquals(
            "第2话 · 第 5 页",
            ReadingHistoryUtils.progressLabel(ReadRecord("c", "ch-2", "第2话", 4)),
        )
        assertEquals("第 2 页", ReadingHistoryUtils.progressLabel(ReadRecord("c", "order:1", "", 1)))
        assertEquals("第 1 页", ReadingHistoryUtils.progressLabel(ReadRecord("c", "ch-1", " ", 0)))
    }

    @Test
    fun formatsDetailReadStatusLabel() {
        assertEquals(
            "上次阅读到第2话 P5",
            ReadingHistoryUtils.detailReadStatusLabel(ReadRecord("c", "ch-2", "第2话", 4)),
        )
        assertEquals(
            "上次阅读到 P1",
            ReadingHistoryUtils.detailReadStatusLabel(ReadRecord("c", "ch-1", "", 0)),
        )
    }

    @Test
    fun formatsTimestampsFromSqliteUtc() {
        assertEquals("", ReadingHistoryUtils.formatHistoryTimestamp(""))
        assertEquals("bad", ReadingHistoryUtils.formatHistoryTimestamp("bad"))
        val formatted = ReadingHistoryUtils.formatHistoryTimestamp("2026-12-29 01:00:00")
        assertTrue(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}").matches(formatted))
    }
}
