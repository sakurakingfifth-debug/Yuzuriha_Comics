package com.yuzuriha.inori.comics.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.R
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.ComicCategories
import com.yuzuriha.inori.comics.data.Category
import com.yuzuriha.inori.comics.data.HistoryEntry
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.ReadingHistoryStore
import com.yuzuriha.inori.comics.data.UserProfile
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.history.HistoryEntryCard
import com.yuzuriha.inori.comics.ui.search.SearchLanding
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Alarm
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.Messages
import top.yukonga.miuix.kmp.icon.extended.Promotions
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.glass.ContactsCircle
import top.yukonga.miuix.kmp.icon.glass.HomeOutline
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.icon.glass.SettingsOutline
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerInterceptionMode
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private const val TAB_HOME = 0
private const val TAB_SEARCH = 1
private const val TAB_MINE = 2
private const val TAB_COUNT = 3

@Composable
fun MainScaffold(
    email: String,
    picaApi: PicaApi,
    apiHost: ApiHost,
    onOpenSettings: () -> Unit,
    onOpenComics: (String?) -> Unit,
    onOpenRank: () -> Unit,
    onOpenRandom: () -> Unit,
    onOpenBoard: () -> Unit,
    visibleCategories: List<String> = emptyList(),
    blockedCategories: Set<String> = emptySet(),
    searchHistory: List<String>,
    onAddSearchHistory: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onStartSearch: (keyword: String, sortName: String, categories: Set<String>) -> Unit,
    historyStore: ReadingHistoryStore,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalFavorites: () -> Unit,
    onOpenPersonalComments: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfileEditor: () -> Unit,
    onOpenDetails: (String) -> Unit,
    backEnabled: Boolean = true,
) {
    val scrollBehaviors = listOf(
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
        MiuixScrollBehavior(),
    )
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val compactTopBar = LocalConfiguration.current.screenWidthDp < 320

    // Main tabs live in a HorizontalPager driven by Miuix's spring tab animation,
    // like the official sample: the bottom bar selects a tab, the whole page
    // (including its own TopAppBar) slides over with a spring settle, and the
    // floating glass bar stays above the page backdrop.
    val pagerState = rememberPagerState(pageCount = { TAB_COUNT })
    val tabState = remember(pagerState, scope) { MainTabState(pagerState, scope) }
    LaunchedEffect(pagerState.currentPage) { tabState.syncPage() }
    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = PagerNavigationSpringSpec,
    )

    // System back on a non-home tab returns to the home tab (same pattern as the
    // sample's MainScreenBackHandler). Disabled whenever another entry is on top.
    val navEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navEventState,
        isBackEnabled = backEnabled && tabState.selectedTab != TAB_HOME,
        onBackCompleted = { tabState.animateToTab(TAB_HOME) },
    )

    val backdrop = rememberMiuixBackdrop()
    val tabItems = remember {
        listOf(
            GlassNavigationItem(icon = MiuixIcons.Glass.HomeOutline, label = "漫画"),
            GlassNavigationItem(icon = MiuixIcons.Glass.Search, label = "搜索"),
            GlassNavigationItem(icon = MiuixIcons.Glass.ContactsCircle, label = "我的"),
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            GlassNavigationBar(
                items = tabItems,
                selectedIndex = tabState.selectedTab,
                onSelect = { index -> tabState.animateToTab(index) },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
        },
    ) { innerPadding ->
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .pagerGestureOverride(
                        pagerState = pagerState,
                        flingBehavior = flingBehavior,
                        mode = PagerInterceptionMode.CrossAxis,
                        enabled = true,
                    ),
                userScrollEnabled = false,
                pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                verticalAlignment = Alignment.Top,
                flingBehavior = flingBehavior,
                beyondViewportPageCount = 2,
            ) { page ->
                when (page) {
                    TAB_HOME -> TabScaffold(
                        title = if (compactTopBar) "漫画" else AppInfo.APP_NAME,
                        largeTitle = if (compactTopBar) "漫画" else AppInfo.APP_NAME,
                        subtitle = "发现喜欢的作品",
                        scrollBehavior = scrollBehaviors[0],
                        actions = {
                            TopBarActionButton(
                                icon = MiuixIcons.Search,
                                contentDescription = "搜索",
                                onClick = { tabState.animateToTab(TAB_SEARCH) },
                                glassIcon = MiuixIcons.Glass.Search,
                            )
                            TopBarActionButton(
                                icon = MiuixIcons.Settings,
                                contentDescription = "设置",
                                onClick = onOpenSettings,
                                glassIcon = MiuixIcons.Glass.SettingsOutline,
                            )
                        },
                    ) { topInset ->
                        HomeTab(
                            scrollBehavior = scrollBehaviors[0],
                            onOpenSearch = { tabState.animateToTab(TAB_SEARCH) },
                            onOpenComics = onOpenComics,
                            onOpenRank = onOpenRank,
                            onOpenRandom = onOpenRandom,
                            onOpenBoard = onOpenBoard,
                            api = picaApi,
                            apiHost = apiHost,
                            visibleCategories = visibleCategories,
                            extraTopPadding = topInset,
                            extraBottomPadding = bottomInset,
                        )
                    }

                    TAB_SEARCH -> TabScaffold(
                        title = "搜索",
                        largeTitle = "搜索",
                        subtitle = "查找漫画、作者或标签",
                        scrollBehavior = scrollBehaviors[1],
                    ) { topInset ->
                        SearchLanding(
                            scrollBehavior = scrollBehaviors[1],
                            api = picaApi,
                            apiHost = apiHost,
                            blockedCategories = blockedCategories,
                            searchHistory = searchHistory,
                            onAddHistory = onAddSearchHistory,
                            onClearHistory = onClearSearchHistory,
                            onSearch = onStartSearch,
                            extraTopPadding = topInset,
                            extraBottomPadding = bottomInset,
                        )
                    }

                    else -> TabScaffold(
                        title = "我的",
                        largeTitle = "我的",
                        subtitle = if (compactTopBar) "账号与设置" else email.ifBlank { "账号与设置" },
                        scrollBehavior = scrollBehaviors[2],
                        snackbarHost = { SnackbarHost(state = snackbarHostState) },
                    ) { topInset ->
                        MineTab(
                            scrollBehavior = scrollBehaviors[2],
                            email = email,
                            onOpenSettings = onOpenSettings,
                            api = picaApi,
                            apiHost = apiHost,
                            historyStore = historyStore,
                            onOpenHistory = onOpenHistory,
                            onOpenFavorites = onOpenFavorites,
                            onOpenDownloads = onOpenDownloads,
                            onOpenLocalFavorites = onOpenLocalFavorites,
                            onOpenPersonalComments = onOpenPersonalComments,
                            onOpenNotifications = onOpenNotifications,
                            snackbarHostState = snackbarHostState,
                            onOpenProfileEditor = onOpenProfileEditor,
                            onOpenDetails = onOpenDetails,
                            extraTopPadding = topInset,
                            extraBottomPadding = bottomInset,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Scaffold for one pager page: owns the page's own glass top bar (with its own
 * backdrop, so scrolled content blurs behind the bar like the official sample)
 * while the outer scaffold owns the floating glass navigation bar. The page
 * content is drawn behind the top bar and receives the bar height as its top
 * content padding so the first item still starts below the bar.
 */
@Composable
private fun TabScaffold(
    title: String,
    largeTitle: String,
    subtitle: String,
    scrollBehavior: ScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (Dp) -> Unit,
) {
    val topBarBackdrop = rememberMiuixBackdrop()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MiuixTopBar(
                title = title,
                largeTitle = largeTitle,
                subtitle = subtitle,
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = actions,
            )
        },
        snackbarHost = snackbarHost,
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier),
        ) {
            content(topInset)
        }
    }
}

/** Selected tab + spring pager navigation, mirroring the Miuix sample's MainPagerState. */
@Stable
private class MainTabState(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
) {
    var selectedTab by mutableIntStateOf(pagerState.currentPage)
        private set
    private var navJob: Job? = null

    fun animateToTab(targetIndex: Int) {
        if (targetIndex == selectedTab) return
        navJob?.cancel()
        selectedTab = targetIndex
        navJob = scope.launch {
            val myJob = coroutineContext.job
            try {
                pagerState.springAnimateToPage(targetIndex)
            } finally {
                if (navJob === myJob && pagerState.currentPage != targetIndex) {
                    selectedTab = pagerState.currentPage
                }
            }
        }
    }

    fun syncPage() {
        if (pagerState.currentPage != selectedTab) {
            selectedTab = pagerState.currentPage
        }
    }
}

@Composable
private fun HomeTab(
    scrollBehavior: ScrollBehavior,
    onOpenSearch: () -> Unit,
    onOpenComics: (String?) -> Unit,
    onOpenRank: () -> Unit,
    onOpenRandom: () -> Unit,
    onOpenBoard: () -> Unit,
    api: PicaApi,
    apiHost: ApiHost,
    visibleCategories: List<String>,
    extraTopPadding: Dp = 0.dp,
    extraBottomPadding: Dp = 0.dp,
) {
    var categories by remember { mutableStateOf<List<Category>?>(null) }
    var categoryError by remember { mutableStateOf<String?>(null) }
    var categoryReload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val gridColumns = if (compactLayout) 2 else 3

    LaunchedEffect(apiHost, categoryReload) {
        categories = null
        categoryError = null
        try {
            categories = api.fetchCategories()
        } catch (failure: Exception) {
            categoryError = failure.message ?: "加载失败"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp + extraTopPadding, bottom = 28.dp + extraBottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            onClick = onOpenSearch,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            insideMargin = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = MiuixIcons.Search,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "搜索漫画、作者或标签",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val showRank = ComicCategories.isMenuVisible("排行榜", visibleCategories)
        val showBoard = ComicCategories.isMenuVisible("留言板", visibleCategories)
        val showRecent = ComicCategories.isMenuVisible("最近更新", visibleCategories)
        val showRandom = ComicCategories.isMenuVisible("随机本子", visibleCategories)
        if (showRank || showBoard || showRecent || showRandom) {
            Text(
                text = "快捷入口",
                style = MiuixTheme.textStyles.subtitle,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
            ) {
                if (showRank) {
                    QuickEntry(
                        title = "排行榜",
                        summary = "本周热门作品与阅读排行",
                        icon = MiuixIcons.Favorites,
                        onClick = onOpenRank,
                    )
                }
                if (showBoard) {
                    QuickEntry(
                        title = "留言板",
                        summary = "查看站点公告与大家的讨论",
                        icon = MiuixIcons.Messages,
                        onClick = onOpenBoard,
                    )
                }
                if (showRecent) {
                    QuickEntry(
                        title = "最近更新",
                        summary = "按最新上架顺序浏览漫画",
                        icon = MiuixIcons.Recent,
                        onClick = { onOpenComics(null) },
                    )
                }
                if (showRandom) {
                    QuickEntry(
                        title = "随机本子",
                        summary = "试试手气，发现一部没看过的作品",
                        icon = MiuixIcons.Promotions,
                        onClick = onOpenRandom,
                    )
                }
            }
        }

        val data = categories
        val visibleData = if (data == null) {
            null
        } else if (visibleCategories.isEmpty()) {
            data
        } else {
            data.filter { it.title in visibleCategories }
        }
        if (visibleData == null || visibleData.isNotEmpty()) {
            Text(
                text = "分类",
                style = MiuixTheme.textStyles.subtitle,
                color = MiuixTheme.colorScheme.onBackgroundVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        when {
            visibleData == null && categoryError != null -> ErrorStateCard(
                title = "分类加载失败",
                message = categoryError,
                onRetry = { categoryReload++ },
            )

            visibleData == null -> LoadingStateCard("正在加载分类")

            visibleData.isEmpty() -> Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(24.dp),
            ) {
                Text(
                    text = if (data != null && data.isNotEmpty() && visibleCategories.isNotEmpty()) {
                        "没有可显示的分类，可在 设置 → 内容 → 显示的分类 中调整"
                    } else {
                        "暂无分类"
                    },
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                visibleData.chunked(gridColumns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { category ->
                            CategoryCard(
                                category = category,
                                apiHost = apiHost,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenComics(category.title) },
                            )
                        }
                        repeat(gridColumns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: Category,
    apiHost: ApiHost,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(6.dp),
    ) {
        RemoteImage(
            url = category.thumb?.url(apiHost).orEmpty(),
            contentDescription = category.title,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(11.dp)),
        )
        Text(
            text = category.title,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun QuickEntry(
    title: String,
    summary: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    BasicComponent(
        title = title,
        summary = summary,
        startAction = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        },
        endActions = {
            Icon(
                imageVector = MiuixIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun MineTab(
    scrollBehavior: ScrollBehavior,
    email: String,
    onOpenSettings: () -> Unit,
    api: PicaApi,
    apiHost: ApiHost,
    historyStore: ReadingHistoryStore,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalFavorites: () -> Unit,
    onOpenPersonalComments: () -> Unit,
    onOpenNotifications: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onOpenProfileEditor: () -> Unit,
    onOpenDetails: (String) -> Unit,
    extraTopPadding: Dp = 0.dp,
    extraBottomPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var profileLoading by remember { mutableStateOf(true) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var profileReload by remember { mutableIntStateOf(0) }
    var historyEntries by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var historyTotal by remember { mutableIntStateOf(0) }

    LaunchedEffect(apiHost, profileReload) {
        profileLoading = true
        profileError = null
        try {
            val loaded = api.fetchProfile()
            profile = loaded
            AppLog.i("Fetched user profile successfully", loaded.name)
            if (!loaded.isPunched) {
                scope.launch {
                    try {
                        api.punchIn()
                        AppLog.i("Punched in successfully", "Punched in successfully")
                        snackbarHostState.showSnackbar("打卡成功")
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (failure: Exception) {
                        AppLog.e("Failed to punch in", failure)
                    }
                }
            }
        } catch (failure: Exception) {
            profileError = failure.message ?: "加载失败"
        } finally {
            profileLoading = false
        }
    }

    LaunchedEffect(historyStore) {
        runCatching {
            val page = historyStore.queryHistory(1, 2)
            page.entries to historyStore.countHistory()
        }.onSuccess { (entries, count) ->
            historyEntries = entries
            historyTotal = count
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp + extraTopPadding, bottom = 28.dp + extraBottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(18.dp),
        ) {
            val avatarUrl = profile?.avatar?.url(apiHost).orEmpty()
            val avatarSize = if (compactLayout) 44.dp else 56.dp
            val avatarShape = if (compactLayout) RoundedCornerShape(14.dp) else RoundedCornerShape(18.dp)
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (avatarUrl.isNotBlank()) {
                        RemoteImage(
                            url = avatarUrl,
                            contentDescription = profile?.name,
                            modifier = Modifier.size(avatarSize).clip(avatarShape),
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.foreground),
                            contentDescription = null,
                            modifier = Modifier.size(avatarSize).clip(avatarShape),
                        )
                    }
                    Spacer(Modifier.width(if (compactLayout) 10.dp else 14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.name?.takeIf { it.isNotBlank() }
                                ?: email.ifBlank { "本地预览会话" },
                            style = MiuixTheme.textStyles.title4,
                            maxLines = if (compactLayout) 2 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = when {
                                profile != null -> buildString {
                                    val loaded = profile
                                    if (loaded != null) {
                                        if (loaded.title.isNotBlank()) append(loaded.title)
                                        if (loaded.slogan.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(loaded.slogan)
                                        }
                                        if (loaded.level > 0) {
                                            if (isNotEmpty()) append(" · ")
                                            append("Lv.${loaded.level}")
                                        }
                                    }
                                }.ifBlank { email.ifBlank { "已登录" } }
                                profileLoading -> "正在加载个人资料…"
                                profileError != null -> "个人资料加载失败，可点击右侧刷新重试"
                                else -> email.ifBlank { "本地预览会话" }
                            },
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = if (compactLayout) 3 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!compactLayout) {
                        ProfileActions(
                            hasProfile = profile != null,
                            onOpenProfileEditor = onOpenProfileEditor,
                            onRefresh = { profileReload++ },
                        )
                    }
                }
                if (compactLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Spacer(Modifier.weight(1f))
                        ProfileActions(
                            hasProfile = profile != null,
                            onOpenProfileEditor = onOpenProfileEditor,
                            onRefresh = { profileReload++ },
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "收藏漫画",
                summary = "查看在线收藏的漫画",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Favorites,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                endActions = {
                    Icon(
                        imageVector = MiuixIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                },
                onClick = onOpenFavorites,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "下载管理",
                summary = "查看下载任务与离线漫画",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Download,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                endActions = {
                    Icon(
                        imageVector = MiuixIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                },
                onClick = onOpenDownloads,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "本地收藏夹",
                summary = "用文件夹整理保存在本地的收藏",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                endActions = {
                    Icon(
                        imageVector = MiuixIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                },
                onClick = onOpenLocalFavorites,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "我的评论",
                summary = "查看发表过的评论与回复",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Messages,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                endActions = {
                    Icon(
                        imageVector = MiuixIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                },
                onClick = onOpenPersonalComments,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "通知",
                summary = "查看系统与互动通知",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Alarm,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                endActions = {
                    Icon(
                        imageVector = MiuixIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                },
                onClick = onOpenNotifications,
            )
        }

        Text(
            text = "最近浏览",
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
        if (historyEntries.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(18.dp),
            ) {
                Text(
                    text = "还没有浏览记录，打开漫画详情开始阅读吧",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            historyEntries.take(2).forEach { entry ->
                HistoryEntryCard(
                    entry = entry,
                    apiHost = apiHost,
                    onClick = { onOpenDetails(entry.comic.cid) },
                )
            }
            if (historyTotal > 2) {
                TextButton(
                    text = "查看全部最近浏览（$historyTotal）",
                    onClick = onOpenHistory,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(
                        color = Color.Transparent,
                        disabledColor = Color.Transparent,
                        textColor = MiuixTheme.colorScheme.primary,
                        disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                    ),
                )
            }
        }

        Text(
            text = "账号与设置",
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
        ) {
            BasicComponent(
                title = "设置",
                summary = "主题、线路、更新与关于",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                endActions = {
                    Icon(
                        imageVector = MiuixIcons.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                },
                onClick = onOpenSettings,
            )
        }

    }
}

@Composable
private fun ProfileActions(
    hasProfile: Boolean,
    onOpenProfileEditor: () -> Unit,
    onRefresh: () -> Unit,
) {
    if (hasProfile) {
        IconButton(onClick = onOpenProfileEditor) {
            Icon(
                imageVector = MiuixIcons.Edit,
                contentDescription = "编辑资料",
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
    IconButton(onClick = onRefresh) {
        Icon(
            imageVector = MiuixIcons.Refresh,
            contentDescription = "刷新个人资料",
            modifier = Modifier.size(22.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
