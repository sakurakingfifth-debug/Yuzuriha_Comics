package com.yuzuriha.inori.comics.data

class AuthRepository(
    private val api: PicaApi,
    private val preferences: PreferencesRepository,
) {
    suspend fun login(email: String, password: String) {
        val token = api.login(email, password)
        preferences.saveLogin(email = email, password = password, token = token)
    }

    suspend fun logout() {
        preferences.clearToken()
    }

    suspend fun register(payload: RegisterPayload) {
        api.register(payload)
    }
}
