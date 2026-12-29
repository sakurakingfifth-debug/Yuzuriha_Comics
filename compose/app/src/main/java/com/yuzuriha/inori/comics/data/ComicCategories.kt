package com.yuzuriha.inori.comics.data

/** Categories shown by the Flutter search filter (same order and spelling). */
object ComicCategories {
    val ALL: List<String> = listOf(
        "嗶咔漢化",
        "全彩",
        "長篇",
        "同人",
        "短篇",
        "圓神領域",
        "碧藍幻想",
        "CG雜圖",
        "英語 ENG",
        "生肉",
        "純愛",
        "百合花園",
        "後宮閃光",
        "扶他樂園",
        "耽美花園",
        "偽娘哲學",
        "單行本",
        "姐姐系",
        "妹妹系",
        "性轉換",
        "SM",
        "足の恋",
        "人妻",
        "NTR",
        "強暴",
        "非人類",
        "艦隊收藏",
        "Love Live",
        "SAO 刀劍神域",
        "Fate",
        "東方",
        "WEBTOON",
        "禁書目錄",
        "歐美",
        "Cosplay",
        "重口地帶",
    )

    /** Extra home shortcuts shown in the Flutter "显示的分类" page. */
    val SPECIAL_MENUS: List<String> = listOf(
        "排行榜",
        "留言板",
        "最近更新",
        "随机本子",
        "大家都在看",
        "大濕推薦",
        "那年今天",
        "官方都在看",
    )

    /** All 44 titles offered by the "显示的分类" settings page. */
    val VISIBLE_OPTIONS: List<String> = SPECIAL_MENUS + ALL

    fun isMenuVisible(menuTitle: String, visibleCategories: List<String>): Boolean =
        visibleCategories.isEmpty() || menuTitle in visibleCategories

    fun visibleComicCategories(visibleCategories: List<String>): List<String> =
        if (visibleCategories.isEmpty()) ALL else ALL.filter { it in visibleCategories }
}
