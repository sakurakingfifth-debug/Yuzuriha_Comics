package com.yuzuriha.inori.comics.data

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AppLogEntry(
    val time: String = "",
    val level: String = "",
    val message: String = "",
    val error: String? = null,
    val stackTrace: String? = null,
) {
    fun toDisplayString(): String = buildString {
        append("[$time][$level]\n")
        append(message)
        // Mirrors Flutter's HaKaLog.toString(): missing fields are printed as
        // the literal "null" so copied logs read identically in both clients.
        append('\n').append(error ?: "null")
        append('\n').append(stackTrace ?: "null")
    }
}

/**
 * In-app logger writing the same file format as Flutter's `utils/log.dart`:
 * `cache/logs/latest.log` with entries wrapped in `<<<LOG_START>>>` /
 * `<<<LOG_END>>>` and a JSON object containing time/level/message/error/
 * stackTrace. Keeping the format identical lets either client inspect logs
 * produced by the other after the package id switch.
 */
object AppLog {
    private const val START = "<<<LOG_START>>>"
    private const val END = "<<<LOG_END>>>"
    // Flutter's AdvancedFileOutput defaults to 1 MiB per file with at most
    // three rotated archives named yyyy-MM-dd-HH-mm-ss-SSS.log.
    private const val MAX_BYTES = 1024L * 1024L
    private const val MAX_ROTATED = 3
    private val timeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val rotatedFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss-SSS")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }
    private val lock = Any()

    @Volatile
    private var logDir: File? = null
    @Volatile
    private var debugEnabled: Boolean = true

    fun configure(directory: File, debugEnabled: Boolean = true) {
        synchronized(lock) {
            runCatching { directory.mkdirs() }
            logDir = directory
            this.debugEnabled = debugEnabled
        }
    }

    fun d(message: String, data: Any? = null) =
        write("debug", withData(message, data), null, null)

    fun i(message: String, data: Any? = null) =
        write("info", withData(message, data), null, null)

    fun w(message: String, data: Any? = null) =
        write("warning", withData(message, data), null, null)

    fun e(message: String) = write("error", message, null, null)

    fun e(message: String, failure: Throwable) =
        write("error", message, failure.toString(), failure.stackTraceToString())

    fun e(message: String, errorText: String?, stackTrace: String? = null) =
        write("error", message, errorText, stackTrace)

    fun f(message: String, failure: Throwable) =
        write("fatal", message, failure.toString(), failure.stackTraceToString())

    private fun withData(message: String, data: Any?): String =
        if (data == null) message else "$message\n$data"

    private fun write(
        level: String,
        message: String,
        error: String?,
        stackTrace: String?,
    ) {
        // Flutter uses ProductionFilter with Level.info in release builds, so
        // debug/trace entries are dropped there and kept in debug builds.
        if (level == "debug" && !debugEnabled) return
        val entry = AppLogEntry(
            time = LocalDateTime.now().format(timeFormatter),
            level = level,
            message = message.trim(),
            error = error?.trim()?.takeIf { it.isNotEmpty() },
            stackTrace = stackTrace?.trim()?.takeIf { it.isNotEmpty() },
        )
        val encoded = runCatching { json.encodeToString(entry) }.getOrNull() ?: return
        val block = START + "\n" + encoded + "\n" + END + "\n"
        synchronized(lock) {
            val dir = logDir ?: return
            runCatching {
                dir.mkdirs()
                val file = File(dir, "latest.log")
                if (file.exists() && file.length() > MAX_BYTES) rotate(dir)
                file.appendText(block, Charsets.UTF_8)
            }
        }
    }

    private fun rotate(dir: File) {
        runCatching {
            val latest = File(dir, "latest.log")
            if (!latest.exists()) return
            val stamp = LocalDateTime.now().format(rotatedFormatter)
            var target = File(dir, "$stamp.log")
            var suffix = 1
            while (target.exists()) {
                target = File(dir, "$stamp-$suffix.log")
                suffix++
            }
            if (!latest.renameTo(target)) {
                latest.copyTo(target, overwrite = false)
                latest.delete()
            }
            val rotated = rotatedFiles(dir)
            if (rotated.size > MAX_ROTATED) {
                rotated.dropLast(MAX_ROTATED).forEach { it.delete() }
            }
        }
    }

    private fun rotatedFiles(dir: File): List<File> =
        dir.listFiles { file ->
            file.isFile && file.name != "latest.log" && file.name.endsWith(".log")
        }?.sortedBy { it.lastModified() }.orEmpty()

    /** Returns entries oldest-first, matching the order in the log file. */
    fun read(): List<AppLogEntry> {
        val dir = logDir ?: return emptyList()
        val file = File(dir, "latest.log")
        if (!file.exists()) return emptyList()
        val content = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
        return parse(content)
    }

    fun parse(content: String): List<AppLogEntry> {
        val result = mutableListOf<AppLogEntry>()
        for (segment in content.split(START)) {
            if (!segment.contains(END)) continue
            val body = segment.substringBefore(END).trim()
            if (body.isEmpty()) continue
            runCatching { json.decodeFromString<AppLogEntry>(body) }
                .getOrNull()
                ?.let { result += it }
        }
        return result
    }

    fun clear() {
        synchronized(lock) {
            val dir = logDir ?: return
            runCatching {
                File(dir, "latest.log").delete()
                rotatedFiles(dir).forEach { it.delete() }
            }
        }
    }
}
