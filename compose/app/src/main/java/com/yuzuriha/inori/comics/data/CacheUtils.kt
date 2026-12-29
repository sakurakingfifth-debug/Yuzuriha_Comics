package com.yuzuriha.inori.comics.data

import java.io.File
import java.util.Locale

object CacheUtils {
    fun calculateSize(directory: File): Long {
        if (!directory.exists()) return 0L
        var total = 0L
        directory.walkTopDown().forEach { file ->
            if (file.isFile) total += file.length()
        }
        return total
    }

    fun clear(directory: File) {
        if (!directory.exists()) return
        directory.listFiles()?.forEach { child -> child.deleteRecursively() }
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val suffixes = listOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var index = 0
        while (value >= 1024.0 && index < suffixes.lastIndex) {
            value /= 1024.0
            index++
        }
        return if (index == 0) {
            "$bytes B"
        } else {
            String.format(Locale.US, "%.2f %s", value, suffixes[index])
        }
    }
}
