package com.yuzuriha.inori.comics.ui.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.data.ComicCategories
import com.yuzuriha.inori.comics.data.ContentBlockRepository
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.SelectionPill
import com.yuzuriha.inori.comics.ui.components.TextInputDialog
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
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
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockSettingsScreen(
    repository: ContentBlockRepository,
    onBack: () -> Unit,
) {
    val blocks by repository.blocks.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showWordDialog by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tabs = listOf("分类", "标签", "标题关键词")
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "屏蔽",
                largeTitle = "屏蔽",
                subtitle = "分类 / 标签 / 标题关键词",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding))
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = if (compactLayout) 12.dp else 16.dp)
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (compactLayout) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { index, title ->
                        SelectionPill(
                            text = title,
                            selected = tab == index,
                            compact = true,
                            onClick = { tab = index },
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { index, title ->
                        val selected = tab == index
                        SelectionPill(
                            text = title,
                            selected = selected,
                            modifier = Modifier.weight(1f),
                            onClick = { tab = index },
                        )
                    }
                }
            }
            when (tab) {
                0 -> {
                    Text(
                        text = "点击屏蔽或取消屏蔽分类；含有已屏蔽分类的漫画会在列表、排行、搜索与随机本子中隐藏（已屏蔽 ${blocks.blacklist.size} 个）。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = if (compactLayout) {
                            2
                        } else {
                            (maxWidth.value / 180f).toInt().coerceIn(2, 6)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp + innerPadding.calculateBottomPadding()),
                            verticalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 8.dp),
                        ) {
                            items(ComicCategories.ALL, key = { it }) { category ->
                                val blocked = category in blocks.blacklist
                                SelectionPill(
                                    text = category,
                                    selected = blocked,
                                    modifier = Modifier.fillMaxWidth(),
                                    compact = compactLayout,
                                    onClick = {
                                        val updated = if (blocked) {
                                            blocks.blacklist - category
                                        } else {
                                            blocks.blacklist + category
                                        }
                                        scope.launch { repository.setBlacklist(updated.toList()) }
                                    },
                                )
                            }
                        }
                    }
                }

                1 -> BlockListSection(
                    label = "标签",
                    items = blocks.blockedTags.toList(),
                    emptyText = "还没有屏蔽的标签",
                    addText = "添加标签",
                    onAdd = { showTagDialog = true },
                    compact = compactLayout,
                    bottomInset = innerPadding.calculateBottomPadding(),
                    onDelete = { value ->
                        scope.launch {
                            runCatching { repository.deleteTag(value) }
                                .onSuccess { snackbarHostState.showSnackbar("已移除标签：$value") }
                                .onFailure {
                                    snackbarHostState.showSnackbar("移除失败：${it.message ?: "未知错误"}")
                                }
                        }
                    },
                )

                else -> BlockListSection(
                    label = "关键词",
                    items = blocks.blockedWords,
                    emptyText = "还没有屏蔽的关键词",
                    addText = "添加关键词",
                    onAdd = { showWordDialog = true },
                    compact = compactLayout,
                    bottomInset = innerPadding.calculateBottomPadding(),
                    onDelete = { value ->
                        scope.launch {
                            runCatching { repository.deleteWord(value) }
                                .onSuccess { snackbarHostState.showSnackbar("已移除关键词：$value") }
                                .onFailure {
                                    snackbarHostState.showSnackbar("移除失败：${it.message ?: "未知错误"}")
                                }
                        }
                    },
                )
            }
        }
    }

    TextInputDialog(
        show = showTagDialog,
        title = "添加标签",
        label = "输入标签（2~20个字符）",
        confirmText = "添加",
        validate = { value ->
            when {
                value.length !in 2..20 -> "标签长度应为2~20个字符"
                value in blocks.blockedTags -> "「$value」已存在"
                else -> null
            }
        },
        onDismissRequest = { showTagDialog = false },
        onConfirm = { value ->
            showTagDialog = false
            scope.launch {
                runCatching { repository.insertTag(value) }
                    .onSuccess { snackbarHostState.showSnackbar("已添加标签：$value") }
                    .onFailure {
                        snackbarHostState.showSnackbar("添加失败：${it.message ?: "未知错误"}")
                    }
            }
        },
    )

    TextInputDialog(
        show = showWordDialog,
        title = "添加关键词",
        label = "输入关键词（2~20个字符）",
        confirmText = "添加",
        validate = { value ->
            when {
                value.length !in 2..20 -> "关键词长度应为2~20个字符"
                value in blocks.blockedWords -> "「$value」已存在"
                else -> null
            }
        },
        onDismissRequest = { showWordDialog = false },
        onConfirm = { value ->
            showWordDialog = false
            scope.launch {
                runCatching { repository.insertWord(value) }
                    .onSuccess { snackbarHostState.showSnackbar("已添加关键词：$value") }
                    .onFailure {
                        snackbarHostState.showSnackbar("添加失败：${it.message ?: "未知错误"}")
                    }
            }
        },
    )
}

@Composable
private fun BlockListSection(
    label: String,
    items: List<String>,
    emptyText: String,
    addText: String,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit,
    compact: Boolean = false,
    bottomInset: Dp = 0.dp,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "已屏蔽 ${items.size} 个$label",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Button(
                    onClick = onAdd,
                    modifier = Modifier.align(Alignment.End),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(addText, style = MiuixTheme.textStyles.button)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "已屏蔽 ${items.size} 个$label",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                )
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(addText, style = MiuixTheme.textStyles.button)
                }
            }
        }
        if (items.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(if (compact) 16.dp else 24.dp),
            ) {
                Text(
                    text = emptyText,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp + bottomInset),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items, key = { it }) { value ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (compact) 12.dp else 20.dp,
                                    end = if (compact) 4.dp else 8.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = value,
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                            )
                            IconButton(onClick = { onDelete(value) }) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = "删除$label $value",
                                    modifier = Modifier.size(22.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
