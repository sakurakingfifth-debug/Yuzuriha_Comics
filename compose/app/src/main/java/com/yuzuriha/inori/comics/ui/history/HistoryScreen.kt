package com.yuzuriha.inori.comics.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.HistoryEntry
import com.yuzuriha.inori.comics.data.ReadingHistoryStore
import com.yuzuriha.inori.comics.data.ReadingHistoryUtils
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun HistoryScreen(
    store: ReadingHistoryStore,
    apiHost: ApiHost,
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    var entries by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    suspend fun loadFirst() {
        loading = true
        error = null
        try {
            val result = store.queryHistory(1, ReadingHistoryStore.PAGE_SIZE)
            entries = result.entries
            page = 1
            hasMore = result.hasMore
            total = store.countHistory()
        } catch (failure: Exception) {
            error = failure.message ?: "读取阅读历史失败"
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        scope.launch {
            loadingMore = true
            try {
                val next = page + 1
                val result = store.queryHistory(next, ReadingHistoryStore.PAGE_SIZE)
                entries = entries + result.entries
                page = next
                hasMore = result.hasMore
                total = store.countHistory()
            } catch (failure: Exception) {
                snackbarHostState.showSnackbar("加载更多失败：${failure.message ?: "未知错误"}")
            } finally {
                loadingMore = false
            }
        }
    }

    LaunchedEffect(reloadKey) {
        loadFirst()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "最近浏览",
                largeTitle = "最近浏览",
                subtitle = if (total > 0) "共 $total 条" else "保存在本地的阅读历史",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    if (entries.isNotEmpty()) {
                        TopBarActionButton(
                            icon = MiuixIcons.Delete,
                            contentDescription = "清除最近浏览",
                            onClick = { showClearDialog = true },
                            glassIcon = MiuixIcons.Glass.Delete,
                        )
                    }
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
                loading && entries.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在读取最近浏览")
                }

                error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "最近浏览读取失败",
                        message = error,
                        onRetry = { reloadKey++ },
                    )
                }

                entries.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "还没有浏览记录",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = topInset + 8.dp,
                        end = 16.dp,
                        bottom = 28.dp + bottomInset,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(entries, key = { it.comic.cid }) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HistoryEntryCard(
                                entry = entry,
                                apiHost = apiHost,
                                onClick = { onOpenDetails(entry.comic.cid) },
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val removed = runCatching {
                                            store.deleteHistory(entry.comic.cid)
                                        }.isSuccess
                                        reloadKey++
                                        snackbarHostState.showSnackbar(
                                            if (removed) "已删除浏览记录" else "删除失败",
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = "删除记录",
                                    modifier = Modifier.size(22.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                    item(key = "footer") {
                        if (hasMore) {
                            Button(
                                onClick = { loadMore() },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !loadingMore,
                                colors = ButtonDefaults.buttonColors(),
                            ) {
                                Text(
                                    text = if (loadingMore) "加载中…" else "加载更多",
                                    style = MiuixTheme.textStyles.button,
                                )
                            }
                        } else if (total > 0) {
                            Text(
                                text = "共 $total 条浏览记录",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    WindowDialog(
        show = showClearDialog,
        title = "清除最近浏览",
        summary = "确定要清除最近浏览记录吗？",
        onDismissRequest = { showClearDialog = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { showClearDialog = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    showClearDialog = false
                    scope.launch {
                        val cleared = runCatching { store.deleteAllHistory() }.isSuccess
                        reloadKey++
                        snackbarHostState.showSnackbar(
                            if (cleared) "已清除最近浏览" else "清除失败",
                        )
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("确定", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
fun HistoryEntryCard(
    entry: HistoryEntry,
    apiHost: ApiHost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val comic = entry.comic
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteImage(
                url = comic.thumb?.url(apiHost).orEmpty(),
                contentDescription = comic.title,
                modifier = Modifier
                    .width(56.dp)
                    .height(78.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = comic.title.ifBlank { "未命名漫画" },
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = ReadingHistoryUtils.progressLabel(entry.record),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                val time = ReadingHistoryUtils.formatHistoryTimestamp(entry.updatedAt)
                if (time.isNotBlank()) {
                    Text(
                        text = time,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Icon(
                imageVector = MiuixIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
    }
}
