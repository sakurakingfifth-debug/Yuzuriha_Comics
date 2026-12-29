package com.yuzuriha.inori.comics.data

import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Mirrors Flutter's Rust `compress(sourceFolderPath, outputZipPath, STORED)`:
 * entries are relative to the source folder (directories keep their folders,
 * the source folder itself is not included) and stored without compression.
 */
object ComicArchive {
    fun zipFolder(sourceFolder: File, outputZip: File) {
        if (!sourceFolder.isDirectory) throw IOException("源目录不存在：${sourceFolder.path}")
        outputZip.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
        val outputCanonical = outputZip.canonicalFile
        ZipOutputStream(outputZip.outputStream().buffered()).use { zip ->
            fun addDirectory(directory: File, relative: String) {
                val children = directory.listFiles()
                    ?.sortedWith { a, b ->
                        DownloadUtils.naturalCompare(
                            a.name.lowercase(Locale.ROOT),
                            b.name.lowercase(Locale.ROOT),
                        )
                    }
                    .orEmpty()
                for (child in children) {
                    if (child.isFile && child.canonicalFile == outputCanonical) continue
                    val childRelative = if (relative.isEmpty()) child.name else "$relative/${child.name}"
                    if (child.isDirectory) {
                        val entry = ZipEntry("$childRelative/").apply {
                            method = ZipEntry.STORED
                            size = 0L
                            compressedSize = 0L
                            crc = 0L
                        }
                        zip.putNextEntry(entry)
                        zip.closeEntry()
                        addDirectory(child, childRelative)
                    } else if (child.isFile) {
                        val crc = CRC32()
                        var size = 0L
                        child.inputStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                crc.update(buffer, 0, read)
                                size += read
                            }
                        }
                        val entry = ZipEntry(childRelative).apply {
                            method = ZipEntry.STORED
                            this.size = size
                            compressedSize = size
                            this.crc = crc.value
                        }
                        zip.putNextEntry(entry)
                        child.inputStream().use { input -> input.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            addDirectory(sourceFolder, "")
        }
    }
}
