package com.yuzuriha.inori.comics.ui.reader

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import coil3.compose.SubcomposeAsyncImage
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.Chapter
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.ReadMode
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun ReaderScreen(
    comicId: String,
    comicTitle: String,
    chapters: List<Chapter>,
    initialChapterIndex: Int,
    initialPage: Int,
    readModeName: String,
    api: PicaApi,
    apiHost: ApiHost,
    downloads: DownloadManager,
    onBack: () -> Unit,
    onReadModeChange: (String) -> Unit,
    onSaveProgress: (
        comicTitle: String,
        chapterId: String,
        chapterTitle: String,
        chapterOrder: Int,
        page: Int,
    ) -> Unit,
) {
    if (chapters.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("暂无章节", color = Color.White, style = MiuixTheme.textStyles.title4)
                Spacer(Modifier.height(12.dp))
                TextButton(
                    text = "返回",
                    onClick = onBack,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
        return
    }

    val safeInitialIndex = initialChapterIndex.coerceIn(0, chapters.lastIndex)
    var chapterIndex by rememberSaveable { mutableIntStateOf(safeInitialIndex) }
    val chapter = chapters[chapterIndex.coerceIn(0, chapters.lastIndex)]
    val readMode = ReadMode.fromName(readModeName)
    var pages by remember { mutableStateOf<List<ReaderPage>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var fetchToken by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pendingInitialPage by remember { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showChapterDialog by remember { mutableStateOf(false) }
    val view = LocalView.current
    val context = LocalContext.current
    val latestOrder by rememberUpdatedState(chapter.order)
    val latestChapterId by rememberUpdatedState(chapter.uid.ifBlank { chapter.id })
    val latestChapterTitle by rememberUpdatedState(chapter.title)
    val latestPage by rememberUpdatedState(currentPage)
    val hasImages by rememberUpdatedState(pages.isNotEmpty())

    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val oldStatus = controller?.isAppearanceLightStatusBars
        val oldNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (hasImages) {
                onSaveProgress(
                    comicTitle,
                    latestChapterId,
                    latestChapterTitle,
                    latestOrder,
                    latestPage,
                )
            }
            oldStatus?.let { controller?.isAppearanceLightStatusBars = it }
            oldNavigation?.let { controller?.isAppearanceLightNavigationBars = it }
        }
    }

    LaunchedEffect(chapterIndex, reloadKey, apiHost) {
        loading = true
        error = null
        pages = emptyList()
        try {
            val localPaths = downloads.localChapterImages(comicId, chapter.order)
            val loaded = if (localPaths.isNotEmpty()) {
                localPaths.map { path ->
                    ReaderPage(uid = path, url = Uri.fromFile(File(path)).toString())
                }
            } else {
                api.fetchChapterImages(comicId, chapter.order).mapIndexed { index, image ->
                    val uid = image.uid.ifBlank {
                        image.id?.takeIf { it.isNotBlank() } ?: "page-$index"
                    }
                    ReaderPage(uid = uid, url = image.media.url(apiHost))
                }
            }
            pages = loaded
            currentPage = pendingInitialPage.coerceIn(0, (loaded.size - 1).coerceAtLeast(0))
            pendingInitialPage = 0
            fetchToken++
        } catch (failure: Exception) {
            error = failure.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(chapterIndex, currentPage, pages.size) {
        if (pages.isNotEmpty()) {
            delay(300)
            onSaveProgress(
                comicTitle,
                chapter.uid.ifBlank { chapter.id },
                chapter.title,
                chapter.order,
                currentPage,
            )
        }
    }

    fun switchChapter(target: Int) {
        if (target !in chapters.indices || target == chapterIndex) return
        pendingInitialPage = 0
        currentPage = 0
        pages = emptyList()
        chapterIndex = target
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                title = chapter.title.ifBlank { "第${chapter.order}话" },
                largeTitle = chapter.title.ifBlank { "第${chapter.order}话" },
                subtitle = comicTitle,
                expandable = false,
                color = Color.Black,
                titleColor = Color.White,
                largeTitleColor = Color.White,
                subtitleColor = Color.White.copy(alpha = 0.65f),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = MiuixIcons.Back,
                            contentDescription = "返回",
                            modifier = Modifier.size(24.dp),
                            tint = Color.White,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showChapterDialog = true }) {
                        Icon(
                            imageVector = MiuixIcons.ListView,
                            contentDescription = "章节列表",
                            modifier = Modifier.size(24.dp),
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { showModeDialog = true }) {
                        Icon(
                            imageVector = MiuixIcons.Tune,
                            contentDescription = "翻页模式",
                            modifier = Modifier.size(24.dp),
                            tint = Color.White,
                        )
                    }
                },
            )
        },
        bottomBar = {
            ReaderBottomBar(
                readMode = readMode,
                currentPage = currentPage,
                imageCount = pages.size,
                chapterIndex = chapterIndex,
                chapterCount = chapters.size,
                onPreviousChapter = { switchChapter(chapterIndex - 1) },
                onNextChapter = { switchChapter(chapterIndex + 1) },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            when {
                loading && pages.isEmpty() -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(size = 28.dp, strokeWidth = 2.5.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "正在加载章节图片",
                        style = MiuixTheme.textStyles.body2,
                        color = Color.White.copy(alpha = 0.7f),
                    )
                }

                error != null && pages.isEmpty() -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text("章节图片加载失败", style = MiuixTheme.textStyles.title4, color = Color.White)
                    Text(
                        text = error ?: "",
                        style = MiuixTheme.textStyles.body2,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = { reloadKey++ },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("重新加载", style = MiuixTheme.textStyles.button)
                    }
                }

                pages.isEmpty() -> Text(
                    text = "本章节没有图片",
                    style = MiuixTheme.textStyles.body2,
                    color = Color.White.copy(alpha = 0.7f),
                )

                else -> key(fetchToken, readMode) {
                    ReaderContent(
                        pages = pages,
                        readMode = readMode,
                        initialPage = currentPage,
                        onPageChanged = { currentPage = it },
                    )
                }
            }
        }
    }

    WindowDialog(
        show = showModeDialog,
        title = "翻页模式",
        onDismissRequest = { showModeDialog = false },
    ) {
        Column {
            ReadMode.entries.forEach { option ->
                BasicComponent(
                    title = option.title,
                    endActions = {
                        if (option == readMode) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "已选择",
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        showModeDialog = false
                        onReadModeChange(option.name)
                    },
                )
            }
        }
    }

    WindowDialog(
        show = showChapterDialog,
        title = "章节",
        onDismissRequest = { showChapterDialog = false },
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            chapters.forEachIndexed { index, item ->
                BasicComponent(
                    title = item.title.ifBlank { "第${item.order}话" },
                    summary = item.updatedAt.take(10),
                    endActions = {
                        if (index == chapterIndex) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "当前章节",
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        showChapterDialog = false
                        switchChapter(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun ReaderBottomBar(
    readMode: ReadMode,
    currentPage: Int,
    imageCount: Int,
    chapterIndex: Int,
    chapterCount: Int,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
) {
    val pageTotal = if (readMode.isDoublePage) (imageCount + 1) / 2 else imageCount
    val pageNumber = if (readMode.isDoublePage) currentPage / 2 + 1 else currentPage + 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF111111))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            text = "上一话",
            onClick = onPreviousChapter,
            enabled = chapterIndex > 0,
            colors = ButtonDefaults.textButtonColors(
                color = Color.Transparent,
                disabledColor = Color.Transparent,
                textColor = Color.White,
                disabledTextColor = Color.White.copy(alpha = 0.3f),
            ),
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (imageCount > 0) "$pageNumber / $pageTotal" else "-- / --",
                style = MiuixTheme.textStyles.body2,
                color = Color.White,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "${readMode.title} · 第${chapterIndex + 1}/${chapterCount}话",
                style = MiuixTheme.textStyles.footnote2,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
            )
        }
        TextButton(
            text = "下一话",
            onClick = onNextChapter,
            enabled = chapterIndex < chapterCount - 1,
            colors = ButtonDefaults.textButtonColors(
                color = Color.Transparent,
                disabledColor = Color.Transparent,
                textColor = Color.White,
                disabledTextColor = Color.White.copy(alpha = 0.3f),
            ),
        )
    }
}

private data class ReaderPage(
    val uid: String,
    val url: String,
)

@Composable
private fun ReaderContent(
    pages: List<ReaderPage>,
    readMode: ReadMode,
    initialPage: Int,
    onPageChanged: (Int) -> Unit,
) {
    if (readMode.isVertical) {
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = initialPage.coerceIn(0, pages.lastIndex),
        )
        LaunchedEffect(listState) {
            snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
                onPageChanged(index.coerceIn(0, pages.lastIndex))
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().background(Color.Black),
        ) {
            itemsIndexed(
                pages,
                key = { index, page -> "image-${page.uid}-$index" },
            ) { _, page ->
                ReaderImage(
                    page = page,
                    fit = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        val pageCount = if (readMode.isDoublePage) (pages.size + 1) / 2 else pages.size
        val initialPagerPage = if (readMode.isDoublePage) {
            initialPage.coerceIn(0, pages.lastIndex) / 2
        } else {
            initialPage.coerceIn(0, pages.lastIndex)
        }
        val pagerState = rememberPagerState(
            initialPage = initialPagerPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
            pageCount = { pageCount },
        )
        LaunchedEffect(pagerState, readMode) {
            snapshotFlow { pagerState.currentPage }.collect { pagerPage ->
                val mapped = if (readMode.isDoublePage) pagerPage * 2 else pagerPage
                onPageChanged(mapped.coerceIn(0, pages.lastIndex))
            }
        }
        HorizontalPager(
            state = pagerState,
            reverseLayout = readMode.isReverse,
            modifier = Modifier.fillMaxSize().background(Color.Black),
        ) { pagerPage ->
            if (readMode.isDoublePage) {
                val firstIndex = pagerPage * 2
                val secondIndex = firstIndex + 1
                val first = pages.getOrNull(firstIndex)
                val second = pages.getOrNull(secondIndex)
                Row(modifier = Modifier.fillMaxSize()) {
                    if (readMode.isReverse) {
                        if (second != null) {
                            ReaderImage(
                                page = second,
                                fit = true,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (first != null) {
                            ReaderImage(
                                page = first,
                                fit = true,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    } else {
                        if (first != null) {
                            ReaderImage(
                                page = first,
                                fit = true,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (second != null) {
                            ReaderImage(
                                page = second,
                                fit = true,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            } else {
                val page = pages.getOrNull(pagerPage)
                if (page != null) {
                    ReaderImage(
                        page = page,
                        fit = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderImage(
    page: ReaderPage,
    fit: Boolean,
    modifier: Modifier = Modifier,
) {
    val url = page.url
    if (url.isBlank()) {
        Box(modifier = modifier.background(Color(0xFF181818)))
        return
    }
    if (fit) {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(size = 24.dp, strokeWidth = 2.dp)
                }
            },
            error = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("图片加载失败", color = Color.White.copy(alpha = 0.6f))
                }
            },
        )
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = modifier,
            loading = {
                Box(
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(size = 24.dp, strokeWidth = 2.dp)
                }
            },
            error = {
                Box(
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("图片加载失败", color = Color.White.copy(alpha = 0.6f))
                }
            },
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
