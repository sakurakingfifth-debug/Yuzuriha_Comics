package com.yuzuriha.inori.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PicaProtocolTest {
    @Test
    fun signatureMatchesKnownVectors() {
        assertEquals(
            "4227e8b760083c4f0bfd01e276fbb02e46a465e4650c3324f4495b2daffb8785",
            PicaApi.sign("POST", "auth/sign-in", "1700000000", PicaApi.NONCE),
        )
        assertEquals(
            "25f3806d7af47b208015e39c8087261e0fa2abf9b59384f98167edcb7941b070",
            PicaApi.sign("GET", "users/profile", "1700000000", PicaApi.NONCE),
        )
    }

    @Test
    fun versionComparisonIgnoresBuildMetadata() {
        assertFalse(isRemoteNewer("1.2.21+3", "1.2.21+99"))
        assertTrue(isRemoteNewer("1.2.21+3", "1.2.22+4"))
        assertTrue(isRemoteNewer("1.2.21", "1.3.0"))
        assertFalse(isRemoteNewer("1.2.21", "1.2.20"))
        assertFalse(isRemoteNewer("1.2.21", "1.2.21-rc1"))
        assertTrue(isRemoteNewer("1.2.21-rc1", "1.2.21"))
    }
}
