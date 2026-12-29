package com.yuzuriha.inori.comics.data

import java.io.File
import java.util.Locale

/**
 * Pure helpers for the offline download store. Mirrors the Flutter layout:
 * `<comic title>/<order>_<chapter title>/<0001>.<ext>` with bytes-level
 * compatible legalization so downloads made by the Flutter build stay readable
 * after switching application ids.
 */
object DownloadUtils {
    private val controlCharacters = Regex("[\\x00-\\x1F\\x7F]")
    private val illegalFatCharacters = Regex("[<>:\"/\\\\|?*]")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp")

    fun legalizeFilename(name: String): String {
        var result = name
            .replace(controlCharacters, "_")
            .replace(illegalFatCharacters, "_")
        if (result.isEmpty() || result == "." || result == "..") result = "untitled"
        if (result.length > 255) result = result.take(255)
        return result
    }

    fun comicDirectoryName(comicTitle: String): String = legalizeFilename(comicTitle)

    fun chapterDirectoryName(order: Int, chapterTitle: String): String =
        "${order}_${legalizeFilename(chapterTitle)}"

    fun legacyChapterDirectoryName(chapterTitle: String): String = legalizeFilename(chapterTitle)

    fun imageFileName(index: Int, originalName: String): String {
        val dot = originalName.lastIndexOf('.')
        val rawExt = if (dot >= 0) originalName.substring(dot + 1).lowercase(Locale.ROOT) else ""
        val ext = rawExt.takeIf {
            it.isNotEmpty() && it.length <= 5 && it.all { ch -> ch.isLetterOrDigit() }
        } ?: "jpg"
        return (index + 1).toString().padStart(4, '0') + "." + ext
    }

    fun chapterKey(chapter: DownloadChapter): String =
        if (chapter.id.isNotBlank()) chapter.id else "order:${chapter.order}"

    fun mergeDownloadChapters(
        existing: List<DownloadChapter>,
        incoming: List<DownloadChapter>,
    ): List<DownloadChapter> {
        val merged = LinkedHashMap<String, DownloadChapter>()
        existing.forEach { merged[chapterKey(it)] = it }
        incoming.forEach { chapter ->
            val key = chapterKey(chapter)
            if (key !in merged) merged[key] = chapter
        }
        return merged.values.sortedBy { it.order }
    }

    fun listImageFiles(directory: File): List<File> {
        if (!directory.isDirectory) return emptyList()
        val files = directory.listFiles { file ->
            file.isFile && file.extension.lowercase(Locale.ROOT) in imageExtensions
        } ?: return emptyList()
        return files.sortedWith { a, b ->
            naturalCompare(a.name.lowercase(Locale.ROOT), b.name.lowercase(Locale.ROOT))
        }
    }

    fun naturalCompare(a: String, b: String): Int {
        val aParts = Regex("\\d+|\\D+").findAll(a).map { it.value }.toList()
        val bParts = Regex("\\d+|\\D+").findAll(b).map { it.value }.toList()
        val length = minOf(aParts.size, bParts.size)
        for (index in 0 until length) {
            val aPart = aParts[index]
            val bPart = bParts[index]
            val aNumber = aPart.toLongOrNull()
            val bNumber = bPart.toLongOrNull()
            val compare = if (aNumber != null && bNumber != null) {
                aNumber.compareTo(bNumber)
            } else {
                aPart.compareTo(bPart)
            }
            if (compare != 0) return compare
        }
        return aParts.size.compareTo(bParts.size)
    }
}
