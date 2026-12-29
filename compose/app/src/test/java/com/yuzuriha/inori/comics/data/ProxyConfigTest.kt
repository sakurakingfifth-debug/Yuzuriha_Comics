package com.yuzuriha.inori.comics.data

import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyConfigTest {
    @Test
    fun defaultPreferencesAreDirect() {
        val settings = ProxySettings.fromPreferences(AppPreferences())
        assertFalse(settings.enabled)
        assertFalse(settings.active)
        assertFalse(settings.isValid)
        assertFalse(settings.hasCredentials)
        assertEquals("direct", settings.modeName)
    }

    @Test
    fun socks5WithValidHostAndPortIsActive() {
        val settings = ProxySettings.fromPreferences(
            AppPreferences(
                proxyMode = "socks5",
                proxyHost = "127.0.0.1",
                proxyPort = 1080,
                proxyUsername = "user",
                proxyPassword = "pass",
            ),
        )
        assertTrue(settings.enabled)
        assertTrue(settings.active)
        assertTrue(settings.isValid)
        assertTrue(settings.hasCredentials)
        assertEquals("socks5", settings.modeName)
        assertEquals("127.0.0.1", settings.host)
        assertEquals(1080, settings.port)
        assertEquals("user", settings.username)
        assertEquals("pass", settings.password)
    }

    @Test
    fun socks5WithInvalidHostOrPortFallsBackToDirect() {
        val badPort = ProxySettings.fromPreferences(
            AppPreferences(proxyMode = "socks5", proxyHost = "127.0.0.1", proxyPort = 70000),
        )
        assertFalse(badPort.enabled)
        assertFalse(badPort.active)
        assertFalse(badPort.isValid)
        assertEquals("direct", badPort.modeName)

        val zeroPort = ProxySettings.fromPreferences(
            AppPreferences(proxyMode = "socks5", proxyHost = "127.0.0.1", proxyPort = 0),
        )
        assertFalse(zeroPort.active)

        val blankHost = ProxySettings.fromPreferences(
            AppPreferences(proxyMode = "socks5", proxyHost = "   ", proxyPort = 1080),
        )
        assertFalse(blankHost.enabled)
        assertFalse(blankHost.active)
        assertFalse(blankHost.isValid)
    }

    @Test
    fun directModeIgnoresStoredProxyFieldsButKeepsThem() {
        val settings = ProxySettings.fromPreferences(
            AppPreferences(
                proxyMode = "direct",
                proxyHost = "proxy.example.com",
                proxyPort = 1080,
                proxyUsername = "user",
                proxyPassword = "pass",
            ),
        )
        assertFalse(settings.enabled)
        assertFalse(settings.active)
        assertTrue(settings.isValid)
        assertTrue(settings.hasCredentials)
        assertEquals("direct", settings.modeName)
        assertEquals("proxy.example.com", settings.host)
        assertEquals(1080, settings.port)
    }

    @Test
    fun credentialsOnlyPasswordCountsAsPresent() {
        val settings = ProxySettings(enabled = true, host = "127.0.0.1", port = 1080, password = "secret")
        assertTrue(settings.hasCredentials)
        assertTrue(settings.active)
    }

    @Test
    fun dynamicSelectorReturnsSocksProxyWhenActive() {
        val settings = ProxySettings(
            enabled = true,
            host = "127.0.0.1",
            port = 1080,
            username = "user",
            password = "pass",
        )
        val selector = DynamicProxySelector { settings }
        val proxies = selector.select(URI("https://picaapi.go2778.com/"))
        assertEquals(1, proxies.size)
        val proxy = proxies.first()
        assertEquals(Proxy.Type.SOCKS, proxy.type())
        val address = proxy.address() as InetSocketAddress
        assertEquals("127.0.0.1", address.hostString)
        assertEquals(1080, address.port)
    }

    @Test
    fun dynamicSelectorReflectsCurrentSettingsWithoutRebuilding() {
        var settings = ProxySettings()
        val selector = DynamicProxySelector { settings }
        assertEquals(listOf(Proxy.NO_PROXY), selector.select(URI("https://example.com/")))

        settings = ProxySettings(enabled = true, host = "10.0.0.2", port = 7890)
        val proxies = selector.select(URI("https://example.com/"))
        assertEquals(Proxy.Type.SOCKS, proxies.single().type())
        assertEquals(7890, (proxies.single().address() as InetSocketAddress).port)

        settings = settings.copy(enabled = false)
        assertEquals(listOf(Proxy.NO_PROXY), selector.select(URI("https://example.com/")))
    }

    @Test
    fun dynamicSelectorSkipsInvalidProxyConfiguration() {
        val selector = DynamicProxySelector {
            ProxySettings(enabled = true, host = "", port = 1080)
        }
        assertEquals(listOf(Proxy.NO_PROXY), selector.select(URI("https://example.com/")))
        selector.connectFailed(URI("https://example.com/"), null, null)
    }
}
