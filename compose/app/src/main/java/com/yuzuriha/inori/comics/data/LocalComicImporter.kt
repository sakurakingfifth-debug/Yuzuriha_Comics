package com.yuzuriha.inori.comics.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.security.MessageDigest
import java.util.Locale

class LocalComicImportException(message: String) : Exception(message)

/**
 * Copies a user-picked folder tree (SAF `OpenDocumentTree`) into the download
 * root, producing the same layout and task metadata Flutter's
 * `LocalComicImporter` writes. The picker preview / snapshot is skipped: images
 * are streamed straight from the tree document URIs into a temporary folder
 * which is renamed into place only after every image has been copied.
 */
object LocalComicImporter {
    private data class SafDocument(val id: String, val name: String, val mime: String)
    private data class SafImage(val documentId: String, val name: String)
    private data class SafDirectory(val name: String, val images: List<SafImage>)

    fun importTree(
        context: Context,
        treeUri: Uri,
        rootDir: File,
        existingTitles: Collection<String>,
    ): DownloadTask {
        val resolver = context.contentResolver
        try {
            val digest = sha1("$treeUri|${System.currentTimeMillis()}")
            val rootName = queryRootName(resolver, treeUri) ?: "导入漫画"
            val (directories, rootImages) = scanTree(resolver, treeUri)
            val sortedDirectories = directories.sortedWith { a, b -> naturalCompare(a.name, b.name) }
            val sortedRootImages = rootImages.sortedWith { a, b -> naturalCompare(a.name, b.name) }
            val plan = LocalComicImportPlanner.plan(
                baseTitle = rootName,
                childDirectories = sortedDirectories.map { directory ->
                    directory.name to directory.images.map { it.name }
                },
                rootImages = sortedRootImages.map { it.name },
                existingTitles = existingTitles,
                existingDirectoryNames = rootDir.listFiles()
                    ?.filter { it.isDirectory }
                    ?.map { it.name }
                    .orEmpty(),
                digest = digest,
            ) ?: throw LocalComicImportException("没有找到漫画图片")

            val chapterSources: List<List<SafImage>> =
                if (sortedDirectories.any { it.images.isNotEmpty() }) {
                    sortedDirectories
                        .filter { it.images.isNotEmpty() }
                        .map { directory ->
                            directory.images.sortedWith { a, b -> naturalCompare(a.name, b.name) }
                        }
                } else {
                    listOf(sortedRootImages)
                }

            if (!rootDir.exists() && !rootDir.mkdirs()) {
                throw LocalComicImportException("无法创建下载目录")
            }
            val targetDir = File(rootDir, plan.legalTitle)
            if (targetDir.exists()) throw LocalComicImportException("目标漫画目录已存在")
            val tempDir = File(rootDir, ".import_$digest")
            try {
                if (tempDir.exists()) tempDir.deleteRecursively()
                if (!tempDir.mkdirs()) throw LocalComicImportException("无法创建导入临时目录")
                plan.chapters.forEachIndexed { chapterIndex, chapter ->
                    val sources = chapterSources.getOrNull(chapterIndex)
                        ?: throw LocalComicImportException("导入计划与源文件不匹配")
                    if (sources.size != chapter.images.size) {
                        throw LocalComicImportException("导入计划与源文件不匹配")
                    }
                    val chapterDir = File(tempDir, chapter.directoryName)
                    if (!chapterDir.exists() && !chapterDir.mkdirs()) {
                        throw LocalComicImportException("无法创建章节目录")
                    }
                    chapter.images.forEachIndexed { imageIndex, image ->
                        val source = sources[imageIndex]
                        val sourceUri = DocumentsContract.buildDocumentUriUsingTree(
                            treeUri,
                            source.documentId,
                        )
                        val output = File(chapterDir, image.fileName)
                        val input = resolver.openInputStream(sourceUri)
                            ?: throw LocalComicImportException("无法读取图片：${source.name}")
                        input.use { stream ->
                            output.outputStream().use { target ->
                                stream.copyTo(target)
                            }
                        }
                        if (output.length() <= 0L) {
                            throw LocalComicImportException("图片内容为空：${source.name}")
                        }
                    }
                }
                if (!tempDir.renameTo(targetDir)) {
                    throw LocalComicImportException("无法保存导入文件")
                }
            } catch (failure: Exception) {
                tempDir.deleteRecursively()
                throw failure
            }

            val task = plan.toDownloadTask(System.currentTimeMillis())
            AppLog.i(
                "Imported local comic",
                "${task.comic.id} chapters=${plan.chapters.size} images=${plan.totalImages}",
            )
            return task
        } catch (failure: LocalComicImportException) {
            throw failure
        } catch (failure: Exception) {
            AppLog.e("Import local comic failed", failure)
            throw LocalComicImportException("导入失败：${failure.message ?: "未知错误"}")
        }
    }

    private fun scanTree(
        resolver: ContentResolver,
        treeUri: Uri,
    ): Pair<List<SafDirectory>, List<SafImage>> {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val children = queryChildren(resolver, treeUri, rootId)
        val directories = mutableListOf<SafDirectory>()
        val rootImages = mutableListOf<SafImage>()
        for (child in children) {
            if (child.mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                val images = queryChildren(resolver, treeUri, child.id)
                    .filter { document ->
                        document.mime != DocumentsContract.Document.MIME_TYPE_DIR &&
                            LocalComicImportPlanner.isImageName(document.name)
                    }
                    .map { SafImage(it.id, it.name) }
                directories += SafDirectory(child.name, images)
            } else if (LocalComicImportPlanner.isImageName(child.name)) {
                rootImages += SafImage(child.id, child.name)
            }
        }
        return directories to rootImages
    }

    private fun queryChildren(
        resolver: ContentResolver,
        treeUri: Uri,
        parentId: String,
    ): List<SafDocument> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val result = mutableListOf<SafDocument>()
        resolver.query(childrenUri, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2) ?: ""
                result += SafDocument(id, name, mime)
            }
        }
        return result
    }

    private fun queryRootName(resolver: ContentResolver, treeUri: Uri): String? {
        val docId = try {
            DocumentsContract.getTreeDocumentId(treeUri)
        } catch (_: Exception) {
            return null
        }
        try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)
                    if (!name.isNullOrBlank()) return name
                }
            }
        } catch (_: Exception) {
            // Fall back to the document id below.
        }
        val fallback = docId.substringAfterLast(':').trim()
        return fallback.takeIf { it.isNotEmpty() && !it.contains(':') && '/' !in it }
    }

    private fun naturalCompare(a: String, b: String): Int =
        DownloadUtils.naturalCompare(a.lowercase(Locale.ROOT), b.lowercase(Locale.ROOT))

    private fun sha1(text: String): String =
        MessageDigest.getInstance("SHA-1")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
}
