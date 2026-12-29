package com.yuzuriha.inori.comics.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Flutter's shared_preferences stores string lists in DataStore as a prefixed
 * JSON array (see shared_preferences_android). Keeping the same encoding lets
 * a future same-package migration read existing search histories unchanged.
 */
object FlutterStringListCodec {
    const val PREFIX = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGxpc3Qu!"

    private val json = Json

    fun encode(values: List<String>): String = PREFIX + json.encodeToString(values)

    fun decode(raw: String?): List<String> {
        if (raw.isNullOrEmpty()) return emptyList()
        val body = raw.removePrefix(PREFIX)
        return runCatching { json.decodeFromString<List<String>>(body) }
            .getOrDefault(emptyList())
    }
}
