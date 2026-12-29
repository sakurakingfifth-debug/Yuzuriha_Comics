package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable

@Serializable
data class DownloadComic(
    val id: String = "",
    val title: String = "",
    val cover: String = "",
)

@Serializable
data class DownloadChapter(
    val id: String = "",
    val title: String = "",
    val order: Int = 0,
)

enum class DownloadStatus(val title: String) {
    queued("等待中"),
    downloading("下载中"),
    paused("已暂停"),
    completed("已完成"),
    error("下载出错");

    companion object {
        fun fromName(name: String?): DownloadStatus =
            entries.firstOrNull { it.name == name } ?: queued
    }
}

@Serializable
data class DownloadTask(
    val comic: DownloadComic = DownloadComic(),
    val chapters: List<DownloadChapter> = emptyList(),
    val status: String = DownloadStatus.queued.name,
    val total: Int = 0,
    val completed: Int = 0,
    val error: String = "",
    val updatedAt: Long = 0L,
    val source: String = DownloadSource.DOWNLOAD,
)

object DownloadSource {
    const val DOWNLOAD = "download"
    const val IMPORT = "import"
}
