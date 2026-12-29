package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlin.math.round

enum class ThemeModeOption(val title: String) {
    System("System"),
    Light("Light"),
    Dark("Dark");

    companion object {
        fun fromTitle(value: String?): ThemeModeOption =
            entries.firstOrNull { it.title == value } ?: System
    }
}

enum class ThemeColorOption(val title: String) {
    System("System"),
    Red("Red"),
    Pink("Pink"),
    Green("Green"),
    Blue("Blue"),
    Yellow("Yellow"),
    Orange("Orange"),
    Purple("Purple");

    companion object {
        fun fromTitle(value: String?): ThemeColorOption =
            entries.firstOrNull { it.title == value } ?: System
    }
}

enum class ImageQuality(val title: String) {
    low("低"),
    medium("中"),
    high("高"),
    original("原画");

    companion object {
        fun fromName(value: String?): ImageQuality =
            entries.firstOrNull { it.name == value } ?: original
    }
}

enum class ComicBlockMode(val title: String) {
    detailed("详细"),
    simple("简洁");

    companion object {
        fun fromTitle(value: String?): ComicBlockMode =
            entries.firstOrNull { it.title == value } ?: detailed
    }
}

fun normalizeComicBlockScale(value: Float): Float =
    (round(value * 10f) / 10f).coerceIn(0.5f, 2.0f)

/** Page transition style, mirroring the official sample's `navTransitionStyle` 0/1 switch. */
enum class NavTransitionStyle(val key: String, val title: String) {
    Miuix("miuix", "滑动"),
    Aosp("aosp", "卡片");

    companion object {
        fun fromKey(value: String?): NavTransitionStyle =
            entries.firstOrNull { it.key == value } ?: Miuix
    }
}

enum class ApiHost(
    val host: String,
    val imageHost: String,
    val title: String,
    val proxyImage: Boolean,
) {
    picacomic("https://picaapi.picacomic.com/", "picacomic.com", "官方直连", false),
    part26art("https://picaapi.part26.art/", "part26.art", "分流2", true),
    part26click("https://picaapi.part26.click/", "part26.click", "分流3", true),
    part26help("https://picaapi.part26.help/", "part26.help", "分流4", true),
    part26sbs("https://picaapi.part26.sbs/", "part26.sbs", "分流5", true),
    part26top("https://picaapi.part26.top/", "part26.top", "分流6", true),
    go2778("https://picaapi.go2778.com/", "go2778.com", "分流1（备选）", true);

    companion object {
        fun fromName(value: String?): ApiHost =
            entries.firstOrNull { it.name == value } ?: go2778
    }
}

data class AppPreferences(
    val email: String = "",
    val password: String = "",
    val token: String = "",
    val themeMode: String = "System",
    val primaryColor: String = "System",
    val imageQuality: String = "original",
    val api: String = "go2778",
    val checkUpdate: Boolean = true,
    val searchHistory: List<String> = emptyList(),
    val readMode: String = "vertical",
    val readProgress: Map<String, ReadProgress> = emptyMap(),
    val webdavUrl: String = "",
    val webdavUser: String = "",
    val webdavPassword: String = "",
    val comicBlockMode: String = "详细",
    val navTransitionStyle: String = "miuix",
    val scale: Float = 1.0f,
    val blacklist: List<String> = emptyList(),
    val visibleCategories: List<String> = emptyList(),
    val proxyMode: String = "direct",
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val needAuth: Boolean = false,
    val pagination: Boolean = true,
    val showPageNumbers: Boolean = true,
    val dimPagesInDarkMode: Boolean = true,
    val verticalListWidthRatio: Float = 1.0f,
    val enableVolume: Boolean = true,
    val preloadImageCount: Int = 4,
    val slipFactor: Float = 0.5f,
    val enableGesture: Boolean = true,
    val verticalCenterFraction: Float = 0.3f,
    val horizontalCenterFraction: Float = 0.4f,
    val enablePageAnimation: Boolean = true,
    val menuLocked: Boolean = false,
    val downloadTaskSortOrder: String = "oldestFirst",
    val androidDownloadTreeUri: String = "",
    val androidDownloadTreeName: String = "",
    val pendingStorageMigration: String = "",
    val nextChapterButtonPosition: List<String> = emptyList(),
) {
    val isLoggedIn: Boolean get() = token.isNotEmpty()
    val apiHost: ApiHost get() = ApiHost.fromName(api)
    val imageQualityOption: ImageQuality get() = ImageQuality.fromName(imageQuality)
    val comicBlockModeOption: ComicBlockMode get() = ComicBlockMode.fromTitle(comicBlockMode)
    val navTransitionStyleOption: NavTransitionStyle get() = NavTransitionStyle.fromKey(navTransitionStyle)
    val nextChapterButtonPositionValue: ReaderFractionalPosition
        get() = ReaderFractionalPosition.fromStrings(nextChapterButtonPosition)
    val readerSettings: ReaderSettings
        get() = ReaderSettings(
            showPageNumbers = showPageNumbers,
            dimPagesInDarkMode = dimPagesInDarkMode,
            verticalListWidthRatio = verticalListWidthRatio,
            enableVolume = enableVolume,
            preloadImageCount = preloadImageCount,
            slipFactor = slipFactor,
            enableGesture = enableGesture,
            verticalCenterFraction = verticalCenterFraction,
            horizontalCenterFraction = horizontalCenterFraction,
            enablePageAnimation = enablePageAnimation,
            menuLocked = menuLocked,
        )
}

@Serializable
data class ReadProgress(
    val title: String = "",
    val chapterOrder: Int = 0,
    val page: Int = 0,
    val updatedAt: Long = 0L,
    val thumb: ImageDetail? = null,
)

enum class ReadMode(val title: String) {
    vertical("连续从上到下"),
    leftToRight("单页从左到右"),
    rightToLeft("单页从右到左"),
    doubleLeftToRight("双页从左到右"),
    doubleRightToLeft("双页从右到左");

    val isVertical: Boolean get() = this == vertical
    val isDoublePage: Boolean
        get() = this == doubleLeftToRight || this == doubleRightToLeft
    val isReverse: Boolean
        get() = this == rightToLeft || this == doubleRightToLeft

    companion object {
        fun fromName(value: String?): ReadMode =
            entries.firstOrNull { it.name == value } ?: vertical
    }
}
