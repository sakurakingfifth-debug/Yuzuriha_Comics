package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowsingPrefsTest {
    @Test
    fun parsesComicBlockModeDisplayNames() {
        assertEquals(ComicBlockMode.simple, ComicBlockMode.fromTitle("简洁"))
        assertEquals(ComicBlockMode.detailed, ComicBlockMode.fromTitle("详细"))
        assertEquals(ComicBlockMode.detailed, ComicBlockMode.fromTitle("unknown"))
        assertEquals(ComicBlockMode.detailed, ComicBlockMode.fromTitle(null))
        assertEquals("简洁", ComicBlockMode.simple.title)
        assertEquals("详细", ComicBlockMode.detailed.title)
    }

    @Test
    fun normalizesScaleToTenthsWithinRange() {
        assertEquals(0.5f, normalizeComicBlockScale(0.1f))
        assertEquals(0.5f, normalizeComicBlockScale(0.5f))
        assertEquals(1.0f, normalizeComicBlockScale(1.0f))
        assertEquals(1.3f, normalizeComicBlockScale(1.26f))
        assertEquals(2.0f, normalizeComicBlockScale(2.0f))
        assertEquals(2.0f, normalizeComicBlockScale(5.0f))
        assertEquals(0.7f, normalizeComicBlockScale(0.74f))
    }
}
