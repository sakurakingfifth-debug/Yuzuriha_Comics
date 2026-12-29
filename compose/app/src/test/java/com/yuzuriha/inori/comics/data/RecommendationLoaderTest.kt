package com.yuzuriha.inori.comics.data

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationLoaderTest {
    private fun comic(id: String) = Comic(id = id, title = "标题$id")

    @Test
    fun loadsExtraComicsWithBoundedConcurrency() = runBlocking {
        val active = AtomicInteger(0)
        val maxActive = AtomicInteger(0)
        val loaded = mutableListOf<Comic>()
        RecommendationLoader.loadExtraComics(
            comicId = "origin",
            concurrency = 3,
            fetchIds = { id, limit ->
                assertEquals("origin", id)
                assertEquals(10, limit)
                (1..7).map { "c$it" }
            },
            fetchComic = { id ->
                val now = active.incrementAndGet()
                maxActive.updateAndGet { maxOf(it, now) }
                delay(20)
                active.decrementAndGet()
                comic(id)
            },
            onComic = { loaded.add(it) },
        )
        assertEquals(7, loaded.size)
        assertEquals((1..7).map { "c$it" }.toSet(), loaded.map { it.id }.toSet())
        assertTrue("max concurrency was ${maxActive.get()}", maxActive.get() <= 3)
        assertTrue("expected parallel loads, max was ${maxActive.get()}", maxActive.get() >= 2)
    }

    @Test
    fun ignoresFailedDetailsAndIdFetchFailures() = runBlocking {
        val loaded = mutableListOf<Comic>()
        RecommendationLoader.loadExtraComics(
            comicId = "origin",
            fetchIds = { _, _ -> listOf("ok", "bad", "ok2") },
            fetchComic = { id ->
                if (id == "bad") throw IllegalStateException("boom")
                comic(id)
            },
            onComic = { loaded.add(it) },
        )
        assertEquals(setOf("ok", "ok2"), loaded.map { it.id }.toSet())
        assertEquals(2, loaded.size)

        var called = false
        RecommendationLoader.loadExtraComics(
            comicId = "origin",
            fetchIds = { _, _ -> throw IllegalStateException("network") },
            fetchComic = { comic(it) },
            onComic = { called = true },
        )
        assertFalse(called)

        var emptyCalled = false
        RecommendationLoader.loadExtraComics(
            comicId = "origin",
            fetchIds = { _, _ -> emptyList() },
            fetchComic = { comic(it) },
            onComic = { emptyCalled = true },
        )
        assertFalse(emptyCalled)
    }
}
