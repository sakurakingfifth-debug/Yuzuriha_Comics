package com.yuzuriha.inori.comics.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Helpers for the detail page "related recommendations", mirroring Flutter's
 * views/comic_details/recommendation.dart:
 * - official recommendations come from GET comics/{id}/recommendation;
 * - extra recommendations come from a separate unauthenticated host
 *   (https://macapi1.com/picacomic/rec/{id}?limit=10), then each id's details
 *   are fetched with bounded concurrency.
 */
object RecommendationUtils {
    const val EXTRA_RECOMMEND_LIMIT = 10
    const val EXTRA_RECOMMEND_CONCURRENCY = 3
    const val EXTRA_RECOMMEND_MAX_RETRIES = 3
    const val EXTRA_RECOMMEND_HOST = "https://macapi1.com/"
    const val EXTRA_RECOMMEND_PATH_PREFIX = "picacomic/rec/"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun extraRecommendUrl(
        comicId: String,
        limit: Int = EXTRA_RECOMMEND_LIMIT,
    ): String = "${EXTRA_RECOMMEND_HOST}${EXTRA_RECOMMEND_PATH_PREFIX}$comicId?limit=${limit.coerceAtLeast(1)}"

    /**
     * Parses `{code, recommendations:[...], count}`. Ids may be JSON strings
     * or numbers (Flutter maps every entry through `toString()`). Missing,
     * null or blank entries are ignored.
     */
    fun parseExtraRecommendIds(raw: String): List<String> {
        val root = json.parseToJsonElement(raw).jsonObject
        val array = root["recommendations"]?.jsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            (element as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }
    }
}

/**
 * Loads extra recommended comics with bounded concurrency. A failed id-list
 * request, a failed detail request or a failed callback is ignored so the
 * official recommendations and the remaining comics still render (matching
 * Flutter's `streamExtraRecommendComics`).
 */
object RecommendationLoader {
    suspend fun loadExtraComics(
        comicId: String,
        limit: Int = RecommendationUtils.EXTRA_RECOMMEND_LIMIT,
        concurrency: Int = RecommendationUtils.EXTRA_RECOMMEND_CONCURRENCY,
        fetchIds: suspend (String, Int) -> List<String>,
        fetchComic: suspend (String) -> Comic,
        onComic: suspend (Comic) -> Unit,
    ) {
        val ids = try {
            fetchIds(comicId, limit)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            return
        }
        if (ids.isEmpty()) return
        val semaphore = Semaphore(concurrency.coerceAtLeast(1))
        coroutineScope {
            ids.forEach { id ->
                launch {
                    semaphore.withPermit {
                        val comic = try {
                            fetchComic(id)
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            return@withPermit
                        }
                        try {
                            onComic(comic)
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            // A callback failure must not abort the remaining comics.
                        }
                    }
                }
            }
        }
    }
}
