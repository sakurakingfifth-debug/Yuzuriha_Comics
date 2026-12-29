package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderZoomTest {
    @Test
    fun clampsOffsetsToViewportBoundsAndResetsNearIdentity() {
        assertEquals(
            ReaderZoomValue(),
            ReaderZoomMath.clamp(ReaderZoomValue(1f, -50f, -20f), 400f, 800f),
        )
        assertEquals(
            ReaderZoomValue(),
            ReaderZoomMath.clamp(ReaderZoomValue(1.001f, -10f, 0f), 400f, 800f),
        )
        val clamped = ReaderZoomMath.clamp(ReaderZoomValue(2f, -900f, 30f), 400f, 800f)
        assertEquals(2f, clamped.scale, 0.0001f)
        assertEquals(-400f, clamped.offsetX, 0.0001f)
        assertEquals(0f, clamped.offsetY, 0.0001f)
        val zeroViewport = ReaderZoomValue(2f, -100f, -100f)
        assertEquals(zeroViewport, ReaderZoomMath.clamp(zeroViewport, 0f, 0f))
    }

    @Test
    fun pinchZoomsAroundCentroidAndRespectsMaxScale() {
        val start = ReaderZoomValue()
        val zoomed = ReaderZoomMath.transformFromStart(
            start = start,
            startCentroidX = 200f,
            startCentroidY = 400f,
            centroidX = 200f,
            centroidY = 400f,
            zoomChange = 2f,
            maxScale = ReaderZoomMath.VERTICAL_MAX_SCALE,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(2f, zoomed.scale, 0.0001f)
        assertEquals(-200f, zoomed.offsetX, 0.0001f)
        assertEquals(-400f, zoomed.offsetY, 0.0001f)
        val capped = ReaderZoomMath.transformFromStart(
            start = start,
            startCentroidX = 200f,
            startCentroidY = 400f,
            centroidX = 200f,
            centroidY = 400f,
            zoomChange = 20f,
            maxScale = ReaderZoomMath.HORIZONTAL_DOUBLE_MAX_SCALE,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(10f, capped.scale, 0.0001f)
        val out = ReaderZoomMath.transformFromStart(
            start = zoomed,
            startCentroidX = 200f,
            startCentroidY = 400f,
            centroidX = 200f,
            centroidY = 400f,
            zoomChange = 0.25f,
            maxScale = ReaderZoomMath.VERTICAL_MAX_SCALE,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(ReaderZoomValue(), out)
    }

    @Test
    fun pinchPansWithMovedCentroid() {
        val start = ReaderZoomValue(2f, -100f, -200f)
        val moved = ReaderZoomMath.transformFromStart(
            start = start,
            startCentroidX = 200f,
            startCentroidY = 300f,
            centroidX = 240f,
            centroidY = 330f,
            zoomChange = 1f,
            maxScale = 4f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(2f, moved.scale, 0.0001f)
        assertEquals(-60f, moved.offsetX, 0.0001f)
        assertEquals(-170f, moved.offsetY, 0.0001f)
    }

    @Test
    fun pansOnlyWithinClampedRangeAndIgnoresPanAtScaleOne() {
        val zoomed = ReaderZoomValue(2f, -100f, -200f)
        val panned = ReaderZoomMath.pan(zoomed, 50f, -30f, 400f, 800f)
        assertEquals(-50f, panned.offsetX, 0.0001f)
        assertEquals(-230f, panned.offsetY, 0.0001f)
        val clamped = ReaderZoomMath.pan(zoomed, 500f, -5000f, 400f, 800f)
        assertEquals(0f, clamped.offsetX, 0.0001f)
        assertEquals(-800f, clamped.offsetY, 0.0001f)
        assertEquals(
            ReaderZoomValue(),
            ReaderZoomMath.pan(ReaderZoomValue(), 30f, 40f, 400f, 800f),
        )
    }

    @Test
    fun doubleTapZoomsTowardTapPositionAndTogglesBack() {
        val vertical = ReaderZoomMath.doubleTapTarget(
            current = ReaderZoomValue(),
            tapX = 100f,
            tapY = 200f,
            targetScale = ReaderZoomMath.VERTICAL_DOUBLE_TAP_SCALE,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(3f, vertical.scale, 0.0001f)
        assertEquals(-200f, vertical.offsetX, 0.0001f)
        assertEquals(-400f, vertical.offsetY, 0.0001f)
        // Content point under the tap remains under the tap: (tap - offset) / scale == tap.
        assertEquals(100f, (100f - vertical.offsetX) / vertical.scale, 0.001f)
        assertEquals(200f, (200f - vertical.offsetY) / vertical.scale, 0.001f)
        assertEquals(
            ReaderZoomValue(),
            ReaderZoomMath.doubleTapTarget(
                current = ReaderZoomValue(1.06f, -10f, -10f),
                tapX = 100f,
                tapY = 200f,
                targetScale = 3f,
                viewportWidth = 400f,
                viewportHeight = 800f,
            ),
        )
        val horizontal = ReaderZoomMath.doubleTapTarget(
            current = ReaderZoomValue(),
            tapX = 300f,
            tapY = 500f,
            targetScale = ReaderZoomMath.HORIZONTAL_DOUBLE_TAP_SCALE,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(2.5f, horizontal.scale, 0.0001f)
        assertEquals(300f * (1f - 2.5f), horizontal.offsetX, 0.0001f)
        assertEquals(500f * (1f - 2.5f), horizontal.offsetY, 0.0001f)
    }
}
