package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class DetailTestEnvelope<T>(val data: T? = null)

class DetailProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesComicDetailsWithDefaults() {
        val raw = """
            {"data":{"comic":{
              "_id":"comic-9","title":"详情标题","author":"作者甲","description":"简介",
              "thumb":{"fileServer":"https://storage.picacomic.com","path":"cover.jpg"},
              "categories":["恋爱","校园"],"tags":["纯爱"],"chineseTeam":"汉化组",
              "pagesCount":120,"epsCount":3,"finished":true,
              "totalLikes":500,"totalViews":9000,"likesCount":20,"commentsCount":4,
              "allowDownload":true,"allowComment":true,"isFavourite":true,"isLiked":false,
              "updated_at":"2026-01-02","created_at":"2025-12-01",
              "_creator":{"name":"irrelevant"},"unknownField":123
            }}}
        """.trimIndent()
        val comic = json.decodeFromString<DetailTestEnvelope<ComicDetailEnvelopeData>>(raw)
            .data?.comic
        assertEquals("comic-9", comic?.id)
        assertEquals("详情标题", comic?.title)
        assertEquals("作者甲", comic?.author)
        assertEquals(listOf("恋爱", "校园"), comic?.categories)
        assertEquals(listOf("纯爱"), comic?.tags)
        assertEquals(3, comic?.epsCount)
        assertEquals(true, comic?.finished)
        assertEquals(true, comic?.isFavourite)
        assertEquals(4, comic?.commentsCount)
        assertEquals("2026-01-02", comic?.updatedAt)
        assertEquals(
            "https://storage.picacomic.com/static/cover.jpg",
            comic?.thumb?.url(ApiHost.picacomic),
        )
    }

    @Test
    fun parsesChaptersAndComments() {
        val chaptersRaw = """
            {"data":{"eps":{"docs":[
              {"_id":"ep-1","title":"第1话","order":1,"updated_at":"2026-01-01","id":"ep1-id"},
              {"_id":"ep-2","title":"第2话","order":2,"updated_at":"2026-01-02","id":"ep2-id"}
            ],"total":2,"limit":40,"pages":1,"page":1}}}
        """.trimIndent()
        val chapters = json.decodeFromString<DetailTestEnvelope<ChaptersEnvelopeData>>(chaptersRaw)
            .data?.eps
        assertEquals(1, chapters?.pages)
        assertEquals(2, chapters?.docs?.size)
        assertEquals("ep-1", chapters?.docs?.first()?.uid)
        assertEquals(2, chapters?.docs?.last()?.order)

        val commentsRaw = """
            {"data":{"comments":{"docs":[
              {"_id":"c-1","content":"很好","_user":{"_id":"u1","name":"读者甲",
               "avatar":{"fileServer":"https://storage.picacomic.com","path":"u.jpg"},"level":3},
               "isTop":true,"hide":false,"created_at":"2026-01-03","_comic":"comic-9",
               "likesCount":"7","commentsCount":0,"extra":"ignored"}
            ],"total":1,"limit":20,"pages":1,"page":"1"}}}
        """.trimIndent()
        val comments = json.decodeFromString<DetailTestEnvelope<CommentsEnvelopeData>>(commentsRaw)
            .data?.comments
        assertEquals(1, comments?.pages)
        assertEquals(1, comments?.total)
        val comment = comments?.docs?.single()
        assertEquals("很好", comment?.content)
        assertEquals("读者甲", comment?.user?.name)
        assertTrue(comment?.isTop == true)
        assertEquals(
            "https://storage.picacomic.com/static/u.jpg",
            comment?.user?.avatar?.url(ApiHost.picacomic),
        )
    }
}
