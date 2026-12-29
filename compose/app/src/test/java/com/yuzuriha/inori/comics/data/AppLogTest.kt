package com.yuzuriha.inori.comics.data

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppLogTest {
    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("applog-test").toFile()
        AppLog.configure(dir)
        AppLog.clear()
    }

    @After
    fun tearDown() {
        AppLog.clear()
        dir.deleteRecursively()
    }

    @Test
    fun writesFlutterCompatibleFormatAndReadsBack() {
        AppLog.i("Fetch categories success", "data")
        AppLog.w("HTTP 429 (POST auth/sign-in)", "too many requests")
        AppLog.e("Request failed (GET users/profile)", RuntimeException("connection closed"))

        val entries = AppLog.read()
        assertEquals(3, entries.size)
        assertEquals(listOf("info", "warning", "error"), entries.map { it.level })
        assertEquals("Fetch categories success\ndata", entries[0].message)
        assertNull(entries[0].error)
        assertEquals("HTTP 429 (POST auth/sign-in)\ntoo many requests", entries[1].message)
        assertNull(entries[1].error)
        assertEquals("Request failed (GET users/profile)", entries[2].message)
        assertTrue(entries[2].error?.contains("java.lang.RuntimeException: connection closed") == true)
        assertTrue(entries[2].stackTrace?.contains("AppLogTest") == true)
        for (entry in entries) {
            assertTrue(
                "time should be yyyy-MM-dd HH:mm:ss but was ${entry.time}",
                Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}""").matches(entry.time),
            )
        }

        val raw = File(dir, "latest.log").readText(Charsets.UTF_8)
        assertTrue(raw.contains("<<<LOG_START>>>"))
        assertTrue(raw.contains("<<<LOG_END>>>"))
        assertTrue(raw.contains("\"level\":\"info\""))
        assertTrue(raw.contains("\"message\":\"Fetch categories success\\ndata\""))
        assertTrue(raw.contains("\"error\":\"java.lang.RuntimeException: connection closed\""))
    }

    @Test
    fun errorWithTextAndStackKeepsFieldsAndDisplayString() {
        AppLog.e("Request failed", "connection closed", "at foo.bar(Baz.kt:1)")
        val entry = AppLog.read().single()
        assertEquals("error", entry.level)
        assertEquals("connection closed", entry.error)
        assertEquals("at foo.bar(Baz.kt:1)", entry.stackTrace)
        assertEquals(
            "[${entry.time}][error]\nRequest failed\nconnection closed\nat foo.bar(Baz.kt:1)",
            entry.toDisplayString(),
        )
    }

    @Test
    fun parseIgnoresMalformedAndUnknownSegments() {
        val content = """
            <<<LOG_START>>>
            {"time":"2026-12-29 10:00:00","level":"info","message":"ok","unknown":123}
            <<<LOG_END>>>
            <<<LOG_START>>>
            {bad json}
            <<<LOG_END>>>
            <<<LOG_START>>>
            {"time":"2026-12-29 10:00:01","level":"warning","message":"missing end"}
        """.trimIndent()
        val entries = AppLog.parse(content)
        assertEquals(1, entries.size)
        val entry = entries.single()
        assertEquals("2026-12-29 10:00:00", entry.time)
        assertEquals("info", entry.level)
        assertEquals("ok", entry.message)
        assertNull(entry.error)
        assertNull(entry.stackTrace)
    }

    @Test
    fun clearRemovesEntriesAndLaterWritesStillWork() {
        AppLog.i("first")
        AppLog.i("second")
        assertEquals(2, AppLog.read().size)

        AppLog.clear()
        assertTrue(AppLog.read().isEmpty())
        assertFalse(File(dir, "latest.log").exists())

        AppLog.i("third")
        assertEquals(listOf("third"), AppLog.read().map { it.message })
    }

    @Test
    fun emptyDirectoryReadsEmptyList() {
        assertTrue(AppLog.read().isEmpty())
        assertFalse(File(dir, "latest.log").exists())
    }

    @Test
    fun rotatesWhenFileExceedsLimit() {
        AppLog.i("first")
        val big = "B".repeat(600_000)
        AppLog.i(big)
        AppLog.i("third")

        val entries = AppLog.read()
        assertEquals(listOf("third"), entries.map { it.message })
        val rotated = File(dir, "latest.1.log")
        assertTrue(rotated.exists())
        val rotatedEntries = AppLog.parse(rotated.readText(Charsets.UTF_8))
        assertEquals(listOf("first", big), rotatedEntries.map { it.message })
    }
}
