package com.yuzuriha.inori.comics.data

import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadListTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun task(title: String, updatedAt: Long, status: DownloadStatus = DownloadStatus.completed) =
        DownloadTask(
            comic = DownloadComic(id = "id-$title", title = title, cover = ""),
            chapters = listOf(DownloadChapter(id = "c-$title", title = "第1话", order = 1)),
            status = status.name,
            total = 2,
            completed = 2,
            updatedAt = updatedAt,
        )

    @Test
    fun parsesSortOrderNamesWithOldestFirstDefault() {
        assertEquals("旧到新", DownloadTaskSortOrder.oldestFirst.title)
        assertEquals("新到旧", DownloadTaskSortOrder.newestFirst.title)
        assertEquals(DownloadTaskSortOrder.oldestFirst, DownloadTaskSortOrder.fromName(null))
        assertEquals(DownloadTaskSortOrder.oldestFirst, DownloadTaskSortOrder.fromName("bogus"))
        assertEquals(DownloadTaskSortOrder.oldestFirst, DownloadTaskSortOrder.fromName("oldestFirst"))
        assertEquals(DownloadTaskSortOrder.newestFirst, DownloadTaskSortOrder.fromName("newestFirst"))
    }

    @Test
    fun sortsTasksByUpdatedAtInBothDirections() {
        val first = task("A", 100L)
        val middle = task("C", 200L)
        val latest = task("B", 300L)
        val input = listOf(latest, first, middle)
        assertEquals(
            listOf("A", "C", "B"),
            DownloadListUtils.sortTasks(input, DownloadTaskSortOrder.oldestFirst).map { it.comic.title },
        )
        assertEquals(
            listOf("B", "C", "A"),
            DownloadListUtils.sortTasks(input, DownloadTaskSortOrder.newestFirst).map { it.comic.title },
        )
        val tied = listOf(task("X", 5L), task("Y", 5L))
        assertEquals(
            listOf("X", "Y"),
            DownloadListUtils.sortTasks(tied, DownloadTaskSortOrder.oldestFirst).map { it.comic.title },
        )
    }

    @Test
    fun filtersTasksByTitleCaseInsensitively() {
        val tasks = listOf(
            task("Import Demo", 1L),
            task("Root Import", 2L),
            task("Blue Archive", 3L),
            task("测试漫画", 4L),
        )
        assertEquals(
            listOf("Import Demo", "Root Import"),
            DownloadListUtils.filterByTitle(tasks, "import").map { it.comic.title },
        )
        assertEquals(
            listOf("Import Demo", "Root Import"),
            DownloadListUtils.filterByTitle(tasks, "  IMPORT  ").map { it.comic.title },
        )
        assertEquals(
            listOf("测试漫画"),
            DownloadListUtils.filterByTitle(tasks, "测试").map { it.comic.title },
        )
        assertEquals(tasks, DownloadListUtils.filterByTitle(tasks, "   "))
        assertTrue(DownloadListUtils.filterByTitle(tasks, "no-such-title").isEmpty())
    }

    @Test
    fun combinesFilterAndSortForDisplay() {
        val tasks = listOf(
            task("Import Old", 10L),
            task("Other", 20L),
            task("Import New", 30L),
        )
        assertEquals(
            listOf("Import Old", "Import New"),
            DownloadListUtils.displayTasks(tasks, DownloadTaskSortOrder.oldestFirst, "import")
                .map { it.comic.title },
        )
        assertEquals(
            listOf("Import New", "Import Old"),
            DownloadListUtils.displayTasks(tasks, DownloadTaskSortOrder.newestFirst, "import")
                .map { it.comic.title },
        )
    }

    @Test
    fun buildsExportNamesAndTypes() {
        assertEquals("application/pdf", ComicExportType.pdf.mimeType)
        assertEquals("application/zip", ComicExportType.zip.mimeType)
        assertEquals("Bad_Name__.pdf", DownloadListUtils.exportFileName("Bad/Name:?", ComicExportType.pdf))
        assertEquals("漫画 1.zip", DownloadListUtils.exportFileName("漫画 1", ComicExportType.zip))
    }

    @Test
    fun zipsFolderContentsAtArchiveRootWithStoredEntries() {
        val source = tempFolder.newFolder("Comic Title")
        File(source, "1_Ch 1").mkdirs()
        File(source, "2_Ch 2").mkdirs()
        File(source, "1_Ch 1/0002.png").writeBytes(byteArrayOf(2, 2, 2))
        File(source, "1_Ch 1/0001.png").writeBytes(byteArrayOf(1, 1))
        File(source, "2_Ch 2/0010.jpg").writeBytes(byteArrayOf(9, 9, 9, 9))
        val zip = File(tempFolder.root, "out.zip")

        ComicArchive.zipFolder(source, zip)

        val entries = mutableListOf<Pair<String, Boolean>>()
        ZipInputStream(zip.inputStream()).use { input ->
            while (true) {
                val entry = input.nextEntry ?: break
                entries += entry.name to (entry.method == ZipEntry.STORED)
                if (!entry.isDirectory) {
                    val buffer = ByteArray(entry.size.toInt())
                    var read = 0
                    while (read < buffer.size) {
                        val count = input.read(buffer, read, buffer.size - read)
                        if (count < 0) break
                        read += count
                    }
                }
            }
        }
        assertEquals(
            listOf(
                "1_Ch 1/" to true,
                "1_Ch 1/0001.png" to true,
                "1_Ch 1/0002.png" to true,
                "2_Ch 2/" to true,
                "2_Ch 2/0010.jpg" to true,
            ),
            entries,
        )
        ZipFile(zip).use { archive ->
            assertEquals(
                listOf(1, 1),
                archive.getInputStream(archive.getEntry("1_Ch 1/0001.png"))
                    .use { it.readBytes() }
                    .toList()
                    .map { byte -> byte.toInt() },
            )
            assertEquals(
                listOf(2, 2, 2),
                archive.getInputStream(archive.getEntry("1_Ch 1/0002.png"))
                    .use { it.readBytes() }
                    .toList()
                    .map { byte -> byte.toInt() },
            )
            assertEquals(
                listOf(9, 9, 9, 9),
                archive.getInputStream(archive.getEntry("2_Ch 2/0010.jpg"))
                    .use { it.readBytes() }
                    .toList()
                    .map { byte -> byte.toInt() },
            )
        }
    }

    @Test
    fun rejectsMissingSourceFolderForZip() {
        val zip = File(tempFolder.root, "missing.zip")
        assertThrows(IOException::class.java) {
            ComicArchive.zipFolder(File(tempFolder.root, "missing"), zip)
        }
    }
}
