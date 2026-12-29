package com.yuzuriha.inori.comics

import android.app.Application
import android.content.Context
import com.yuzuriha.inori.comics.data.AuthRepository
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.BackupManager
import com.yuzuriha.inori.comics.data.ContentBlockRepository
import com.yuzuriha.inori.comics.data.ContentBlockStore
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.ImagesStore
import com.yuzuriha.inori.comics.data.LocalFavoritesStore
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.PreferencesRepository
import com.yuzuriha.inori.comics.data.DynamicProxySelector
import com.yuzuriha.inori.comics.data.ProxyRepository
import com.yuzuriha.inori.comics.data.ReadingHistoryStore
import com.yuzuriha.inori.comics.data.UpdateChecker
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient
import java.io.File

class YuzurihaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AppLog.configure(File(cacheDir, "logs"), debugEnabled = BuildConfig.DEBUG)
        AppLog.i("App started", "version ${BuildConfig.VERSION_NAME} (compose)")
        container = AppContainer(this)
        // Coil's default image loader builds its own OkHttp client; route it
        // through the same dynamic proxy selector as the API client so images
        // follow the SOCKS5 setting too (matching Flutter's HttpOverrides).
        SingletonImageLoader.setSafe {
            ImageLoader.Builder(this)
                .components {
                    add(OkHttpNetworkFetcherFactory({ container.imageHttpClient }))
                }
                .build()
        }
    }
}

class AppContainer(context: Context) {
    val preferences = PreferencesRepository(context)
    val proxy = ProxyRepository(preferences)
    val picaApi = PicaApi(preferences, proxySettings = { proxy.settings.value })
    val imageHttpClient: OkHttpClient = OkHttpClient.Builder()
        .proxySelector(DynamicProxySelector { proxy.settings.value })
        .build()
    val auth = AuthRepository(picaApi, preferences)
    val updateChecker = UpdateChecker()
    val downloads = DownloadManager(context, picaApi, preferences)
    val localFavorites = LocalFavoritesStore(context)
    val readingHistory = ReadingHistoryStore(context)
    val imagesStore = ImagesStore(context)
    val backupManager = BackupManager(context, localFavorites, readingHistory, imagesStore)
    val contentBlockStore = ContentBlockStore(context)
    val contentBlocks = ContentBlockRepository(preferences, contentBlockStore)
}
