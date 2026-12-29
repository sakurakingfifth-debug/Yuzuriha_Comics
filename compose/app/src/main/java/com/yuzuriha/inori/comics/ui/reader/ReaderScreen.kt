package com.yuzuriha.inori.comics.ui.reader

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.compose.SubcomposeAsyncImage
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.Chapter
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.ReadMode
import com.yuzuriha.inori.comics.data.ReaderPreload
import com.yuzuriha.inori.comics.data.ReaderFractionalPosition
import com.yuzuriha.inori.comics.data.ReaderNextChapter
import com.yuzuriha.inori.comics.data.ReaderSettings
import com.yuzuriha.inori.comics.data.ReaderKeyBindings
import com.yuzuriha.inori.comics.data.ReaderKeyboardKeys
import com.yuzuriha.inori.comics.data.ReaderVolumeKeys
import com.yuzuriha.inori.comics.data.ReaderZoomMath
import com.yuzuriha.inori.comics.data.ReaderZoomValue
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
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Forward
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.icon.extended.Unlock
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope

@Composable
fun ReaderScreen(
    comicId: String,
    comicTitle: String,
    chapters: List<Chapter>,
    initialChapterIndex: Int,
    initialPage: Int,
    readModeName: String,
    readerSettings: ReaderSettings = ReaderSettings(),
    onReaderSettingsChange: (ReaderSettings) -> Unit = {},
    nextChapterButtonPosition: ReaderFractionalPosition = ReaderFractionalPosition.Default,
    onNextChapterButtonPositionChange: (ReaderFractionalPosition) -> Unit = {},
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
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    var pages by remember { mutableStateOf<List<ReaderPage>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var fetchToken by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pendingInitialPage by remember { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showChapterDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var requestedPage by remember { mutableIntStateOf(-1) }
    var requestNonce by remember { mutableIntStateOf(0) }
    var previousPreloadAnchor by remember { mutableIntStateOf(0) }
    var showBars by remember { mutableStateOf(!readerSettings.menuLocked) }
    var lockMenuExpanded by remember { mutableStateOf(false) }
    var contentHeightPx by remember { mutableFloatStateOf(0f) }
    var contentAreaWidthPx by remember { mutableFloatStateOf(0f) }
    var contentAreaHeightPx by remember { mutableFloatStateOf(0f) }
    var verticalScrollDelta by remember { mutableFloatStateOf(0f) }
    var nextButtonPosition by remember { mutableStateOf(nextChapterButtonPosition) }
    var nextButtonDragPosition by remember { mutableStateOf<ReaderFractionalPosition?>(null) }
    var nextButtonDragStart by remember { mutableStateOf(ReaderFractionalPosition.Default) }
    var nextButtonDragOffset by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(nextChapterButtonPosition) {
        nextButtonPosition = nextChapterButtonPosition
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val zoomState = remember { ReaderZoomState() }
    LaunchedEffect(readMode) {
        if (readMode.isVertical) {
            zoomState.configure(
                maxScale = ReaderZoomMath.VERTICAL_MAX_SCALE,
                doubleTapScale = ReaderZoomMath.VERTICAL_DOUBLE_TAP_SCALE,
            )
        } else {
            zoomState.configure(
                maxScale = if (readMode.isDoublePage) {
                    ReaderZoomMath.HORIZONTAL_DOUBLE_MAX_SCALE
                } else {
                    ReaderZoomMath.HORIZONTAL_SINGLE_MAX_SCALE
                },
                doubleTapScale = ReaderZoomMath.HORIZONTAL_DOUBLE_TAP_SCALE,
            )
        }
    }
    LaunchedEffect(chapterIndex, fetchToken, readMode) {
        zoomState.reset()
    }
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
            val localUrls = downloads.localChapterUrls(comicId, chapter.order)
            val loaded = if (localUrls.isNotEmpty()) {
                localUrls.map { url -> ReaderPage(uid = url, url = url) }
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

    fun resetTurnRequests() {
        requestedPage = -1
        verticalScrollDelta = 0f
        requestNonce = 0
    }

    fun switchChapter(target: Int) {
        if (target !in chapters.indices || target == chapterIndex) return
        pendingInitialPage = 0
        currentPage = 0
        pages = emptyList()
        resetTurnRequests()
        chapterIndex = target
    }

    fun showReaderMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun turnPage(direction: Int) {
        if (pages.isEmpty()) return
        val current = currentPage.coerceIn(0, pages.lastIndex)
        if (readMode.isVertical) {
            if (direction < 0 && current == 0) {
                if (chapterIndex > 0) switchChapter(chapterIndex - 1) else showReaderMessage("没有上一章了")
                return
            }
            if (direction > 0 && current >= pages.lastIndex) {
                if (chapterIndex < chapters.lastIndex) switchChapter(chapterIndex + 1) else showReaderMessage("没有下一章了")
                return
            }
            val height = contentHeightPx.takeIf { it > 0f } ?: return
            verticalScrollDelta = direction * height * readerSettings.slipFactor
            requestNonce++
        } else {
            val pageCount = if (readMode.isDoublePage) (pages.size + 1) / 2 else pages.size
            val currentPager = if (readMode.isDoublePage) current / 2 else current
            val targetPager = currentPager + direction
            if (targetPager < 0) {
                if (chapterIndex > 0) switchChapter(chapterIndex - 1) else showReaderMessage("没有上一章了")
                return
            }
            if (targetPager > pageCount - 1) {
                if (chapterIndex < chapters.lastIndex) switchChapter(chapterIndex + 1) else showReaderMessage("没有下一章了")
                return
            }
            requestedPage = if (readMode.isDoublePage) targetPager * 2 else targetPager
            requestNonce++
        }
    }

    val volumeTurn by rememberUpdatedState<(Int) -> Unit> { direction -> turnPage(direction) }
    val volumeEnabled by rememberUpdatedState(readerSettings.enableVolume)
    val volumeHasPages by rememberUpdatedState(pages.isNotEmpty())
    DisposableEffect(Unit) {
        val handler: (Boolean) -> Boolean = { volumeUp ->
            if (volumeEnabled && volumeHasPages) {
                volumeTurn(if (volumeUp) -1 else 1)
                true
            } else {
                false
            }
        }
        ReaderVolumeKeys.handler = handler
        onDispose {
            if (ReaderVolumeKeys.handler === handler) ReaderVolumeKeys.handler = null
        }
    }

    val keyboardTurn by rememberUpdatedState<(Int) -> Unit> { direction -> turnPage(direction) }
    val keyboardHasPages by rememberUpdatedState(pages.isNotEmpty())
    DisposableEffect(Unit) {
        val handler: (Int) -> Boolean = { keyCode ->
            val direction = ReaderKeyBindings.directionFor(keyCode)
            if (keyboardHasPages && direction != null) {
                keyboardTurn(direction)
                true
            } else {
                false
            }
        }
        ReaderKeyboardKeys.handler = handler
        onDispose {
            if (ReaderKeyboardKeys.handler === handler) ReaderKeyboardKeys.handler = null
        }
    }

    val preloadContext = LocalContext.current
    LaunchedEffect(currentPage, pages, readerSettings.preloadImageCount) {
        if (pages.isEmpty()) return@LaunchedEffect
        val movingForward = currentPage >= previousPreloadAnchor
        val targets = ReaderPreload.targets(
            anchor = currentPage,
            movingForward = movingForward,
            count = readerSettings.preloadImageCount,
            total = pages.size,
        )
        previousPreloadAnchor = currentPage
        if (targets.isNotEmpty()) {
            AppLog.d("Preload pages", targets.joinToString(",") { (it + 1).toString() })
            val loader = SingletonImageLoader.get(preloadContext)
            for (index in targets) {
                val url = pages.getOrNull(index)?.url ?: continue
                runCatching {
                    loader.execute(ImageRequest.Builder(preloadContext).data(url).build())
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Black,
        topBar = {
            if (showBars) {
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
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = MiuixIcons.Settings,
                            contentDescription = "阅读设置",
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
            }
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
        bottomBar = {
            if (showBars) {
            ReaderBottomBar(
                readMode = readMode,
                currentPage = currentPage,
                imageCount = pages.size,
                chapterIndex = chapterIndex,
                chapterCount = chapters.size,
                onPreviousChapter = { switchChapter(chapterIndex - 1) },
                onNextChapter = { switchChapter(chapterIndex + 1) },
            )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { contentHeightPx = it.height.toFloat() }
                .padding(innerPadding)
                .onSizeChanged {
                    contentAreaWidthPx = it.width.toFloat()
                    contentAreaHeightPx = it.height.toFloat()
                    zoomState.setViewport(it.width.toFloat(), it.height.toFloat())
                }
                .pointerInput(readMode, readerSettings, pages.size) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            zoomState.toggleDoubleTap(scope, offset.x, offset.y)
                        },
                        onTap = { offset ->
                        if (readerSettings.menuLocked) {
                            if (!readerSettings.enableGesture) return@detectTapGestures
                            if (readMode.isVertical) {
                                if (offset.y < size.height / 2f) turnPage(-1) else turnPage(1)
                            } else {
                                val reverse = readMode.isReverse
                                if (offset.x < size.width / 2f) {
                                    turnPage(if (reverse) 1 else -1)
                                } else {
                                    turnPage(if (reverse) -1 else 1)
                                }
                            }
                            return@detectTapGestures
                        }
                        if (!readerSettings.enableGesture) {
                            showBars = !showBars
                            return@detectTapGestures
                        }
                        if (readMode.isVertical) {
                            val centerFraction = readerSettings.verticalCenterFraction
                            val topFraction = (1f - centerFraction) / 2f
                            val topHeight = size.height * topFraction
                            val centerHeight = size.height * centerFraction
                            when {
                                offset.y < topHeight -> turnPage(-1)
                                offset.y < topHeight + centerHeight -> showBars = !showBars
                                else -> turnPage(1)
                            }
                        } else {
                            val centerFraction = readerSettings.horizontalCenterFraction
                            val leftFraction = (1f - centerFraction) / 2f
                            val leftWidth = size.width * leftFraction
                            val centerWidth = size.width * centerFraction
                            val reverse = readMode.isReverse
                            when {
                                offset.x < leftWidth -> turnPage(if (reverse) 1 else -1)
                                offset.x < leftWidth + centerWidth -> showBars = !showBars
                                else -> turnPage(if (reverse) -1 else 1)
                            }
                        }
                        },
                    )
                }
                .pointerInput(pages.size) {
                    val edgeWidthPx = 20.dp.toPx()
                    val thresholdPx = 24.dp.toPx()
                    val touchSlopPx = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.position.x > edgeWidthPx) return@awaitEachGesture
                        var totalDx = 0f
                        var activated = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            totalDx += (change.position - change.previousPosition).x
                            if (!activated && totalDx > touchSlopPx) {
                                activated = true
                            }
                            if (activated) {
                                change.consume()
                            }
                        }
                        if (activated && totalDx > thresholdPx) {
                            showChapterDialog = true
                        }
                    }
                }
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
                        requestedPage = requestedPage,
                        requestNonce = requestNonce,
                        verticalWidthRatio = readerSettings.verticalListWidthRatio,
                        verticalScrollDelta = verticalScrollDelta,
                        animatePageChanges = readerSettings.enablePageAnimation,
                        zoomState = zoomState,
                    )
                }
            }
            if (readerSettings.showPageNumbers && pages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = chapter.title.ifBlank { "第${chapter.order}话" },
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 160.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${currentPage + 1} / ${pages.size}",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (readerSettings.dimPagesInDarkMode && isDark && pages.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0x66000000)),
                )
            }
            val density = LocalDensity.current
            val buttonPx = with(density) { ReaderNextChapter.BUTTON_SIZE_DP.dp.toPx() }
            val paddingPx = with(density) { 16.dp.toPx() }
            val snapPx = with(density) { ReaderNextChapter.SNAP_RADIUS_DP.dp.toPx() }
            val availableWidth = (contentAreaWidthPx - 2f * paddingPx - buttonPx).coerceAtLeast(1f)
            val availableHeight = (contentAreaHeightPx - 2f * paddingPx - buttonPx).coerceAtLeast(1f)
            val shownButtonPosition = nextButtonDragPosition ?: nextButtonPosition
            val buttonOffsetX = paddingPx + shownButtonPosition.x * availableWidth
            val buttonOffsetY = paddingPx + shownButtonPosition.y * availableHeight
            val shouldShowNextChapter = ReaderNextChapter.shouldShow(
                isLastChapter = chapterIndex >= chapters.lastIndex,
                loading = loading,
                pageCount = pages.size,
                currentPage = currentPage,
            )
            LaunchedEffect(shouldShowNextChapter, chapterIndex, loading, pages.size, currentPage) {
                AppLog.d(
                    "Next chapter button",
                    "show=$shouldShowNextChapter last=${chapterIndex >= chapters.lastIndex} " +
                        "loading=$loading pages=${pages.size} current=$currentPage " +
                        "size=${contentAreaWidthPx}x${contentAreaHeightPx} pos=${shownButtonPosition.x},${shownButtonPosition.y}",
                )
            }
            AnimatedVisibility(
                visible = shouldShowNextChapter,
                enter = fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0f),
                exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(buttonOffsetX.roundToInt(), buttonOffsetY.roundToInt())
                    },
            ) {
                ReaderNextChapterButton(
                    dragging = nextButtonDragPosition != null,
                    onClick = { switchChapter(chapterIndex + 1) },
                    modifier = Modifier.pointerInput(availableWidth, availableHeight, nextButtonPosition) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                nextButtonDragStart = nextButtonPosition
                                nextButtonDragOffset = Offset.Zero
                                nextButtonDragPosition = nextButtonPosition
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                nextButtonDragOffset += amount
                                nextButtonDragPosition = ReaderNextChapter.movedPosition(
                                    start = nextButtonDragStart,
                                    dragXPx = nextButtonDragOffset.x,
                                    dragYPx = nextButtonDragOffset.y,
                                    availableWidthPx = availableWidth,
                                    availableHeightPx = availableHeight,
                                )
                            },
                            onDragEnd = {
                                val moved = nextButtonDragPosition ?: nextButtonDragStart
                                val finalPosition = ReaderNextChapter.snapToHome(
                                    position = moved,
                                    availableWidthPx = availableWidth,
                                    availableHeightPx = availableHeight,
                                    snapRadiusPx = snapPx,
                                )
                                nextButtonDragPosition = null
                                nextButtonDragOffset = Offset.Zero
                                if (finalPosition != nextButtonDragStart) {
                                    nextButtonPosition = finalPosition
                                    onNextChapterButtonPositionChange(finalPosition)
                                }
                            },
                            onDragCancel = {
                                nextButtonDragPosition = null
                                nextButtonDragOffset = Offset.Zero
                            },
                        )
                    },
                )
            }
        }
    }
        if (readerSettings.menuLocked) {
            when {
                lockMenuExpanded -> Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ReaderEdgeButton(
                        icon = MiuixIcons.Back,
                        description = "返回",
                        onClick = onBack,
                    )
                    ReaderEdgeButton(
                        icon = MiuixIcons.Unlock,
                        description = "解锁菜单",
                        accent = true,
                        onClick = {
                            lockMenuExpanded = false
                            onReaderSettingsChange(readerSettings.copy(menuLocked = false))
                            showReaderMessage("菜单已解锁")
                        },
                    )
                }

                else -> ReaderEdgeButton(
                    icon = MiuixIcons.ChevronForward,
                    description = "展开菜单锁",
                    accent = true,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 4.dp),
                    onClick = { lockMenuExpanded = true },
                )
            }
        } else if (showBars) {
            ReaderEdgeButton(
                icon = MiuixIcons.Lock,
                description = "锁定菜单",
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp),
                onClick = {
                    showBars = false
                    lockMenuExpanded = false
                    onReaderSettingsChange(readerSettings.copy(menuLocked = true))
                    showReaderMessage("菜单已锁定")
                },
            )
        }
        if (showSettings) {
            ReaderSettingsPanel(
                settings = readerSettings,
                onChange = onReaderSettingsChange,
                onClose = { showSettings = false },
            )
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
                        resetTurnRequests()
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
private fun ReaderEdgeButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                if (accent) {
                    MiuixTheme.colorScheme.primary.copy(alpha = 0.88f)
                } else {
                    Color(0xCC222222)
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(22.dp),
            tint = if (accent) MiuixTheme.colorScheme.onPrimary else Color.White,
        )
    }
}

@Composable
private fun ReaderNextChapterButton(
    dragging: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (dragging) {
                    MiuixTheme.colorScheme.primary.copy(alpha = 0.86f)
                } else {
                    MiuixTheme.colorScheme.primary
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MiuixIcons.Forward,
            contentDescription = "下一章",
            modifier = Modifier.size(26.dp),
            tint = MiuixTheme.colorScheme.onPrimary,
        )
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
    requestedPage: Int,
    requestNonce: Int,
    verticalWidthRatio: Float,
    verticalScrollDelta: Float,
    animatePageChanges: Boolean,
    zoomState: ReaderZoomState,
) {
    if (readMode.isVertical) {
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = initialPage.coerceIn(0, pages.lastIndex),
        )
        LaunchedEffect(requestNonce) {
            if (requestNonce > 0 && verticalScrollDelta != 0f) {
                runCatching {
                    if (animatePageChanges) {
                        listState.animateScrollBy(
                            verticalScrollDelta,
                            animationSpec = tween(durationMillis = 200, easing = LinearEasing),
                        )
                    } else {
                        listState.scrollBy(verticalScrollDelta)
                    }
                }
            }
        }
        LaunchedEffect(listState) {
            snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
                onPageChanged(index.coerceIn(0, pages.lastIndex))
            }
        }
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .readerZoomGestures(zoomState)
                    .graphicsLayer {
                        scaleX = zoomState.scale
                        scaleY = zoomState.scale
                        translationX = zoomState.offset.x
                        translationY = zoomState.offset.y
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    .background(Color.Black),
            ) {
                itemsIndexed(
                    pages,
                    key = { index, page -> "image-${page.uid}-$index" },
                ) { _, page ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ReaderImage(
                            page = page,
                            fit = false,
                            modifier = Modifier.fillMaxWidth(
                                verticalWidthRatio.coerceIn(0.2f, 1f),
                            ),
                        )
                    }
                }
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
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.currentPage }.collect {
                zoomState.reset()
            }
        }
        LaunchedEffect(requestNonce) {
            if (requestNonce > 0) {
                val target = if (readMode.isDoublePage) {
                    requestedPage.coerceIn(0, pages.lastIndex) / 2
                } else {
                    requestedPage.coerceIn(0, pages.lastIndex)
                }
                val safeTarget = target.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                runCatching {
                    if (animatePageChanges) {
                        pagerState.animateScrollToPage(
                            safeTarget,
                            animationSpec = tween(durationMillis = 200, easing = LinearEasing),
                        )
                    } else {
                        pagerState.scrollToPage(safeTarget)
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            reverseLayout = readMode.isReverse,
            userScrollEnabled = !zoomState.zoomed,
            modifier = Modifier.fillMaxSize().background(Color.Black),
        ) { pagerPage ->
            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (pagerPage == pagerState.currentPage) {
                                Modifier
                                    .readerZoomGestures(zoomState)
                                    .graphicsLayer {
                                        scaleX = zoomState.scale
                                        scaleY = zoomState.scale
                                        translationX = zoomState.offset.x
                                        translationY = zoomState.offset.y
                                        transformOrigin = TransformOrigin(0f, 0f)
                                    }
                            } else {
                                Modifier
                            },
                        ),
                ) {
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
    }
}

/**
 * Mutable zoom/pan state for the active reader page. Held at the ReaderScreen
 * level so the outer tap detector can drive double-tap zoom while the content
 * gesture modifier handles pinch-to-zoom and panning.
 */
private class ReaderZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set
    private var viewportWidth by mutableFloatStateOf(0f)
    private var viewportHeight by mutableFloatStateOf(0f)
    var maxScale by mutableFloatStateOf(ReaderZoomMath.VERTICAL_MAX_SCALE)
        private set
    private var doubleTapScale by mutableFloatStateOf(ReaderZoomMath.VERTICAL_DOUBLE_TAP_SCALE)
    private var animationJob: Job? = null

    val zoomed: Boolean
        get() = scale > ReaderZoomMath.ZOOMED_EPSILON

    fun currentValue(): ReaderZoomValue = ReaderZoomValue(scale, offset.x, offset.y)

    private fun applyValue(value: ReaderZoomValue) {
        scale = value.scale
        offset = Offset(value.offsetX, value.offsetY)
    }

    fun configure(maxScale: Float, doubleTapScale: Float) {
        this.maxScale = maxScale
        this.doubleTapScale = doubleTapScale
        if (scale > maxScale) {
            applyValue(
                ReaderZoomMath.clamp(
                    currentValue().copy(scale = maxScale),
                    viewportWidth,
                    viewportHeight,
                ),
            )
        }
    }

    fun setViewport(width: Float, height: Float) {
        viewportWidth = width
        viewportHeight = height
        if (scale > ReaderZoomMath.ZOOMED_EPSILON) {
            applyValue(ReaderZoomMath.clamp(currentValue(), width, height))
        }
    }

    fun transformFromStart(
        start: ReaderZoomValue,
        startCentroid: Offset,
        centroid: Offset,
        zoomChange: Float,
    ) {
        animationJob?.cancel()
        applyValue(
            ReaderZoomMath.transformFromStart(
                start = start,
                startCentroidX = startCentroid.x,
                startCentroidY = startCentroid.y,
                centroidX = centroid.x,
                centroidY = centroid.y,
                zoomChange = zoomChange,
                maxScale = maxScale,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
            ),
        )
    }

    fun panBy(dx: Float, dy: Float) {
        animationJob?.cancel()
        applyValue(ReaderZoomMath.pan(currentValue(), dx, dy, viewportWidth, viewportHeight))
    }

    fun reset() {
        animationJob?.cancel()
        if (scale != 1f || offset != Offset.Zero) {
            AppLog.d(
                "Reader zoom",
                "reset from scale=$scale offset=${offset.x},${offset.y}",
            )
        }
        applyValue(ReaderZoomValue())
    }

    fun toggleDoubleTap(scope: CoroutineScope, tapX: Float, tapY: Float) {
        val target = ReaderZoomMath.doubleTapTarget(
            current = currentValue(),
            tapX = tapX,
            tapY = tapY,
            targetScale = doubleTapScale,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
        )
        AppLog.d(
            "Reader zoom",
            "doubleTap x=${tapX.roundToInt()} y=${tapY.roundToInt()} " +
                "from=${scale}@${offset.x},${offset.y} -> " +
                "${target.scale}@${target.offsetX},${target.offsetY}",
        )
        animateTo(scope, target)
    }

    private fun animateTo(scope: CoroutineScope, target: ReaderZoomValue) {
        animationJob?.cancel()
        val start = currentValue()
        if (start == target) return
        animationJob = scope.launch {
            val scaleAnim = Animatable(start.scale)
            val xAnim = Animatable(start.offsetX)
            val yAnim = Animatable(start.offsetY)
            val spec = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)
            coroutineScope {
                launch { scaleAnim.animateTo(target.scale, spec) { scale = value } }
                launch { xAnim.animateTo(target.offsetX, spec) { offset = Offset(value, offset.y) } }
                launch { yAnim.animateTo(target.offsetY, spec) { offset = Offset(offset.x, value) } }
            }
            applyValue(target)
        }
    }
}

/**
 * Pinch-to-zoom and single-finger panning (only while zoomed). Runs in the
 * Initial pointer pass so a zoomed page consumes drags before the underlying
 * LazyColumn / HorizontalPager can scroll; at 1x nothing is consumed and the
 * normal page-turn gestures keep working.
 */
private fun Modifier.readerZoomGestures(zoomState: ReaderZoomState): Modifier =
    pointerInput(zoomState) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var active = false
            var startValue = zoomState.currentValue()
            var startCentroid = Offset.Zero
            var startDistance = 1f
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.size >= 2) {
                    val p1 = pressed[0].position
                    val p2 = pressed[1].position
                    val centroid = (p1 + p2) / 2f
                    val distance = (p1 - p2).getDistance().coerceAtLeast(1f)
                    if (!active) {
                        active = true
                        startValue = zoomState.currentValue()
                        startCentroid = centroid
                        startDistance = distance
                    }
                    zoomState.transformFromStart(
                        start = startValue,
                        startCentroid = startCentroid,
                        centroid = centroid,
                        zoomChange = distance / startDistance,
                    )
                    event.changes.forEach { it.consume() }
                } else if (pressed.size == 1) {
                    active = false
                    if (zoomState.zoomed) {
                        val delta = pressed[0].position - pressed[0].previousPosition
                        if (delta != Offset.Zero) {
                            zoomState.panBy(delta.x, delta.y)
                            pressed[0].consume()
                        }
                    }
                }
            } while (event.changes.any { it.pressed })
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
