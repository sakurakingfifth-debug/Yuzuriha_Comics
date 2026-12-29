package com.yuzuriha.inori.comics.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class SearchTestEnvelope<T>(val data: T? = null)

class SearchProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesSearchResultsWithLenientExtraFields() {
        val raw = """
            {"data":{"comics":{"docs":[{
              "_id":"search-1","title":"搜索结果","author":"作者",
              "thumb":{"fileServer":"https://storage.picacomic.com","path":"s.jpg"},
              "finished":false,"totalViews":321,"categories":["分类"],"tags":["标签"],
              "likesCount":"12","totalLikes":"34","updated_at":"2026-01-01",
              "created_at":"2026-01-01","description":null,"chineseTeam":null
            }],"total":7,"limit":20,"page":1,"pages":2}}}
        """.trimIndent()
        val data = json.decodeFromString<SearchTestEnvelope<SearchEnvelopeData>>(raw).data?.comics
        assertEquals(7, data?.total)
        assertEquals(2, data?.pages)
        val doc = data?.docs?.single()?.toDoc()
        assertEquals("search-1", doc?.uid)
        assertEquals("搜索结果", doc?.title)
        assertEquals("作者", doc?.author)
        assertEquals(321, doc?.totalViews)
        assertEquals(listOf("分类"), doc?.categories)
        assertEquals(false, doc?.finished)
        assertEquals(
            "https://storage.picacomic.com/static/s.jpg",
            doc?.thumb?.url(ApiHost.picacomic),
        )
    }

    @Test
    fun flutterStringListCodecRoundTripsAndRejectsGarbage() {
        val values = listOf("纯爱", "test keyword", "a\"b")
        val encoded = FlutterStringListCodec.encode(values)
        assertTrue(encoded.startsWith(FlutterStringListCodec.PREFIX))
        assertEquals(values, FlutterStringListCodec.decode(encoded))
        assertEquals(emptyList<String>(), FlutterStringListCodec.decode(null))
        assertEquals(emptyList<String>(), FlutterStringListCodec.decode("not-json"))
        assertEquals(emptyList<String>(), FlutterStringListCodec.decode(FlutterStringListCodec.PREFIX + "{}"))
    }
}
