@file:Suppress("DEPRECATION")

package com.yuzuriha.inori.comics.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.ComicSortType
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Clear
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchLanding(
    scrollBehavior: ScrollBehavior,
    api: PicaApi,
    apiHost: ApiHost,
    searchHistory: List<String>,
    onAddHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSearch: (keyword: String, sortName: String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(ComicSortType.dd.value) }
    val sortType = ComicSortType.entries.firstOrNull { it.value == sortName } ?: ComicSortType.dd
    var showSortDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var hotWords by remember { mutableStateOf<List<String>?>(null) }
    var hotError by remember { mutableStateOf<String?>(null) }
    var hotReload by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(apiHost, hotReload) {
        hotWords = null
        hotError = null
        try {
            hotWords = api.fetchHotSearchWords()
        } catch (failure: Exception) {
            hotError = failure.message ?: "加载失败"
        }
    }

    fun submit(keyword: String = query) {
        if (keyword.isEmpty()) return
        focusManager.clearFocus()
        query = keyword
        onAddHistory(keyword)
        onSearch(keyword, sortType.value)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                cornerRadius = 24.dp,
                insideMargin = DpSize(18.dp, 14.dp),
                label = "搜索",
                useLabelAsPlaceholder = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                trailingIcon = {
                    IconButton(
                        onClick = { submit() },
                        enabled = query.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Search,
                            contentDescription = "搜索",
                            modifier = Modifier.size(22.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                },
            )
            Spacer(Modifier.width(10.dp))
            IconButton(
                onClick = { showSortDialog = true },
                minWidth = 48.dp,
                minHeight = 48.dp,
                cornerRadius = 24.dp,
                backgroundColor = if (sortType != ComicSortType.dd) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Icon(
                    imageVector = MiuixIcons.Filter,
                    contentDescription = "筛选",
                    modifier = Modifier.size(22.dp),
                    tint = if (sortType != ComicSortType.dd) {
                        MiuixTheme.colorScheme.onPrimary
                    } else {
                        MiuixTheme.colorScheme.onSurface
                    },
                )
            }
        }
        if (sortType != ComicSortType.dd) {
            Text(
                text = "排序：${sortType.title}",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        if (searchHistory.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "搜索历史",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 4.dp),
                )
                IconButton(
                    onClick = { showClearHistoryDialog = true },
                    minWidth = 40.dp,
                    minHeight = 40.dp,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Clear,
                        contentDescription = "清除搜索历史",
                        modifier = Modifier.size(21.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                searchHistory.forEach { word ->
                    SearchChip(text = word) { submit(word) }
                }
            }
        }

        Text(
            text = "热门搜索",
            style = MiuixTheme.textStyles.subtitle,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
        when {
            hotWords == null && hotError != null -> ErrorStateCard(
                title = "热门搜索加载失败",
                message = hotError,
                onRetry = { hotReload++ },
            )

            hotWords == null -> LoadingStateCard("正在加载热门搜索")

            hotWords != null && hotWords!!.isEmpty() -> Text(
                text = "暂无热门搜索",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            else -> FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                hotWords!!.forEach { word ->
                    SearchChip(text = word) { submit(word) }
                }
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
                )
            }
        }
    }

    WindowDialog(
        show = showClearHistoryDialog,
        title = "清除",
        summary = "确定要清除所有搜索历史吗？",
        onDismissRequest = { showClearHistoryDialog = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { showClearHistoryDialog = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    showClearHistoryDialog = false
                    onClearHistory()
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
private fun SearchChip(
    text: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            maxLines = 1,
        )
    }
}
