package com.yuzuriha.inori.comics.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@Serializable
private data class ReaderTestEnvelope<T>(val data: T? = null)

class ReaderProtocolTest {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesChapterImagesAndBuildsUrls() {
        val raw = """
            {"data":{"pages":{"docs":[
              {"_id":"img-1","id":"id-1","media":{
                "fileServer":"https://storage.picacomic.com","path":"p1.jpg","originalName":"p1.jpg"
              }},
              {"_id":"img-2","id":"id-2","media":{
                "fileServer":"https://storage.picacomic.com","path":"p2.jpg","originalName":"p2.jpg"
              }}
            ],"total":2,"limit":20,"pages":1,"page":1}}}
        """.trimIndent()
        val data = json.decodeFromString<ReaderTestEnvelope<ChapterImagesEnvelopeData>>(raw)
            .data?.pages
        assertEquals(1, data?.pages)
        assertEquals(2, data?.docs?.size)
        assertEquals("img-1", data?.docs?.first()?.uid)
        assertEquals(
            "https://storage.picacomic.com/static/p1.jpg",
            data?.docs?.first()?.media?.url(ApiHost.picacomic),
        )
        assertEquals(
            "https://storage.go2778.com/static/p2.jpg",
            data?.docs?.last()?.media?.url(ApiHost.go2778),
        )
    }

    @Test
    fun readModeNamesStayCompatibleWithFlutter() {
        val expected = mapOf(
            "vertical" to ReadMode.vertical,
            "leftToRight" to ReadMode.leftToRight,
            "rightToLeft" to ReadMode.rightToLeft,
            "doubleLeftToRight" to ReadMode.doubleLeftToRight,
            "doubleRightToLeft" to ReadMode.doubleRightToLeft,
            "unknown" to ReadMode.vertical,
        )
        expected.forEach { (name, mode) ->
            assertEquals(mode, ReadMode.fromName(name))
        }
        assertTrue(ReadMode.vertical.isVertical)
        assertTrue(ReadMode.doubleRightToLeft.isDoublePage)
        assertTrue(ReadMode.doubleRightToLeft.isReverse)
        assertTrue(ReadMode.rightToLeft.isReverse)
    }

    @Test
    fun readProgressSerializesAsMap() {
        val progress = mapOf(
            "comic-1" to ReadProgress(title = "标题", chapterOrder = 3, page = 5, updatedAt = 100L),
        )
        val raw = json.encodeToString(progress)
        val decoded = json.decodeFromString<Map<String, ReadProgress>>(raw)
        assertEquals(progress, decoded)
    }
}
