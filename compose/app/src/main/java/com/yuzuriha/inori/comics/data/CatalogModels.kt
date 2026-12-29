package com.yuzuriha.inori.comics.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Serializable
data class ImageDetail(
    val fileServer: String = "",
    val path: String = "",
    val originalName: String = "",
) {
    fun url(api: ApiHost): String {
        if (fileServer.isBlank()) return ""
        val raw = if (fileServer.contains("static")) {
            "$fileServer/$path"
        } else {
            "$fileServer/static/$path"
        }
        val parsed = raw.toHttpUrlOrNull() ?: return raw
        var host = parsed.host
        val picacomic = "picacomic.com"
        if (api.proxyImage && (host == picacomic || host.endsWith(".$picacomic"))) {
            host = host.removeSuffix(picacomic) + api.imageHost
        }
        val normalizedPath = parsed.encodedPath.replace(Regex("/+"), "/")
        return parsed.newBuilder()
            .host(host)
            .encodedPath(normalizedPath)
            .build()
            .toString()
    }
}

@Serializable
data class Category(
    @SerialName("_id") val id: String? = null,
    val thumb: ImageDetail? = null,
    val title: String = "",
    val description: String = "",
    val isWeb: Boolean? = null,
    val active: Boolean? = null,
    val link: String? = null,
)

@Serializable
data class CategoriesData(
    val categories: List<Category> = emptyList(),
)

@Serializable
data class Doc(
    @SerialName("_id") val uid: String = "",
    val title: String = "",
    val author: String = "",
    val totalViews: Int? = null,
    val totalLikes: Int? = null,
    val likesCount: Int = 0,
    val pagesCount: Int = 0,
    val epsCount: Int = 0,
    val finished: Boolean = false,
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val thumb: ImageDetail? = null,
    val id: String? = null,
)

@Serializable
data class ComicsData(
    val docs: List<Doc> = emptyList(),
    val limit: Int = 0,
    val page: Int = 0,
    val pages: Int = 0,
    val total: Int = 0,
)

@Serializable
data class ComicsEnvelopeData(
    val comics: ComicsData = ComicsData(),
)

@Serializable
data class RankEnvelopeData(
    val comics: List<Doc> = emptyList(),
)

@Serializable
data class SearchComic(
    @SerialName("_id") val uid: String = "",
    val title: String = "",
    val author: String = "",
    val thumb: ImageDetail? = null,
    val finished: Boolean = false,
    val totalViews: Int? = null,
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
) {
    fun toDoc(): Doc = Doc(
        uid = uid,
        title = title,
        author = author,
        thumb = thumb,
        finished = finished,
        totalViews = totalViews,
        categories = categories,
        tags = tags,
    )
}

@Serializable
data class SearchComicsData(
    val docs: List<SearchComic> = emptyList(),
    val total: Int = 0,
    val limit: Int = 0,
    val page: Int = 0,
    val pages: Int = 0,
)

@Serializable
data class SearchEnvelopeData(
    val comics: SearchComicsData = SearchComicsData(),
)

@Serializable
data class HotSearchWordsData(
    val keywords: List<String> = emptyList(),
)

enum class ComicSortType(val title: String, val value: String) {
    dd("新到旧", "dd"),
    da("旧到新", "da"),
    ld("最多喜欢", "ld"),
    vd("最多观看", "vd"),
}

enum class ComicRankType(val title: String, val value: String) {
    H24("日榜", "H24"),
    D7("周榜", "D7"),
    D30("月榜", "D30"),
}

data class ComicsPayload(
    val page: Int? = null,
    val c: String? = null,
    val s: ComicSortType? = null,
    val t: String? = null,
    val a: String? = null,
    val ct: String? = null,
    val ca: String? = null,
) {
    fun toQuery(): Map<String, String> = buildMap {
        page?.let { put("page", it.toString()) }
        c?.let { put("c", it) }
        s?.let { put("s", it.value) }
        t?.let { put("t", it) }
        a?.let { put("a", it) }
        ct?.let { put("ct", it) }
        ca?.let { put("ca", it) }
    }
}
