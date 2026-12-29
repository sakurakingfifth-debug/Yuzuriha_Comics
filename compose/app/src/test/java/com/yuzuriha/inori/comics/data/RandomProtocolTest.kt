package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class RandomTestEnvelope<T>(val data: T? = null)

class RandomProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesRandomComicsList() {
        val raw = """
            {"data":{"comics":[
              {"_id":"r-1","title":"随机漫画一","author":"作者甲","totalViews":1200,
               "likesCount":5,"pagesCount":30,"epsCount":3,"finished":false,
               "categories":["純愛"],"tags":["标签"],
               "thumb":{"fileServer":"https://storage.picacomic.com","path":"r1.jpg","originalName":"r1.jpg"}},
              {"_id":"r-2","title":"随机漫画二","author":"作者乙","categories":[]}
            ]}}
        """.trimIndent()
        val comics = json.decodeFromString<RandomTestEnvelope<RandomEnvelopeData>>(raw)
            .data?.comics
        assertEquals(2, comics?.size)
        assertEquals("r-1", comics?.first()?.uid)
        assertEquals("随机漫画一", comics?.first()?.title)
        assertEquals(1200, comics?.first()?.totalViews)
        assertEquals(30, comics?.first()?.pagesCount)
        assertTrue(comics?.first()?.thumb?.url(ApiHost.picacomic).orEmpty().contains("r1.jpg"))
        assertEquals("r-2", comics?.last()?.uid)
    }

    @Test
    fun handlesEmptyOrMissingRandomList() {
        val empty = json.decodeFromString<RandomTestEnvelope<RandomEnvelopeData>>(
            """{"data":{"comics":[]}}""",
        ).data?.comics
        assertTrue(empty?.isEmpty() == true)
        val missing = json.decodeFromString<RandomTestEnvelope<RandomEnvelopeData>>(
            """{"data":{}}""",
        ).data?.comics
        assertTrue(missing?.isEmpty() == true)
    }

    @Test
    fun categoryFilterMatchesFlutterList() {
        val categories = ComicCategories.ALL
        assertEquals(36, categories.size)
        assertEquals(36, categories.toSet().size)
        assertEquals("嗶咔漢化", categories.first())
        assertEquals("重口地帶", categories.last())
        assertTrue("純愛" in categories)
        assertTrue("SAO 刀劍神域" in categories)
    }
}
