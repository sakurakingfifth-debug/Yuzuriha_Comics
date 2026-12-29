package com.yuzuriha.inori.comics.data

import java.io.IOException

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
        val createdRoots = mutableSetOf<String>()
        try {
            for (directory in directories) {
                destination.ensureDirectory(directory)
                createdRoots += directory.substringBefore('/')
            }
            for (file in files) {
                val input = source.openInputStream(file) ?: throw IOException("无法读取：$file")
                input.use { stream -> destination.writeFileFromStream(file, stream) }
                createdRoots += file.substringBefore('/')
            }
            var byteCount = 0L
            for (file in files) {
                if (!destination.fileExists(file)) {
                    throw IOException("迁移校验失败：$file 不存在")
                }
                val expected = source.fileLength(file)
                val actual = destination.fileLength(file)
                if (expected >= 0L && expected != actual) {
                    throw IOException("迁移校验失败：$file 大小不一致")
                }
                byteCount += actual.coerceAtLeast(0L)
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
