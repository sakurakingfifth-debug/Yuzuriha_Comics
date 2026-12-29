package com.yuzuriha.inori.comics.data

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupArchiveTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun createsRootLevelEntriesAndRoundTrips() {
        val dir = temp.newFolder("src")
        val files = BackupArchive.DATABASE_FILES.map { name ->
            File(dir, name).apply { writeText("content-$name") }
        }
        val zip = File(temp.root, "backup.zip")
        BackupArchive.createZip(files, zip)
        val names = ZipFile(zip).use { zf -> zf.entries().toList().map { it.name } }
        assertEquals(BackupArchive.DATABASE_FILES, names)
        val out = temp.newFolder("out")
        val extracted = BackupArchive.extractZip(zip, out)
        assertEquals(BackupArchive.DATABASE_FILES.toSet(), extracted.toSet())
        files.forEach { file ->
            assertEquals("content-${file.name}", File(out, file.name).readText())
        }
    }

    @Test
    fun extractsNestedEntriesAndIgnoresUnknownFiles() {
        val zip = File(temp.root, "nested.zip")
        ZipOutputStream(zip.outputStream()).use { z ->
            fun put(name: String, content: String) {
                z.putNextEntry(ZipEntry(name))
                z.write(content.toByteArray())
                z.closeEntry()
            }
            put("backup/history.db", "H")
            put("readme.txt", "ignored")
            put("backup/local_favorites.db", "F")
            z.putNextEntry(ZipEntry("backup/"))
            z.closeEntry()
        }
        val out = temp.newFolder("out2")
        val extracted = BackupArchive.extractZip(zip, out)
        assertEquals(setOf("history.db", "local_favorites.db"), extracted.toSet())
        assertEquals("H", File(out, "history.db").readText())
        assertEquals("F", File(out, "local_favorites.db").readText())
        assertFalse(File(out, "readme.txt").exists())
        assertFalse(File(out, "images.db").exists())
    }

    @Test
    fun extractsEmptyArchive() {
        val zip = File(temp.root, "empty.zip")
        ZipOutputStream(zip.outputStream()).use { }
        val out = temp.newFolder("out3")
        assertTrue(BackupArchive.extractZip(zip, out).isEmpty())
    }
}
