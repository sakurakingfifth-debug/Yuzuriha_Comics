package com.yuzuriha.inori.comics.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.Locale

/**
 * Abstraction over the download root. The default implementation stores
 * images in the app-specific external directory (the Flutter layout); the SAF
 * implementation stores the same relative tree inside a user-picked folder
 * (Android Download Path setting).
 */
interface DownloadStorage {
    val description: String
    val isSaf: Boolean
    val locationId: String

    fun ensureReady()
    fun ensureDirectory(relativePath: String)
    fun directoryExists(relativePath: String): Boolean
    fun fileExists(relativePath: String): Boolean
    fun listDirectoryNames(): List<String>
    fun listImageUrls(relativeDirectories: List<String>): List<String>
    fun contentUriFor(relativePath: String): String?
    fun writeFile(relativePath: String, sourceFile: File)
    fun writeFileFromStream(relativePath: String, input: InputStream): Long
    fun deleteDirectory(relativePath: String)
    fun deleteFile(relativePath: String)
    fun importDirectory(relativeName: String, sourceDir: File)
    fun materializeDirectory(relativePath: String, cacheRoot: File): File?
    fun listRelativeDirectories(): List<String>
    fun listRelativeFiles(): List<String>
    fun openInputStream(relativePath: String): InputStream?
    fun fileLength(relativePath: String): Long

    /** True when both storages point at the same folder or one nests the other. */
    fun conflictsWith(other: DownloadStorage): Boolean {
        if (locationId == other.locationId) return true
        if (this is SafDownloadStorage && other is SafDownloadStorage) {
            if (treeUri.authority != other.treeUri.authority) return false
            val a = documentId.trimEnd('/')
            val b = other.documentId.trimEnd('/')
            return a == b || b.startsWith("$a/") || a.startsWith("$b/")
        }
        if (this is LocalDownloadStorage && other is LocalDownloadStorage) {
            val a = runCatching { rootDir.canonicalPath }.getOrDefault(rootDir.absolutePath)
            val b = runCatching { other.rootDir.canonicalPath }.getOrDefault(other.rootDir.absolutePath)
            return a == b || a.startsWith("$b${File.separator}") || b.startsWith("$a${File.separator}")
        }
        return false
    }
}

class LocalDownloadStorage(val rootDir: File) : DownloadStorage {
    override val description: String = "默认位置"
    override val isSaf: Boolean = false
    override val locationId: String
        get() = "local:" + runCatching { rootDir.canonicalPath }.getOrDefault(rootDir.absolutePath)

    override fun ensureReady() {
        if (!rootDir.exists() && !rootDir.mkdirs() && !rootDir.isDirectory) {
            throw IOException("无法创建默认下载目录")
        }
    }

    private fun resolve(relativePath: String): File = File(rootDir, relativePath)

    override fun ensureDirectory(relativePath: String) {
        if (relativePath.isBlank()) {
            ensureReady()
            return
        }
        val directory = resolve(relativePath)
        if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory) {
            throw IOException("无法创建下载目录：$relativePath")
        }
    }

    override fun directoryExists(relativePath: String): Boolean =
        resolve(relativePath).isDirectory

    override fun fileExists(relativePath: String): Boolean =
        resolve(relativePath).let { it.isFile && it.length() > 0L }

    override fun listDirectoryNames(): List<String> =
        rootDir.listFiles()?.filter { it.isDirectory }?.map { it.name }.orEmpty()

    override fun listImageUrls(relativeDirectories: List<String>): List<String> {
        for (relative in relativeDirectories) {
            val files = DownloadUtils.listImageFiles(resolve(relative))
            if (files.isNotEmpty()) return files.map { Uri.fromFile(it).toString() }
        }
        return emptyList()
    }

    override fun contentUriFor(relativePath: String): String? {
        val file = resolve(relativePath)
        return if (file.isFile) Uri.fromFile(file).toString() else null
    }

    override fun writeFile(relativePath: String, sourceFile: File) {
        sourceFile.inputStream().use { input -> writeFileFromStream(relativePath, input) }
    }

    override fun writeFileFromStream(relativePath: String, input: InputStream): Long {
        val target = resolve(relativePath)
        val parent = target.parentFile ?: throw IOException("无法创建下载目录")
        if (!parent.exists() && !parent.mkdirs()) throw IOException("无法创建下载目录")
        val temp = File(parent, target.name + ".part")
        if (temp.exists()) temp.delete()
        var written = 0L
        try {
            temp.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    written += read
                }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            return written
        } catch (failure: Exception) {
            temp.delete()
            throw failure
        }
    }

    override fun deleteDirectory(relativePath: String) {
        val directory = resolve(relativePath)
        val root = runCatching { rootDir.canonicalFile }.getOrDefault(rootDir)
        val target = runCatching { directory.canonicalFile }.getOrElse { directory }
        if (target.path.startsWith(root.path + File.separator) && target.isDirectory) {
            target.deleteRecursively()
        }
    }

    override fun deleteFile(relativePath: String) {
        val file = resolve(relativePath)
        if (file.isFile) file.delete()
    }

    override fun importDirectory(relativeName: String, sourceDir: File) {
        ensureReady()
        val target = resolve(relativeName)
        if (target.exists()) throw IOException("目标漫画目录已存在")
        val temp = File(rootDir, ".import_${System.nanoTime()}")
        try {
            sourceDir.copyRecursively(temp, overwrite = false)
            if (!temp.renameTo(target)) {
                temp.copyRecursively(target, overwrite = false)
                temp.deleteRecursively()
            }
        } catch (failure: Exception) {
            temp.deleteRecursively()
            throw failure
        }
    }

    override fun materializeDirectory(relativePath: String, cacheRoot: File): File? =
        resolve(relativePath).takeIf { it.isDirectory }

    override fun listRelativeDirectories(): List<String> {
        val result = mutableListOf<String>()
        if (!rootDir.isDirectory) return result
        fun walk(directory: File, prefix: String) {
            val children = directory.listFiles()?.sortedBy { it.name }.orEmpty()
            for (child in children) {
                val relative = if (prefix.isEmpty()) child.name else "$prefix/${child.name}"
                if (child.isDirectory) {
                    result += relative
                    walk(child, relative)
                }
            }
        }
        walk(rootDir, "")
        return result
    }

    override fun listRelativeFiles(): List<String> {
        val result = mutableListOf<String>()
        if (!rootDir.isDirectory) return result
        fun walk(directory: File, prefix: String) {
            val children = directory.listFiles()?.sortedBy { it.name }.orEmpty()
            for (child in children) {
                val relative = if (prefix.isEmpty()) child.name else "$prefix/${child.name}"
                if (child.isDirectory) {
                    walk(child, relative)
                } else if (child.isFile) {
                    result += relative
                }
            }
        }
        walk(rootDir, "")
        return result
    }

    override fun openInputStream(relativePath: String): InputStream? =
        resolve(relativePath).takeIf { it.isFile }?.inputStream()

    override fun fileLength(relativePath: String): Long =
        resolve(relativePath).takeIf { it.isFile }?.length() ?: -1L
}

class SafDownloadStorage(
    context: Context,
    val treeUri: Uri,
    override val description: String,
) : DownloadStorage {
    private val resolver = context.applicationContext.contentResolver
    val documentId: String = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }
        .getOrElse { "" }
    override val isSaf: Boolean = true
    override val locationId: String
        get() = "saf:$treeUri"

    private data class SafDoc(val id: String, val name: String, val mime: String)

    // Directory children are cached for the duration of a batch operation
    // (e.g. migration or a download task) because every write/verification
    // used to re-query all siblings, turning large folders into O(n^2)
    // ContentResolver queries. Public listings, readiness checks and deletes
    // refresh the cache so external file-manager changes stay visible.
    private val childrenCache = mutableMapOf<String, List<SafDoc>>()

    private fun clearChildrenCache() {
        childrenCache.clear()
    }

    private fun rememberChild(parentId: String, child: SafDoc) {
        val cached = childrenCache[parentId] ?: return
        childrenCache[parentId] = cached + child
    }

    override fun ensureReady() {
        clearChildrenCache()
        if (documentId.isBlank()) throw IOException("下载目录地址无效")
        val hasPermission = resolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isWritePermission
        }
        if (!hasPermission) throw IOException("所选下载目录的访问权限已失效，请重新选择")
        val root = queryDocument(documentId) ?: throw IOException("无法访问所选下载目录")
        if (root.mime != DocumentsContract.Document.MIME_TYPE_DIR) {
            throw IOException("所选下载目录无效")
        }
    }

    private fun documentUri(docId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

    private fun queryDocument(docId: String): SafDoc? {
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        return try {
            resolver.query(documentUri(docId), columns, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    SafDoc(
                        id = cursor.getString(0) ?: docId,
                        name = cursor.getString(1) ?: "",
                        mime = cursor.getString(2) ?: "",
                    )
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun queryChildren(parentId: String): List<SafDoc> =
        childrenCache[parentId] ?: queryChildrenUncached(parentId).also { children ->
            childrenCache[parentId] = children
        }

    private fun queryChildrenUncached(parentId: String): List<SafDoc> {
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        val result = mutableListOf<SafDoc>()
        try {
            resolver.query(childrenUri, columns, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2) ?: ""
                    result += SafDoc(id, name, mime)
                }
            }
        } catch (failure: Exception) {
            AppLog.w("SAF query children failed", failure.message ?: "")
        }
        return result
    }

    private fun splitPath(relativePath: String): List<String> =
        relativePath.split('/').filter { it.isNotBlank() }

    private fun findDocument(relativePath: String): SafDoc? {
        val segments = splitPath(relativePath)
        if (segments.isEmpty()) {
            return queryDocument(documentId)
        }
        var parentId = documentId
        var current: SafDoc? = null
        for (segment in segments) {
            current = queryChildren(parentId).firstOrNull { it.name == segment } ?: return null
            parentId = current.id
        }
        return current
    }

    override fun ensureDirectory(relativePath: String) {
        var parentId = documentId
        for (segment in splitPath(relativePath)) {
            val existing = queryChildren(parentId).firstOrNull {
                it.name == segment && it.mime == DocumentsContract.Document.MIME_TYPE_DIR
            }
            parentId = if (existing != null) {
                existing.id
            } else {
                val created = DocumentsContract.createDocument(
                    resolver,
                    documentUri(parentId),
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    segment,
                ) ?: throw IOException("无法创建目录：$segment")
                val createdId = DocumentsContract.getDocumentId(created)
                rememberChild(
                    parentId,
                    SafDoc(createdId, segment, DocumentsContract.Document.MIME_TYPE_DIR),
                )
                createdId
            }
        }
    }

    override fun directoryExists(relativePath: String): Boolean =
        findDocument(relativePath)?.mime == DocumentsContract.Document.MIME_TYPE_DIR

    override fun fileExists(relativePath: String): Boolean {
        val doc = findDocument(relativePath) ?: return false
        if (doc.mime == DocumentsContract.Document.MIME_TYPE_DIR) return false
        return documentSize(doc) > 0L
    }

    override fun listDirectoryNames(): List<String> {
        clearChildrenCache()
        return queryChildren(documentId)
            .filter { it.mime == DocumentsContract.Document.MIME_TYPE_DIR }
            .map { it.name }
    }

    override fun listImageUrls(relativeDirectories: List<String>): List<String> {
        clearChildrenCache()
        for (relative in relativeDirectories) {
            val directory = findDocument(relative) ?: continue
            if (directory.mime != DocumentsContract.Document.MIME_TYPE_DIR) continue
            val images = queryChildren(directory.id)
                .filter {
                    it.mime != DocumentsContract.Document.MIME_TYPE_DIR &&
                        LocalComicImportPlanner.isImageName(it.name)
                }
                .sortedWith { a, b ->
                    DownloadUtils.naturalCompare(
                        a.name.lowercase(Locale.ROOT),
                        b.name.lowercase(Locale.ROOT),
                    )
                }
            if (images.isNotEmpty()) {
                return images.map { documentUri(it.id).toString() }
            }
        }
        return emptyList()
    }

    override fun contentUriFor(relativePath: String): String? {
        val doc = findDocument(relativePath) ?: return null
        if (doc.mime == DocumentsContract.Document.MIME_TYPE_DIR) return null
        return documentUri(doc.id).toString()
    }

    override fun writeFile(relativePath: String, sourceFile: File) {
        sourceFile.inputStream().use { input -> writeFileFromStream(relativePath, input) }
    }

    override fun writeFileFromStream(relativePath: String, input: InputStream): Long {
        val segments = splitPath(relativePath)
        if (segments.isEmpty()) throw IOException("无效的文件路径")
        val parentRelative = segments.dropLast(1).joinToString("/")
        ensureDirectory(parentRelative)
        val parentId = findDocument(parentRelative)?.id ?: documentId
        val fileName = segments.last()
        val existing = queryChildren(parentId).firstOrNull {
            it.name == fileName && it.mime != DocumentsContract.Document.MIME_TYPE_DIR
        }
        val docId = existing?.id ?: run {
            val mime = mimeTypeFor(fileName)
            val created = DocumentsContract.createDocument(
                resolver,
                documentUri(parentId),
                mime,
                fileName,
            ) ?: throw IOException("无法创建文件：$fileName")
            val createdId = DocumentsContract.getDocumentId(created)
            rememberChild(parentId, SafDoc(createdId, fileName, mime))
            createdId
        }
        val output = resolver.openOutputStream(documentUri(docId), "wt")
            ?: resolver.openOutputStream(documentUri(docId))
            ?: throw IOException("无法写入文件：$fileName")
        var written = 0L
        output.use { stream ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                stream.write(buffer, 0, read)
                written += read
            }
        }
        return written
    }

    override fun deleteDirectory(relativePath: String) {
        clearChildrenCache()
        val doc = findDocument(relativePath) ?: return
        if (doc.mime != DocumentsContract.Document.MIME_TYPE_DIR) return
        runCatching { DocumentsContract.deleteDocument(resolver, documentUri(doc.id)) }
            .onFailure { AppLog.w("SAF delete directory failed", it.message ?: "") }
        clearChildrenCache()
    }

    override fun deleteFile(relativePath: String) {
        clearChildrenCache()
        val doc = findDocument(relativePath) ?: return
        if (doc.mime == DocumentsContract.Document.MIME_TYPE_DIR) return
        runCatching { DocumentsContract.deleteDocument(resolver, documentUri(doc.id)) }
        clearChildrenCache()
    }

    override fun importDirectory(relativeName: String, sourceDir: File) {
        clearChildrenCache()
        if (findDocument(relativeName) != null) throw IOException("目标漫画目录已存在")
        val created = DocumentsContract.createDocument(
            resolver,
            documentUri(documentId),
            DocumentsContract.Document.MIME_TYPE_DIR,
            relativeName,
        ) ?: throw IOException("无法创建漫画目录")
        val createdId = DocumentsContract.getDocumentId(created)
        try {
            copyLocalDirectoryInto(createdId, sourceDir)
        } catch (failure: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, created) }
            clearChildrenCache()
            throw failure
        }
        clearChildrenCache()
    }

    private fun copyLocalDirectoryInto(parentId: String, sourceDir: File) {
        for (child in sourceDir.listFiles()?.sortedBy { it.name }.orEmpty()) {
            if (child.isDirectory) {
                val created = DocumentsContract.createDocument(
                    resolver,
                    documentUri(parentId),
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    child.name,
                ) ?: throw IOException("无法创建目录：${child.name}")
                copyLocalDirectoryInto(DocumentsContract.getDocumentId(created), child)
            } else if (child.isFile) {
                val created = DocumentsContract.createDocument(
                    resolver,
                    documentUri(parentId),
                    mimeTypeFor(child.name),
                    child.name,
                ) ?: throw IOException("无法创建文件：${child.name}")
                val output = resolver.openOutputStream(created)
                    ?: throw IOException("无法写入文件：${child.name}")
                output.use { stream ->
                    child.inputStream().use { input -> input.copyTo(stream) }
                }
            }
        }
    }

    override fun materializeDirectory(relativePath: String, cacheRoot: File): File? {
        clearChildrenCache()
        val directory = findDocument(relativePath) ?: return null
        if (directory.mime != DocumentsContract.Document.MIME_TYPE_DIR) return null
        if (cacheRoot.exists()) cacheRoot.deleteRecursively()
        if (!cacheRoot.exists() && !cacheRoot.mkdirs()) throw IOException("无法创建导出临时目录")
        copySafDirectoryToLocal(directory.id, cacheRoot)
        return cacheRoot
    }

    private fun copySafDirectoryToLocal(docId: String, target: File) {
        for (child in queryChildren(docId)) {
            if (child.mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                val sub = File(target, child.name)
                if (!sub.exists() && !sub.mkdirs()) throw IOException("无法创建临时目录")
                copySafDirectoryToLocal(child.id, sub)
            } else {
                val input = resolver.openInputStream(documentUri(child.id))
                    ?: throw IOException("无法读取文件：${child.name}")
                input.use { stream ->
                    File(target, child.name).outputStream().use { output -> stream.copyTo(output) }
                }
            }
        }
    }

    private fun collectTree(
        parentId: String,
        prefix: String,
        directories: MutableList<String>,
        files: MutableList<String>,
    ) {
        for (child in queryChildren(parentId)) {
            val relative = if (prefix.isEmpty()) child.name else "$prefix/${child.name}"
            if (child.mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                directories += relative
                collectTree(child.id, relative, directories, files)
            } else {
                files += relative
            }
        }
    }

    override fun listRelativeDirectories(): List<String> {
        clearChildrenCache()
        val result = mutableListOf<String>()
        collectTree(documentId, "", result, mutableListOf())
        return result
    }

    override fun listRelativeFiles(): List<String> {
        clearChildrenCache()
        val result = mutableListOf<String>()
        collectTree(documentId, "", mutableListOf(), result)
        return result
    }

    override fun openInputStream(relativePath: String): InputStream? {
        val doc = findDocument(relativePath) ?: return null
        if (doc.mime == DocumentsContract.Document.MIME_TYPE_DIR) return null
        return runCatching { resolver.openInputStream(documentUri(doc.id)) }.getOrNull()
    }

    override fun fileLength(relativePath: String): Long {
        val doc = findDocument(relativePath) ?: return -1L
        if (doc.mime == DocumentsContract.Document.MIME_TYPE_DIR) return -1L
        return documentSize(doc)
    }

    private fun documentSize(doc: SafDoc): Long {
        try {
            val columns = arrayOf(DocumentsContract.Document.COLUMN_SIZE)
            resolver.query(documentUri(doc.id), columns, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) return cursor.getLong(0)
            }
        } catch (_: Exception) {
            // Fall back to counting the stream below.
        }
        val stream = runCatching { resolver.openInputStream(documentUri(doc.id)) }.getOrNull()
        return stream?.use { input ->
            var total = 0L
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
            }
            total
        } ?: -1L
    }

    private fun mimeTypeFor(name: String): String =
        when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }

    companion object {
        fun displayName(context: Context, treeUri: Uri): String {
            val resolver = context.applicationContext.contentResolver
            val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
                ?: return "已选择的文件夹"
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
                ?: "已选择的文件夹"
        }
    }
}
