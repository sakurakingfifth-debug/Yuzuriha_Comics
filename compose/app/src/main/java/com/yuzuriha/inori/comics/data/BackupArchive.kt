package com.yuzuriha.inori.comics.data

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Builds and reads the same `backup.zip` layout the Flutter build creates:
 * the four SQLite databases stored at the archive root with their plain file
 * names (`images.db`, `history.db`, `read_record.db`, `local_favorites.db`).
 */
object BackupArchive {
    val DATABASE_FILES = listOf("images.db", "history.db", "read_record.db", "local_favorites.db")
    private const val MAX_ENTRY_BYTES = 512L * 1024 * 1024

    fun createZip(files: List<File>, destination: File) {
        destination.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(destination))).use { zip ->
            files.forEach { file ->
                zip.putNextEntry(ZipEntry(file.name))
                FileInputStream(file).use { input -> input.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** Extracts known database entries (flattening any folder prefix). */
    fun extractZip(zipFile: File, targetDir: File): List<String> {
        if (!targetDir.exists()) targetDir.mkdirs()
        val extracted = mutableListOf<String>()
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { input ->
            var entry = input.nextEntry
            while (entry != null) {
                val name = entry.name.substringAfterLast('/')
                if (!entry.isDirectory && name in DATABASE_FILES) {
                    val output = File(targetDir, name)
                    var total = 0L
                    FileOutputStream(output).use { stream ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > MAX_ENTRY_BYTES) {
                                throw IllegalArgumentException("备份包条目过大：$name")
                            }
                            stream.write(buffer, 0, read)
                        }
                    }
                    extracted += name
                }
                input.closeEntry()
                entry = input.nextEntry
            }
        }
        return extracted
    }
}
