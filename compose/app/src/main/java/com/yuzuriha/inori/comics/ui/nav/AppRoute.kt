package com.yuzuriha.inori.comics.ui.nav

import com.yuzuriha.inori.comics.data.Chapter
import com.yuzuriha.inori.comics.data.Comment
import com.yuzuriha.inori.comics.data.DownloadChapter
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

/**
 * Type-safe destinations rendered by miuix-nav's NavDisplay (mirrors the official
 * Miuix sample's `Route : NavKey` hierarchy). Every route is a value class/object
 * so the back stack can be saved and restored across configuration changes and
 * process death via `rememberNavBackStack`.
 */
@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Login : AppRoute

    @Serializable
    data object Register : AppRoute

    @Serializable
    data object Main : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object About : AppRoute

    @Serializable
    data object WebDav : AppRoute

    @Serializable
    data object VisibleCategories : AppRoute

    @Serializable
    data object BlockSettings : AppRoute

    @Serializable
    data object ProxySettings : AppRoute

    @Serializable
    data object Logs : AppRoute

    /** Comic list for one category (null = 最近更新 / all). */
    @Serializable
    data class Comics(val category: String? = null) : AppRoute

    @Serializable
    data object Rank : AppRoute

    @Serializable
    data class SearchResults(
        val keyword: String,
        val sortName: String,
        val categories: List<String> = emptyList(),
    ) : AppRoute

    /**
     * One comic detail page. [instanceId] keeps every pushed detail entry unique so
     * related-comic chains (detail → related detail → …) can be stacked and popped
     * one level at a time like the sample's navigation stack.
     */
    @Serializable
    data class Detail(
        val comicId: String,
        val instanceId: Long,
    ) : AppRoute

    @Serializable
    data class Reader(
        val comicId: String,
        val comicTitle: String,
        val chapters: List<Chapter>,
        val chapterIndex: Int,
        val initialPage: Int,
    ) : AppRoute

    @Serializable
    data object History : AppRoute

    @Serializable
    data object Favorites : AppRoute

    @Serializable
    data class DownloadSelect(
        val comicId: String,
        val comicTitle: String,
        val coverUrl: String,
        val chapters: List<DownloadChapter>,
    ) : AppRoute

    @Serializable
    data object Downloads : AppRoute

    @Serializable
    data object LocalFavorites : AppRoute

    @Serializable
    data class SubComments(val parent: Comment) : AppRoute

    @Serializable
    data object Random : AppRoute

    @Serializable
    data object BoardComments : AppRoute

    @Serializable
    data object Notifications : AppRoute

    @Serializable
    data object PersonalComments : AppRoute

    @Serializable
    data object ProfileEditor : AppRoute
}
