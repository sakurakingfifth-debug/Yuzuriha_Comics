package com.yuzuriha.inori.comics.ui.localfavorites

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.ComicBlockMode
import com.yuzuriha.inori.comics.data.Doc
import com.yuzuriha.inori.comics.data.LocalComic
import com.yuzuriha.inori.comics.data.LocalFolder
import com.yuzuriha.inori.comics.data.LocalFavoritesStore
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
import top.yukonga.miuix.kmp.basic.BasicComponent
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
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.FolderOutline
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun LocalFavoritesScreen(
    store: LocalFavoritesStore,
    apiHost: ApiHost,
    comicBlockMode: ComicBlockMode = ComicBlockMode.detailed,
    scale: Float = 1.0f,
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    var folders by remember { mutableStateOf<List<LocalFolder>>(emptyList()) }
    var comics by remember { mutableStateOf<List<LocalComic>>(emptyList()) }
    var totalCount by remember { mutableIntStateOf(0) }
    var selectedFolderId by remember { mutableIntStateOf(-1) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var showFolderList by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var reopenFolderListAfterCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<LocalFolder?>(null) }
    var deleteTarget by remember { mutableStateOf<LocalFolder?>(null) }
    var showSort by remember { mutableStateOf(false) }
    var sortFolders by remember { mutableStateOf<List<LocalFolder>>(emptyList()) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        loading = true
        error = null
        try {
            val loadedFolders = store.getFoldersWithCount()
            if (selectedFolderId != -1 && loadedFolders.none { it.id == selectedFolderId }) {
                selectedFolderId = -1
            }
            folders = loadedFolders
            totalCount = store.getFavoritedComicCount()
            comics = store.getComics(selectedFolderId.takeIf { it != -1 })
        } catch (failure: Exception) {
            error = failure.message ?: "读取本地收藏夹失败"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(selectedFolderId, reloadKey) {
        load()
    }

    fun moveFolder(from: Int, to: Int) {
        if (from == to || from !in sortFolders.indices || to !in sortFolders.indices) return
        val updated = sortFolders.toMutableList()
        val item = updated.removeAt(from)
        updated.add(to, item)
        sortFolders = updated
        scope.launch {
            runCatching { store.updateFolderOrder(updated.map { it.id }) }
                .onFailure { snackbarHostState.showSnackbar("调整顺序失败") }
            reloadKey++
        }
    }

    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "本地收藏夹",
                largeTitle = "本地收藏夹",
                subtitle = "整理与浏览保存在本地的收藏",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    TopBarActionButton(
                        icon = MiuixIcons.Folder,
                        contentDescription = "收藏夹列表",
                        onClick = { showFolderList = true },
                        glassIcon = MiuixIcons.Glass.FolderOutline,
                    )
                    TopBarActionButton(
                        icon = MiuixIcons.Add,
                        contentDescription = "新建收藏夹",
                        onClick = {
                            reopenFolderListAfterCreate = false
                            showCreate = true
                        },
                        glassIcon = MiuixIcons.Glass.Add,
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
                loading && folders.isEmpty() && comics.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在读取本地收藏夹")
                }

                error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "本地收藏夹读取失败",
                        message = error,
                        onRetry = { reloadKey++ },
                    )
                }

                else -> {
                    val headerContent: @Composable () -> Unit = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FolderChip(
                                    text = "全部（$totalCount）",
                                    selected = selectedFolderId == -1,
                                    onClick = { selectedFolderId = -1 },
                                )
                                folders.forEach { folder ->
                                    FolderChip(
                                        text = "${folder.name}（${folder.comicCount}）",
                                        selected = selectedFolderId == folder.id,
                                        onClick = { selectedFolderId = folder.id },
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    selectedFolder != null ->
                                        "「${selectedFolder.name}」· ${comics.size} 部漫画"

                                    totalCount > 0 -> "全部漫画 · 共 $totalCount 部"
                                    else -> "本地收藏夹"
                                },
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                    val removeAction: (@Composable (Doc) -> Unit)? = if (selectedFolderId != -1) {
                        { doc ->
                            IconButton(
                                onClick = {
                                    val folderId = selectedFolderId
                                    scope.launch {
                                        val removed = runCatching {
                                            store.removeComicFromFolder(doc.uid, folderId)
                                        }.isSuccess
                                        reloadKey++
                                        snackbarHostState.showSnackbar(
                                            if (removed) "已从收藏夹移除" else "移除失败",
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = "从收藏夹移除",
                                    modifier = Modifier.size(22.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    } else {
                        null
                    }
                    if (comics.isEmpty()) {
                        LazyColumn(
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
                            item(key = "header") { headerContent() }
                            item(key = "empty") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    insideMargin = PaddingValues(20.dp),
                                ) {
                                    Column {
                                        Text(
                                            text = if (selectedFolder != null) {
                                                "该收藏夹还没有漫画"
                                            } else {
                                                "还没有本地收藏"
                                            },
                                            style = MiuixTheme.textStyles.title4,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "打开漫画详情页，点击右上角的文件夹图标即可加入收藏夹。",
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        ComicCollection(
                            docs = comics.map { it.toDoc() },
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
                            onOpen = { doc -> onOpenDetails(doc.uid) },
                            itemAction = removeAction,
                            header = headerContent,
                        )
                    }
                }
            }
        }
    }

    WindowDialog(
        show = showFolderList,
        title = "收藏夹",
        onDismissRequest = { showFolderList = false },
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            BasicComponent(
                title = "全部漫画",
                summary = "共 $totalCount 部",
                endActions = {
                    if (selectedFolderId == -1) {
                        Icon(
                            imageVector = MiuixIcons.Ok,
                            contentDescription = "已选择",
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.primary,
                        )
                    }
                },
                onClick = {
                    selectedFolderId = -1
                    showFolderList = false
                },
            )
            folders.forEach { folder ->
                BasicComponent(
                    title = folder.name,
                    summary = "漫画：${folder.comicCount}",
                    endActions = {
                        Row {
                            IconButton(
                                onClick = {
                                    showFolderList = false
                                    renameTarget = folder
                                },
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Edit,
                                    contentDescription = "重命名",
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            IconButton(
                                onClick = {
                                    showFolderList = false
                                    deleteTarget = folder
                                },
                            ) {
                                Icon(
                                    imageVector = MiuixIcons.Delete,
                                    contentDescription = "删除",
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    },
                    onClick = {
                        selectedFolderId = folder.id
                        showFolderList = false
                    },
                )
            }
            BasicComponent(
                title = "新建收藏夹",
                startAction = {
                    Icon(
                        imageVector = MiuixIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
                onClick = {
                    showFolderList = false
                    reopenFolderListAfterCreate = true
                    showCreate = true
                },
            )
            if (folders.size > 1) {
                BasicComponent(
                    title = "调整收藏夹顺序",
                    startAction = {
                        Icon(
                            imageVector = MiuixIcons.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                    onClick = {
                        showFolderList = false
                        sortFolders = folders
                        showSort = true
                    },
                )
            }
        }
    }

    FolderNameDialog(
        show = showCreate,
        title = "新建收藏夹",
        confirmText = "新建",
        onDismissRequest = {
            showCreate = false
            if (reopenFolderListAfterCreate) {
                reopenFolderListAfterCreate = false
                showFolderList = true
            }
        },
        onConfirm = { name ->
            showCreate = false
            val reopen = reopenFolderListAfterCreate
            reopenFolderListAfterCreate = false
            scope.launch {
                val created = runCatching { store.createFolder(name) }.getOrElse { false }
                reloadKey++
                if (reopen) showFolderList = true
                snackbarHostState.showSnackbar(
                    if (created) "已新建「$name」" else "「$name」已存在或创建失败",
                )
            }
        },
    )

    FolderNameDialog(
        show = renameTarget != null,
        title = "重命名收藏夹",
        initialValue = renameTarget?.name.orEmpty(),
        confirmText = "确定",
        onDismissRequest = {
            renameTarget = null
            showFolderList = true
        },
        onConfirm = { name ->
            val target = renameTarget
            renameTarget = null
            if (target == null) {
                showFolderList = true
            } else {
                scope.launch {
                    val renamed = runCatching { store.renameFolder(target.id, name) }.getOrElse { false }
                    reloadKey++
                    showFolderList = true
                    snackbarHostState.showSnackbar(
                        if (renamed) "已重命名为「$name」" else "「$name」已存在或重命名失败",
                    )
                }
            }
        },
    )

    val deleting = deleteTarget
    WindowDialog(
        show = deleting != null,
        title = "删除收藏夹",
        summary = deleting?.let {
            "将删除收藏夹「${it.name}」；其中的漫画若不在其他收藏夹中也会一并移除。"
        },
        onDismissRequest = {
            deleteTarget = null
            showFolderList = true
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    deleteTarget = null
                    showFolderList = true
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    val target = deleteTarget
                    deleteTarget = null
                    if (target != null) {
                        scope.launch {
                            val removed = runCatching { store.deleteFolder(target.id) }.isSuccess
                            if (selectedFolderId == target.id) selectedFolderId = -1
                            reloadKey++
                            showFolderList = true
                            snackbarHostState.showSnackbar(if (removed) "已删除收藏夹" else "删除失败")
                        }
                    } else {
                        showFolderList = true
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("删除", style = MiuixTheme.textStyles.button)
            }
        }
    }

    WindowDialog(
        show = showSort,
        title = "调整收藏夹顺序",
        onDismissRequest = {
            showSort = false
            showFolderList = true
        },
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            sortFolders.forEachIndexed { index, folder ->
                BasicComponent(
                    title = folder.name,
                    summary = "第 ${index + 1} 个",
                    endActions = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                text = "上移",
                                onClick = { moveFolder(index, index - 1) },
                                enabled = index > 0,
                                colors = ButtonDefaults.textButtonColors(
                                    color = Color.Transparent,
                                    disabledColor = Color.Transparent,
                                    textColor = MiuixTheme.colorScheme.primary,
                                    disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                                ),
                            )
                            TextButton(
                                text = "下移",
                                onClick = { moveFolder(index, index + 1) },
                                enabled = index < sortFolders.lastIndex,
                                colors = ButtonDefaults.textButtonColors(
                                    color = Color.Transparent,
                                    disabledColor = Color.Transparent,
                                    textColor = MiuixTheme.colorScheme.primary,
                                    disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                                ),
                            )
                        }
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    showSort = false
                    showFolderList = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("完成", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun FolderChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MiuixTheme.colorScheme.onPrimary
    } else {
        MiuixTheme.colorScheme.onSurface
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
