package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class FavoriteTestEnvelope<T>(val data: T? = null)

class FavoriteProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesFavoriteComicsList() {
        val raw = """
            {"data":{"comics":{"docs":[
              {"_id":"fav-1","title":"收藏的漫画","author":"作者甲","totalViews":1500,
               "likesCount":12,"pagesCount":40,"epsCount":5,"finished":true,
               "categories":["純愛"],"tags":["标签"],
               "thumb":{"fileServer":"https://storage.picacomic.com","path":"cover.jpg","originalName":"c"}},
              {"_id":"fav-2","title":"另一部","author":"作者乙","categories":[]}
            ],"total":2,"limit":20,"page":1,"pages":1}}}
        """.trimIndent()
        val comics = json.decodeFromString<FavoriteTestEnvelope<ComicsEnvelopeData>>(raw)
            .data?.comics
        assertEquals(2, comics?.total)
        assertEquals(2, comics?.docs?.size)
        assertEquals("fav-1", comics?.docs?.first()?.uid)
        assertEquals("收藏的漫画", comics?.docs?.first()?.title)
        assertEquals(true, comics?.docs?.first()?.finished)
        assertEquals("fav-2", comics?.docs?.last()?.uid)
        assertTrue(comics?.docs?.first()?.thumb?.url(ApiHost.picacomic).orEmpty().contains("cover.jpg"))
    }

    @Test
    fun parsesFavoriteActionResponse() {
        val raw = """{"data":{"action":"favourite"}}"""
        val action = json.decodeFromString<FavoriteTestEnvelope<ActionData>>(raw).data?.action
        assertEquals("favourite", action)
    }

    @Test
    fun parsesUnfavoriteActionResponse() {
        val raw = """{"data":{"action":"unfavourite"}}"""
        val action = json.decodeFromString<FavoriteTestEnvelope<ActionData>>(raw).data?.action
        assertEquals("unfavourite", action)
    }

    @Test
    fun favoriteSortValuesMatchFlutter() {
        assertEquals("dd", ComicSortType.dd.value)
        assertEquals("da", ComicSortType.da.value)
        assertEquals("新到旧", ComicSortType.dd.title)
        assertEquals("旧到新", ComicSortType.da.title)
    }
}
