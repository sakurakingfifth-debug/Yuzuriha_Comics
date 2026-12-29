package com.yuzuriha.inori.comics.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Uses the same DataStore file name and key names as the Flutter client so
 * existing sessions/settings can be carried over once the application id is
 * switched at parity. During development the `.compose` id keeps it isolated.
 */
class PreferencesRepository(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.applicationContext.preferencesDataStoreFile(STORE_NAME) },
    )

    val preferences: Flow<AppPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::toPreferences)

    private fun toPreferences(prefs: Preferences): AppPreferences = AppPreferences(
        email = prefs[Keys.email] ?: "",
        password = prefs[Keys.password] ?: "",
        token = prefs[Keys.token] ?: "",
        themeMode = prefs[Keys.themeMode] ?: "System",
        primaryColor = prefs[Keys.primaryColor] ?: "System",
        imageQuality = prefs[Keys.imageQuality] ?: "original",
        api = prefs[Keys.api] ?: "go2778",
        checkUpdate = prefs[Keys.checkUpdate] ?: true,
        searchHistory = FlutterStringListCodec.decode(prefs[Keys.searchHistory]),
        readMode = prefs[Keys.readMode] ?: "vertical",
        readProgress = decodeProgress(prefs[Keys.readProgress]),
        webdavUrl = prefs[Keys.webdavUrl] ?: "",
        webdavUser = prefs[Keys.webdavUser] ?: "",
        webdavPassword = prefs[Keys.webdavPassword] ?: "",
        comicBlockMode = prefs[Keys.comicBlockMode] ?: "详细",
        navTransitionStyle = prefs[Keys.navTransitionStyle] ?: "miuix",
        scale = (prefs[Keys.scale] ?: 1.0).toFloat().let(::normalizeComicBlockScale),
        blacklist = FlutterStringListCodec.decode(prefs[Keys.blacklist]),
        visibleCategories = FlutterStringListCodec.decode(prefs[Keys.visibleCategories]),
        proxyMode = prefs[Keys.proxyMode] ?: "direct",
        proxyHost = prefs[Keys.proxyHost] ?: "",
        proxyPort = prefs[Keys.proxyPort] ?: 0,
        proxyUsername = prefs[Keys.proxyUsername] ?: "",
        proxyPassword = prefs[Keys.proxyPassword] ?: "",
        needAuth = prefs[Keys.needAuth] ?: false,
        pagination = prefs[Keys.pagination] ?: true,
        showPageNumbers = prefs[Keys.showPageNumbers] ?: true,
        dimPagesInDarkMode = prefs[Keys.dimPagesInDarkMode] ?: true,
        verticalListWidthRatio = (prefs[Keys.verticalListWidthRatio] ?: 1.0).toFloat()
            .let(::normalizeReaderWidth),
        enableVolume = prefs[Keys.enableVolume] ?: true,
        preloadImageCount = normalizePreloadCount(prefs[Keys.preloadImageCount] ?: 4),
        slipFactor = (prefs[Keys.slipFactor] ?: 0.5).toFloat().let(::normalizeSlipFactor),
        enableGesture = prefs[Keys.enableGesture] ?: true,
        verticalCenterFraction = (prefs[Keys.verticalCenterFraction] ?: 0.3).toFloat()
            .let(::normalizeCenterFraction),
        horizontalCenterFraction = (prefs[Keys.horizontalCenterFraction] ?: 0.4).toFloat()
            .let(::normalizeCenterFraction),
        enablePageAnimation = prefs[Keys.enablePageAnimation] ?: true,
        menuLocked = prefs[Keys.menuLocked] ?: false,
        downloadTaskSortOrder = DownloadTaskSortOrder.fromName(
            prefs[Keys.downloadTaskSortOrder],
        ).name,
        androidDownloadTreeUri = prefs[Keys.androidDownloadTreeUri] ?: "",
        androidDownloadTreeName = prefs[Keys.androidDownloadTreeName] ?: "",
        pendingStorageMigration = prefs[Keys.pendingStorageMigration] ?: "",
        nextChapterButtonPosition = FlutterStringListCodec.decode(prefs[Keys.nextChapterButtonPosition]),
    )

    suspend fun saveLogin(email: String, password: String, token: String) {
        dataStore.edit { prefs ->
            prefs[Keys.email] = email
            prefs[Keys.password] = password
            prefs[Keys.token] = token
        }
    }

    suspend fun clearToken() {
        dataStore.edit { prefs -> prefs.remove(Keys.token) }
    }

    suspend fun setThemeMode(title: String) {
        dataStore.edit { prefs -> prefs[Keys.themeMode] = title }
    }

    suspend fun setPrimaryColor(title: String) {
        dataStore.edit { prefs -> prefs[Keys.primaryColor] = title }
    }

    suspend fun setApi(name: String) {
        dataStore.edit { prefs -> prefs[Keys.api] = name }
    }

    suspend fun setImageQuality(name: String) {
        dataStore.edit { prefs -> prefs[Keys.imageQuality] = name }
    }

    suspend fun setCheckUpdate(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.checkUpdate] = enabled }
    }

    suspend fun addSearchHistory(keyword: String) {
        if (keyword.isEmpty()) return
        dataStore.edit { prefs ->
            val history = FlutterStringListCodec.decode(prefs[Keys.searchHistory]).toMutableList()
            history.remove(keyword)
            history.add(0, keyword)
            while (history.size > 20) history.removeAt(history.lastIndex)
            prefs[Keys.searchHistory] = FlutterStringListCodec.encode(history)
        }
    }

    suspend fun clearSearchHistory() {
        dataStore.edit { prefs ->
            prefs[Keys.searchHistory] = FlutterStringListCodec.encode(emptyList())
        }
    }

    suspend fun setReadMode(name: String) {
        dataStore.edit { prefs -> prefs[Keys.readMode] = name }
    }

    suspend fun clearReadProgress() {
        dataStore.edit { prefs -> prefs.remove(Keys.readProgress) }
    }

    suspend fun saveWebDav(url: String, user: String, password: String) {
        dataStore.edit { prefs ->
            prefs[Keys.webdavUrl] = url
            prefs[Keys.webdavUser] = user
            prefs[Keys.webdavPassword] = password
        }
    }

    suspend fun setComicBlockMode(title: String) {
        dataStore.edit { prefs -> prefs[Keys.comicBlockMode] = title }
    }

    suspend fun setNavTransitionStyle(key: String) {
        dataStore.edit { prefs ->
            prefs[Keys.navTransitionStyle] = NavTransitionStyle.fromKey(key).key
        }
    }

    suspend fun setScale(value: Float) {
        dataStore.edit { prefs -> prefs[Keys.scale] = normalizeComicBlockScale(value).toDouble() }
    }

    suspend fun setBlacklist(values: List<String>) {
        dataStore.edit { prefs -> prefs[Keys.blacklist] = FlutterStringListCodec.encode(values) }
    }

    suspend fun setVisibleCategories(values: List<String>) {
        dataStore.edit { prefs ->
            prefs[Keys.visibleCategories] = FlutterStringListCodec.encode(values)
        }
    }

    suspend fun setProxySettings(settings: ProxySettings) {
        dataStore.edit { prefs ->
            prefs[Keys.proxyMode] = if (settings.enabled && settings.isValid) "socks5" else "direct"
            prefs[Keys.proxyHost] = settings.host.trim()
            prefs[Keys.proxyPort] = settings.port
            prefs[Keys.proxyUsername] = settings.username.trim()
            prefs[Keys.proxyPassword] = settings.password
        }
    }

    suspend fun setNeedAuth(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.needAuth] = enabled }
    }

    suspend fun setPagination(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.pagination] = enabled }
    }

    suspend fun setReaderSettings(settings: ReaderSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.showPageNumbers] = settings.showPageNumbers
            prefs[Keys.dimPagesInDarkMode] = settings.dimPagesInDarkMode
            prefs[Keys.verticalListWidthRatio] = normalizeReaderWidth(settings.verticalListWidthRatio).toDouble()
            prefs[Keys.enableVolume] = settings.enableVolume
            prefs[Keys.preloadImageCount] = normalizePreloadCount(settings.preloadImageCount)
            prefs[Keys.slipFactor] = normalizeSlipFactor(settings.slipFactor).toDouble()
            prefs[Keys.enableGesture] = settings.enableGesture
            prefs[Keys.verticalCenterFraction] = normalizeCenterFraction(settings.verticalCenterFraction).toDouble()
            prefs[Keys.horizontalCenterFraction] = normalizeCenterFraction(settings.horizontalCenterFraction).toDouble()
            prefs[Keys.enablePageAnimation] = settings.enablePageAnimation
            prefs[Keys.menuLocked] = settings.menuLocked
        }
    }

    suspend fun setDownloadTaskSortOrder(name: String) {
        dataStore.edit { prefs ->
            prefs[Keys.downloadTaskSortOrder] = DownloadTaskSortOrder.fromName(name).name
        }
    }

    suspend fun saveDownloadTree(uri: String, name: String) {
        dataStore.edit { prefs ->
            prefs[Keys.androidDownloadTreeUri] = uri
            prefs[Keys.androidDownloadTreeName] = name
        }
    }

    suspend fun clearDownloadTree() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.androidDownloadTreeUri)
            prefs.remove(Keys.androidDownloadTreeName)
        }
    }

    suspend fun savePendingStorageMigration(raw: String) {
        dataStore.edit { prefs -> prefs[Keys.pendingStorageMigration] = raw }
    }

    suspend fun clearPendingStorageMigration() {
        dataStore.edit { prefs -> prefs.remove(Keys.pendingStorageMigration) }
    }

    suspend fun setNextChapterButtonPosition(position: ReaderFractionalPosition) {
        dataStore.edit { prefs ->
            prefs[Keys.nextChapterButtonPosition] = FlutterStringListCodec.encode(
                ReaderFractionalPosition.toStrings(position),
            )
        }
    }

    private fun decodeProgress(raw: String?): Map<String, ReadProgress> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, ReadProgress>>(raw) }
            .getOrDefault(emptyMap())
    }

    private object Keys {
        val email = stringPreferencesKey("email")
        val password = stringPreferencesKey("password")
        val token = stringPreferencesKey("token")
        val themeMode = stringPreferencesKey("theme_mode")
        val primaryColor = stringPreferencesKey("primary_color")
        val imageQuality = stringPreferencesKey("imageQuality")
        val api = stringPreferencesKey("api")
        val checkUpdate = booleanPreferencesKey("checkUpdate")
        val searchHistory = stringPreferencesKey("search_history")
        val readMode = stringPreferencesKey("readMode")
        val readProgress = stringPreferencesKey("read_progress")
        val webdavUrl = stringPreferencesKey("webdavUrl")
        val webdavUser = stringPreferencesKey("webdavUser")
        val webdavPassword = stringPreferencesKey("webdavPassword")
        val comicBlockMode = stringPreferencesKey("comicBlockMode")
        val navTransitionStyle = stringPreferencesKey("navTransitionStyle")
        val scale = doublePreferencesKey("scale")
        val blacklist = stringPreferencesKey("blacklist")
        val visibleCategories = stringPreferencesKey("visibleCategories")
        val proxyMode = stringPreferencesKey("proxyMode")
        val proxyHost = stringPreferencesKey("proxyHost")
        val proxyPort = intPreferencesKey("proxyPort")
        val proxyUsername = stringPreferencesKey("proxyUsername")
        val proxyPassword = stringPreferencesKey("proxyPassword")
        val needAuth = booleanPreferencesKey("needAuth")
        val pagination = booleanPreferencesKey("pagination")
        val showPageNumbers = booleanPreferencesKey("showPageNumbers")
        val dimPagesInDarkMode = booleanPreferencesKey("dimPagesInDarkMode")
        val verticalListWidthRatio = doublePreferencesKey("verticalListWidthRatio")
        val enableVolume = booleanPreferencesKey("enableVolume")
        val preloadImageCount = intPreferencesKey("preloadImageCount")
        val slipFactor = doublePreferencesKey("slipFactor")
        val enableGesture = booleanPreferencesKey("enableGesture")
        val verticalCenterFraction = doublePreferencesKey("verticalCenterFraction")
        val horizontalCenterFraction = doublePreferencesKey("horizontalCenterFraction")
        val enablePageAnimation = booleanPreferencesKey("enablePageAnimation")
        val menuLocked = booleanPreferencesKey("menuLocked")
        val downloadTaskSortOrder = stringPreferencesKey("downloadTaskSortOrder")
        val androidDownloadTreeUri = stringPreferencesKey("androidDownloadTreeUri")
        val androidDownloadTreeName = stringPreferencesKey("androidDownloadTreeName")
        val pendingStorageMigration = stringPreferencesKey("pendingDownloadStorageMigration")
        val nextChapterButtonPosition = stringPreferencesKey("nextChapterButtonPosition")
    }

    companion object {
        const val STORE_NAME = "FlutterSharedPreferences"
    }
}
