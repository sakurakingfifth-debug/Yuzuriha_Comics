package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadSpeedTest {
    @Test
    fun formatsBytesAndKilobytesLikeFlutter() {
        assertEquals("0B/s", DownloadSpeedUtils.formatSpeed(0))
        assertEquals("0B/s", DownloadSpeedUtils.formatSpeed(-5))
        assertEquals("1023B/s", DownloadSpeedUtils.formatSpeed(1023))
        assertEquals("1KB/s", DownloadSpeedUtils.formatSpeed(1024))
        assertEquals("2KB/s", DownloadSpeedUtils.formatSpeed(1600))
        assertEquals("1024KB/s", DownloadSpeedUtils.formatSpeed(1024L * 1024L - 1))
    }

    @Test
    fun formatsMegabytesWithOneDecimal() {
        assertEquals("1.0MB/s", DownloadSpeedUtils.formatSpeed(1024L * 1024L))
        assertEquals("1.5MB/s", DownloadSpeedUtils.formatSpeed(3L * 1024L * 1024L / 2L))
        assertEquals("10.0MB/s", DownloadSpeedUtils.formatSpeed(10L * 1024L * 1024L))
    }

    @Test
    fun reporterAccumulatesAndResetsPerWindow() {
        val reporter = DownloadSpeedReporter()
        assertEquals(0L, reporter.takeWindowBytes())
        reporter.addBytes(100)
        reporter.addBytes(0)
        reporter.addBytes(-10)
        reporter.addBytes(50)
        assertEquals(150L, reporter.takeWindowBytes())
        assertEquals(0L, reporter.takeWindowBytes())
        reporter.addBytes(7)
        assertEquals(7L, reporter.takeWindowBytes())
    }
}
