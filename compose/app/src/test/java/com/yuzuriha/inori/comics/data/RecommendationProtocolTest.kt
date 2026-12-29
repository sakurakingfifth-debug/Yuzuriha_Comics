package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

@Serializable
private data class RecommendationTestEnvelope<T>(val data: T? = null)

class RecommendationProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesOfficialRecommendations() {
        val raw = """
            {"data":{"comics":[
              {"_id":"r-1","title":"推荐一","thumb":{"fileServer":"https://storage.picacomic.com","path":"r1.jpg","originalName":"r1"}},
              {"_id":"r-2","title":"推荐二","extra":"ignored"}
            ]}}
        """.trimIndent()
        val data = json.decodeFromString<RecommendationTestEnvelope<RecommendComicsData>>(raw).data
        assertEquals(listOf("r-1", "r-2"), data?.comics?.map { it.id })
        assertEquals("推荐一", data?.comics?.first()?.title)
        assertEquals(
            "https://storage.picacomic.com/static/r1.jpg",
            data?.comics?.first()?.thumb?.url(ApiHost.picacomic),
        )
    }

    @Test
    fun officialRecommendationsDefaultToEmpty() {
        val data = json.decodeFromString<RecommendationTestEnvelope<RecommendComicsData>>(
            """{"data":{}}""",
        ).data
        assertEquals(emptyList<Comic>(), data?.comics)
    }

    @Test
    fun parsesExtraRecommendationIdsAsStringsAndNumbers() {
        val raw = """{"code":200,"recommendations":["a1",2,"b3",null,""],"count":5}"""
        assertEquals(listOf("a1", "2", "b3"), RecommendationUtils.parseExtraRecommendIds(raw))
        assertEquals(
            emptyList<String>(),
            RecommendationUtils.parseExtraRecommendIds("""{"code":200}"""),
        )
        assertEquals(
            emptyList<String>(),
            RecommendationUtils.parseExtraRecommendIds("""{"code":200,"recommendations":[]}"""),
        )
    }

    @Test
    fun buildsExtraRecommendationUrl() {
        assertEquals(
            "https://macapi1.com/picacomic/rec/abc123?limit=10",
            RecommendationUtils.extraRecommendUrl("abc123"),
        )
        assertEquals(
            "https://macapi1.com/picacomic/rec/abc123?limit=5",
            RecommendationUtils.extraRecommendUrl("abc123", limit = 5),
        )
    }
}
