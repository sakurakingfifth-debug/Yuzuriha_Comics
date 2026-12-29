package com.yuzuriha.inori.comics

import android.app.Application
import android.content.Context
import com.yuzuriha.inori.comics.data.AuthRepository
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.LocalFavoritesStore
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.PreferencesRepository
import com.yuzuriha.inori.comics.data.ReadingHistoryStore
import com.yuzuriha.inori.comics.data.UpdateChecker

class YuzurihaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    val preferences = PreferencesRepository(context)
    val picaApi = PicaApi(preferences)
    val auth = AuthRepository(picaApi, preferences)
    val updateChecker = UpdateChecker()
    val downloads = DownloadManager(context, picaApi, preferences)
    val localFavorites = LocalFavoritesStore(context)
    val readingHistory = ReadingHistoryStore(context)
}
