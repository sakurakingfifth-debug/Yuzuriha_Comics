package com.yuzuriha.inori.comics.ui.rank

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.ComicBlockMode
import com.yuzuriha.inori.comics.data.ComicRankType
import com.yuzuriha.inori.comics.data.ContentBlocks
import com.yuzuriha.inori.comics.data.Doc
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ComicRowCard
import com.yuzuriha.inori.comics.ui.components.ComicCollection
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun RankScreen(
    api: PicaApi,
    apiHost: ApiHost,
    comicBlockMode: ComicBlockMode = ComicBlockMode.detailed,
    scale: Float = 1.0f,
    contentBlocks: ContentBlocks = ContentBlocks(),
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    var rankName by rememberSaveable { mutableStateOf(ComicRankType.H24.value) }
    val rankType = ComicRankType.entries.firstOrNull { it.value == rankName } ?: ComicRankType.H24
    var docs by remember { mutableStateOf<List<Doc>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val visibleDocs = remember(docs, contentBlocks) { contentBlocks.filter(docs) }
    val scrollBehavior = MiuixScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backdrop = rememberMiuixBackdrop()

    suspend fun load() {
        loading = true
        error = null
        try {
            docs = api.fetchComicRank(rankType)
        } catch (failure: Exception) {
            error = failure.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(rankName) {
        load()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "排行榜",
                largeTitle = "排行榜",
                subtitle = rankType.title,
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) {
                        Modifier.layerBackdrop(backdrop)
                    } else {
                        Modifier
                    },
                )
                .then(Modifier.pageBodyInsets(innerPadding)),
        ) {
            when {
                loading -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在加载排行榜")
                }

                error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "排行榜加载失败",
                        message = error,
                        onRetry = { scope.launch { load() } },
                    )
                }

                visibleDocs.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (docs.isEmpty()) {
                            "暂无上榜漫画"
                        } else {
                            "漫画已被屏蔽规则隐藏，可在 设置 → 内容 → 屏蔽 中调整"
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
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = topInset + 8.dp,
                        end = 16.dp,
                        bottom = 28.dp + bottomInset,
                    ),
                    rankProvider = { index -> index + 1 },
                    onOpen = { doc ->
                        if (doc.uid.isNotBlank()) {
                            onOpenDetails(doc.uid)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("漫画缺少标识")
                            }
                        }
                    },
                    header = {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            GlassDropdownPreference(
                                items = ComicRankType.entries.map { it.title },
                                selectedIndex = ComicRankType.entries.indexOf(rankType),
                                title = "榜单",
                                backdrop = backdrop,
                                summary = "日榜、周榜与月榜",
                                onSelectedIndexChange = { index ->
                                    rankName = ComicRankType.entries[index].value
                                },
                            )
                        }
                    },
                    footer = if (docs.isEmpty()) {
                        {
                            Text(
                                text = "暂无排行数据",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
