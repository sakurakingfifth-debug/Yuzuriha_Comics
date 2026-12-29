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

@Serializable
data class Comic(
    @SerialName("_id") val id: String = "",
    val title: String = "",
    val author: String? = null,
    val description: String = "",
    val thumb: ImageDetail? = null,
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val chineseTeam: String = "",
    val pagesCount: Int = 0,
    val epsCount: Int = 0,
    val finished: Boolean = false,
    val totalLikes: Int = 0,
    val totalViews: Int = 0,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val allowDownload: Boolean = true,
    val allowComment: Boolean = true,
    val isFavourite: Boolean = false,
    val isLiked: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ComicDetailEnvelopeData(
    val comic: Comic = Comic(),
)

@Serializable
data class RecommendComicsData(
    val comics: List<Comic> = emptyList(),
)

@Serializable
data class Chapter(
    @SerialName("_id") val uid: String = "",
    val title: String = "",
    val order: Int = 0,
    @SerialName("updated_at") val updatedAt: String = "",
    val id: String = "",
)

@Serializable
data class ChaptersData(
    val docs: List<Chapter> = emptyList(),
    val total: Int = 0,
    val limit: Int = 0,
    val pages: Int = 1,
)

@Serializable
data class ChaptersEnvelopeData(
    val eps: ChaptersData = ChaptersData(),
)

@Serializable
data class CommentUser(
    @SerialName("_id") val id: String = "",
    val name: String = "",
    val avatar: ImageDetail? = null,
    val level: Int = 0,
)

@Serializable
    data class Comment(
        @SerialName("_id") val uid: String = "",
        val content: String = "",
        @SerialName("_user") val user: CommentUser = CommentUser(),
        val isTop: Boolean = false,
        @SerialName("created_at") val createdAt: String = "",
        val id: String = "",
        val likesCount: Int = 0,
        val commentsCount: Int = 0,
        val totalComments: Int? = null,
        val isLiked: Boolean = false,
        val hide: Boolean = false,
    ) {
        val replyCount: Int get() = totalComments ?: commentsCount
    }

@Serializable
data class CommentsData(
    val docs: List<Comment> = emptyList(),
    val total: Int = 0,
    val limit: Int = 0,
    val pages: Int = 1,
)

@Serializable
data class CommentsEnvelopeData(
    val comments: CommentsData = CommentsData(),
)

@Serializable
data class ChapterImage(
    @SerialName("_id") val uid: String = "",
    val id: String? = null,
    val media: ImageDetail = ImageDetail(),
)

@Serializable
data class ChapterImagesData(
    val docs: List<ChapterImage> = emptyList(),
    val total: Int = 0,
    val limit: Int = 0,
    val pages: Int = 1,
)

@Serializable
data class ChapterImagesEnvelopeData(
    val pages: ChapterImagesData = ChapterImagesData(),
)

@Serializable
data class UserProfile(
    @SerialName("_id") val id: String = "",
    val name: String = "",
    val email: String = "",
    val slogan: String = "",
    val title: String = "",
    val verified: Boolean = false,
    val exp: Int = 0,
    val level: Int = 0,
    val avatar: ImageDetail? = null,
    val isPunched: Boolean = false,
    val character: String = "",
    val characters: List<String> = emptyList(),
    val comicsUploaded: Int = 0,
    val birthday: String = "",
    val gender: String = "m",
)

@Serializable
data class UserProfileEnvelopeData(
    val user: UserProfile = UserProfile(),
)

@Serializable
data class RandomEnvelopeData(
    val comics: List<Doc> = emptyList(),
)

@Serializable
data class ActionData(
    val action: String = "",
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
