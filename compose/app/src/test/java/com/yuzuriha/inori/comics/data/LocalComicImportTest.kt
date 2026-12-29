package com.yuzuriha.inori.comics.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalComicImportTest {
    @Test
    fun recognizesSupportedImageNames() {
        assertTrue(LocalComicImportPlanner.isImageName("001.jpg"))
        assertTrue(LocalComicImportPlanner.isImageName("002.JPEG"))
        assertTrue(LocalComicImportPlanner.isImageName("3.png"))
        assertTrue(LocalComicImportPlanner.isImageName("4.WebP"))
        assertFalse(LocalComicImportPlanner.isImageName("notes.txt"))
        assertFalse(LocalComicImportPlanner.isImageName("cover.gif"))
        assertFalse(LocalComicImportPlanner.isImageName("1.jpg.part"))
        assertFalse(LocalComicImportPlanner.isImageName("noextension"))
    }

    @Test
    fun plansChildDirectoriesAsChaptersInNaturalOrder() {
        val plan = LocalComicImportPlanner.plan(
            baseTitle = "My Comic",
            childDirectories = listOf(
                "Ch 10" to listOf("001.jpg", "002.JPG"),
                "Ch 2" to listOf("1.png", "2.png"),
                "Ch 1" to listOf("10.webp", "2.webp", "notes.txt", "cover.gif"),
                "Empty" to listOf("readme.md"),
            ),
            rootImages = listOf("ignore-me.jpg"),
            existingTitles = emptyList(),
            existingDirectoryNames = emptyList(),
            digest = "abc123",
        )
        assertNotNull(plan)
        plan!!
        assertEquals("import:abc123", plan.taskId)
        assertEquals("My Comic", plan.title)
        assertEquals("My Comic", plan.legalTitle)
        assertEquals(listOf("Ch 1", "Ch 2", "Ch 10"), plan.chapters.map { it.title })
        assertEquals(listOf("1_Ch 1", "2_Ch 2", "3_Ch 10"), plan.chapters.map { it.directoryName })
        assertEquals(listOf("2.webp", "10.webp"), plan.chapters[0].images.map { it.sourceName })
        assertEquals(listOf("0001.webp", "0002.webp"), plan.chapters[0].images.map { it.fileName })
        assertEquals(listOf("0001.png", "0002.png"), plan.chapters[1].images.map { it.fileName })
        assertEquals(listOf("0001.jpg", "0002.jpg"), plan.chapters[2].images.map { it.fileName })
        assertEquals(6, plan.totalImages)
        assertEquals("My Comic/1_Ch 1/0001.webp", plan.coverRelativePath)
    }

    @Test
    fun fallsBackToRootImagesAsSingleChapter() {
        val plan = LocalComicImportPlanner.plan(
            baseTitle = "   ",
            childDirectories = listOf("Empty" to listOf("a.txt")),
            rootImages = listOf("b.jpg", "a.PNG", "c.gif"),
            existingTitles = emptyList(),
            existingDirectoryNames = emptyList(),
            digest = "root1",
        )
        assertNotNull(plan)
        plan!!
        assertEquals("导入漫画", plan.title)
        assertEquals(1, plan.chapters.size)
        assertEquals("第1章", plan.chapters.single().title)
        assertEquals("1_第1章", plan.chapters.single().directoryName)
        assertEquals(listOf("a.PNG", "b.jpg"), plan.chapters.single().images.map { it.sourceName })
        assertEquals(listOf("0001.png", "0002.jpg"), plan.chapters.single().images.map { it.fileName })
        assertEquals("导入漫画/1_第1章/0001.png", plan.coverRelativePath)
    }

    @Test
    fun returnsNullWhenNoImagesExist() {
        assertNull(
            LocalComicImportPlanner.plan(
                baseTitle = "Empty Comic",
                childDirectories = listOf("Text" to listOf("a.txt")),
                rootImages = listOf("cover.gif"),
                existingTitles = emptyList(),
                existingDirectoryNames = emptyList(),
                digest = "none",
            ),
        )
    }

    @Test
    fun resolvesDuplicateTitlesCaseInsensitively() {
        assertEquals(
            "My Comic (3)",
            LocalComicImportPlanner.resolveAvailableTitle(
                baseTitle = " My Comic ",
                existingTitles = listOf("my comic"),
                existingDirectoryNames = listOf("MY COMIC (2)"),
            ),
        )
        assertEquals(
            "导入漫画",
            LocalComicImportPlanner.resolveAvailableTitle(
                baseTitle = "",
                existingTitles = emptyList(),
                existingDirectoryNames = emptyList(),
            ),
        )
        assertEquals(
            "导入漫画 (2)",
            LocalComicImportPlanner.resolveAvailableTitle(
                baseTitle = "导入漫画",
                existingTitles = listOf("导入漫画"),
                existingDirectoryNames = emptyList(),
            ),
        )
    }

    @Test
    fun legalizesIllegalTitleCharacters() {
        val plan = LocalComicImportPlanner.plan(
            baseTitle = "Bad/Name:?",
            childDirectories = emptyList(),
            rootImages = listOf("1.jpg"),
            existingTitles = emptyList(),
            existingDirectoryNames = emptyList(),
            digest = "legal",
        )
        plan!!
        assertEquals("Bad/Name:?", plan.title)
        assertEquals("Bad_Name__", plan.legalTitle)
        assertEquals("Bad_Name__/1_第1章/0001.jpg", plan.coverRelativePath)
    }

    @Test
    fun normalizesBlankChapterTitles() {
        val plan = LocalComicImportPlanner.plan(
            baseTitle = "Whitespace",
            childDirectories = listOf("   " to listOf("1.jpg")),
            rootImages = emptyList(),
            existingTitles = emptyList(),
            existingDirectoryNames = emptyList(),
            digest = "blank",
        )
        plan!!
        assertEquals("第1章", plan.chapters.single().title)
        assertEquals("1_第1章", plan.chapters.single().directoryName)
    }

    @Test
    fun buildsCompletedImportTaskMatchingFlutterMetadata() {
        val plan = LocalComicImportPlanner.plan(
            baseTitle = "My Comic",
            childDirectories = listOf(
                "第1话" to listOf("1.jpg"),
                "第2话" to listOf("1.jpg", "2.jpg"),
            ),
            rootImages = emptyList(),
            existingTitles = emptyList(),
            existingDirectoryNames = emptyList(),
            digest = "digest",
        )
        val task = plan!!.toDownloadTask(updatedAt = 1234L)
        assertEquals("import:digest", task.comic.id)
        assertEquals("My Comic", task.comic.title)
        assertEquals("My Comic/1_第1话/0001.jpg", task.comic.cover)
        assertEquals(DownloadSource.IMPORT, task.source)
        assertEquals(DownloadStatus.completed.name, task.status)
        assertEquals(3, task.total)
        assertEquals(3, task.completed)
        assertEquals(1234L, task.updatedAt)
        assertEquals("", task.error)
        assertEquals(
            listOf("import:digest:1", "import:digest:2"),
            task.chapters.map { it.id },
        )
        assertEquals(listOf(1, 2), task.chapters.map { it.order })
        assertEquals(listOf("第1话", "第2话"), task.chapters.map { it.title })
    }

    @Test
    fun roundTripsImportedTaskJsonWithSource() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val task = LocalComicImportPlanner.plan(
            baseTitle = "My Comic",
            childDirectories = listOf("第1话" to listOf("1.jpg")),
            rootImages = emptyList(),
            existingTitles = emptyList(),
            existingDirectoryNames = emptyList(),
            digest = "roundtrip",
        )!!.toDownloadTask(updatedAt = 99L)
        val raw = json.encodeToString(task)
        assertTrue(raw.contains("\"source\":\"import\""))
        assertEquals(task, json.decodeFromString<DownloadTask>(raw))
    }
}
