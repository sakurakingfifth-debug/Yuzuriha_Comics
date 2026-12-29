package com.yuzuriha.inori.comics.data

import java.util.Locale

enum class DownloadTaskSortOrder(val title: String) {
    oldestFirst("旧到新"),
    newestFirst("新到旧");

    companion object {
        fun fromName(name: String?): DownloadTaskSortOrder =
            entries.firstOrNull { it.name == name } ?: oldestFirst
    }
}

enum class ComicExportType(val extension: String, val mimeType: String) {
    pdf("pdf", "application/pdf"),
    zip("zip", "application/zip"),
}

object DownloadListUtils {
    fun sortTasks(tasks: List<DownloadTask>, order: DownloadTaskSortOrder): List<DownloadTask> =
        when (order) {
            DownloadTaskSortOrder.oldestFirst -> tasks.sortedBy { it.updatedAt }
            DownloadTaskSortOrder.newestFirst -> tasks.sortedByDescending { it.updatedAt }
        }

    fun filterByTitle(tasks: List<DownloadTask>, query: String): List<DownloadTask> {
        val keyword = query.trim().lowercase(Locale.ROOT)
        if (keyword.isEmpty()) return tasks
        return tasks.filter { task ->
            task.comic.title.lowercase(Locale.ROOT).contains(keyword)
        }
    }

    fun displayTasks(
        tasks: List<DownloadTask>,
        order: DownloadTaskSortOrder,
        query: String,
    ): List<DownloadTask> = sortTasks(filterByTitle(tasks, query), order)

    fun exportFileName(title: String, type: ComicExportType): String =
        DownloadUtils.legalizeFilename(title) + "." + type.extension
}
