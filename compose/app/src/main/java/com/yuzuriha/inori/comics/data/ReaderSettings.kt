package com.yuzuriha.inori.comics.data

import kotlin.math.round

data class ReaderSettings(
    val showPageNumbers: Boolean = true,
    val dimPagesInDarkMode: Boolean = true,
    val verticalListWidthRatio: Float = 1.0f,
    val enableVolume: Boolean = true,
    val preloadImageCount: Int = 4,
    val slipFactor: Float = 0.5f,
    val enableGesture: Boolean = true,
    val verticalCenterFraction: Float = 0.3f,
    val horizontalCenterFraction: Float = 0.4f,
    val enablePageAnimation: Boolean = true,
    val menuLocked: Boolean = false,
)

fun normalizeReaderWidth(value: Float): Float =
    (round(value * 10f) / 10f).coerceIn(0.2f, 1.0f)

fun normalizePreloadCount(value: Int): Int = value.coerceIn(2, 8)

fun normalizeSlipFactor(value: Float): Float =
    (round(value * 10f) / 10f).coerceIn(0.3f, 1.0f)

fun normalizeCenterFraction(value: Float): Float =
    (round(value * 10f) / 10f).coerceIn(0.1f, 0.8f)

/**
 * Mirrors Flutter's `ImagePreloadController`: preload up to `count` pages
 * after the last visible page when moving forward, or before the first
 * visible page when moving backward.
 */
object ReaderPreload {
    fun targets(
        anchor: Int,
        movingForward: Boolean,
        count: Int,
        total: Int,
    ): List<Int> {
        if (total <= 0 || count <= 0) return emptyList()
        val safeAnchor = anchor.coerceIn(0, total - 1)
        return if (movingForward) {
            ((safeAnchor + 1)..minOf(total - 1, safeAnchor + count)).toList()
        } else {
            ((safeAnchor - 1) downTo maxOf(0, safeAnchor - count)).toList()
        }
    }
}

/** Bridges hardware volume keys from MainActivity to the active reader. */
object ReaderVolumeKeys {
    @Volatile
    var handler: ((volumeUp: Boolean) -> Boolean)? = null

    fun dispatch(volumeUp: Boolean): Boolean = handler?.invoke(volumeUp) ?: false
}

/**
 * Fractional position of the floating next-chapter button, stored in the
 * Flutter-compatible string-list preference `nextChapterButtonPosition`.
 */
data class ReaderFractionalPosition(val x: Float = 1f, val y: Float = 1f) {
    companion object {
        val Default = ReaderFractionalPosition(1f, 1f)

        fun fromStrings(values: List<String>): ReaderFractionalPosition {
            if (values.size < 2) return Default
            val x = values[0].toFloatOrNull()
            val y = values[1].toFloatOrNull()
            if (x == null || y == null || !x.isFinite() || !y.isFinite()) return Default
            return ReaderFractionalPosition(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
        }

        fun toStrings(position: ReaderFractionalPosition): List<String> =
            listOf(
                position.x.coerceIn(0f, 1f).toString(),
                position.y.coerceIn(0f, 1f).toString(),
            )
    }
}

/**
 * Mirrors Flutter's `ReaderNextChapter`: shown when the reader is not on the
 * last chapter and at the last two images of the chapter; long-press dragging
 * moves it within the content area (fractions of the available travel),
 * snapping back home (bottom-right) within 24dp.
 */
object ReaderNextChapter {
    const val BUTTON_SIZE_DP = 56f
    const val SNAP_RADIUS_DP = 24f

    fun shouldShow(
        isLastChapter: Boolean,
        loading: Boolean,
        pageCount: Int,
        currentPage: Int,
    ): Boolean =
        !isLastChapter && !loading && pageCount > 0 && currentPage >= pageCount - 2

    fun movedPosition(
        start: ReaderFractionalPosition,
        dragXPx: Float,
        dragYPx: Float,
        availableWidthPx: Float,
        availableHeightPx: Float,
    ): ReaderFractionalPosition {
        val x = if (availableWidthPx > 0f) {
            (start.x + dragXPx / availableWidthPx).coerceIn(0f, 1f)
        } else {
            start.x
        }
        val y = if (availableHeightPx > 0f) {
            (start.y + dragYPx / availableHeightPx).coerceIn(0f, 1f)
        } else {
            start.y
        }
        return ReaderFractionalPosition(x, y)
    }

    fun snapToHome(
        position: ReaderFractionalPosition,
        availableWidthPx: Float,
        availableHeightPx: Float,
        snapRadiusPx: Float,
    ): ReaderFractionalPosition {
        val dx = (ReaderFractionalPosition.Default.x - position.x) * availableWidthPx
        val dy = (ReaderFractionalPosition.Default.y - position.y) * availableHeightPx
        return if (dx * dx + dy * dy <= snapRadiusPx * snapRadiusPx) {
            ReaderFractionalPosition.Default
        } else {
            position
        }
    }
}
