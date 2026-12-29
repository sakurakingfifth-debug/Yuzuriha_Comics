package com.yuzuriha.inori.comics.ui.random

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.ComicBlockMode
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
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.glass.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun RandomScreen(
    api: PicaApi,
    apiHost: ApiHost,
    comicBlockMode: ComicBlockMode = ComicBlockMode.detailed,
    scale: Float = 1.0f,
    contentBlocks: ContentBlocks = ContentBlocks(),
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    var comics by remember { mutableStateOf<List<Doc>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            comics = api.fetchRandomComics()
        } catch (failure: Exception) {
            error = failure.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "随机本子",
                largeTitle = "随机本子",
                subtitle = "试试手气，发现一部没看过的作品",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    TopBarActionButton(
                        icon = MiuixIcons.Refresh,
                        contentDescription = "换一批",
                        onClick = { if (!loading) reloadKey++ },
                        glassIcon = MiuixIcons.Glass.Refresh,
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
            val loaded = comics
            val visibleLoaded = remember(loaded, contentBlocks) {
                loaded?.let { contentBlocks.filter(it) }
            }
            when {
                loaded == null && error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "随机本子加载失败",
                        message = error,
                        onRetry = { reloadKey++ },
                    )
                }

                loaded == null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在抽取随机本子")
                }

                loaded.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "没有随机到漫画，点击右上角换一批试试",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                visibleLoaded != null && visibleLoaded.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "随机到的漫画已被屏蔽规则隐藏，点击右上角换一批试试",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                else -> ComicCollection(
                    docs = visibleLoaded.orEmpty(),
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
                    onOpen = { doc ->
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
