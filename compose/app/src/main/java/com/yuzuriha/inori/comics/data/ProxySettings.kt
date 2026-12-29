package com.yuzuriha.inori.comics.data

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

/**
 * Mirrors Flutter's `ProxyConfig`: host/port/username/password are always kept,
 * while `enabled` (stored as `proxyMode == "socks5"`) only takes effect when
 * host and port are valid.
 */
data class ProxySettings(
    val enabled: Boolean = false,
    val host: String = "",
    val port: Int = 0,
    val username: String = "",
    val password: String = "",
) {
    val hasCredentials: Boolean get() = username.isNotEmpty() || password.isNotEmpty()
    val isValid: Boolean get() = host.trim().isNotEmpty() && port in 1..65535
    val active: Boolean get() = enabled && isValid
    val modeName: String get() = if (active) "socks5" else "direct"

    companion object {
        fun fromPreferences(preferences: AppPreferences): ProxySettings {
            val host = preferences.proxyHost
            val port = preferences.proxyPort
            val valid = host.trim().isNotEmpty() && port in 1..65535
            return ProxySettings(
                enabled = preferences.proxyMode == "socks5" && valid,
                host = host,
                port = port,
                username = preferences.proxyUsername,
                password = preferences.proxyPassword,
            )
        }
    }
}

/**
 * OkHttp asks this selector for every connection attempt, so proxy changes in
 * the settings screen apply to all subsequent API and image requests without
 * rebuilding the HTTP clients. SOCKS proxies receive the unresolved origin
 * address so the proxy server resolves the target domain itself.
 */
class DynamicProxySelector(private val provider: () -> ProxySettings) : ProxySelector() {
    override fun select(uri: URI?): List<Proxy> {
        val settings = provider()
        return if (settings.active) {
            listOf(
                Proxy(
                    Proxy.Type.SOCKS,
                    InetSocketAddress(settings.host.trim(), settings.port),
                ),
            )
        } else {
            listOf(Proxy.NO_PROXY)
        }
    }

    override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
}
