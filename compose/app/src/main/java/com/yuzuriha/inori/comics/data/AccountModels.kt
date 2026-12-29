package com.yuzuriha.inori.comics.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AccountUser(
    @SerialName("_id") val id: String = "",
    val name: String = "",
    val level: Int = 0,
    val avatar: ImageDetail? = null,
)

@Serializable
data class NotificationDoc(
    val content: String = "",
    val cover: ImageDetail? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("_id") val uid: String = "",
    val id: String = "",
    @SerialName("_redirectId") val redirectId: String = "",
    val redirectType: String = "",
    @SerialName("_sender") val sender: AccountUser = AccountUser(),
    val system: Boolean = false,
    val title: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("_user") val user: String = "",
) {
    val displayTime: String get() = updatedAt.ifBlank { createdAt }
}

@Serializable
data class NotificationsData(
    val docs: List<NotificationDoc> = emptyList(),
    val limit: Int = 0,
    val page: Int = 0,
    val pages: Int = 0,
    val total: Int = 0,
)

@Serializable
data class NotificationsEnvelopeData(
    val notifications: NotificationsData = NotificationsData(),
)

@Serializable
data class SourceRef(
    val title: String = "",
    @SerialName("_id") val id: String = "",
)

@Serializable
data class PersonalComment(
    @SerialName("_id") val uid: String = "",
    val content: String = "",
    @SerialName("_comic") val comic: SourceRef? = null,
    @SerialName("_game") val game: SourceRef? = null,
    val totalComments: Int? = null,
    val hide: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    val id: String? = null,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLiked: Boolean = false,
) {
    val replyCount: Int get() = totalComments ?: commentsCount
    val sourceTitle: String get() = comic?.title ?: game?.title ?: ""
}

@Serializable
data class PersonalCommentsData(
    val docs: List<PersonalComment> = emptyList(),
    val pages: Int = 1,
    val total: Int = 0,
    val limit: Int = 0,
)

@Serializable
data class PersonalCommentsEnvelopeData(
    val comments: PersonalCommentsData = PersonalCommentsData(),
)

@Serializable
data class UpdatePasswordPayload(
    @SerialName("old_password") val oldPassword: String,
    @SerialName("new_password") val newPassword: String,
)

object DateFormatting {
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** Mirrors Flutter `getFormattedTime`: `yyyy-MM-dd HH:mm:ss` in the local zone. */
    fun formatDateTime(raw: String, zone: ZoneId = ZoneId.systemDefault()): String {
        val text = raw.trim()
        if (text.isEmpty()) return ""
        val iso = text.replace(' ', 'T')
        val instant = runCatching { Instant.parse(text) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(iso).toInstant() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(iso).atZone(zone).toInstant() }.getOrNull()
        return if (instant != null) {
            formatter.format(instant.atZone(zone))
        } else {
            text.take(19)
        }
    }
}
