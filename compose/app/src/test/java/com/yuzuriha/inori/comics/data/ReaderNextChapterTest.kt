package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderNextChapterTest {
    @Test
    fun parsesAndClampsFractionalPositionStrings() {
        assertEquals(
            ReaderFractionalPosition.Default,
            ReaderFractionalPosition.fromStrings(emptyList()),
        )
        assertEquals(
            ReaderFractionalPosition.Default,
            ReaderFractionalPosition.fromStrings(listOf("0.5")),
        )
        assertEquals(
            ReaderFractionalPosition.Default,
            ReaderFractionalPosition.fromStrings(listOf("bad", "0.5")),
        )
        assertEquals(
            ReaderFractionalPosition.Default,
            ReaderFractionalPosition.fromStrings(listOf("NaN", "0.5")),
        )
        assertEquals(
            ReaderFractionalPosition(0.25f, 0.75f),
            ReaderFractionalPosition.fromStrings(listOf("0.25", "0.75")),
        )
        assertEquals(
            ReaderFractionalPosition(0f, 1f),
            ReaderFractionalPosition.fromStrings(listOf("-2", "3")),
        )
        val strings = ReaderFractionalPosition.toStrings(ReaderFractionalPosition(0.4f, 0.6f))
        assertEquals(listOf("0.4", "0.6"), strings)
        assertEquals(
            listOf("0.4", "0.6"),
            FlutterStringListCodec.decode(FlutterStringListCodec.encode(strings)),
        )
    }

    @Test
    fun showsButtonOnlyOnLastTwoPagesOfNonFinalChapter() {
        assertTrue(ReaderNextChapter.shouldShow(false, false, 4, 2))
        assertTrue(ReaderNextChapter.shouldShow(false, false, 4, 3))
        assertFalse(ReaderNextChapter.shouldShow(false, false, 4, 1))
        assertFalse(ReaderNextChapter.shouldShow(false, false, 4, 0))
        assertTrue(ReaderNextChapter.shouldShow(false, false, 2, 0))
        assertTrue(ReaderNextChapter.shouldShow(false, false, 1, 0))
        assertFalse(ReaderNextChapter.shouldShow(true, false, 4, 3))
        assertFalse(ReaderNextChapter.shouldShow(false, true, 4, 3))
        assertFalse(ReaderNextChapter.shouldShow(false, false, 0, 0))
    }

    @Test
    fun movesWithinAvailableTravelAndClampsToBounds() {
        val start = ReaderFractionalPosition.Default
        val moved = ReaderNextChapter.movedPosition(start, -50f, -200f, 400f, 800f)
        assertEquals(0.875f, moved.x, 0.0001f)
        assertEquals(0.75f, moved.y, 0.0001f)
        val clamped = ReaderNextChapter.movedPosition(start, 1000f, -5000f, 400f, 800f)
        assertEquals(1f, clamped.x, 0.0001f)
        assertEquals(0f, clamped.y, 0.0001f)
        val zeroArea = ReaderNextChapter.movedPosition(start, -10f, -10f, 0f, 0f)
        assertEquals(start, zeroArea)
    }

    @Test
    fun snapsToHomeWithinSnapRadius() {
        val near = ReaderFractionalPosition(0.98f, 0.99f)
        assertEquals(
            ReaderFractionalPosition.Default,
            ReaderNextChapter.snapToHome(near, 400f, 800f, 24f),
        )
        val far = ReaderFractionalPosition(0.9f, 0.9f)
        assertEquals(
            far,
            ReaderNextChapter.snapToHome(far, 400f, 800f, 24f),
        )
        val boundary = ReaderNextChapter.snapToHome(
            ReaderFractionalPosition(0.94f, 1f),
            400f,
            800f,
            24f,
        )
        assertEquals(ReaderFractionalPosition.Default, boundary)
        val justOutside = ReaderNextChapter.snapToHome(
            ReaderFractionalPosition(0.93f, 1f),
            400f,
            800f,
            24f,
        )
        assertFalse(justOutside == ReaderFractionalPosition.Default)
    }
}
