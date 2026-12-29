package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderSettingsTest {
    @Test
    fun defaultReaderSettingsMatchFlutter() {
        val settings = AppPreferences().readerSettings
        assertTrue(settings.showPageNumbers)
        assertTrue(settings.dimPagesInDarkMode)
        assertEquals(1.0f, settings.verticalListWidthRatio)
        assertTrue(settings.enableVolume)
        assertEquals(4, settings.preloadImageCount)
    }

    @Test
    fun normalizesReaderWidthToTenthsWithinRange() {
        assertEquals(0.2f, normalizeReaderWidth(0.05f))
        assertEquals(0.2f, normalizeReaderWidth(0.2f))
        assertEquals(0.5f, normalizeReaderWidth(0.46f))
        assertEquals(0.3f, normalizeReaderWidth(0.26f))
        assertEquals(1.0f, normalizeReaderWidth(1.0f))
        assertEquals(1.0f, normalizeReaderWidth(1.4f))
    }

    @Test
    fun normalizesPreloadCountWithinRange() {
        assertEquals(2, normalizePreloadCount(0))
        assertEquals(2, normalizePreloadCount(2))
        assertEquals(4, normalizePreloadCount(4))
        assertEquals(8, normalizePreloadCount(8))
        assertEquals(8, normalizePreloadCount(20))
    }

    @Test
    fun preloadTargetsForwardWindow() {
        assertEquals(listOf(1, 2, 3, 4), ReaderPreload.targets(0, true, 4, 10))
        assertEquals(listOf(6, 7, 8, 9), ReaderPreload.targets(5, true, 4, 10))
        assertEquals(listOf(8, 9), ReaderPreload.targets(7, true, 4, 10))
        assertEquals(emptyList<Int>(), ReaderPreload.targets(9, true, 4, 10))
    }

    @Test
    fun preloadTargetsBackwardWindow() {
        assertEquals(listOf(4, 3, 2, 1), ReaderPreload.targets(5, false, 4, 10))
        assertEquals(listOf(1, 0), ReaderPreload.targets(2, false, 4, 10))
        assertEquals(emptyList<Int>(), ReaderPreload.targets(0, false, 4, 10))
    }

    @Test
    fun preloadHandlesEmptyAndOutOfRangeAnchors() {
        assertTrue(ReaderPreload.targets(0, true, 0, 10).isEmpty())
        assertTrue(ReaderPreload.targets(0, true, 4, 0).isEmpty())
        assertEquals(listOf(1, 0), ReaderPreload.targets(99, false, 2, 3))
        assertEquals(listOf(1, 2), ReaderPreload.targets(-5, true, 2, 3))
    }

    @Test
    fun volumeKeyDispatchRoutesToRegisteredHandlerAndClears() {
        assertFalse(ReaderVolumeKeys.dispatch(true))
        var received: Boolean? = null
        val handler: (Boolean) -> Boolean = { up ->
            received = up
            true
        }
        ReaderVolumeKeys.handler = handler
        try {
            assertTrue(ReaderVolumeKeys.dispatch(true))
            assertEquals(true, received)
            assertTrue(ReaderVolumeKeys.dispatch(false))
            assertEquals(false, received)
        } finally {
            ReaderVolumeKeys.handler = null
        }
        assertFalse(ReaderVolumeKeys.dispatch(true))
    }
}
