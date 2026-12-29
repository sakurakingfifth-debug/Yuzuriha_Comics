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
import com.yuzuriha.inori.comics.data.ComicRankType
import com.yuzuriha.inori.comics.data.Doc
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ComicRowCard
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun RankScreen(
    api: PicaApi,
    apiHost: ApiHost,
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    var rankName by rememberSaveable { mutableStateOf(ComicRankType.H24.value) }
    val rankType = ComicRankType.entries.firstOrNull { it.value == rankName } ?: ComicRankType.H24
    var docs by remember { mutableStateOf<List<Doc>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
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
            TopAppBar(
                title = "排行榜",
                largeTitle = "排行榜",
                subtitle = rankType.title,
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(
                    if (backdrop != null) {
                        Modifier.layerBackdrop(backdrop)
                    } else {
                        Modifier
                    },
                ),
        ) {
            when {
                loading -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在加载排行榜")
                }

                error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "排行榜加载失败",
                        message = error,
                        onRetry = { scope.launch { load() } },
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = 28.dp,
                    ),
                ) {
                    item(key = "selector") {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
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
                    }
                    if (docs.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = "暂无排行数据",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            docs,
                            key = { index, doc -> "${doc.uid.ifBlank { doc.id ?: doc.title }}-$index" },
                        ) { index, doc ->
                            ComicRowCard(
                                doc = doc,
                                apiHost = apiHost,
                                rank = index + 1,
                                modifier = Modifier.padding(bottom = 10.dp),
                                onClick = {
                                    if (doc.uid.isNotBlank()) {
                                        onOpenDetails(doc.uid)
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("漫画缺少标识")
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
