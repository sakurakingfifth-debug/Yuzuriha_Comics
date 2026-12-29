package com.yuzuriha.inori.comics.data

import java.util.Locale

data class ImportedImage(
    val sourceName: String,
    val fileName: String,
)

data class ImportedChapter(
    val order: Int,
    val title: String,
    val directoryName: String,
    val images: List<ImportedImage>,
)

data class LocalComicImportPlan(
    val digest: String,
    val taskId: String,
    val title: String,
    val legalTitle: String,
    val chapters: List<ImportedChapter>,
    val totalImages: Int,
    val coverRelativePath: String,
) {
    fun toDownloadTask(updatedAt: Long): DownloadTask = DownloadTask(
        comic = DownloadComic(
            id = taskId,
            title = title,
            cover = coverRelativePath,
        ),
        chapters = chapters.map { chapter ->
            DownloadChapter(
                id = "$taskId:${chapter.order}",
                title = chapter.title,
                order = chapter.order,
            )
        },
        status = DownloadStatus.completed.name,
        total = totalImages,
        completed = totalImages,
        error = "",
        updatedAt = updatedAt,
        source = DownloadSource.IMPORT,
    )
}

/**
 * Pure planning for importing a local comic folder, mirroring Flutter's
 * `local_comic_importer.dart`:
 * - child folders that directly contain images become chapters (natural-sorted);
 * - otherwise images directly in the picked folder become a single "第1章";
 * - the title falls back to "导入漫画" and gets a " (2)" suffix on conflicts;
 * - images are copied as `<title>/<order>_<chapter>/<0001>.<ext>`.
 */
object LocalComicImportPlanner {
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp")

    fun isImageName(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase(Locale.ROOT) in imageExtensions

    fun naturalSortNames(names: List<String>): List<String> =
        names.sortedWith { a, b ->
            DownloadUtils.naturalCompare(a.lowercase(Locale.ROOT), b.lowercase(Locale.ROOT))
        }

    fun plan(
        baseTitle: String,
        childDirectories: List<Pair<String, List<String>>>,
        rootImages: List<String>,
        existingTitles: Collection<String>,
        existingDirectoryNames: Collection<String>,
        digest: String,
    ): LocalComicImportPlan? {
        val sortedDirectories = childDirectories.sortedWith { a, b ->
            DownloadUtils.naturalCompare(
                a.first.lowercase(Locale.ROOT),
                b.first.lowercase(Locale.ROOT),
            )
        }
        var sourceChapters = sortedDirectories.mapNotNull { (name, files) ->
            val images = naturalSortNames(files.filter(::isImageName))
            if (images.isEmpty()) null else name to images
        }
        if (sourceChapters.isEmpty()) {
            val images = naturalSortNames(rootImages.filter(::isImageName))
            sourceChapters = if (images.isEmpty()) emptyList() else listOf("第1章" to images)
        }
        if (sourceChapters.isEmpty()) return null

        val title = resolveAvailableTitle(
            baseTitle = baseTitle,
            existingTitles = existingTitles,
            existingDirectoryNames = existingDirectoryNames,
        )
        val legalTitle = DownloadUtils.legalizeFilename(title)
        val chapters = sourceChapters.mapIndexed { index, (rawTitle, sourceNames) ->
            val order = index + 1
            val chapterTitle = rawTitle.trim().ifEmpty { "第${order}章" }
            val images = sourceNames.mapIndexed { imageIndex, sourceName ->
                val extension = sourceName
                    .substringAfterLast('.', "jpg")
                    .lowercase(Locale.ROOT)
                    .ifEmpty { "jpg" }
                ImportedImage(
                    sourceName = sourceName,
                    fileName = (imageIndex + 1).toString().padStart(4, '0') + "." + extension,
                )
            }
            ImportedChapter(
                order = order,
                title = chapterTitle,
                directoryName = DownloadUtils.chapterDirectoryName(order, chapterTitle),
                images = images,
            )
        }
        val firstChapter = chapters.first()
        return LocalComicImportPlan(
            digest = digest,
            taskId = "import:$digest",
            title = title,
            legalTitle = legalTitle,
            chapters = chapters,
            totalImages = chapters.sumOf { it.images.size },
            coverRelativePath = listOf(
                legalTitle,
                firstChapter.directoryName,
                firstChapter.images.first().fileName,
            ).joinToString("/"),
        )
    }

    fun resolveAvailableTitle(
        baseTitle: String,
        existingTitles: Collection<String>,
        existingDirectoryNames: Collection<String>,
    ): String {
        val normalizedBase = baseTitle.trim().ifEmpty { "导入漫画" }
        val used = existingTitles
            .map { DownloadUtils.legalizeFilename(it).lowercase(Locale.ROOT) }
            .toMutableSet()
        used += existingDirectoryNames.map { it.lowercase(Locale.ROOT) }
        var candidate = normalizedBase
        var suffix = 2
        while (true) {
            val legalName = DownloadUtils.legalizeFilename(candidate).lowercase(Locale.ROOT)
            if (legalName !in used) return candidate
            candidate = "$normalizedBase ($suffix)"
            suffix += 1
        }
    }
}
