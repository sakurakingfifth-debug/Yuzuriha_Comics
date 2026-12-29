package com.yuzuriha.inori.comics.data

/** Scale + translation applied around the top-left corner of the reader viewport. */
data class ReaderZoomValue(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
)

/**
 * Pure zoom math mirroring the Flutter reader:
 * - continuous vertical mode: InteractiveViewer 1.0–3.5x, double-tap toggles 3x
 *   anchored at the tap position (matrix translate(-tap*2) then scale(3));
 * - paged horizontal modes: PhotoViewGallery pinch up to covered*4 (single) or
 *   covered*10 (double page); double-tap toggles a ~2.5x approximation of
 *   PhotoView's contained → covering → originalSize cycle.
 */
object ReaderZoomMath {
    const val VERTICAL_MAX_SCALE = 3.5f
    const val HORIZONTAL_SINGLE_MAX_SCALE = 4f
    const val HORIZONTAL_DOUBLE_MAX_SCALE = 10f
    const val VERTICAL_DOUBLE_TAP_SCALE = 3f
    const val HORIZONTAL_DOUBLE_TAP_SCALE = 2.5f
    const val ZOOMED_THRESHOLD = 1.05f
    const val ZOOMED_EPSILON = 1.001f

    fun clamp(
        value: ReaderZoomValue,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ReaderZoomValue {
        if (value.scale <= ZOOMED_EPSILON) return ReaderZoomValue()
        val width = viewportWidth.coerceAtLeast(0f)
        val height = viewportHeight.coerceAtLeast(0f)
        if (width <= 0f || height <= 0f) return value
        val minX = width - width * value.scale
        val minY = height - height * value.scale
        return value.copy(
            offsetX = value.offsetX.coerceIn(minX, 0f),
            offsetY = value.offsetY.coerceIn(minY, 0f),
        )
    }

    /**
     * Applies pinch/pan relative to the gesture start state: the content point
     * under [startCentroidX]/[startCentroidY] stays under the moved centroid
     * while the scale changes by [zoomChange].
     */
    fun transformFromStart(
        start: ReaderZoomValue,
        startCentroidX: Float,
        startCentroidY: Float,
        centroidX: Float,
        centroidY: Float,
        zoomChange: Float,
        maxScale: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ReaderZoomValue {
        val newScale = (start.scale * zoomChange).coerceIn(1f, maxScale)
        val ratio = newScale / start.scale
        val offsetX = centroidX - (startCentroidX - start.offsetX) * ratio
        val offsetY = centroidY - (startCentroidY - start.offsetY) * ratio
        return clamp(
            ReaderZoomValue(scale = newScale, offsetX = offsetX, offsetY = offsetY),
            viewportWidth,
            viewportHeight,
        )
    }

    fun pan(
        value: ReaderZoomValue,
        dx: Float,
        dy: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ReaderZoomValue = clamp(
        value.copy(offsetX = value.offsetX + dx, offsetY = value.offsetY + dy),
        viewportWidth,
        viewportHeight,
    )

    fun doubleTapTarget(
        current: ReaderZoomValue,
        tapX: Float,
        tapY: Float,
        targetScale: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): ReaderZoomValue {
        if (current.scale > ZOOMED_THRESHOLD) return ReaderZoomValue()
        val scale = targetScale.coerceAtLeast(1f)
        val offsetX = tapX * (1f - scale)
        val offsetY = tapY * (1f - scale)
        return clamp(
            ReaderZoomValue(scale = scale, offsetX = offsetX, offsetY = offsetY),
            viewportWidth,
            viewportHeight,
        )
    }
}
