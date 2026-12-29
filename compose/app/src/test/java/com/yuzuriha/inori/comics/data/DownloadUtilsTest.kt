package com.yuzuriha.inori.comics.data

import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadUtilsTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun legalizesFilenamesLikeFlutter() {
        assertEquals("a_b_c__", DownloadUtils.legalizeFilename("a/b:c*?"))
        assertEquals("untitled", DownloadUtils.legalizeFilename(".."))
        assertEquals("untitled", DownloadUtils.legalizeFilename(""))
        assertEquals(255, DownloadUtils.legalizeFilename("漫".repeat(300)).length)
        assertEquals("普通标题", DownloadUtils.legalizeFilename("普通标题"))
    }

    @Test
    fun buildsChapterFoldersAndImageNames() {
        val comicDir = DownloadUtils.comicDirectoryName("漫画: 标题")
        val chapterDir = DownloadUtils.chapterDirectoryName(3, "第3话/上")
        assertEquals("漫画_ 标题/3_第3话_上", "$comicDir/$chapterDir")
        assertEquals("第3话_上", DownloadUtils.legacyChapterDirectoryName("第3话/上"))
        assertEquals("0001.jpg", DownloadUtils.imageFileName(0, "001.jpg"))
        assertEquals("0010.jpg", DownloadUtils.imageFileName(9, "no-extension"))
        assertEquals("0003.png", DownloadUtils.imageFileName(2, "page.PNG"))
    }

    @Test
    fun listsImagesInNaturalOrder() {
        val dir = tempFolder.newFolder("chapter")
        listOf("10.jpg", "2.jpg", "1.jpg", "10.webp", "2.PNG", "notes.txt", "1.jpg.part").forEach {
            File(dir, it).writeText("x")
        }
        val names = DownloadUtils.listImageFiles(dir).map { it.name }
        assertEquals(listOf("1.jpg", "2.jpg", "2.PNG", "10.jpg", "10.webp"), names)
        assertTrue(DownloadUtils.listImageFiles(File(dir, "missing")).isEmpty())
    }

    @Test
    fun mergesDownloadChaptersWithoutDuplicates() {
        val merged = DownloadUtils.mergeDownloadChapters(
            existing = listOf(
                DownloadChapter(id = "c2", title = "第二话", order = 2),
                DownloadChapter(id = "c1", title = "第一话", order = 1),
            ),
            incoming = listOf(
                DownloadChapter(id = "c2", title = "第二话", order = 2),
                DownloadChapter(id = "c3", title = "第三话", order = 3),
            ),
        )
        assertEquals(listOf("c1", "c2", "c3"), merged.map { it.id })
    }

    @Test
    fun roundTripsDownloadTaskJson() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val task = DownloadTask(
            comic = DownloadComic(id = "comic-1", title = "标题", cover = "https://example.com/c.jpg"),
            chapters = listOf(DownloadChapter(id = "ch-1", title = "第一话", order = 1)),
            status = DownloadStatus.paused.name,
            total = 12,
            completed = 5,
            error = "",
            updatedAt = 1000L,
        )
        val raw = json.encodeToString(task)
        assertEquals(task, json.decodeFromString<DownloadTask>(raw))
    }
}
