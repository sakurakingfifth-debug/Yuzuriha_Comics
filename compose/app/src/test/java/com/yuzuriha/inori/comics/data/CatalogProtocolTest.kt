package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@Serializable
private data class TestEnvelope<T>(val data: T? = null)

class CatalogProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parseCategoriesWithThumbs() {
        val raw = """
            {"data":{"categories":[
              {"_id":"c1","title":"純愛","description":"desc","isWeb":false,
               "thumb":{"fileServer":"https://storage.picacomic.com","path":"cat.jpg","originalName":"cat"}},
              {"_id":"c2","title":"Web","isWeb":true,
               "thumb":{"fileServer":"https://storage.picacomic.com","path":"web.jpg"}}
            ]}}
        """.trimIndent()
        val data = json.decodeFromString<TestEnvelope<CategoriesData>>(raw).data
        val categories = data?.categories.orEmpty()
        assertEquals(2, categories.size)
        assertEquals("c1", categories[0].id)
        assertEquals("純愛", categories[0].title)
        assertEquals(false, categories[0].isWeb)
        assertEquals("https://storage.picacomic.com/static/cat.jpg", categories[0].thumb?.url(ApiHost.picacomic))
        assertEquals("https://storage.go2778.com/static/cat.jpg", categories[0].thumb?.url(ApiHost.go2778))
        assertEquals("https://storage.go2778.com/static/cafe.jpg", ImageDetail("https://storage.picacomic.com", "cafe.jpg").url(ApiHost.go2778))
        assertEquals(true, categories[1].isWeb)
        assertNull(categories[1].description.takeIf { it.isNotEmpty() })
    }

    @Test
    fun parseComicsEnvelopeAndQuery() {
        val raw = """
            {"data":{"comics":{"docs":[{
              "_id":"comic-1","title":"标题","author":"作者","totalViews":12000,
              "totalLikes":null,"likesCount":9,"pagesCount":30,"epsCount":2,
              "finished":true,"categories":["恋爱"],"tags":["纯爱"],"id":"cid-1",
              "thumb":{"fileServer":"https://storage.picacomic.com","path":"a.jpg","originalName":"a"}
            }],"limit":20,"page":1,"pages":3,"total":42}}}
        """.trimIndent()
        val comics = json.decodeFromString<TestEnvelope<ComicsEnvelopeData>>(raw).data?.comics
        assertEquals(42, comics?.total)
        assertEquals(3, comics?.pages)
        val doc = comics?.docs?.single()
        assertEquals("comic-1", doc?.uid)
        assertEquals("标题", doc?.title)
        assertEquals(12000, doc?.totalViews)
        assertEquals(null, doc?.totalLikes)
        assertEquals(true, doc?.finished)
        assertEquals("cid-1", doc?.id)
        assertEquals(
            mapOf("page" to "2", "c" to "純愛", "s" to "ld"),
            ComicsPayload(page = 2, c = "純愛", s = ComicSortType.ld).toQuery(),
        )
        assertEquals(
            emptyMap<String, String>(),
            ComicsPayload().toQuery(),
        )
    }

    @Test
    fun parseRankEnvelope() {
        val raw = """
            {"data":{"comics":[
              {"_id":"r1","title":"榜单一","author":"甲","totalViews":1,"likesCount":2,
               "totalLikes":3,"pagesCount":4,"epsCount":5,"finished":false,
               "categories":[],"tags":[],
               "thumb":{"fileServer":"https://storage.picacomic.com","path":"r.jpg"}}
            ]}}
        """.trimIndent()
        val docs = json.decodeFromString<TestEnvelope<RankEnvelopeData>>(raw).data?.comics.orEmpty()
        assertEquals(1, docs.size)
        assertEquals("r1", docs[0].uid)
        assertEquals(3, docs[0].totalLikes)
        assertEquals(5, docs[0].epsCount)
    }
}
