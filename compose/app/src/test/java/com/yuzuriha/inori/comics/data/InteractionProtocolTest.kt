package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class InteractionEnvelope<T>(val data: T? = null)

class InteractionProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesCommentInteractionFields() {
        val raw = """
            {"data":{"comments":{"docs":[
              {"_id":"c-1","content":"很好看的漫画","_user":{"_id":"u-1","name":"读者甲"},
               "created_at":"2026-12-29T01:02:03.000Z","isTop":true,"likesCount":12,
               "commentsCount":2,"totalComments":5,"isLiked":true,"hide":false,
               "extraField":"ignored"},
              {"_id":"c-2","content":"普通评论","_user":{"_id":"u-2","name":"读者乙"},
               "commentsCount":3,"likesCount":0,"isLiked":false}
            ],"total":2,"limit":20,"pages":1,"page":1}}}
        """.trimIndent()
        val comments = json.decodeFromString<InteractionEnvelope<CommentsEnvelopeData>>(raw)
            .data?.comments
        assertEquals(2, comments?.docs?.size)
        val first = comments?.docs?.first()
        assertEquals("c-1", first?.uid)
        assertEquals("读者甲", first?.user?.name)
        assertEquals(12, first?.likesCount)
        assertEquals(2, first?.commentsCount)
        assertEquals(5, first?.totalComments)
        assertEquals(5, first?.replyCount)
        assertTrue(first?.isLiked == true)
        assertTrue(first?.isTop == true)
        val second = comments?.docs?.last()
        assertEquals(3, second?.replyCount)
        assertFalse(second?.isLiked == true)
    }

    @Test
    fun parsesSubCommentsEnvelope() {
        val raw = """
            {"data":{"comments":{"docs":[
              {"_id":"sub-1","content":"同意","_user":{"_id":"u-3","name":"读者丙"},
               "created_at":"2026-12-29T02:00:00.000Z","likesCount":1,"isLiked":false},
              {"_id":"sub-2","content":"+1","_user":{"_id":"u-4","name":"读者丁"},
               "likesCount":0,"isLiked":true}
            ],"total":2,"limit":20,"pages":2,"page":"1"}}}
        """.trimIndent()
        val comments = json.decodeFromString<InteractionEnvelope<CommentsEnvelopeData>>(raw)
            .data?.comments
        assertEquals(2, comments?.docs?.size)
        assertEquals(2, comments?.pages)
        assertEquals("sub-1", comments?.docs?.first()?.uid)
        assertEquals("同意", comments?.docs?.first()?.content)
        assertEquals(1, comments?.docs?.first()?.likesCount)
        assertEquals(true, comments?.docs?.last()?.isLiked)
    }

    @Test
    fun parsesLikeActionResponses() {
        val like = json.decodeFromString<InteractionEnvelope<ActionData>>(
            """{"data":{"action":"like"}}""",
        ).data?.action
        val unlike = json.decodeFromString<InteractionEnvelope<ActionData>>(
            """{"data":{"action":"unlike"}}""",
        ).data?.action
        assertEquals("like", like)
        assertEquals("unlike", unlike)
        val empty = json.decodeFromString<InteractionEnvelope<ActionData>>(
            """{"data":{}}""",
        ).data?.action
        assertEquals("", empty)
    }
}
