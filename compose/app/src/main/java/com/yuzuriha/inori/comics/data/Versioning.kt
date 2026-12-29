package com.yuzuriha.inori.comics.data

private data class ParsedVersion(
    val core: List<Int>,
    val preRelease: List<String>?,
)

private fun parseVersion(raw: String): ParsedVersion {
    val cleaned = raw.trim().removePrefix("v").substringBefore("+")
    val corePart = cleaned.substringBefore("-")
    val prePart = cleaned.substringAfter("-", missingDelimiterValue = "")
    val core = corePart.split(".").map { it.toIntOrNull() ?: 0 }
    val pre = prePart.takeIf { it.isNotEmpty() }?.split(".")
    return ParsedVersion(core, pre)
}

/** SemVer-style comparison that ignores the `+build` metadata, matching Dart's `version` package. */
fun compareVersions(left: String, right: String): Int {
    val a = parseVersion(left)
    val b = parseVersion(right)
    val size = maxOf(a.core.size, b.core.size)
    for (index in 0 until size) {
        val diff = a.core.getOrElse(index) { 0 }.compareTo(b.core.getOrElse(index) { 0 })
        if (diff != 0) return diff
    }
    val preA = a.preRelease
    val preB = b.preRelease
    if (preA == null && preB == null) return 0
    if (preA == null) return 1
    if (preB == null) return -1
    for (index in 0 until maxOf(preA.size, preB.size)) {
        val x = preA.getOrNull(index) ?: return -1
        val y = preB.getOrNull(index) ?: return 1
        val nx = x.toIntOrNull()
        val ny = y.toIntOrNull()
        val diff = when {
            nx != null && ny != null -> nx.compareTo(ny)
            nx != null -> -1
            ny != null -> 1
            else -> x.compareTo(y)
        }
        if (diff != 0) return diff
    }
    return 0
}

fun isRemoteNewer(current: String, remote: String): Boolean = compareVersions(current, remote) < 0
