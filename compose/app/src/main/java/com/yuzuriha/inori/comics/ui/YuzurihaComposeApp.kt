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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.AppContainer
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.data.AppLockPolicy
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.Chapter
import com.yuzuriha.inori.comics.data.DownloadChapter
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.LocalDownloadStorage
import com.yuzuriha.inori.comics.data.NavTransitionStyle
import com.yuzuriha.inori.comics.data.ThemeModeOption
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
import com.yuzuriha.inori.comics.ui.nav.AppNavigator
import com.yuzuriha.inori.comics.ui.nav.AppRoute
import com.yuzuriha.inori.comics.ui.nav.CrossActivityTransition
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
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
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
        val initialRoute: AppRoute = if (current.isLoggedIn) AppRoute.Main else AppRoute.Login
        val backStack = rememberNavBackStack<AppRoute>(initialRoute)
        val navigator = remember(backStack) { AppNavigator(backStack) }
        var prefillEmail by rememberSaveable { mutableStateOf<String?>(null) }
        var prefillPassword by rememberSaveable { mutableStateOf<String?>(null) }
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
                if (navigator.current() !is AppRoute.Login) {
                    navigator.resetTo(AppRoute.Login)
                }
            } else {
                prefillEmail = null
                prefillPassword = null
                val top = navigator.current()
                if (top is AppRoute.Login || top is AppRoute.Register) {
                    navigator.resetTo(AppRoute.Main)
                }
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

        BackHandler(enabled = locked) { }

        // Same transition/effect configuration as the official Miuix sample:
        // MiuixDefault slide + leading corner clip + 0.5 scrim, or the AOSP
        // "CrossActivity" card style (all-corner clip, platform scrim amounts);
        // the platform predictive back gesture drives the active transition.
        // In-app interactive swipe-to-dismiss (same idea as the sample's "Enable Swipe Back"):
        // ColorOS does not forward predictive-back progress events to TYPE_CALLBACK apps, so
        // the finger-following transition is driven by Miuix nav's own swipe recognizer.
        // Directions are physical and follow the layout direction.
        val swipeBackDirection = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
            NavSwipeDirection.RightToLeft
        } else {
            NavSwipeDirection.LeftToRight
        }
        val navCornerRadius = rememberNavSystemCornerRadius()
        val navBackdrop = MiuixTheme.colorScheme.surface
        val isCrossActivityStyle = current.navTransitionStyleOption == NavTransitionStyle.Aosp
        val isDarkTheme = when (ThemeModeOption.fromTitle(current.themeMode)) {
            ThemeModeOption.System -> isSystemInDarkTheme()
            ThemeModeOption.Light -> false
            ThemeModeOption.Dark -> true
        }
        val navEffects = remember(navCornerRadius, navBackdrop, isCrossActivityStyle, isDarkTheme) {
            NavDisplayEffects(
                enableCornerClip = true,
                // Card style falls back to 32dp when the platform reports no screen corner.
                cornerClipRadius = if (isCrossActivityStyle && navCornerRadius <= 0.dp) 32.dp else navCornerRadius,
                cornerClipMode = if (isCrossActivityStyle) NavCornerClipMode.All else NavCornerClipMode.Leading,
                // Card rounds all corners with platform scrim amounts; slide uses 0.5.
                dimAmount = when {
                    isCrossActivityStyle -> if (isDarkTheme) 0.8f else 0.2f
                    else -> 0.5f
                },
                blockInputDuringTransition = false,
                backdropColor = navBackdrop,
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                onBack = { navigator.pop() },
                transition = if (isCrossActivityStyle) {
                    CrossActivityTransition
                } else {
                    NavTransitions.MiuixDefault
                },
                effects = navEffects,
            ) {
                entry<AppRoute.Login>(swipeDismiss = swipeBackDirection) {
                    key(prefillEmail, prefillPassword) {
                        LoginScreen(
                            initialEmail = prefillEmail ?: current.email,
                            initialPassword = prefillPassword ?: current.password,
                            apiName = current.api,
                            onApiChange = { name ->
                                scope.launch { container.preferences.setApi(name) }
                            },
                            onOpenRegister = { navigator.push(AppRoute.Register) },
                            onLogin = { email, password -> container.auth.login(email, password) },
                        )
                    }
                }

                entry<AppRoute.Register>(swipeDismiss = swipeBackDirection) {
                    RegisterScreen(
                        onBack = { navigator.pop() },
                        onRegister = { payload -> container.auth.register(payload) },
                        onRegistered = { email, password ->
                            prefillEmail = email
                            prefillPassword = password
                            navigator.pop()
                        },
                    )
                }

                entry<AppRoute.Main>(swipeDismiss = swipeBackDirection) {
                    MainScaffold(
                        email = current.email,
                        picaApi = container.picaApi,
                        apiHost = current.apiHost,
                        onOpenSettings = { navigator.push(AppRoute.Settings) },
                        onOpenComics = { category -> navigator.push(AppRoute.Comics(category)) },
                        onOpenRank = { navigator.push(AppRoute.Rank) },
                        onOpenRandom = { navigator.push(AppRoute.Random) },
                        onOpenBoard = { navigator.push(AppRoute.BoardComments) },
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
                            navigator.push(
                                AppRoute.SearchResults(
                                    keyword = keyword,
                                    sortName = sortName,
                                    categories = categories.toList(),
                                ),
                            )
                        },
                        historyStore = container.readingHistory,
                        onOpenHistory = { navigator.push(AppRoute.History) },
                        onOpenFavorites = { navigator.push(AppRoute.Favorites) },
                        onOpenDownloads = { navigator.push(AppRoute.Downloads) },
                        onOpenLocalFavorites = { navigator.push(AppRoute.LocalFavorites) },
                        onOpenPersonalComments = { navigator.push(AppRoute.PersonalComments) },
                        onOpenNotifications = { navigator.push(AppRoute.Notifications) },
                        onOpenProfileEditor = { navigator.push(AppRoute.ProfileEditor) },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                        backEnabled = backStack.lastOrNull() is AppRoute.Main,
                    )
                }

                entry<AppRoute.Settings>(swipeDismiss = swipeBackDirection) {
                    SettingsScreen(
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
                        onBack = { navigator.pop() },
                        onOpenAbout = { navigator.push(AppRoute.About) },
                        onOpenWebDav = { navigator.push(AppRoute.WebDav) },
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
                        onNavTransitionStyleChange = { key ->
                            scope.launch { container.preferences.setNavTransitionStyle(key) }
                        },
                        onScaleChange = { value ->
                            scope.launch { container.preferences.setScale(value) }
                        },
                        onPaginationChange = { enabled ->
                            scope.launch { container.preferences.setPagination(enabled) }
                        },
                        onOpenVisibleCategories = { navigator.push(AppRoute.VisibleCategories) },
                        onOpenBlockSettings = { navigator.push(AppRoute.BlockSettings) },
                        onChangePassword = { newPassword ->
                            container.picaApi.updatePassword(
                                oldPassword = current.password,
                                newPassword = newPassword,
                            )
                        },
                        onOpenProxySettings = { navigator.push(AppRoute.ProxySettings) },
                        onOpenLogs = { navigator.push(AppRoute.Logs) },
                        onLogout = {
                            scope.launch { container.auth.logout() }
                        },
                    )
                }

                entry<AppRoute.VisibleCategories>(swipeDismiss = swipeBackDirection) {
                    VisibleCategoriesScreen(
                        visibleCategories = current.visibleCategories,
                        onChange = { list ->
                            scope.launch { container.preferences.setVisibleCategories(list) }
                        },
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.BlockSettings>(swipeDismiss = swipeBackDirection) {
                    BlockSettingsScreen(
                        repository = container.contentBlocks,
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.ProxySettings>(swipeDismiss = swipeBackDirection) {
                    ProxySettingsScreen(
                        preferences = current,
                        onSave = { settings ->
                            scope.launch { container.proxy.update(settings) }
                        },
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.Logs>(swipeDismiss = swipeBackDirection) {
                    LogsScreen(
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.About>(swipeDismiss = swipeBackDirection) {
                    AboutScreen(
                        onBack = { navigator.pop() },
                        checkUpdate = current.checkUpdate,
                        onCheckUpdateChange = { enabled ->
                            scope.launch { container.preferences.setCheckUpdate(enabled) }
                        },
                        onCheckUpdate = { container.updateChecker.check() },
                    )
                }

                entry<AppRoute.WebDav>(swipeDismiss = swipeBackDirection) {
                    WebDavScreen(
                        preferences = current,
                        backups = container.backupManager,
                        onSaveConfig = { url, user, password ->
                            scope.launch { container.preferences.saveWebDav(url, user, password) }
                        },
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.Comics>(swipeDismiss = swipeBackDirection) { route ->
                    ComicsScreen(
                        title = route.category ?: "最近更新",
                        category = route.category,
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        comicBlockMode = current.comicBlockModeOption,
                        scale = current.scale,
                        pagination = current.pagination,
                        contentBlocks = contentBlocks,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.Rank>(swipeDismiss = swipeBackDirection) {
                    RankScreen(
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        comicBlockMode = current.comicBlockModeOption,
                        scale = current.scale,
                        contentBlocks = contentBlocks,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.SearchResults>(swipeDismiss = swipeBackDirection) { route ->
                    SearchResultsScreen(
                        keyword = route.keyword,
                        initialSortName = route.sortName,
                        categories = route.categories.toSet(),
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        comicBlockMode = current.comicBlockModeOption,
                        scale = current.scale,
                        pagination = current.pagination,
                        contentBlocks = contentBlocks,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.Detail>(swipeDismiss = swipeBackDirection) { route ->
                    ComicDetailScreen(
                        comicId = route.comicId,
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        localFavorites = container.localFavorites,
                        historyStore = container.readingHistory,
                        onBack = { navigator.pop() },
                        onOpenChapter = { comic, chapters, chapter, initialPage ->
                            navigator.push(
                                AppRoute.Reader(
                                    comicId = comic.id.ifBlank { route.comicId },
                                    comicTitle = comic.title,
                                    chapters = chapters,
                                    chapterIndex = chapters
                                        .indexOfFirst { it.uid == chapter.uid || it.order == chapter.order }
                                        .coerceAtLeast(0),
                                    initialPage = initialPage,
                                ),
                            )
                        },
                        onOpenDownload = { comic, chapters ->
                            navigator.push(
                                AppRoute.DownloadSelect(
                                    comicId = comic.id.ifBlank { route.comicId },
                                    comicTitle = comic.title,
                                    coverUrl = comic.thumb?.url(current.apiHost).orEmpty(),
                                    chapters = chapters.map {
                                        DownloadChapter(id = it.uid, title = it.title, order = it.order)
                                    },
                                ),
                            )
                        },
                        onOpenSubComments = { comment ->
                            navigator.push(AppRoute.SubComments(comment))
                        },
                        onOpenComic = { id ->
                            if (id.isNotBlank() && id != route.comicId) {
                                navigator.pushDetail(id)
                            }
                        },
                    )
                }

                entry<AppRoute.Reader>(
                    swipeDismiss = NavSwipeDirection.None,
                    contentKey = { "reader:${it.comicId}:${it.chapterIndex}:${it.initialPage}" },
                ) { route ->
                    ReaderScreen(
                        comicId = route.comicId,
                        comicTitle = route.comicTitle,
                        chapters = route.chapters,
                        initialChapterIndex = route.chapterIndex,
                        initialPage = route.initialPage,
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
                        onBack = { navigator.pop() },
                        onReadModeChange = { name ->
                            scope.launch { container.preferences.setReadMode(name) }
                        },
                        onSaveProgress = { _, chapterId, chapterTitle, _, page ->
                            scope.launch {
                                runCatching {
                                    container.readingHistory.saveReadRecord(
                                        cid = route.comicId,
                                        chapterId = chapterId,
                                        chapterTitle = chapterTitle,
                                        pageNo = page,
                                    )
                                }
                            }
                        },
                    )
                }

                entry<AppRoute.History>(swipeDismiss = swipeBackDirection) {
                    HistoryScreen(
                        store = container.readingHistory,
                        apiHost = current.apiHost,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.Favorites>(swipeDismiss = swipeBackDirection) {
                    FavoritesScreen(
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        comicBlockMode = current.comicBlockModeOption,
                        scale = current.scale,
                        pagination = current.pagination,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.DownloadSelect>(
                    swipeDismiss = swipeBackDirection,
                    contentKey = { "download_select:${it.comicId}" },
                ) { route ->
                    DownloadSelectScreen(
                        comicId = route.comicId,
                        comicTitle = route.comicTitle,
                        coverUrl = route.coverUrl,
                        chapters = route.chapters,
                        downloads = container.downloads,
                        onBack = { navigator.pop() },
                        onQueued = { navigator.replace(AppRoute.Downloads) },
                    )
                }

                entry<AppRoute.Downloads>(swipeDismiss = swipeBackDirection) {
                    DownloadsScreen(
                        downloads = container.downloads,
                        apiHost = current.apiHost,
                        sortOrderName = current.downloadTaskSortOrder,
                        onSortOrderChange = { name ->
                            scope.launch { container.preferences.setDownloadTaskSortOrder(name) }
                        },
                        onBack = { navigator.pop() },
                        onOpenReader = { task ->
                            val ordered = task.chapters.sortedBy { it.order }
                            val firstLocal = ordered.indexOfFirst {
                                container.downloads.localChapterUrls(task.comic.id, it.order).isNotEmpty()
                            }.coerceAtLeast(0)
                            navigator.push(
                                AppRoute.Reader(
                                    comicId = task.comic.id,
                                    comicTitle = task.comic.title,
                                    chapters = ordered.map {
                                        Chapter(uid = it.id, id = it.id, title = it.title, order = it.order)
                                    },
                                    chapterIndex = firstLocal,
                                    initialPage = 0,
                                ),
                            )
                        },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                        onCheckDownloadStorage = { container.downloads.checkStorageAccess() },
                    )
                }

                entry<AppRoute.LocalFavorites>(swipeDismiss = swipeBackDirection) {
                    LocalFavoritesScreen(
                        store = container.localFavorites,
                        apiHost = current.apiHost,
                        comicBlockMode = current.comicBlockModeOption,
                        scale = current.scale,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.SubComments>(
                    swipeDismiss = swipeBackDirection,
                    contentKey = { "sub_comments:${it.parent.uid.ifBlank { it.parent.id }}" },
                ) { route ->
                    SubCommentsScreen(
                        parent = route.parent,
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.Random>(swipeDismiss = swipeBackDirection) {
                    RandomScreen(
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        comicBlockMode = current.comicBlockModeOption,
                        scale = current.scale,
                        contentBlocks = contentBlocks,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                    )
                }

                entry<AppRoute.BoardComments>(swipeDismiss = swipeBackDirection) {
                    ComicCommentsScreen(
                        comicId = BOARD_COMIC_ID,
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        onBack = { navigator.pop() },
                        onOpenSubComments = { comment ->
                            navigator.push(AppRoute.SubComments(comment))
                        },
                    )
                }

                entry<AppRoute.Notifications>(swipeDismiss = swipeBackDirection) {
                    NotificationsScreen(
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        onBack = { navigator.pop() },
                    )
                }

                entry<AppRoute.PersonalComments>(swipeDismiss = swipeBackDirection) {
                    PersonalCommentsScreen(
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        onBack = { navigator.pop() },
                        onOpenDetails = { id -> navigator.pushDetail(id) },
                        onOpenSubComments = { comment ->
                            navigator.push(AppRoute.SubComments(comment))
                        },
                    )
                }

                entry<AppRoute.ProfileEditor>(swipeDismiss = swipeBackDirection) {
                    ProfileEditorScreen(
                        api = container.picaApi,
                        apiHost = current.apiHost,
                        onBack = { navigator.pop() },
                    )
                }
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

private const val BOARD_COMIC_ID = "5822a6e3ad7ede654696e482"
