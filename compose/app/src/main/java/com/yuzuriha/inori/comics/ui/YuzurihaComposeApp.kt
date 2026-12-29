package com.yuzuriha.inori.comics.ui

import android.content.ActivityNotFoundException
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.AppContainer
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.data.AppLockPolicy
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.ComicSortType
import com.yuzuriha.inori.comics.data.Chapter
import com.yuzuriha.inori.comics.data.Comment
import com.yuzuriha.inori.comics.data.DownloadChapter
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.LocalDownloadStorage
import com.yuzuriha.inori.comics.data.UpdateCheckResult
import com.yuzuriha.inori.comics.ui.about.AboutScreen
import com.yuzuriha.inori.comics.ui.comics.ComicsScreen
import com.yuzuriha.inori.comics.ui.comments.ComicCommentsScreen
import com.yuzuriha.inori.comics.ui.comments.SubCommentsScreen
import com.yuzuriha.inori.comics.ui.content.BlockSettingsScreen
import com.yuzuriha.inori.comics.ui.content.VisibleCategoriesScreen
import com.yuzuriha.inori.comics.ui.details.ComicDetailScreen
import com.yuzuriha.inori.comics.ui.downloads.DownloadSelectScreen
import com.yuzuriha.inori.comics.ui.downloads.DownloadsScreen
import com.yuzuriha.inori.comics.ui.favorites.FavoritesScreen
import com.yuzuriha.inori.comics.ui.history.HistoryScreen
import com.yuzuriha.inori.comics.ui.localfavorites.LocalFavoritesScreen
import com.yuzuriha.inori.comics.ui.login.LoginScreen
import com.yuzuriha.inori.comics.ui.main.MainScaffold
import com.yuzuriha.inori.comics.ui.mine.PersonalCommentsScreen
import com.yuzuriha.inori.comics.ui.mine.ProfileEditorScreen
import com.yuzuriha.inori.comics.ui.notifications.NotificationsScreen
import com.yuzuriha.inori.comics.ui.rank.RankScreen
import com.yuzuriha.inori.comics.ui.random.RandomScreen
import com.yuzuriha.inori.comics.ui.reader.ReaderScreen
import com.yuzuriha.inori.comics.ui.register.RegisterScreen
import com.yuzuriha.inori.comics.ui.search.SearchResultsScreen
import com.yuzuriha.inori.comics.ui.settings.ProxySettingsScreen
import com.yuzuriha.inori.comics.ui.settings.LogsScreen
import com.yuzuriha.inori.comics.ui.settings.SettingsScreen
import com.yuzuriha.inori.comics.ui.theme.YuzurihaTheme
import com.yuzuriha.inori.comics.ui.webdav.WebDavScreen
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun YuzurihaComposeApp(container: AppContainer) {
    val preferences by container.preferences.preferences.collectAsStateWithLifecycle(initialValue = null)
    val contentBlocks by container.contentBlocks.blocks.collectAsStateWithLifecycle()
    val current = preferences
    if (current == null) {
        MiuixTheme(colors = lightColorScheme()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface),
            )
        }
        return
    }

    YuzurihaTheme(
        themeMode = current.themeMode,
        primaryColor = current.primaryColor,
    ) {
        var route by rememberSaveable { mutableStateOf(ROUTE_MAIN) }
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        var prefillEmail by rememberSaveable { mutableStateOf<String?>(null) }
        var prefillPassword by rememberSaveable { mutableStateOf<String?>(null) }
        var comicsCategory by rememberSaveable { mutableStateOf<String?>(null) }
        var searchKeyword by rememberSaveable { mutableStateOf("") }
        var searchSortName by rememberSaveable { mutableStateOf(ComicSortType.dd.value) }
        var searchCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
        var detailComicId by rememberSaveable { mutableStateOf("") }
        var detailReturnRoute by rememberSaveable { mutableStateOf(ROUTE_MAIN) }
        var detailHistory by remember { mutableStateOf<List<String>>(emptyList()) }
        var readerComicId by rememberSaveable { mutableStateOf("") }
        var readerComicTitle by rememberSaveable { mutableStateOf("") }
        var readerChapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
        var readerChapterIndex by rememberSaveable { mutableIntStateOf(0) }
        var readerInitialPage by rememberSaveable { mutableIntStateOf(0) }
        var readerReturnRoute by rememberSaveable { mutableStateOf(ROUTE_DETAIL) }
        var downloadComicId by rememberSaveable { mutableStateOf("") }
        var downloadComicTitle by rememberSaveable { mutableStateOf("") }
        var downloadCoverUrl by rememberSaveable { mutableStateOf("") }
        var downloadChapters by remember { mutableStateOf<List<DownloadChapter>>(emptyList()) }
        var subCommentParent by remember { mutableStateOf<Comment?>(null) }
        var subCommentsReturnRoute by rememberSaveable { mutableStateOf(ROUTE_DETAIL) }
        var startupChecked by rememberSaveable { mutableStateOf(false) }
        var updateVersion by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val activity = context as? Activity
        val deviceSecure = remember { isDeviceSecure(context) }
        val lockRequired = remember { current.needAuth }
        var authorized by remember { mutableStateOf(false) }
        var verifying by remember { mutableStateOf(false) }
        val locked = AppLockPolicy.isLocked(lockRequired, deviceSecure, authorized)

        fun requestAuth() {
            if (verifying) return
            val host = activity
            if (host == null) {
                AppLog.w("App lock skipped", "activity unavailable")
                authorized = true
                return
            }
            verifying = true
            try {
                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult?,
                    ) {
                        verifying = false
                        authorized = true
                        AppLog.i("App unlocked")
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        verifying = false
                        authorized = false
                        AppLog.w("App unlock failed", "code=$errorCode ${errString ?: ""}")
                    }

                    override fun onAuthenticationFailed() {
                        // The prompt stays visible so the user can retry.
                    }
                }
                val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    BiometricPrompt.Builder(host)
                        .setTitle("身份验证")
                        .setSubtitle("验证身份以访问应用")
                        .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                        )
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    BiometricPrompt.Builder(host)
                        .setTitle("身份验证")
                        .setSubtitle("验证身份以访问应用")
                        .setDeviceCredentialAllowed(true)
                        .build()
                }
                builder.authenticate(CancellationSignal(), host.mainExecutor, callback)
            } catch (failure: Exception) {
                verifying = false
                AppLog.e("App lock prompt failed", failure.toString())
            }
        }

        LaunchedEffect(lockRequired, deviceSecure) {
            if (lockRequired && !deviceSecure) {
                AppLog.w("App lock skipped", "device has no secure lock screen")
            } else if (lockRequired && deviceSecure && !authorized) {
                requestAuth()
            }
        }

        LaunchedEffect(current.isLoggedIn) {
            if (!current.isLoggedIn) {
                route = ROUTE_MAIN
            } else {
                prefillEmail = null
                prefillPassword = null
            }
        }

        LaunchedEffect(Unit) {
            if (!startupChecked) {
                startupChecked = true
                if (current.checkUpdate) {
                    val result = container.updateChecker.check()
                    if (result is UpdateCheckResult.Available) {
                        updateVersion = result.version
                    }
                }
            }
        }

        LaunchedEffect(Unit) {
            container.picaApi.unauthorizedEvents.collect {
                container.auth.logout()
            }
        }

        LaunchedEffect(Unit) {
            if (current.readProgress.isNotEmpty()) {
                runCatching {
                    container.readingHistory.migrateLegacy(current.readProgress)
                    container.preferences.clearReadProgress()
                }
            }
        }

        LaunchedEffect(route, readerChapters) {
            if (route == ROUTE_READER && readerChapters.isEmpty()) {
                route = ROUTE_MAIN
            }
        }

        fun leaveDetail() {
            if (detailHistory.isNotEmpty()) {
                detailComicId = detailHistory.last()
                detailHistory = detailHistory.dropLast(1)
            } else {
                route = detailReturnRoute
            }
        }

        BackHandler(enabled = route != ROUTE_MAIN) {
            if (route == ROUTE_DETAIL) {
                leaveDetail()
            } else {
                route = when (route) {
                    ROUTE_ABOUT -> ROUTE_SETTINGS
                    ROUTE_WEBDAV -> ROUTE_SETTINGS
                    ROUTE_VISIBLE_CATEGORIES -> ROUTE_SETTINGS
                    ROUTE_BLOCK_SETTINGS -> ROUTE_SETTINGS
                    ROUTE_NOTIFICATIONS -> ROUTE_MAIN
                    ROUTE_PERSONAL_COMMENTS -> ROUTE_MAIN
                    ROUTE_PROXY_SETTINGS -> ROUTE_SETTINGS
                    ROUTE_LOGS -> ROUTE_SETTINGS
                    ROUTE_SUB_COMMENTS -> subCommentsReturnRoute
                    ROUTE_RANDOM -> ROUTE_MAIN
                    ROUTE_BOARD_COMMENTS -> ROUTE_MAIN
                    ROUTE_READER -> readerReturnRoute
                    ROUTE_HISTORY -> ROUTE_MAIN
                    ROUTE_FAVORITES -> ROUTE_MAIN
                    ROUTE_DOWNLOAD_SELECT -> ROUTE_DETAIL
                    ROUTE_DOWNLOADS -> ROUTE_MAIN
                    ROUTE_LOCAL_FAVORITES -> ROUTE_MAIN
                    else -> ROUTE_MAIN
                }
            }
        }

        BackHandler(enabled = locked) { }

        Box(modifier = Modifier.fillMaxSize()) {
        when {
            !current.isLoggedIn -> {
                if (route == ROUTE_REGISTER) {
                    RegisterScreen(
                        onBack = { route = ROUTE_MAIN },
                        onRegister = { payload -> container.auth.register(payload) },
                        onRegistered = { email, password ->
                            prefillEmail = email
                            prefillPassword = password
                            route = ROUTE_MAIN
                        },
                    )
                } else {
                    LoginScreen(
                        initialEmail = prefillEmail ?: current.email,
                        initialPassword = prefillPassword ?: current.password,
                        apiName = current.api,
                        onApiChange = { name ->
                            scope.launch { container.preferences.setApi(name) }
                        },
                        onOpenRegister = { route = ROUTE_REGISTER },
                        onLogin = { email, password -> container.auth.login(email, password) },
                    )
                }
            }

            route == ROUTE_SETTINGS -> SettingsScreen(
                preferences = current,
                downloadTreeName = current.androidDownloadTreeName,
                onChangeDownloadStorage = { uri, name, onProgress ->
                    container.downloads.changeStorage(
                        DownloadManager.storageFromPreferences(context, uri, name),
                        onProgress,
                    )
                },
                onResetDownloadStorage = { onProgress ->
                    container.downloads.changeStorage(
                        LocalDownloadStorage(DownloadManager.resolveRootDir(context)),
                        onProgress,
                    )
                },
                onCheckDownloadStorage = { container.downloads.checkStorageAccess() },
                onBack = { route = ROUTE_MAIN },
                onOpenAbout = { route = ROUTE_ABOUT },
                onOpenWebDav = { route = ROUTE_WEBDAV },
                onThemeModeChange = { title ->
                    scope.launch { container.preferences.setThemeMode(title) }
                },
                onPrimaryColorChange = { title ->
                    scope.launch { container.preferences.setPrimaryColor(title) }
                },
                onNeedAuthChange = { enabled ->
                    scope.launch { container.preferences.setNeedAuth(enabled) }
                },
                onApiChange = { name ->
                    scope.launch { container.preferences.setApi(name) }
                },
                onReadModeChange = { name ->
                    scope.launch { container.preferences.setReadMode(name) }
                },
                onImageQualityChange = { name ->
                    scope.launch { container.preferences.setImageQuality(name) }
                },
                onComicBlockModeChange = { title ->
                    scope.launch { container.preferences.setComicBlockMode(title) }
                },
                onScaleChange = { value ->
                    scope.launch { container.preferences.setScale(value) }
                },
                onPaginationChange = { enabled ->
                    scope.launch { container.preferences.setPagination(enabled) }
                },
                onOpenVisibleCategories = { route = ROUTE_VISIBLE_CATEGORIES },
                onOpenBlockSettings = { route = ROUTE_BLOCK_SETTINGS },
                onChangePassword = { newPassword ->
                    container.picaApi.updatePassword(
                        oldPassword = current.password,
                        newPassword = newPassword,
                    )
                },
                onOpenProxySettings = { route = ROUTE_PROXY_SETTINGS },
                onOpenLogs = { route = ROUTE_LOGS },
                onLogout = {
                    scope.launch { container.auth.logout() }
                },
            )

            route == ROUTE_VISIBLE_CATEGORIES -> VisibleCategoriesScreen(
                visibleCategories = current.visibleCategories,
                onChange = { list ->
                    scope.launch { container.preferences.setVisibleCategories(list) }
                },
                onBack = { route = ROUTE_SETTINGS },
            )

            route == ROUTE_BLOCK_SETTINGS -> BlockSettingsScreen(
                repository = container.contentBlocks,
                onBack = { route = ROUTE_SETTINGS },
            )

            route == ROUTE_PROXY_SETTINGS -> ProxySettingsScreen(
                preferences = current,
                onSave = { settings ->
                    scope.launch { container.proxy.update(settings) }
                },
                onBack = { route = ROUTE_SETTINGS },
            )

            route == ROUTE_LOGS -> LogsScreen(
                onBack = { route = ROUTE_SETTINGS },
            )

            route == ROUTE_ABOUT -> AboutScreen(
                onBack = { route = ROUTE_SETTINGS },
                checkUpdate = current.checkUpdate,
                onCheckUpdateChange = { enabled ->
                    scope.launch { container.preferences.setCheckUpdate(enabled) }
                },
                onCheckUpdate = { container.updateChecker.check() },
            )

            route == ROUTE_WEBDAV -> WebDavScreen(
                preferences = current,
                backups = container.backupManager,
                onSaveConfig = { url, user, password ->
                    scope.launch { container.preferences.saveWebDav(url, user, password) }
                },
                onBack = { route = ROUTE_SETTINGS },
            )

            route == ROUTE_COMICS -> ComicsScreen(
                title = comicsCategory ?: "最近更新",
                category = comicsCategory,
                api = container.picaApi,
                apiHost = current.apiHost,
                comicBlockMode = current.comicBlockModeOption,
                scale = current.scale,
                pagination = current.pagination,
                contentBlocks = contentBlocks,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_COMICS
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_RANK -> RankScreen(
                api = container.picaApi,
                apiHost = current.apiHost,
                comicBlockMode = current.comicBlockModeOption,
                scale = current.scale,
                contentBlocks = contentBlocks,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_RANK
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_SEARCH_RESULTS -> SearchResultsScreen(
                keyword = searchKeyword,
                initialSortName = searchSortName,
                categories = searchCategories,
                api = container.picaApi,
                apiHost = current.apiHost,
                comicBlockMode = current.comicBlockModeOption,
                scale = current.scale,
                pagination = current.pagination,
                contentBlocks = contentBlocks,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_SEARCH_RESULTS
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_DETAIL -> key(detailComicId) {
                ComicDetailScreen(
                    comicId = detailComicId,
                    api = container.picaApi,
                    apiHost = current.apiHost,
                    localFavorites = container.localFavorites,
                    historyStore = container.readingHistory,
                    onBack = { leaveDetail() },
                    onOpenChapter = { comic, chapters, chapter, initialPage ->
                        readerComicId = comic.id.ifBlank { detailComicId }
                        readerComicTitle = comic.title
                        readerChapters = chapters
                        readerChapterIndex = chapters
                            .indexOfFirst { it.uid == chapter.uid || it.order == chapter.order }
                            .coerceAtLeast(0)
                        readerInitialPage = initialPage
                        readerReturnRoute = ROUTE_DETAIL
                        route = ROUTE_READER
                    },
                    onOpenDownload = { comic, chapters ->
                        downloadComicId = comic.id.ifBlank { detailComicId }
                        downloadComicTitle = comic.title
                        downloadCoverUrl = comic.thumb?.url(current.apiHost).orEmpty()
                        downloadChapters = chapters.map {
                            DownloadChapter(id = it.uid, title = it.title, order = it.order)
                        }
                        route = ROUTE_DOWNLOAD_SELECT
                    },
                    onOpenSubComments = { comment ->
                        subCommentParent = comment
                        subCommentsReturnRoute = ROUTE_DETAIL
                        route = ROUTE_SUB_COMMENTS
                    },
                    onOpenComic = { id ->
                        if (id.isNotBlank() && id != detailComicId) {
                            detailHistory = detailHistory + detailComicId
                            detailComicId = id
                        }
                    },
                )
            }

            route == ROUTE_READER && readerChapters.isNotEmpty() -> ReaderScreen(
                comicId = readerComicId,
                comicTitle = readerComicTitle,
                chapters = readerChapters,
                initialChapterIndex = readerChapterIndex,
                  initialPage = readerInitialPage,
                  readModeName = current.readMode,
                  readerSettings = current.readerSettings,
                  onReaderSettingsChange = { updated ->
                      scope.launch { container.preferences.setReaderSettings(updated) }
                  },
                  nextChapterButtonPosition = current.nextChapterButtonPositionValue,
                  onNextChapterButtonPositionChange = { position ->
                      scope.launch { container.preferences.setNextChapterButtonPosition(position) }
                  },
                  api = container.picaApi,
                apiHost = current.apiHost,
                downloads = container.downloads,
                onBack = { route = readerReturnRoute },
                onReadModeChange = { name ->
                    scope.launch { container.preferences.setReadMode(name) }
                },
                onSaveProgress = { _, chapterId, chapterTitle, _, page ->
                    scope.launch {
                        runCatching {
                            container.readingHistory.saveReadRecord(
                                cid = readerComicId,
                                chapterId = chapterId,
                                chapterTitle = chapterTitle,
                                pageNo = page,
                            )
                        }
                    }
                },
            )

            route == ROUTE_HISTORY -> HistoryScreen(
                store = container.readingHistory,
                apiHost = current.apiHost,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_HISTORY
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_FAVORITES -> FavoritesScreen(
                api = container.picaApi,
                apiHost = current.apiHost,
                comicBlockMode = current.comicBlockModeOption,
                scale = current.scale,
                pagination = current.pagination,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_FAVORITES
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_DOWNLOAD_SELECT -> DownloadSelectScreen(
                comicId = downloadComicId,
                comicTitle = downloadComicTitle,
                coverUrl = downloadCoverUrl,
                chapters = downloadChapters,
                downloads = container.downloads,
                onBack = { route = ROUTE_DETAIL },
                onQueued = { route = ROUTE_DOWNLOADS },
            )

            route == ROUTE_DOWNLOADS -> DownloadsScreen(
                downloads = container.downloads,
                apiHost = current.apiHost,
                sortOrderName = current.downloadTaskSortOrder,
                onSortOrderChange = { name ->
                    scope.launch { container.preferences.setDownloadTaskSortOrder(name) }
                },
                onBack = { route = ROUTE_MAIN },
                onOpenReader = { task ->
                    val ordered = task.chapters.sortedBy { it.order }
                    val firstLocal = ordered.indexOfFirst {
                        container.downloads.localChapterUrls(task.comic.id, it.order).isNotEmpty()
                    }.coerceAtLeast(0)
                    readerComicId = task.comic.id
                    readerComicTitle = task.comic.title
                    readerChapters = ordered.map {
                        Chapter(uid = it.id, id = it.id, title = it.title, order = it.order)
                    }
                    readerChapterIndex = firstLocal
                    readerInitialPage = 0
                    readerReturnRoute = ROUTE_DOWNLOADS
                    route = ROUTE_READER
                },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_DOWNLOADS
                    route = ROUTE_DETAIL
                },
                onCheckDownloadStorage = { container.downloads.checkStorageAccess() },
            )

            route == ROUTE_LOCAL_FAVORITES -> LocalFavoritesScreen(
                store = container.localFavorites,
                apiHost = current.apiHost,
                comicBlockMode = current.comicBlockModeOption,
                scale = current.scale,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_LOCAL_FAVORITES
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_SUB_COMMENTS && subCommentParent != null -> SubCommentsScreen(
                parent = subCommentParent!!,
                api = container.picaApi,
                apiHost = current.apiHost,
                onBack = { route = subCommentsReturnRoute },
            )

            route == ROUTE_RANDOM -> RandomScreen(
                api = container.picaApi,
                apiHost = current.apiHost,
                comicBlockMode = current.comicBlockModeOption,
                scale = current.scale,
                contentBlocks = contentBlocks,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_RANDOM
                    route = ROUTE_DETAIL
                },
            )

            route == ROUTE_BOARD_COMMENTS -> ComicCommentsScreen(
                comicId = BOARD_COMIC_ID,
                api = container.picaApi,
                apiHost = current.apiHost,
                onBack = { route = ROUTE_MAIN },
                onOpenSubComments = { comment ->
                    subCommentParent = comment
                    subCommentsReturnRoute = ROUTE_BOARD_COMMENTS
                    route = ROUTE_SUB_COMMENTS
                },
            )

            route == ROUTE_NOTIFICATIONS -> NotificationsScreen(
                api = container.picaApi,
                apiHost = current.apiHost,
                onBack = { route = ROUTE_MAIN },
            )

            route == ROUTE_PERSONAL_COMMENTS -> PersonalCommentsScreen(
                api = container.picaApi,
                apiHost = current.apiHost,
                onBack = { route = ROUTE_MAIN },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_PERSONAL_COMMENTS
                    route = ROUTE_DETAIL
                },
                onOpenSubComments = { comment ->
                    subCommentParent = comment
                    subCommentsReturnRoute = ROUTE_PERSONAL_COMMENTS
                    route = ROUTE_SUB_COMMENTS
                },
            )

            route == ROUTE_PROFILE_EDITOR -> ProfileEditorScreen(
                api = container.picaApi,
                apiHost = current.apiHost,
                onBack = { route = ROUTE_MAIN },
            )

            else -> MainScaffold(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                email = current.email,
                picaApi = container.picaApi,
                apiHost = current.apiHost,
                onOpenSettings = { route = ROUTE_SETTINGS },
                onOpenComics = { category ->
                    comicsCategory = category
                    route = ROUTE_COMICS
                },
                onOpenRank = { route = ROUTE_RANK },
                onOpenRandom = { route = ROUTE_RANDOM },
                onOpenBoard = { route = ROUTE_BOARD_COMMENTS },
                visibleCategories = current.visibleCategories,
                blockedCategories = contentBlocks.blacklist,
                searchHistory = current.searchHistory,
                onAddSearchHistory = { keyword ->
                    scope.launch { container.preferences.addSearchHistory(keyword) }
                },
                onClearSearchHistory = {
                    scope.launch { container.preferences.clearSearchHistory() }
                },
                onStartSearch = { keyword, sortName, categories ->
                    searchKeyword = keyword
                    searchSortName = sortName
                    searchCategories = categories
                    route = ROUTE_SEARCH_RESULTS
                },
                historyStore = container.readingHistory,
                onOpenHistory = { route = ROUTE_HISTORY },
                onOpenFavorites = { route = ROUTE_FAVORITES },
                onOpenDownloads = { route = ROUTE_DOWNLOADS },
                onOpenLocalFavorites = { route = ROUTE_LOCAL_FAVORITES },
                onOpenPersonalComments = { route = ROUTE_PERSONAL_COMMENTS },
                onOpenNotifications = { route = ROUTE_NOTIFICATIONS },
                onOpenProfileEditor = { route = ROUTE_PROFILE_EDITOR },
                onOpenDetails = { id ->
                    detailComicId = id
                    detailReturnRoute = ROUTE_MAIN
                    route = ROUTE_DETAIL
                },
            )
        }

            if (locked) {
                AppLockScreen(verifying = verifying, onVerify = { requestAuth() })
            }
        }

        val version = updateVersion
        WindowDialog(
            show = !locked && version != null,
            title = "更新",
            summary = "有新版本可用，是否前往下载？",
            onDismissRequest = { updateVersion = null },
        ) {
            if (version != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "最新版本：$version",
                        style = MiuixTheme.textStyles.body2,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { updateVersion = null },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(),
                        ) {
                            Text("取消", style = MiuixTheme.textStyles.button)
                        }
                        Button(
                            onClick = {
                                updateVersion = null
                                openUrl(context, AppInfo.RELEASES_URL)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) {
                            Text("前往", style = MiuixTheme.textStyles.button)
                        }
                    }
                }
            }
        }
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // No browser available; ignore.
    }
}

private const val ROUTE_MAIN = "main"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ABOUT = "about"
private const val ROUTE_REGISTER = "register"
private const val ROUTE_COMICS = "comics"
private const val ROUTE_RANK = "rank"
private const val ROUTE_SEARCH_RESULTS = "search_results"
private const val ROUTE_DETAIL = "detail"
private const val ROUTE_READER = "reader"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_DOWNLOAD_SELECT = "download_select"
private const val ROUTE_DOWNLOADS = "downloads"
private const val ROUTE_LOCAL_FAVORITES = "local_favorites"
private const val ROUTE_WEBDAV = "webdav"
private const val ROUTE_SUB_COMMENTS = "sub_comments"
private const val ROUTE_RANDOM = "random"
private const val ROUTE_BOARD_COMMENTS = "board_comments"
private const val ROUTE_VISIBLE_CATEGORIES = "visible_categories"
private const val ROUTE_BLOCK_SETTINGS = "block_settings"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_PERSONAL_COMMENTS = "personal_comments"
private const val ROUTE_PROXY_SETTINGS = "proxy_settings"
private const val ROUTE_LOGS = "logs"
private const val ROUTE_PROFILE_EDITOR = "profile_editor"
private const val BOARD_COMIC_ID = "5822a6e3ad7ede654696e482"
