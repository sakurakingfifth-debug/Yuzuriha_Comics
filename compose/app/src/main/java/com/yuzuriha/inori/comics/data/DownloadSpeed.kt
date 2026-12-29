package com.yuzuriha.inori.comics.data

import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Mirrors Flutter's `_SpeedReporter`: accumulates downloaded bytes and lets a
 * periodic tick take (and reset) the bytes seen in the last window. With a
 * one-second window the value is directly bytes per second.
 */
class DownloadSpeedReporter {
    private val bytesInWindow = AtomicLong(0L)

    fun addBytes(bytes: Long) {
        if (bytes > 0L) bytesInWindow.addAndGet(bytes)
    }

    fun takeWindowBytes(): Long = bytesInWindow.getAndSet(0L)
}

object DownloadSpeedUtils {
    const val UPDATE_INTERVAL_MS = 1_000L

    /** Mirrors Flutter's `_formatSpeed`: B/s, rounded KB/s, 1-decimal MB/s. */
    fun formatSpeed(bytesPerSecond: Long): String {
        val bps = bytesPerSecond.coerceAtLeast(0L)
        return when {
            bps >= 1024L * 1024L ->
                String.format(Locale.US, "%.1fMB/s", bps / (1024.0 * 1024.0))
            bps >= 1024L ->
                String.format(Locale.US, "%.0fKB/s", bps / 1024.0)
            else -> "${bps}B/s"
        }
    }
}
