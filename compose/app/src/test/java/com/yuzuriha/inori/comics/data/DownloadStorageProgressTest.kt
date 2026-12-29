package com.yuzuriha.inori.comics.data

import java.io.IOException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadStorageProgressTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun bytes(vararg values: Int): ByteArray =
        ByteArray(values.size) { index -> values[index].toByte() }

    @Test
    fun reportsInitialPerFileAndVerifyingProgress() {
        val sourceRoot = tempFolder.newFolder("progress-source")
        val destinationRoot = tempFolder.newFolder("progress-destination")
        val source = LocalDownloadStorage(sourceRoot)
        source.ensureReady()
        source.writeFileFromStream("Alpha/1_Ch/0001.png", bytes(1, 2, 3).inputStream())
        source.writeFileFromStream("Alpha/1_Ch/0002.png", bytes(4, 5).inputStream())
        source.writeFileFromStream("Beta/1_Ch/0001.png", bytes(6).inputStream())
        val events = mutableListOf<StorageMigrationProgress>()

        val result = DownloadStorageMigrator.copyAndVerify(
            source,
            LocalDownloadStorage(destinationRoot),
        ) { progress -> events += progress }

        assertEquals(3, result.fileCount)
        assertEquals(6L, result.byteCount)
        assertEquals(listOf(0, 1, 2, 3, 3), events.map { it.copiedFiles })
        assertEquals(listOf(3, 3, 3, 3, 3), events.map { it.totalFiles })
        assertEquals(0L, events.first().copiedBytes)
        assertEquals(6L, events.last().copiedBytes)
        assertTrue(events.all { it.totalBytes == 6L })
        assertTrue(events.dropLast(1).none { it.verifying })
        assertTrue(events.last().verifying)
        assertEquals(
            events.map { it.copiedBytes }.sorted(),
            events.map { it.copiedBytes },
        )
        assertEquals(listOf(3L, 5L, 6L), events.drop(1).dropLast(1).map { it.copiedBytes })
    }

    @Test
    fun reportsWrittenBytesWhenSourceLengthsAreUnknown() {
        val sourceRoot = tempFolder.newFolder("progress-unknown-source")
        val destinationRoot = tempFolder.newFolder("progress-unknown-destination")
        val delegate = LocalDownloadStorage(sourceRoot)
        delegate.ensureReady()
        delegate.writeFileFromStream("Comic/1_Ch/0001.png", bytes(1, 2, 3, 4).inputStream())
        delegate.writeFileFromStream("Comic/1_Ch/0002.png", bytes(5).inputStream())
        val source = object : DownloadStorage by delegate {
            override fun fileLength(relativePath: String): Long = -1L
        }
        val events = mutableListOf<StorageMigrationProgress>()

        val result = DownloadStorageMigrator.copyAndVerify(
            source,
            LocalDownloadStorage(destinationRoot),
        ) { progress -> events += progress }

        assertEquals(2, result.fileCount)
        assertEquals(5L, result.byteCount)
        assertEquals(0L, events.first().totalBytes)
        assertEquals(0L, events.first().copiedBytes)
        assertEquals(listOf(0L, 4L, 5L, 5L), events.map { it.copiedBytes })
        assertEquals(listOf(0, 1, 2, 2), events.map { it.copiedFiles })
        assertTrue(events.last().verifying)
        assertTrue(events.all { it.totalBytes == 0L })
    }

    @Test
    fun doesNotReportVerificationWhenWriteFailsMidway() {
        val sourceRoot = tempFolder.newFolder("progress-fail-source")
        val destinationRoot = tempFolder.newFolder("progress-fail-destination")
        val source = LocalDownloadStorage(sourceRoot)
        source.ensureReady()
        source.writeFileFromStream("Comic/1_Ch/0001.png", bytes(1, 2).inputStream())
        source.writeFileFromStream("Comic/1_Ch/0002.png", bytes(3, 4).inputStream())
        val delegate = LocalDownloadStorage(destinationRoot)
        val failing = object : DownloadStorage by delegate {
            override fun writeFileFromStream(relativePath: String, input: InputStream): Long {
                if (relativePath.endsWith("0002.png")) throw IOException("simulated write failure")
                return delegate.writeFileFromStream(relativePath, input)
            }
        }
        val events = mutableListOf<StorageMigrationProgress>()

        assertThrows(IOException::class.java) {
            DownloadStorageMigrator.copyAndVerify(source, failing) { progress ->
                events += progress
            }
        }
        assertEquals(listOf(0, 1), events.map { it.copiedFiles })
        assertEquals(listOf(2, 2), events.map { it.totalFiles })
        assertEquals(listOf(0L, 2L), events.map { it.copiedBytes })
        assertEquals(listOf(4L, 4L), events.map { it.totalBytes })
        assertTrue(events.none { it.verifying })
        assertTrue(delegate.listRelativeFiles().isEmpty())
    }

    @Test
    fun emitsNoProgressOnConflictOrEmptySource() {
        val sourceRoot = tempFolder.newFolder("progress-conflict-source")
        val destinationRoot = tempFolder.newFolder("progress-conflict-destination")
        val source = LocalDownloadStorage(sourceRoot)
        source.ensureReady()
        source.writeFileFromStream("Alpha/1_Ch/0001.png", bytes(1).inputStream())
        val destination = LocalDownloadStorage(destinationRoot)
        destination.ensureReady()
        destination.writeFileFromStream("Alpha/existing.txt", bytes(2).inputStream())
        val conflictEvents = mutableListOf<StorageMigrationProgress>()

        assertThrows(IOException::class.java) {
            DownloadStorageMigrator.copyAndVerify(source, destination) { progress ->
                conflictEvents += progress
            }
        }
        assertTrue(conflictEvents.isEmpty())

        val emptySource = LocalDownloadStorage(tempFolder.newFolder("progress-empty-source"))
        val emptyEvents = mutableListOf<StorageMigrationProgress>()
        val result = DownloadStorageMigrator.copyAndVerify(
            emptySource,
            LocalDownloadStorage(tempFolder.newFolder("progress-empty-destination")),
        ) { progress -> emptyEvents += progress }
        assertEquals(0, result.fileCount)
        assertEquals(0L, result.byteCount)
        assertTrue(emptyEvents.isEmpty())
    }
}
