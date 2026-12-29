package com.yuzuriha.inori.comics.data

import java.io.IOException

/**
 * Snapshot of a running download storage migration. [copiedFiles] counts files
 * whose content has been written to the destination, [copiedBytes] is the
 * number of bytes actually written (or verified once [verifying] is true), and
 * [totalBytes] is the sum of source lengths reported when the copy started
 * (0 when the source cannot report lengths, in which case callers fall back to
 * [copiedFiles] / [totalFiles]).
 */
data class StorageMigrationProgress(
    val copiedFiles: Int,
    val totalFiles: Int,
    val copiedBytes: Long,
    val totalBytes: Long,
    val verifying: Boolean = false,
)

/**
 * Copies every directory/file from one [DownloadStorage] to another (used by
 * the Download Path setting). Fails when the destination already contains a
 * top-level entry with the same name, verifies file count and byte sizes, and
 * removes partial destination entries when a copy fails.
 */
object DownloadStorageMigrator {
    data class MigrationResult(val fileCount: Int, val byteCount: Long)

    fun copyAndVerify(
        source: DownloadStorage,
        destination: DownloadStorage,
        onProgress: (StorageMigrationProgress) -> Unit = {},
    ): MigrationResult {
        val directories = source.listRelativeDirectories()
        val files = source.listRelativeFiles()
        if (directories.isEmpty() && files.isEmpty()) return MigrationResult(0, 0L)
        val tops = (directories + files).map { it.substringBefore('/') }.toSet()
        for (top in tops) {
            if (destination.directoryExists(top) || destination.fileExists(top)) {
                throw IOException("目标位置已存在同名内容：$top")
            }
        }
        val totalBytes = files.sumOf { source.fileLength(it).coerceAtLeast(0L) }
        onProgress(
            StorageMigrationProgress(
                copiedFiles = 0,
                totalFiles = files.size,
                copiedBytes = 0L,
                totalBytes = totalBytes,
                verifying = false,
            ),
        )
        val createdRoots = mutableSetOf<String>()
        try {
            for (directory in directories) {
                destination.ensureDirectory(directory)
                createdRoots += directory.substringBefore('/')
            }
            var copiedFiles = 0
            var copiedBytes = 0L
            for (file in files) {
                val input = source.openInputStream(file) ?: throw IOException("无法读取：$file")
                val written = input.use { stream ->
                    destination.writeFileFromStream(file, stream)
                }
                createdRoots += file.substringBefore('/')
                copiedFiles++
                copiedBytes += written.coerceAtLeast(0L)
                onProgress(
                    StorageMigrationProgress(
                        copiedFiles = copiedFiles,
                        totalFiles = files.size,
                        copiedBytes = copiedBytes,
                        totalBytes = totalBytes,
                        verifying = false,
                    ),
                )
            }
            onProgress(
                StorageMigrationProgress(
                    copiedFiles = files.size,
                    totalFiles = files.size,
                    copiedBytes = copiedBytes,
                    totalBytes = totalBytes,
                    verifying = true,
                ),
            )
            var byteCount = 0L
            for (file in files) {
                // A single length lookup doubles as the existence + non-empty
                // check on every storage (missing SAF files return -1, missing
                // local files return 0), saving one provider query per file.
                val actual = destination.fileLength(file)
                if (actual <= 0L) {
                    throw IOException("迁移校验失败：$file 不存在")
                }
                val expected = source.fileLength(file)
                if (expected >= 0L && expected != actual) {
                    throw IOException("迁移校验失败：$file 大小不一致")
                }
                byteCount += actual
            }
            return MigrationResult(files.size, byteCount)
        } catch (failure: Exception) {
            for (top in createdRoots) {
                runCatching { destination.deleteDirectory(top) }
                runCatching { destination.deleteFile(top) }
            }
            throw failure
        }
    }

    fun cleanupSource(source: DownloadStorage) {
        val tops = (
            source.listRelativeDirectories().map { it.substringBefore('/') } +
                source.listRelativeFiles().map { it.substringBefore('/') }
            ).toSet()
        for (top in tops) {
            runCatching { source.deleteDirectory(top) }
            runCatching { source.deleteFile(top) }
        }
    }

    fun topLevelNames(source: DownloadStorage): Set<String> =
        (source.listRelativeDirectories() + source.listRelativeFiles())
            .map { it.substringBefore('/') }
            .toSet()

    fun cleanupDestination(
        destination: DownloadStorage,
        topNames: Collection<String>,
    ): Boolean {
        for (top in topNames) {
            runCatching { destination.deleteDirectory(top) }
            runCatching { destination.deleteFile(top) }
        }
        return topNames.all { top ->
            !destination.directoryExists(top) && !destination.fileExists(top)
        }
    }
}
