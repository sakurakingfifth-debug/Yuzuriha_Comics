package com.yuzuriha.inori.comics.data

class AuthRepository(
    private val api: PicaApi,
    private val preferences: PreferencesRepository,
) {
    suspend fun login(email: String, password: String) {
        val token = api.login(email, password)
        preferences.saveLogin(email = email, password = password, token = token)
        AppLog.i("Login success", email)
    }

    suspend fun logout() {
        preferences.clearToken()
        AppLog.i("Logout")
    }

    suspend fun register(payload: RegisterPayload) {
        api.register(payload)
        AppLog.i("Register success", payload.email)
    }
}
