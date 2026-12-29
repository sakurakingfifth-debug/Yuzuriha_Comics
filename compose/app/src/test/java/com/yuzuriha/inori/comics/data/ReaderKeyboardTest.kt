package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderKeyboardTest {
    @Test
    fun mapsFlutterReaderKeysToDirection() {
        // DPAD_LEFT, DPAD_UP, PAGE_UP, A
        listOf(21, 19, 92, 29).forEach { keyCode ->
            assertEquals(-1, ReaderKeyBindings.directionFor(keyCode))
        }
        // DPAD_RIGHT, DPAD_DOWN, PAGE_DOWN, D
        listOf(22, 20, 93, 32).forEach { keyCode ->
            assertEquals(1, ReaderKeyBindings.directionFor(keyCode))
        }
        // VOLUME_UP, VOLUME_DOWN, BACK, ENTER, unknown
        listOf(24, 25, 4, 66, 0).forEach { keyCode ->
            assertNull(ReaderKeyBindings.directionFor(keyCode))
        }
    }

    @Test
    fun dispatchesOnlyWhenHandlerRegistered() {
        ReaderKeyboardKeys.handler = null
        assertFalse(ReaderKeyboardKeys.dispatch(22))
        ReaderKeyboardKeys.handler = { keyCode -> keyCode == 22 }
        assertTrue(ReaderKeyboardKeys.dispatch(22))
        assertFalse(ReaderKeyboardKeys.dispatch(21))
        ReaderKeyboardKeys.handler = null
    }
}
