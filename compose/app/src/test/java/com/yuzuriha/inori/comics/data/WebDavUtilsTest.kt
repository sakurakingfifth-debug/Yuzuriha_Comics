package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavUtilsTest {
    @Test
    fun buildsRemoteUrlWithEncodedSpace() {
        assertEquals(
            "http://127.0.0.1:8765/HaKa%20Comic/backup.zip",
            WebDavUtils.buildRemoteUrl(
                "http://127.0.0.1:8765/",
                listOf("HaKa Comic", "backup.zip"),
            ).toString(),
        )
    }

    @Test
    fun keepsBasePathForSubdirectoryAndNoTrailingSlash() {
        val expected = "https://dav.example.com/dav/HaKa%20Comic/backup.zip"
        assertEquals(
            expected,
            WebDavUtils.buildRemoteUrl(
                "https://dav.example.com/dav/",
                listOf("HaKa Comic", "backup.zip"),
            ).toString(),
        )
        assertEquals(
            expected,
            WebDavUtils.buildRemoteUrl(
                "https://dav.example.com/dav",
                listOf("HaKa Comic", "backup.zip"),
            ).toString(),
        )
    }

    @Test
    fun buildsDirectoryUrlWithTrailingSlash() {
        assertEquals(
            "http://host:8080/HaKa%20Comic/",
            WebDavUtils.buildRemoteUrl(
                "http://host:8080/",
                listOf("HaKa Comic"),
                directory = true,
            ).toString(),
        )
    }

    @Test
    fun rejectsInvalidBaseUrl() {
        val invalid = runCatching {
            WebDavUtils.buildRemoteUrl("not a url", listOf("x"))
        }.exceptionOrNull()
        assertTrue(invalid is WebDavException)
        val ftp = runCatching {
            WebDavUtils.buildRemoteUrl("ftp://host/", listOf("x"))
        }.exceptionOrNull()
        assertTrue(ftp is WebDavException)
    }
}
