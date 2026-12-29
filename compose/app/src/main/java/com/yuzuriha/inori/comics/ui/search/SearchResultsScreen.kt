package com.yuzuriha.inori.comics.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.ComicBlockMode
import com.yuzuriha.inori.comics.data.ContentBlocks
import com.yuzuriha.inori.comics.data.ComicSortType
import com.yuzuriha.inori.comics.data.Doc
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ComicRowCard
import com.yuzuriha.inori.comics.ui.components.ComicCollection
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.PageSelector
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.icon.glass.Sort
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun SearchResultsScreen(
    keyword: String,
    initialSortName: String,
    categories: Set<String> = emptySet(),
    api: PicaApi,
    apiHost: ApiHost,
    comicBlockMode: ComicBlockMode = ComicBlockMode.detailed,
    scale: Float = 1.0f,
    pagination: Boolean = true,
    contentBlocks: ContentBlocks = ContentBlocks(),
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    var sortName by rememberSaveable {
        mutableStateOf(
            ComicSortType.entries.firstOrNull { it.value == initialSortName }?.value
                ?: ComicSortType.dd.value,
        )
    }
    val sortType = ComicSortType.entries.firstOrNull { it.value == sortName } ?: ComicSortType.dd
    var docs by remember { mutableStateOf<List<Doc>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var pages by remember { mutableIntStateOf(1) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var hasLoaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }
    var scrollResetKey by remember { mutableIntStateOf(0) }
    val visibleDocs = remember(docs, contentBlocks) { contentBlocks.filter(docs) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val pagePadding = if (compactLayout) 12.dp else 16.dp
    // The collapsed top bar only has ~70dp for the subtitle at 205dp, so compact
    // windows get a shortened form: keyword (at most 4 chars) plus "N类" when the
    // search is restricted to categories. Regular widths keep the full wording.
    val resultSubtitle = if (compactLayout) {
        if (categories.isEmpty()) {
            if (keyword.length > 4) keyword.take(4) + "…" else keyword
        } else {
            val shortKeyword = if (keyword.length > 2) keyword.take(2) + "…" else keyword
            "$shortKeyword·${categories.size}类"
        }
    } else {
        if (categories.isEmpty()) keyword else "$keyword · 已限定 ${categories.size} 个分类"
    }

    suspend fun loadPage(target: Int) {
        loading = true
        error = null
        docs = emptyList()
        hasLoaded = false
        try {
            val result = api.searchComics(
                keyword = keyword,
                page = target,
                sort = sortType,
                categories = categories,
            )
            docs = result.docs.map { it.toDoc() }
            page = result.page.coerceAtLeast(target)
            pages = result.pages.coerceAtLeast(1)
            total = result.total
            hasLoaded = true
            scrollResetKey++
        } catch (failure: Exception) {
            error = failure.message ?: "搜索失败"
        } finally {
            loading = false
        }
    }

    suspend fun loadFirst() = loadPage(1)

    fun goToPage(target: Int) {
        if (loading || target < 1 || target > pages || target == page) return
        scope.launch { loadPage(target) }
    }

    val notifyInvalidPage: () -> Unit = {
        scope.launch { snackbarHostState.showSnackbar("跳转页码不正确") }
    }

    fun loadMore() {
        if (loading || loadingMore || page >= pages) return
        scope.launch {
            loadingMore = true
            try {
                val nextPage = page + 1
                val result = api.searchComics(
                    keyword = keyword,
                    page = nextPage,
                    sort = sortType,
                    categories = categories,
                )
                docs = docs + result.docs.map { it.toDoc() }
                page = result.page.coerceAtLeast(nextPage)
                pages = result.pages.coerceAtLeast(pages)
                total = result.total
            } catch (failure: Exception) {
                snackbarHostState.showSnackbar("加载更多失败：${failure.message ?: "未知错误"}")
            } finally {
                loadingMore = false
            }
        }
    }

    LaunchedEffect(keyword, sortName) {
        loadFirst()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "搜索",
                largeTitle = "搜索",
                subtitle = resultSubtitle,
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    TopBarActionButton(
                        icon = MiuixIcons.Sort,
                        contentDescription = "排序",
                        onClick = { showSortDialog = true },
                        glassIcon = MiuixIcons.Glass.Sort,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding)),
        ) {
            when {
                loading && !hasLoaded -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                        .padding(horizontal = pagePadding, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在搜索「$keyword」")
                }

                error != null -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                        .padding(horizontal = pagePadding, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "搜索失败",
                        message = error,
                        onRetry = { scope.launch { loadFirst() } },
                    )
                }

                hasLoaded && visibleDocs.isEmpty() && (pagination || page >= pages) -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                        .padding(if (compactLayout) 16.dp else 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactLayout) 12.dp else 16.dp),
                ) {
                    if (pagination && pages > 1) {
                        PageSelector(
                            currentPage = page,
                            pages = pages,
                            onPageChange = { goToPage(it) },
                            onInvalidPage = notifyInvalidPage,
                            enabled = !loading,
                        )
                    }
                    Text(
                        text = if (docs.isEmpty()) {
                            "没有找到相关漫画"
                        } else {
                            "搜索结果已被屏蔽规则隐藏，可在 设置 → 内容 → 屏蔽 中调整"
                        },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                else -> ComicCollection(
                    docs = visibleDocs,
                    apiHost = apiHost,
                    simpleMode = comicBlockMode == ComicBlockMode.simple,
                    scale = scale,
                    resetScrollKey = scrollResetKey,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = pagePadding,
                        top = topInset + 8.dp,
                        end = pagePadding,
                        bottom = (if (compactLayout) 24.dp else 28.dp) + bottomInset,
                    ),
                    onOpen = { doc ->
                        if (doc.uid.isNotBlank()) {
                            onOpenDetails(doc.uid)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("漫画缺少标识")
                            }
                        }
                    },
                    header = if (pagination) {
                        {
                            PageSelector(
                                currentPage = page,
                                pages = pages,
                                onPageChange = { goToPage(it) },
                                onInvalidPage = notifyInvalidPage,
                                enabled = !loading,
                            )
                        }
                    } else {
                        null
                    },
                    footer = if (pagination) {
                        {
                            PageSelector(
                                currentPage = page,
                                pages = pages,
                                onPageChange = { goToPage(it) },
                                onInvalidPage = notifyInvalidPage,
                                enabled = !loading,
                            )
                        }
                    } else {
                        {
                            if (page < pages) {
                                Button(
                                    onClick = { loadMore() },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !loadingMore,
                                    colors = ButtonDefaults.buttonColors(),
                                ) {
                                    Text(
                                        text = if (loadingMore) "加载中…" else "加载更多（$page / $pages）",
                                        style = MiuixTheme.textStyles.button,
                                    )
                                }
                            } else if (total > 0) {
                                Text(
                                    text = "共找到 $total 部作品",
                                    style = MiuixTheme.textStyles.footnote2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    WindowDialog(
        show = showSortDialog,
        title = "排序方式",
        onDismissRequest = { showSortDialog = false },
    ) {
        Column {
            ComicSortType.entries.forEach { option ->
                BasicComponent(
                    title = option.title,
                    endActions = {
                        if (option == sortType) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "已选择",
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        sortName = option.value
                        showSortDialog = false
                    },
                    insideMargin = if (compactLayout) {
                        PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                    } else {
                        PaddingValues(16.dp)
                    },
                )
            }
        }
    }
}
