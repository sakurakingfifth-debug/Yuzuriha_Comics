package com.yuzuriha.inori.comics.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64

/** Formatting and validation helpers for the profile editor. */
object ProfileEditUtils {
    const val MAX_AVATAR_BYTES = 5 * 1024 * 1024L

    /**
     * Formats the profile birthday as yyyy-MM-dd, matching Flutter's
     * `getFormattedDate` (Jiffy). Falls back to the first 10 characters when
     * the server returns an unexpected shape.
     */
    fun formatBirthday(raw: String): String {
        val value = raw.trim()
        if (value.isEmpty()) return "--"
        val parsed = runCatching {
            OffsetDateTime.parse(value).toLocalDate()
        }.recoverCatching {
            LocalDateTime.parse(value).toLocalDate()
        }.recoverCatching {
            LocalDate.parse(value)
        }.recoverCatching {
            Instant.parse(value).atOffset(ZoneOffset.UTC).toLocalDate()
        }.getOrNull()
        return parsed?.format(DateTimeFormatter.ISO_LOCAL_DATE) ?: value.take(10)
    }

    fun charactersLabel(characters: List<String>): String =
        if (characters.isEmpty()) "--" else characters.joinToString(", ")

    fun encodeAvatar(bytes: ByteArray): String =
        Base64.getEncoder().encodeToString(bytes)

    fun avatarDataUrl(base64: String): String = "data:image/jpeg;base64,$base64"

    fun validateAvatarSize(byteCount: Long): String? =
        if (byteCount > MAX_AVATAR_BYTES) "图片不能大于5MB" else null
}
