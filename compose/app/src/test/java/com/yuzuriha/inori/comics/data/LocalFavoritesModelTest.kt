package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFavoritesModelTest {
    @Test
    fun mapsLocalComicToDoc() {
        val local = LocalComic(
            cid = "c-1",
            title = "本地漫画",
            author = "作者甲",
            totalViews = 120,
            totalLikes = 9,
            pagesCount = 30,
            epsCount = 3,
            finished = true,
            categories = listOf("純愛"),
            tags = listOf("标签"),
            thumb = ImageDetail("https://storage.picacomic.com", "cover.jpg", "cover.jpg"),
            likesCount = 5,
        )
        val doc = local.toDoc()
        assertEquals("c-1", doc.uid)
        assertEquals("c-1", doc.id)
        assertEquals("本地漫画", doc.title)
        assertEquals("作者甲", doc.author)
        assertEquals(120, doc.totalViews)
        assertEquals(9, doc.totalLikes)
        assertEquals(5, doc.likesCount)
        assertEquals(30, doc.pagesCount)
        assertEquals(3, doc.epsCount)
        assertTrue(doc.finished)
        assertEquals(listOf("純愛"), doc.categories)
        assertEquals(listOf("标签"), doc.tags)
        assertEquals("cover.jpg", doc.thumb?.path)
    }

    @Test
    fun mapsMissingAuthorToEmptyString() {
        val doc = LocalComic(cid = "c-2", title = "无作者", author = null).toDoc()
        assertEquals("", doc.author)
        assertEquals(0, doc.totalViews)
        assertEquals(null, doc.thumb)
    }
}
