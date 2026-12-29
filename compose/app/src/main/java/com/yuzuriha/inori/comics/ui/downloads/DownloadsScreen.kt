package com.yuzuriha.inori.comics.ui.downloads

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.ComicArchive
import com.yuzuriha.inori.comics.data.ComicExportType
import com.yuzuriha.inori.comics.data.ComicPdfExporter
import com.yuzuriha.inori.comics.data.DownloadExportSaver
import com.yuzuriha.inori.comics.data.DownloadListUtils
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.DownloadSource
import com.yuzuriha.inori.comics.data.DownloadStatus
import com.yuzuriha.inori.comics.data.DownloadSpeedUtils
import com.yuzuriha.inori.comics.data.DownloadTask
import com.yuzuriha.inori.comics.data.DownloadTaskSortOrder
import com.yuzuriha.inori.comics.data.DownloadUtils
import com.yuzuriha.inori.comics.data.LocalComicImportException
import com.yuzuriha.inori.comics.data.LocalComicImporter
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.LocalGlassTopBar
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Clear
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Import
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Replace
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.icon.extended.Tasks
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.Clear
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Import
import top.yukonga.miuix.kmp.icon.glass.Replace
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.icon.glass.SelectAll
import top.yukonga.miuix.kmp.icon.glass.Sort
import top.yukonga.miuix.kmp.icon.glass.Tasks
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlin.math.roundToInt

@Composable
fun DownloadsScreen(
    downloads: DownloadManager,
    apiHost: ApiHost,
    sortOrderName: String,
    onSortOrderChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenReader: (DownloadTask) -> Unit,
    onOpenDetails: (String) -> Unit,
    onCheckDownloadStorage: suspend () -> String?,
) {
    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    val downloadSpeed by downloads.speed.collectAsStateWithLifecycle()
    val sortOrder = DownloadTaskSortOrder.fromName(sortOrderName)
    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var exporting by remember { mutableStateOf<ComicExportType?>(null) }
    var contextTask by remember { mutableStateOf<DownloadTask?>(null) }
    var contextMenuVisible by remember { mutableStateOf(false) }
    var contextAnchor by remember { mutableStateOf(Offset.Zero) }
    var contextMenuAlign by remember { mutableStateOf(PopupPositionProvider.Align.TopEnd) }
    var contextOrigin by remember { mutableStateOf(Offset.Zero) }
    var storageError by remember { mutableStateOf<String?>(null) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    LaunchedEffect(Unit) {
        storageError = runCatching { onCheckDownloadStorage() }.getOrNull()
    }
    var importing by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null && !importing) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            importing = true
            scope.launch {
                val message = try {
                    val task = withContext(Dispatchers.IO) {
                        LocalComicImporter.importTree(
                            context = context,
                            treeUri = uri,
                            storage = downloads.storage,
                            existingTitles = downloads.tasks.value.map { it.comic.title },
                        )
                    }
                    downloads.addImportedTask(task)
                    "导入成功"
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (failure: LocalComicImportException) {
                    failure.message ?: "导入失败"
                } catch (failure: Exception) {
                    AppLog.e("Import local comic failed", failure)
                    "导入失败"
                } finally {
                    importing = false
                }
                snackbarHostState.showSnackbar(message)
            }
        }
    }
    val startImport: () -> Unit = {
        if (!importing) importLauncher.launch(null)
    }
    val displayedTasks = DownloadListUtils.displayTasks(tasks, sortOrder, query)
    val selectedTasks = displayedTasks.filter { it.comic.id in selectedIds }
    val canExport = selectedIds.isNotEmpty() &&
        selectedTasks.size == selectedIds.size &&
        selectedTasks.all { it.status == DownloadStatus.completed.name }

    fun exitSelection() {
        selecting = false
        selectedIds = emptySet()
    }

    fun exitSearch() {
        searching = false
        query = ""
    }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun openContextMenu(
        task: DownloadTask,
        anchor: Offset,
        trigger: String,
        align: PopupPositionProvider.Align,
    ) {
        contextTask = task
        contextAnchor = anchor
        contextMenuAlign = align
        contextMenuVisible = true
        AppLog.d(
            "Download context menu",
            "open task=${task.comic.id} trigger=$trigger " +
                "anchor=${anchor.x.roundToInt()},${anchor.y.roundToInt()}",
        )
    }

    fun handleContextAction(action: String, task: DownloadTask) {
        AppLog.d("Download context menu", "action=$action task=${task.comic.id}")
        when (action) {
            "copy" -> {
                val title = task.comic.title
                clipboard?.setPrimaryClip(ClipData.newPlainText("comic_title", title))
                notify("已复制")
            }

            "select" -> {
                selecting = true
                selectedIds = selectedIds + task.comic.id
            }

            "details" -> {
                if (task.source == DownloadSource.IMPORT) {
                    notify("导入漫画没有详情")
                } else {
                    onOpenDetails(task.comic.id)
                }
            }

            "delete" -> pendingDelete = task
        }
    }

    fun exportSelected(type: ComicExportType) {
        if (exporting != null) return
        val targets = displayedTasks.filter { it.comic.id in selectedIds }
        if (targets.isEmpty() || targets.any { it.status != DownloadStatus.completed.name }) return
        exporting = type
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                try {
                    val tempDir = File(context.cacheDir, "export_temp")
                    tempDir.deleteRecursively()
                    if (!tempDir.mkdirs()) throw IOException("无法创建导出临时目录")
                    val sourceCacheRoot = File(context.cacheDir, "export_src")
                    sourceCacheRoot.deleteRecursively()
                    var saved = 0
                    var missing = 0
                    var failed = 0
                    for (task in targets) {
                        val legalTitle = DownloadUtils.legalizeFilename(task.comic.title)
                        val sourceDir = downloads.storage.materializeDirectory(
                            legalTitle,
                            File(sourceCacheRoot, legalTitle),
                        )
                        if (sourceDir == null || !sourceDir.isDirectory) {
                            missing++
                            continue
                        }
                        val fileName = DownloadListUtils.exportFileName(task.comic.title, type)
                        val outputFile = File(tempDir, fileName)
                        try {
                            when (type) {
                                ComicExportType.zip -> ComicArchive.zipFolder(sourceDir, outputFile)
                                ComicExportType.pdf -> ComicPdfExporter.exportPdf(sourceDir, outputFile)
                            }
                            val savedOk = DownloadExportSaver.saveToDownloads(
                                context = context,
                                sourceFile = outputFile,
                                fileName = fileName,
                                mimeType = type.mimeType,
                            )
                            if (savedOk) saved++ else failed++
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (failure: Exception) {
                            AppLog.e("Export comics failed", failure)
                            failed++
                        } finally {
                            outputFile.delete()
                        }
                    }
                    sourceCacheRoot.deleteRecursively()
                    tempDir.deleteRecursively()
                    when {
                        saved == targets.size -> "导出成功"
                        saved > 0 -> "已导出 $saved 个，${targets.size - saved} 个失败"
                        missing > 0 && failed == 0 -> "无法读取下载文件，请检查下载位置权限"
                        else -> "导出失败"
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (failure: Exception) {
                    AppLog.e("Export comics failed", failure)
                    "导出失败"
                }
            }
            exporting = null
            exitSelection()
            snackbarHostState.showSnackbar(outcome)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { contextOrigin = it.positionInWindow() },
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = when {
                    selecting && compactLayout -> "已选 ${selectedIds.size}"
                    selecting -> "已选择 ${selectedIds.size} 项"
                    else -> "下载管理"
                },
                largeTitle = when {
                    selecting && compactLayout -> "已选 ${selectedIds.size}"
                    selecting -> "已选择 ${selectedIds.size} 项"
                    else -> "下载管理"
                },
                subtitle = when {
                    selecting -> "已选任务"
                    importing -> "正在导入本地漫画…"
                    exporting != null -> "正在导出 ${exporting?.extension?.uppercase(Locale.ROOT)}…"
                    tasks.isEmpty() -> "本地下载与导入"
                    query.isNotBlank() -> "共 ${tasks.size} 个任务 · 匹配 ${displayedTasks.size} 个"
                    else -> "共 ${tasks.size} 个任务"
                },
                navigationIcon = {
                    when {
                        selecting -> TopBarActionButton(
                            icon = MiuixIcons.Close,
                            contentDescription = "取消选择",
                            onClick = { exitSelection() },
                            glassIcon = MiuixIcons.Glass.Close,
                        )

                        searching -> TopBarActionButton(
                            icon = MiuixIcons.Back,
                            contentDescription = "退出搜索",
                            onClick = { exitSearch() },
                            glassIcon = MiuixIcons.Glass.Back,
                        )

                        else -> BackButton(onClick = onBack)
                    }
                },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    if (!compactLayout) {
                        if (selecting) {
                            TopBarActionButton(
                                icon = MiuixIcons.Clear,
                                contentDescription = "取消全选",
                                onClick = { selectedIds = emptySet() },
                                glassIcon = MiuixIcons.Glass.Clear,
                            )
                            TopBarActionButton(
                                icon = MiuixIcons.SelectAll,
                                contentDescription = "全选",
                                onClick = {
                                    selectedIds = displayedTasks.map { it.comic.id }.toSet()
                                },
                                glassIcon = MiuixIcons.Glass.SelectAll,
                            )
                            TopBarActionButton(
                                icon = MiuixIcons.Replace,
                                contentDescription = "反选",
                                onClick = {
                                    val all = displayedTasks.map { it.comic.id }.toSet()
                                    selectedIds = all - selectedIds
                                },
                                glassIcon = MiuixIcons.Glass.Replace,
                            )
                        } else {
                            if (!searching) {
                                TopBarActionButton(
                                    icon = MiuixIcons.Search,
                                    contentDescription = "按标题筛选",
                                    onClick = { searching = true },
                                    glassIcon = MiuixIcons.Glass.Search,
                                )
                                if (LocalGlassTopBar.current) {
                                    GlassIconButton(onClick = startImport) {
                                        if (importing) {
                                            CircularProgressIndicator(size = 20.dp, strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = MiuixIcons.Glass.Import,
                                                contentDescription = "导入漫画",
                                                modifier = Modifier.size(28.dp),
                                                tint = MiuixTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                } else {
                                    IconButton(
                                        onClick = startImport,
                                        minWidth = 40.dp,
                                        minHeight = 40.dp,
                                    ) {
                                        if (importing) {
                                            CircularProgressIndicator(size = 20.dp, strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                imageVector = MiuixIcons.Import,
                                                contentDescription = "导入漫画",
                                                modifier = Modifier.size(24.dp),
                                                tint = MiuixTheme.colorScheme.onBackground,
                                            )
                                        }
                                    }
                                }
                            }
                            TopBarActionButton(
                                icon = MiuixIcons.Sort,
                                contentDescription = "排序",
                                onClick = { showSortDialog = true },
                                glassIcon = MiuixIcons.Glass.Sort,
                            )
                            TopBarActionButton(
                                icon = MiuixIcons.Tasks,
                                contentDescription = "批量选择",
                                onClick = {
                                    selecting = true
                                    selectedIds = emptySet()
                                },
                                glassIcon = MiuixIcons.Glass.Tasks,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (selecting) {
                SelectionBottomBar(
                    exporting = exporting,
                    compact = compactLayout,
                    canExport = canExport && exporting == null,
                    canDelete = selectedIds.isNotEmpty() && exporting == null,
                    onExportPdf = { exportSelected(ComicExportType.pdf) },
                    onExportZip = { exportSelected(ComicExportType.zip) },
                    onDelete = { if (selectedIds.isNotEmpty()) showBatchDeleteDialog = true },
                )
            }
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding)),
        ) {
            if (compactLayout) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topInset)
                        .padding(horizontal = 12.dp)
                        .padding(top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (selecting) {
                        CompactActionButton(MiuixIcons.Clear, "取消全选", Modifier.weight(1f)) {
                            selectedIds = emptySet()
                        }
                        CompactActionButton(MiuixIcons.SelectAll, "全选", Modifier.weight(1f)) {
                            selectedIds = displayedTasks.map { it.comic.id }.toSet()
                        }
                        CompactActionButton(MiuixIcons.Replace, "反选", Modifier.weight(1f)) {
                            val all = displayedTasks.map { it.comic.id }.toSet()
                            selectedIds = all - selectedIds
                        }
                    } else {
                        if (!searching) {
                            CompactActionButton(MiuixIcons.Search, "按标题筛选", Modifier.weight(1f)) {
                                searching = true
                            }
                            CompactActionButton(
                                MiuixIcons.Import,
                                "导入漫画",
                                Modifier.weight(1f),
                                onClick = startImport,
                            )
                        }
                        CompactActionButton(MiuixIcons.Sort, "排序", Modifier.weight(1f)) {
                            showSortDialog = true
                        }
                        CompactActionButton(MiuixIcons.Tasks, "批量选择", Modifier.weight(1f)) {
                            selecting = true
                            selectedIds = emptySet()
                        }
                    }
                }
            }
            if (searching && !selecting) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topInset)
                        .padding(horizontal = 16.dp)
                        .padding(top = 4.dp, bottom = 8.dp),
                    cornerRadius = 24.dp,
                    insideMargin = DpSize(18.dp, 14.dp),
                    label = "按标题筛选",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = MiuixIcons.Clear,
                                    contentDescription = "清空筛选",
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    },
                )
            }
            if (storageError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topInset)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.errorContainer.copy(alpha = 0.6f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "下载位置访问权限已失效",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "请到设置 → 下载路径重新选择同一文件夹，或恢复默认位置",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    tasks.isEmpty() -> DownloadsEmptyState(
                        importing = importing,
                        onImport = startImport,
                    )

                    displayedTasks.isEmpty() -> FilteredEmptyState(
                        onClear = { query = "" },
                    )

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
                        items(displayedTasks, key = { it.comic.id }) { task ->
                            DownloadTaskCard(
                                task = task,
                                coverUrl = downloads.coverUrl(task),
                                apiHost = apiHost,
                                downloadSpeed = downloadSpeed,
                                selecting = selecting,
                                selected = task.comic.id in selectedIds,
                                onToggleSelect = {
                                    selectedIds = if (task.comic.id in selectedIds) {
                                        selectedIds - task.comic.id
                                    } else {
                                        selectedIds + task.comic.id
                                    }
                                },
                                onPause = { downloads.pause(task.comic.id) },
                                onResume = { downloads.resume(task.comic.id) },
                                onRead = { onOpenReader(task) },
                                onCardClick = {
                                    if (task.status == DownloadStatus.completed.name) {
                                        onOpenReader(task)
                                    } else {
                                        scope.launch { snackbarHostState.showSnackbar("任务未完成") }
                                    }
                                },
                                onOpenContextMenu = { anchor, trigger ->
                                    openContextMenu(
                                        task = task,
                                        anchor = anchor,
                                        trigger = trigger,
                                        align = if (trigger == "secondary") {
                                            PopupPositionProvider.Align.TopStart
                                        } else {
                                            PopupPositionProvider.Align.TopEnd
                                        },
                                    )
                                },
                                onDelete = { pendingDelete = task },
                            )
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (contextAnchor.x - contextOrigin.x).roundToInt(),
                        (contextAnchor.y - contextOrigin.y).roundToInt(),
                    )
                }
                .size(1.dp),
        ) {
            WindowListPopup(
                show = contextMenuVisible,
                popupPositionProvider = ListPopupDefaults.ContextMenuPositionProvider,
                alignment = contextMenuAlign,
                onDismissRequest = { contextMenuVisible = false },
                onDismissFinished = {
                    if (!contextMenuVisible) contextTask = null
                },
            ) {
                val task = contextTask
                val dismiss = LocalDismissState.current
                if (task != null) {
                    val options = listOf(
                        DownloadMenuOption("copy", "复制标题", MiuixIcons.Copy),
                        DownloadMenuOption("select", "选中该项", MiuixIcons.SelectAll),
                        DownloadMenuOption("details", "查看详情", MiuixIcons.Info),
                        DownloadMenuOption("delete", "删除任务", MiuixIcons.Delete),
                    )
                    ListPopupColumn {
                        options.forEachIndexed { index, option ->
                            DropdownImpl(
                                item = DropdownItem(
                                    text = option.label,
                                    icon = { modifier ->
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = null,
                                            modifier = modifier.size(22.dp),
                                            tint = MiuixTheme.colorScheme.onSurfaceContainer,
                                        )
                                    },
                                ),
                                optionSize = options.size,
                                isSelected = false,
                                index = index,
                                onSelectedIndexChange = {
                                    dismiss?.invoke()
                                    handleContextAction(option.action, task)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    }

    val deleting = pendingDelete
    WindowDialog(
        show = deleting != null,
        title = "确认删除",
        summary = "是否删除该下载任务？",
        onDismissRequest = { pendingDelete = null },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { pendingDelete = null },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    val target = deleting
                    pendingDelete = null
                    if (target != null) downloads.remove(target.comic.id)
                    scope.launch { snackbarHostState.showSnackbar("已删除") }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.error,
                    contentColor = MiuixTheme.colorScheme.onError,
                ),
            ) {
                Text("删除", style = MiuixTheme.textStyles.button)
            }
        }
    }

    WindowDialog(
        show = showSortDialog,
        title = "排序",
        onDismissRequest = { showSortDialog = false },
    ) {
        Column {
            DownloadTaskSortOrder.entries.forEach { option ->
                BasicComponent(
                    title = option.title,
                    endActions = {
                        if (option == sortOrder) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "已选择",
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        showSortDialog = false
                        onSortOrderChange(option.name)
                    },
                )
            }
        }
    }

    WindowDialog(
        show = showBatchDeleteDialog,
        title = "确认删除",
        summary = "是否删除选中的下载任务？",
        onDismissRequest = { showBatchDeleteDialog = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { showBatchDeleteDialog = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    showBatchDeleteDialog = false
                    val targets = displayedTasks
                        .filter { it.comic.id in selectedIds }
                        .map { it.comic.id }
                    targets.forEach { downloads.remove(it) }
                    exitSelection()
                    scope.launch { snackbarHostState.showSnackbar("已删除") }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("删除", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun DownloadsEmptyState(
    importing: Boolean,
    onImport: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "还没有下载",
                style = MiuixTheme.textStyles.title4,
                color = MiuixTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "在漫画详情页下载，或把本地漫画导入这里",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(
                    text = if (importing) "正在导入…" else "导入本地漫画",
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
    }
}

@Composable
private fun FilteredEmptyState(onClear: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "没有匹配的下载任务",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onClear,
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("清空筛选", style = MiuixTheme.textStyles.button)
            }
        }
    }
}

@Composable
private fun SelectionBottomBar(
    exporting: ComicExportType?,
    compact: Boolean,
    canExport: Boolean,
    canDelete: Boolean,
    onExportPdf: () -> Unit,
    onExportZip: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MiuixTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = 10.dp),
    ) {
        if (exporting != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "正在导出 ${exporting.extension.uppercase(Locale.ROOT)}…",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
        ) {
            val insideMargin = PaddingValues(
                horizontal = if (compact) 6.dp else 16.dp,
                vertical = 10.dp,
            )
            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f),
                enabled = canExport,
                colors = ButtonDefaults.buttonColorsPrimary(),
                insideMargin = insideMargin,
            ) {
                Text(
                    "PDF",
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Button(
                onClick = onExportZip,
                modifier = Modifier.weight(1f),
                enabled = canExport,
                colors = ButtonDefaults.buttonColors(),
                insideMargin = insideMargin,
            ) {
                Text(
                    "ZIP",
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Button(
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                enabled = canDelete,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.error,
                    contentColor = MiuixTheme.colorScheme.onError,
                ),
                insideMargin = insideMargin,
            ) {
                Text(
                    "删除",
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun DownloadTaskCard(
    task: DownloadTask,
    coverUrl: String,
    apiHost: ApiHost,
    downloadSpeed: Long,
    selecting: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRead: () -> Unit,
    onCardClick: () -> Unit,
    onOpenContextMenu: (anchor: Offset, trigger: String) -> Unit,
    onDelete: () -> Unit,
) {
    val status = DownloadStatus.fromName(task.status)
    var cardOrigin by remember { mutableStateOf(Offset.Zero) }
    var cardBottomRight by remember { mutableStateOf(Offset.Zero) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                val bounds = it.boundsInWindow()
                cardOrigin = bounds.topLeft
                cardBottomRight = bounds.bottomRight
            }
            .pointerInput(selecting) {
                if (selecting) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val event = currentEvent
                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                        down.consume()
                        onOpenContextMenu(cardOrigin + down.position, "secondary")
                        do {
                            val next = awaitPointerEvent()
                            next.changes.forEach { change ->
                                if (change.pressed) change.consume()
                            }
                        } while (next.changes.any { it.pressed })
                    }
                }
            },
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(14.dp),
        onClick = if (selecting) onToggleSelect else onCardClick,
        onLongPress = if (selecting) {
            null
        } else {
            { onOpenContextMenu(cardBottomRight, "longPress") }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compact = maxWidth < 250.dp
            val coverWidth = if (compact) 56.dp else 72.dp
            val coverHeight = if (compact) 78.dp else 100.dp
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
            if (selecting) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MiuixTheme.colorScheme.primary else Color.Transparent,
                        )
                        .border(
                            1.5.dp,
                            if (selected) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            imageVector = MiuixIcons.Ok,
                            contentDescription = "已选中",
                            modifier = Modifier.size(16.dp),
                            tint = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            if (!(compact && selecting)) {
                RemoteImage(
                    url = coverUrl,
                    contentDescription = task.comic.title,
                    modifier = Modifier
                        .width(coverWidth)
                        .height(coverHeight)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.comic.title.ifBlank { task.comic.id },
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = statusSummary(task, status, downloadSpeed),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                if (status == DownloadStatus.error && task.error.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = task.error,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!selecting && !compact) {
                    Spacer(Modifier.height(8.dp))
                    DownloadTaskProgressAndActions(
                        task = task,
                        status = status,
                        compact = false,
                        fallbackAnchor = cardBottomRight,
                        onPause = onPause,
                        onResume = onResume,
                        onRead = onRead,
                        onDelete = onDelete,
                        onMoreClick = { anchor -> onOpenContextMenu(anchor, "more") },
                    )
                }
            }
        }
                if (!selecting && compact) {
                    Spacer(Modifier.height(10.dp))
                    DownloadTaskProgressAndActions(
                        task = task,
                        status = status,
                        compact = true,
                        fallbackAnchor = cardBottomRight,
                        onPause = onPause,
                        onResume = onResume,
                        onRead = onRead,
                        onDelete = onDelete,
                        onMoreClick = { anchor -> onOpenContextMenu(anchor, "more") },
                    )
                }
            }
        }
    }
}

private data class DownloadMenuOption(
    val action: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
private fun ActionTextButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean,
) {
    TextButton(
        text = text,
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            color = Color.Transparent,
            disabledColor = Color.Transparent,
            textColor = if (primary) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
            disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
        ),
    )
}

private fun statusSummary(
    task: DownloadTask,
    status: DownloadStatus,
    downloadSpeed: Long = 0L,
): String {
    val chapterCount = task.chapters.size
    val prefix = if (task.source == DownloadSource.IMPORT) "导入 · " else ""
    return when (status) {
        DownloadStatus.queued -> "${prefix}等待中 · 共 $chapterCount 话"
        DownloadStatus.downloading ->
            "${prefix}下载中 ${task.completed}/${task.total} 张 · " +
                "${DownloadSpeedUtils.formatSpeed(downloadSpeed)} · 共 $chapterCount 话"
        DownloadStatus.paused -> "${prefix}已暂停 ${task.completed}/${task.total} 张 · 共 $chapterCount 话"
        DownloadStatus.completed -> "${prefix}已完成 · 共 $chapterCount 话"
        DownloadStatus.error -> "${prefix}下载出错 ${task.completed}/${task.total} 张"
    }
}

@Composable
private fun CompactActionButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier,
        minWidth = 40.dp,
        minHeight = 40.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(24.dp),
            tint = MiuixTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun DownloadTaskProgressAndActions(
    task: DownloadTask,
    status: DownloadStatus,
    compact: Boolean,
    fallbackAnchor: Offset,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRead: () -> Unit,
    onDelete: () -> Unit,
    onMoreClick: (Offset) -> Unit,
) {
    val fraction = if (task.total > 0) {
        (task.completed.toFloat() / task.total).coerceIn(0f, 1f)
    } else {
        0f
    }
    LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier.fillMaxWidth(),
        height = 6.dp,
    )
    Spacer(Modifier.height(8.dp))
    if (compact) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DownloadPrimaryAction(status, onPause, onResume, onRead)
                Spacer(Modifier.weight(1f))
                DownloadMoreButton(fallbackAnchor, onMoreClick)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionTextButton("删除", onDelete, primary = false)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DownloadPrimaryAction(status, onPause, onResume, onRead)
            ActionTextButton("删除", onDelete, primary = false)
            Spacer(Modifier.weight(1f))
            DownloadMoreButton(fallbackAnchor, onMoreClick)
        }
    }
}

@Composable
private fun DownloadPrimaryAction(
    status: DownloadStatus,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRead: () -> Unit,
) {
    when (status) {
        DownloadStatus.queued, DownloadStatus.downloading ->
            ActionTextButton("暂停", onPause, primary = false)

        DownloadStatus.paused ->
            ActionTextButton("继续", onResume, primary = true)

        DownloadStatus.error ->
            ActionTextButton("重试", onResume, primary = true)

        DownloadStatus.completed ->
            ActionTextButton("离线阅读", onRead, primary = true)
    }
}

@Composable
private fun DownloadMoreButton(
    fallbackAnchor: Offset,
    onMoreClick: (Offset) -> Unit,
) {
    var moreButtonBottomRight by remember { mutableStateOf(Offset.Zero) }
    IconButton(
        onClick = {
            val anchor = if (moreButtonBottomRight == Offset.Zero) {
                fallbackAnchor
            } else {
                moreButtonBottomRight
            }
            onMoreClick(anchor)
        },
        modifier = Modifier.onGloballyPositioned {
            moreButtonBottomRight = it.boundsInWindow().bottomRight
        },
        minWidth = 36.dp,
        minHeight = 36.dp,
    ) {
        Icon(
            imageVector = MiuixIcons.More,
            contentDescription = "更多操作",
            modifier = Modifier.size(22.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
