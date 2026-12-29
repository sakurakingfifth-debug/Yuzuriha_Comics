package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentFilterTest {
    private fun doc(
        uid: String,
        title: String,
        tags: List<String> = emptyList(),
        categories: List<String> = emptyList(),
    ) = Doc(uid = uid, title = title, tags = tags, categories = categories)

    private val docs = listOf(
        doc("1", "純愛物語", tags = listOf("戀愛", "校園"), categories = listOf("純愛", "短篇")),
        doc("2", "魔法少女", tags = listOf("魔法"), categories = listOf("全彩", "長篇")),
        doc("3", "無標籤作品"),
    )

    @Test
    fun defaultBlocksKeepEveryComic() {
        val blocks = ContentBlocks()
        assertTrue(blocks.matches(docs[0]))
        assertEquals(docs, blocks.filter(docs))
    }

    @Test
    fun blockedTagHidesComicWithThatTag() {
        val blocks = ContentBlocks(blockedTags = setOf("魔法"))
        assertEquals(listOf("1", "3"), blocks.filter(docs).map { it.uid })
    }

    @Test
    fun blacklistCategoryHidesComicWithThatCategory() {
        val blocks = ContentBlocks(blacklist = setOf("純愛", "全彩"))
        assertEquals(listOf("3"), blocks.filter(docs).map { it.uid })
        assertFalse(blocks.matches(docs[0]))
        assertTrue(blocks.matches(docs[2]))
    }

    @Test
    fun blockedWordHidesComicWhoseTitleContainsSubstring() {
        val blocks = ContentBlocks(blockedWords = listOf("少女"))
        assertEquals(listOf("1", "3"), blocks.filter(docs).map { it.uid })
        assertFalse(blocks.matches(docs[1]))
    }

    @Test
    fun blankBlockedWordsDoNotHideAnything() {
        val blocks = ContentBlocks(blockedWords = listOf("", "  "))
        assertEquals(docs, blocks.filter(docs))
    }

    @Test
    fun filterPreservesOrderAndCombinesRules() {
        val blocks = ContentBlocks(
            blacklist = setOf("短篇"),
            blockedTags = setOf("魔法"),
            blockedWords = listOf("物語"),
        )
        assertEquals(listOf("3"), blocks.filter(docs).map { it.uid })
    }

    @Test
    fun listsAllFortyFourVisibilityOptionsInFlutterOrder() {
        assertEquals(8, ComicCategories.SPECIAL_MENUS.size)
        assertEquals(36, ComicCategories.ALL.size)
        assertEquals(44, ComicCategories.VISIBLE_OPTIONS.size)
        assertEquals(44, ComicCategories.VISIBLE_OPTIONS.toSet().size)
        assertEquals(
            listOf(
                "排行榜",
                "留言板",
                "最近更新",
                "随机本子",
                "大家都在看",
                "大濕推薦",
                "那年今天",
                "官方都在看",
            ),
            ComicCategories.SPECIAL_MENUS,
        )
        assertEquals(ComicCategories.SPECIAL_MENUS + ComicCategories.ALL, ComicCategories.VISIBLE_OPTIONS)
    }

    @Test
    fun emptyVisibleCategoriesShowEverything() {
        assertEquals(ComicCategories.ALL, ComicCategories.visibleComicCategories(emptyList()))
        assertTrue(ComicCategories.isMenuVisible("排行榜", emptyList()))
        assertTrue(ComicCategories.isMenuVisible("随机本子", emptyList()))
    }

    @Test
    fun visibleCategoriesFilterCategoriesInServerOrder() {
        val selected = listOf("純愛", "全彩", "排行榜")
        val visible = ComicCategories.visibleComicCategories(selected)
        assertEquals(listOf("全彩", "純愛"), visible)
        assertTrue(ComicCategories.isMenuVisible("排行榜", selected))
        assertFalse(ComicCategories.isMenuVisible("留言板", selected))
        assertFalse(ComicCategories.isMenuVisible("最近更新", selected))
    }

    @Test
    fun visibilitySelectionOnlyMayHideEveryCategory() {
        val menusOnly = ComicCategories.SPECIAL_MENUS
        assertEquals(emptyList<String>(), ComicCategories.visibleComicCategories(menusOnly))
        assertTrue(ComicCategories.isMenuVisible("留言板", menusOnly))
        assertFalse(ComicCategories.isMenuVisible("排行榜", listOf("留言板")))
    }

    @Test
    fun flutterStringListCodecRoundTripsBlacklistAndVisibility() {
        val values = listOf("純愛", "全彩", "排行榜")
        val encoded = FlutterStringListCodec.encode(values)
        assertTrue(encoded.startsWith(FlutterStringListCodec.PREFIX))
        assertEquals(values, FlutterStringListCodec.decode(encoded))
        assertEquals(emptyList<String>(), FlutterStringListCodec.decode(FlutterStringListCodec.encode(emptyList())))
        assertEquals(emptyList<String>(), FlutterStringListCodec.decode(null))
        assertEquals(emptyList<String>(), FlutterStringListCodec.decode(" corrupted "))
    }

    @Test
    fun preferencesCarryBlockAndVisibilityDefaults() {
        val prefs = AppPreferences(
            blacklist = listOf("全彩"),
            visibleCategories = listOf("排行榜", "純愛"),
        )
        assertEquals(setOf("全彩"), prefs.blacklist.toSet())
        assertEquals(listOf("排行榜", "純愛"), prefs.visibleCategories)
        assertEquals(emptyList<String>(), AppPreferences().blacklist)
        assertEquals(emptyList<String>(), AppPreferences().visibleCategories)
    }
}
