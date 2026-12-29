package com.yuzuriha.inori.comics.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CacheUtilsTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun calculatesSizeRecursively() {
        val dir = temp.newFolder("cache")
        File(dir, "a.bin").writeBytes(ByteArray(1024))
        val nested = File(dir, "image_cache").apply { mkdirs() }
        File(nested, "b.bin").writeBytes(ByteArray(2048))
        assertEquals(3072L, CacheUtils.calculateSize(dir))
        assertEquals(0L, CacheUtils.calculateSize(File(dir, "missing")))
    }

    @Test
    fun clearsContentsButKeepsDirectory() {
        val dir = temp.newFolder("cache2")
        File(dir, "a.bin").writeBytes(ByteArray(10))
        val nested = File(dir, "nested").apply { mkdirs() }
        File(nested, "b.bin").writeBytes(ByteArray(20))
        CacheUtils.clear(dir)
        assertTrue(dir.isDirectory)
        assertEquals(0, dir.listFiles()?.size ?: 0)
        assertEquals(0L, CacheUtils.calculateSize(dir))
        CacheUtils.clear(File(dir, "missing"))
        assertFalse(File(dir, "missing").exists())
    }

    @Test
    fun formatsSizes() {
        assertEquals("0 B", CacheUtils.formatSize(0))
        assertEquals("512 B", CacheUtils.formatSize(512))
        assertEquals("1.00 KB", CacheUtils.formatSize(1024))
        assertEquals("2.50 MB", CacheUtils.formatSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.00 GB", CacheUtils.formatSize(1024L * 1024 * 1024))
    }
}
