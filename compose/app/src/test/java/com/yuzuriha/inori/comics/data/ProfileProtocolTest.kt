package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class ProfileTestEnvelope<T>(val data: T? = null)

class ProfileProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesUserProfile() {
        val raw = """
            {"data":{"user":{
              "_id":"u-1","name":"读者甲","email":"reader@example.com","slogan":"读万卷书",
              "title":"萌新","verified":true,"exp":120,"level":4,
              "avatar":{"fileServer":"https://storage.picacomic.com","path":"avatar.jpg","originalName":"a"},
              "isPunched":false,"character":"c","comicsUploaded":2,"birthday":"2000-01-01","gender":"m",
              "characters":["a"],"created_at":"2025-01-01","extra":"ignored"
            }}}
        """.trimIndent()
        val user = json.decodeFromString<ProfileTestEnvelope<UserProfileEnvelopeData>>(raw)
            .data?.user
        assertEquals("u-1", user?.id)
        assertEquals("读者甲", user?.name)
        assertEquals("reader@example.com", user?.email)
        assertEquals("萌新", user?.title)
        assertEquals(4, user?.level)
        assertTrue(user?.verified == true)
        assertEquals(listOf("a"), user?.characters)
        assertEquals(
            "https://storage.picacomic.com/static/avatar.jpg",
            user?.avatar?.url(ApiHost.picacomic),
        )
    }

    @Test
    fun parsesMinimalProfileWithDefaults() {
        val raw = """{"data":{"user":{"_id":"u-2","name":"最小资料"}}}"""
        val user = json.decodeFromString<ProfileTestEnvelope<UserProfileEnvelopeData>>(raw)
            .data?.user
        assertEquals("最小资料", user?.name)
        assertEquals("", user?.slogan)
        assertEquals(0, user?.level)
        assertEquals(null, user?.avatar)
    }
}
