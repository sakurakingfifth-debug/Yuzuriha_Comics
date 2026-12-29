package com.yuzuriha.inori.comics.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadStorageTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun bytes(vararg values: Int): ByteArray =
        ByteArray(values.size) { index -> values[index].toByte() }

    private fun readValues(file: File): List<Int> =
        file.readBytes().toList().map { byte -> byte.toInt() }

    @Test
    fun writesOverwritesListsAndDeletesLocalFiles() {
        val root = tempFolder.newFolder("downloads")
        val storage = LocalDownloadStorage(root)
        storage.ensureReady()
        val relative = "Alpha Comic/1_第1话/0001.png"

        val written = storage.writeFileFromStream(relative, bytes(1, 2, 3).inputStream())
        assertEquals(3L, written)
        assertTrue(storage.fileExists(relative))
        assertEquals(3L, storage.fileLength(relative))
        assertEquals(
            listOf(1, 2, 3),
            storage.openInputStream(relative)!!.use { stream ->
                stream.readBytes().toList().map { byte -> byte.toInt() }
            },
        )
        assertEquals(listOf("Alpha Comic", "Alpha Comic/1_第1话"), storage.listRelativeDirectories())
        assertEquals(listOf(relative), storage.listRelativeFiles())
        assertEquals(listOf("Alpha Comic"), storage.listDirectoryNames())
        assertTrue(storage.directoryExists("Alpha Comic/1_第1话"))
        assertFalse(storage.fileExists("Alpha Comic/1_第1话/missing.png"))

        val overwritten = storage.writeFileFromStream(relative, bytes(9, 8).inputStream())
        assertEquals(2L, overwritten)
        assertEquals(listOf(9, 8), readValues(File(root, relative)))

        storage.deleteFile(relative)
        assertFalse(storage.fileExists(relative))
        storage.deleteDirectory("Alpha Comic")
        assertFalse(storage.directoryExists("Alpha Comic"))
        assertTrue(storage.listRelativeFiles().isEmpty())
    }

    @Test
    fun importsDirectoryMaterializesAndRejectsDuplicateName() {
        val root = tempFolder.newFolder("downloads")
        val storage = LocalDownloadStorage(root)
        val source = tempFolder.newFolder("Import Source")
        File(source, "1_Ch 1").mkdirs()
        File(source, "1_Ch 1/0001.png").writeBytes(bytes(1, 2))
        File(source, "1_Ch 1/0002.png").writeBytes(bytes(3))

        storage.importDirectory("Imported Comic", source)
        assertTrue(storage.directoryExists("Imported Comic/1_Ch 1"))
        assertEquals(listOf(1, 2), readValues(File(root, "Imported Comic/1_Ch 1/0001.png")))
        assertEquals(listOf("Imported Comic", "Imported Comic/1_Ch 1"), storage.listRelativeDirectories())
        assertEquals(listOf("Imported Comic"), storage.listDirectoryNames())
        assertThrows(IOException::class.java) {
            storage.importDirectory("Imported Comic", source)
        }

        val cacheTarget = File(tempFolder.root, "cache-target")
        val materialized = storage.materializeDirectory("Imported Comic", cacheTarget)
        assertEquals(File(root, "Imported Comic"), materialized)
        assertNull(storage.materializeDirectory("Missing Comic", cacheTarget))

        storage.ensureDirectory("Other/Sub")
        assertTrue(File(root, "Other/Sub").isDirectory)
    }

    @Test
    fun detectsSameAndNestedLocalLocations() {
        val root = tempFolder.newFolder("downloads")
        val child = File(root, "nested")
        val sibling = tempFolder.newFolder("other")
        val storage = LocalDownloadStorage(root)
        val nested = LocalDownloadStorage(child)
        val other = LocalDownloadStorage(sibling)

        assertTrue(storage.locationId.startsWith("local:"))
        assertTrue(storage.conflictsWith(storage))
        assertTrue(storage.conflictsWith(nested))
        assertTrue(nested.conflictsWith(storage))
        assertFalse(storage.conflictsWith(other))
        assertFalse(other.conflictsWith(storage))
    }

    @Test
    fun migratesAllFilesAndCleansSourceEntries() {
        val sourceRoot = tempFolder.newFolder("source")
        val destinationRoot = tempFolder.newFolder("destination")
        val source = LocalDownloadStorage(sourceRoot)
        source.ensureReady()
        source.writeFileFromStream("Alpha Comic/1_第1话/0001.png", bytes(1, 2, 3).inputStream())
        source.writeFileFromStream("Alpha Comic/1_第1话/0002.png", bytes(4, 5).inputStream())
        source.writeFileFromStream("Beta Comic/1_Ch 1/0001.jpg", bytes(9).inputStream())
        val destination = LocalDownloadStorage(destinationRoot)

        val result = DownloadStorageMigrator.copyAndVerify(source, destination)

        assertEquals(3, result.fileCount)
        assertEquals(6L, result.byteCount)
        assertEquals(listOf(1, 2, 3), readValues(File(destinationRoot, "Alpha Comic/1_第1话/0001.png")))
        assertEquals(listOf(4, 5), readValues(File(destinationRoot, "Alpha Comic/1_第1话/0002.png")))
        assertEquals(listOf(9), readValues(File(destinationRoot, "Beta Comic/1_Ch 1/0001.jpg")))
        assertEquals(
            listOf("Alpha Comic", "Alpha Comic/1_第1话", "Beta Comic", "Beta Comic/1_Ch 1"),
            destination.listRelativeDirectories(),
        )

        DownloadStorageMigrator.cleanupSource(source)
        assertTrue(source.listRelativeFiles().isEmpty())
        assertTrue(source.listRelativeDirectories().isEmpty())
        assertEquals(3, destination.listRelativeFiles().size)
        assertFalse(File(sourceRoot, "Alpha Comic").exists())
        assertFalse(File(sourceRoot, "Beta Comic").exists())
    }

    @Test
    fun rejectsConflictingTopLevelEntryAndKeepsDestinationIntact() {
        val sourceRoot = tempFolder.newFolder("source2")
        val destinationRoot = tempFolder.newFolder("destination2")
        val source = LocalDownloadStorage(sourceRoot)
        source.ensureReady()
        source.writeFileFromStream("Alpha Comic/1_Ch 1/0001.png", bytes(1, 1).inputStream())
        val destination = LocalDownloadStorage(destinationRoot)
        destination.ensureReady()
        destination.writeFileFromStream("Alpha Comic/existing.txt", bytes(7).inputStream())

        val failure = assertThrows(IOException::class.java) {
            DownloadStorageMigrator.copyAndVerify(source, destination)
        }
        assertTrue(failure.message.orEmpty().contains("Alpha Comic"))
        assertEquals(listOf(7), readValues(File(destinationRoot, "Alpha Comic/existing.txt")))
        assertFalse(File(destinationRoot, "Alpha Comic/1_Ch 1/0001.png").exists())
        assertTrue(File(sourceRoot, "Alpha Comic/1_Ch 1/0001.png").exists())
    }

    @Test
    fun rollsBackCreatedDestinationEntriesWhenWriteFails() {
        val sourceRoot = tempFolder.newFolder("source3")
        val destinationRoot = tempFolder.newFolder("destination3")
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

        assertThrows(IOException::class.java) {
            DownloadStorageMigrator.copyAndVerify(source, failing)
        }
        assertTrue(delegate.listRelativeFiles().isEmpty())
        assertTrue(delegate.listRelativeDirectories().isEmpty())
        assertTrue(source.listRelativeFiles().size == 2)
    }

    @Test
    fun migratesEmptySourceAsZeroFiles() {
        val source = LocalDownloadStorage(tempFolder.newFolder("empty"))
        val destination = LocalDownloadStorage(tempFolder.newFolder("empty-dest"))
        val result = DownloadStorageMigrator.copyAndVerify(source, destination)
        assertEquals(0, result.fileCount)
        assertEquals(0L, result.byteCount)
        assertTrue(destination.listRelativeFiles().isEmpty())
    }

    @Test
    fun encodesDecodesAndMatchesLocalMigrationJournal() {
        val destination = LocalDownloadStorage(tempFolder.newFolder("journal-dest"))
        val raw = StorageMigrationJournal.encode(
            destination,
            listOf("Alpha Comic", "Beta Comic"),
        )
        val journal = StorageMigrationJournal.decode(raw)
        assertTrue(journal != null)
        journal!!
        assertEquals(PendingStorageMigrationJournal.TYPE_LOCAL, journal.destinationType)
        assertEquals("默认位置", journal.destinationName)
        assertEquals(listOf("Alpha Comic", "Beta Comic"), journal.folderNames)
        assertEquals(
            destination.rootDir.canonicalPath,
            journal.destinationLocation,
        )
        assertTrue(StorageMigrationJournal.isCommitted(journal, destination))
        val other = LocalDownloadStorage(tempFolder.newFolder("journal-other"))
        assertFalse(StorageMigrationJournal.isCommitted(journal, other))
        assertNull(StorageMigrationJournal.decode("not-json"))
        assertNull(StorageMigrationJournal.decode("   "))
        assertNull(StorageMigrationJournal.decode(""))
    }

    @Test
    fun decodesSafJournalAndDoesNotTreatLocalAsCommitted() {
        val raw = """{"destinationType":"androidSaf","destinationLocation":"content://com.android.externalstorage.documents/tree/primary%3ADownload%2FComposeLibrary","destinationName":"ComposeLibrary","folderNames":["Alpha Comic","Gamma Import"]}"""
        val journal = StorageMigrationJournal.decode(raw)
        assertTrue(journal != null)
        journal!!
        assertEquals(PendingStorageMigrationJournal.TYPE_SAF, journal.destinationType)
        assertEquals("ComposeLibrary", journal.destinationName)
        assertEquals(listOf("Alpha Comic", "Gamma Import"), journal.folderNames)
        val local = LocalDownloadStorage(tempFolder.newFolder("not-saf"))
        assertFalse(StorageMigrationJournal.isCommitted(journal, local))
    }

    @Test
    fun listsTopLevelNamesAndCleansOnlyRequestedDestinationEntries() {
        val sourceRoot = tempFolder.newFolder("journal-source")
        val source = LocalDownloadStorage(sourceRoot)
        source.ensureReady()
        source.writeFileFromStream("Alpha Comic/1_Ch/0001.png", bytes(1).inputStream())
        source.writeFileFromStream("Beta Comic/1_Ch/0001.png", bytes(2).inputStream())
        File(sourceRoot, "stray.txt").writeText("x")
        assertEquals(
            setOf("Alpha Comic", "Beta Comic", "stray.txt"),
            DownloadStorageMigrator.topLevelNames(source),
        )

        val destinationRoot = tempFolder.newFolder("journal-cleanup-dest")
        val destination = LocalDownloadStorage(destinationRoot)
        destination.ensureReady()
        destination.writeFileFromStream("Alpha Comic/1_Ch/partial.png", bytes(9).inputStream())
        destination.writeFileFromStream("Keep/keep.txt", bytes(7).inputStream())

        assertTrue(
            DownloadStorageMigrator.cleanupDestination(destination, listOf("Alpha Comic")),
        )
        assertFalse(destination.directoryExists("Alpha Comic"))
        assertTrue(destination.directoryExists("Keep"))
        assertTrue(
            DownloadStorageMigrator.cleanupDestination(destination, listOf("Missing")),
        )
        assertTrue(destination.fileExists("Keep/keep.txt"))
    }
}
