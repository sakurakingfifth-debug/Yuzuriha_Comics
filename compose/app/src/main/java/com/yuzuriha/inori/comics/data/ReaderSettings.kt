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
