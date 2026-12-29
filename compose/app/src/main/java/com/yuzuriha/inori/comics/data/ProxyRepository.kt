package com.yuzuriha.inori.comics.data

import java.net.Authenticator
import java.net.PasswordAuthentication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProxyRepository(private val preferences: PreferencesRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _settings = MutableStateFlow(ProxySettings())
    val settings: StateFlow<ProxySettings> = _settings.asStateFlow()

    init {
        scope.launch {
            preferences.preferences.collect { prefs ->
                _settings.value = ProxySettings.fromPreferences(prefs)
            }
        }
        // Java's SOCKS5 implementation asks the default Authenticator for
        // credentials when the proxy selects username/password auth.
        Authenticator.setDefault(
            object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication? {
                    val current = _settings.value
                    if (!current.active || !current.hasCredentials) return null
                    return PasswordAuthentication(
                        current.username,
                        current.password.toCharArray(),
                    )
                }
            },
        )
    }

    suspend fun update(settings: ProxySettings) {
        val normalized = settings.copy(
            host = settings.host.trim(),
            username = settings.username.trim(),
            enabled = settings.enabled && settings.isValid,
        )
        _settings.value = normalized
        preferences.setProxySettings(normalized)
    }
}
