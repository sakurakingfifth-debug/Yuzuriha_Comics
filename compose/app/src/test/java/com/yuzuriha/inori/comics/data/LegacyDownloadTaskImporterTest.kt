package com.yuzuriha.inori.comics.data

import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyDownloadTaskImporterTest {
    private val baseEpoch =
        LocalDateTime.of(2026, 12, 29, 2, 0, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun parsesFlutterUtcTimestamps() {
        assertEquals(baseEpoch, LegacyDownloadTaskMapper.parseTimestamp("2026-12-29 02:00:00"))
        assertEquals(baseEpoch, LegacyDownloadTaskMapper.parseTimestamp("2026-12-29T02:00:00Z"))
        assertEquals(baseEpoch + 123, LegacyDownloadTaskMapper.parseTimestamp("2026-12-29 02:00:00.123456"))
        assertEquals(baseEpoch, LegacyDownloadTaskMapper.parseTimestamp("2026-12-29T02:00:00+00:00"))
        assertEquals(0L, LegacyDownloadTaskMapper.parseTimestamp(null))
        assertEquals(0L, LegacyDownloadTaskMapper.parseTimestamp("   "))
        assertEquals(0L, LegacyDownloadTaskMapper.parseTimestamp("not-a-date"))
    }

    @Test
    fun normalizesStatusesAndSources() {
        assertEquals("completed", LegacyDownloadTaskMapper.normalizeStatus("completed"))
        assertEquals("paused", LegacyDownloadTaskMapper.normalizeStatus("paused"))
        assertEquals("error", LegacyDownloadTaskMapper.normalizeStatus("error"))
        assertEquals("paused", LegacyDownloadTaskMapper.normalizeStatus("downloading"))
        assertEquals("paused", LegacyDownloadTaskMapper.normalizeStatus("queued"))
        assertEquals("paused", LegacyDownloadTaskMapper.normalizeStatus("unknown"))
        assertEquals("paused", LegacyDownloadTaskMapper.normalizeStatus(null))
        assertEquals("import", LegacyDownloadTaskMapper.normalizeSource("import"))
        assertEquals("download", LegacyDownloadTaskMapper.normalizeSource("download"))
        assertEquals("download", LegacyDownloadTaskMapper.normalizeSource(""))
        assertEquals("download", LegacyDownloadTaskMapper.normalizeSource("legacy"))
    }

    @Test
    fun mapsTasksWithChaptersCoversSourcesAndDropsOrphans() {
        val tasks = listOf(
            LegacyTaskRow(
                id = "comic-1",
                total = 4,
                completed = 4,
                status = "completed",
                source = "download",
                createdAt = "2026-12-29 01:00:00",
                lastChapterAddedAt = "2026-12-29 02:00:00",
            ),
            LegacyTaskRow(
                id = "import:abc",
                total = 2,
                completed = 2,
                status = "completed",
                source = "import",
                createdAt = "2026-12-28 00:00:00",
                lastChapterAddedAt = null,
            ),
            LegacyTaskRow(
                id = "missing-comic",
                total = 1,
                completed = 0,
                status = "paused",
                source = "download",
                createdAt = "2026-12-27 00:00:00",
                lastChapterAddedAt = null,
            ),
        )
        val comics = listOf(
            LegacyComicRow(id = "comic-1", title = "Alpha Comic", cover = "https://example.com/a.jpg"),
            LegacyComicRow(
                id = "import:abc",
                title = "Root Import",
                cover = "Root Import/1_第1章/0001.png",
            ),
        )
        val chapters = listOf(
            LegacyChapterRow(id = "c2", title = "第2话", order = 2, taskId = "comic-1"),
            LegacyChapterRow(id = "c1", title = "第1话", order = 1, taskId = "comic-1"),
            LegacyChapterRow(id = "i1", title = "第1章", order = 1, taskId = "import:abc"),
            LegacyChapterRow(id = "m1", title = "孤儿章节", order = 1, taskId = "missing-comic"),
        )

        val mapped = LegacyDownloadTaskMapper.mapAll(tasks, comics, chapters)

        assertEquals(2, mapped.size)
        val alpha = mapped[0]
        assertEquals("comic-1", alpha.comic.id)
        assertEquals("Alpha Comic", alpha.comic.title)
        assertEquals("https://example.com/a.jpg", alpha.comic.cover)
        assertEquals(listOf("c1", "c2"), alpha.chapters.map { it.id })
        assertEquals(listOf(1, 2), alpha.chapters.map { it.order })
        assertEquals("completed", alpha.status)
        assertEquals(4, alpha.total)
        assertEquals(4, alpha.completed)
        assertEquals("", alpha.error)
        assertEquals("download", alpha.source)
        assertEquals(baseEpoch, alpha.updatedAt)

        val imported = mapped[1]
        assertEquals("import:abc", imported.comic.id)
        assertEquals("Root Import/1_第1章/0001.png", imported.comic.cover)
        assertEquals("import", imported.source)
        assertEquals(listOf("i1"), imported.chapters.map { it.id })
        assertEquals(
            LocalDateTime.of(2026, 12, 28, 0, 0, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            imported.updatedAt,
        )
    }

    @Test
    fun fallsBackToCreatedAtAndHandlesBlankIdsAndNegativeCounts() {
        val task = LegacyTaskRow(
            id = "  ",
            total = -5,
            completed = -1,
            status = "downloading",
            source = "weird",
            createdAt = "2026-12-29 02:00:00",
            lastChapterAddedAt = "invalid",
        )
        val comic = LegacyComicRow(id = "comic-fallback", title = "Fallback", cover = "")
        val mapped = LegacyDownloadTaskMapper.map(task, comic, emptyList())
        assertTrue(mapped != null)
        mapped!!
        assertEquals("comic-fallback", mapped.comic.id)
        assertEquals("paused", mapped.status)
        assertEquals("download", mapped.source)
        assertEquals(0, mapped.total)
        assertEquals(0, mapped.completed)
        assertEquals(baseEpoch, mapped.updatedAt)
        assertTrue(mapped.chapters.isEmpty())

        val noDates = LegacyDownloadTaskMapper.map(
            task.copy(id = "x", createdAt = null, lastChapterAddedAt = null),
            comic,
            emptyList(),
        )
        assertEquals(0L, noDates!!.updatedAt)
    }
}
