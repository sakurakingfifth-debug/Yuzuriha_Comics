package com.yuzuriha.inori.comics.data

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileEditUtilsTest {
    @Test
    fun formatsBirthdayLikeFlutter() {
        assertEquals("2000-01-02", ProfileEditUtils.formatBirthday("2000-01-02T03:04:05.000Z"))
        assertEquals("2000-01-02", ProfileEditUtils.formatBirthday("2000-01-02T03:04:05+08:00"))
        assertEquals("2000-01-02", ProfileEditUtils.formatBirthday("2000-01-02T03:04:05"))
        assertEquals("2000-01-02", ProfileEditUtils.formatBirthday("2000-01-02"))
        assertEquals("--", ProfileEditUtils.formatBirthday(""))
        assertEquals("--", ProfileEditUtils.formatBirthday("   "))
        assertEquals("not-a-date", ProfileEditUtils.formatBirthday("not-a-date-12345"))
    }

    @Test
    fun labelsCharacters() {
        assertEquals("--", ProfileEditUtils.charactersLabel(emptyList()))
        assertEquals("a", ProfileEditUtils.charactersLabel(listOf("a")))
        assertEquals("a, b", ProfileEditUtils.charactersLabel(listOf("a", "b")))
    }

    @Test
    fun encodesAvatarAsBase64DataUrl() {
        val bytes = "hello".toByteArray(Charsets.UTF_8)
        val encoded = ProfileEditUtils.encodeAvatar(bytes)
        assertEquals("aGVsbG8=", encoded)
        assertEquals("data:image/jpeg;base64,aGVsbG8=", ProfileEditUtils.avatarDataUrl(encoded))
        assertEquals("hello", String(Base64.getDecoder().decode(encoded), Charsets.UTF_8))
    }

    @Test
    fun validatesAvatarSize() {
        assertEquals(5 * 1024 * 1024L, ProfileEditUtils.MAX_AVATAR_BYTES)
        assertNull(ProfileEditUtils.validateAvatarSize(0))
        assertNull(ProfileEditUtils.validateAvatarSize(ProfileEditUtils.MAX_AVATAR_BYTES))
        assertEquals(
            "图片不能大于5MB",
            ProfileEditUtils.validateAvatarSize(ProfileEditUtils.MAX_AVATAR_BYTES + 1),
        )
    }
}
