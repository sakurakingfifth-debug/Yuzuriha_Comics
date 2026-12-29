package com.yuzuriha.inori.comics.data

import java.time.ZoneId
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountProtocolTest {
    @Serializable
    private data class TestEnvelope<T>(
        val code: Int? = null,
        val message: String? = null,
        val data: T? = null,
    )

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun parsesNotificationsEnvelopeAndSenderAvatar() {
        val raw = """
            {
              "code": 200,
              "message": "success",
              "data": {
                "notifications": {
                  "docs": [
                    {
                      "_id": "notif-1",
                      "id": "n1",
                      "content": "有人回复了你的评论",
                      "title": "回复通知",
                      "created_at": "2026-12-29T01:00:00.000Z",
                      "updated_at": "2026-12-29T02:00:00.000Z",
                      "system": false,
                      "_redirectId": "comment-9",
                      "redirectType": "comment",
                      "_sender": {
                        "_id": "user-7",
                        "name": "回复者",
                        "level": 5,
                        "avatar": {
                          "fileServer": "https://storage.example.com",
                          "path": "avatar/a.jpg",
                          "originalName": "a.jpg"
                        }
                      },
                      "_user": "me"
                    }
                  ],
                  "limit": 20,
                  "page": 1,
                  "pages": 3,
                  "total": 45
                }
              }
            }
        """.trimIndent()
        val envelope = json.decodeFromString<TestEnvelope<NotificationsEnvelopeData>>(raw)
        val data = envelope.data?.notifications
        assertEquals(200, envelope.code)
        assertEquals(1, data?.docs?.size)
        assertEquals(3, data?.pages)
        assertEquals(45, data?.total)
        val doc = data!!.docs.first()
        assertEquals("notif-1", doc.uid)
        assertEquals("有人回复了你的评论", doc.content)
        assertEquals("回复者", doc.sender.name)
        assertEquals("user-7", doc.sender.id)
        assertEquals(5, doc.sender.level)
        assertEquals("https://storage.example.com/static/avatar/a.jpg", doc.sender.avatar?.url(ApiHost.go2778))
        assertEquals("2026-12-29T02:00:00.000Z", doc.displayTime)
        assertFalse(doc.system)
        assertEquals("comment-9", doc.redirectId)
    }

    @Test
    fun notificationsTolerateMissingFields() {
        val raw = """
            {"data":{"notifications":{"docs":[{"content":"仅内容","_id":"x1"}]}}}
        """.trimIndent()
        val data = json.decodeFromString<TestEnvelope<NotificationsEnvelopeData>>(raw).data?.notifications
        assertEquals(1, data?.docs?.size)
        val doc = data!!.docs.first()
        assertEquals("", doc.sender.name)
        assertNull(doc.sender.avatar)
        assertEquals("", doc.updatedAt)
        assertEquals("", doc.displayTime)
        assertEquals(0, data.pages)
        assertTrue(data.docs.first().content.isNotBlank())
    }

    @Test
    fun parsesPersonalCommentsWithComicAndGameSources() {
        val raw = """
            {
              "code": 200,
              "data": {
                "comments": {
                  "docs": [
                    {
                      "_id": "pc-1",
                      "content": "太好看了",
                      "created_at": "2026-12-29T03:04:05.000Z",
                      "likesCount": 7,
                      "commentsCount": 2,
                      "isLiked": true,
                      "hide": false,
                      "_comic": {"_id": "comic-1", "title": "纯爱物语"},
                      "totalComments": 4
                    },
                    {
                      "_id": "pc-2",
                      "content": "游戏评论",
                      "created_at": "2026-12-28T03:04:05.000Z",
                      "likesCount": 0,
                      "commentsCount": 1,
                      "isLiked": false,
                      "_game": {"_id": "game-2", "title": "某游戏"}
                    }
                  ],
                  "pages": 2,
                  "total": 22,
                  "limit": 20,
                  "page": "1"
                }
              }
            }
        """.trimIndent()
        val data = json.decodeFromString<TestEnvelope<PersonalCommentsEnvelopeData>>(raw).data?.comments
        assertEquals(2, data?.docs?.size)
        assertEquals(2, data?.pages)
        assertEquals(22, data?.total)
        val first = data!!.docs[0]
        assertEquals("pc-1", first.uid)
        assertEquals("纯爱物语", first.comic?.title)
        assertEquals("comic-1", first.comic?.id)
        assertNull(first.game)
        assertEquals(4, first.replyCount)
        assertEquals("纯爱物语", first.sourceTitle)
        assertTrue(first.isLiked)
        assertEquals(7, first.likesCount)
        val second = data.docs[1]
        assertNull(second.comic)
        assertEquals("某游戏", second.sourceTitle)
        assertEquals(1, second.replyCount)
        assertFalse(second.isLiked)
        assertNull(second.totalComments)
    }

    @Test
    fun personalCommentWithoutSourceHasEmptySourceTitle() {
        val raw = """
            {"data":{"comments":{"docs":[{"_id":"pc-3","content":"无来源评论","created_at":"2026-12-29T00:00:00Z"}]}}}
        """.trimIndent()
        val data = json.decodeFromString<TestEnvelope<PersonalCommentsEnvelopeData>>(raw).data?.comments
        val item = data!!.docs.first()
        assertNull(item.comic)
        assertNull(item.game)
        assertEquals("", item.sourceTitle)
        assertEquals(0, item.replyCount)
        assertEquals(0, item.likesCount)
        assertEquals(1, data.pages)
    }

    @Test
    fun passwordPayloadUsesFlutterFieldNames() {
        val encoded = json.encodeToString(
            UpdatePasswordPayload(oldPassword = "oldpass", newPassword = "newpass"),
        )
        val obj = json.parseToJsonElement(encoded).jsonObject
        assertEquals(setOf("old_password", "new_password"), obj.keys)
        assertEquals("\"oldpass\"", obj["old_password"].toString())
        assertEquals("\"newpass\"", obj["new_password"].toString())
    }

    @Test
    fun formatsDateTimeLikeFlutterInLocalZone() {
        val raw = "2026-12-29T02:00:00.000Z"
        assertEquals("2026-12-29 02:00:00", DateFormatting.formatDateTime(raw, ZoneId.of("UTC")))
        assertEquals(
            "2026-12-29 10:00:00",
            DateFormatting.formatDateTime(raw, ZoneId.of("Asia/Shanghai")),
        )
        assertEquals(
            "2026-12-29 10:00:00",
            DateFormatting.formatDateTime("2026-12-29T10:00:00+08:00", ZoneId.of("Asia/Shanghai")),
        )
        assertEquals(
            "2026-12-29 10:00:00",
            DateFormatting.formatDateTime("2026-12-29 10:00:00", ZoneId.of("Asia/Shanghai")),
        )
        assertEquals("", DateFormatting.formatDateTime("   "))
        assertEquals("2026-12-29 10:00:00", DateFormatting.formatDateTime("2026-12-29 10:00:00"))
        assertEquals("not a date at all", DateFormatting.formatDateTime("not a date at all"))
    }
}
