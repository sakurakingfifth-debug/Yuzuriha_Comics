package com.yuzuriha.inori.comics.ui.details

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.Chapter
import com.yuzuriha.inori.comics.data.Comic
import com.yuzuriha.inori.comics.data.Comment
import com.yuzuriha.inori.comics.data.LocalFavoritesStore
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.ReadRecord
import com.yuzuriha.inori.comics.data.ReadingHistoryStore
import com.yuzuriha.inori.comics.data.ReadingHistoryUtils
import com.yuzuriha.inori.comics.data.RecommendationLoader
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import com.yuzuriha.inori.comics.ui.components.formatCount
import com.yuzuriha.inori.comics.ui.comments.CommentCard
import com.yuzuriha.inori.comics.ui.localfavorites.LocalFoldersDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.glass.More
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.LocalDismissState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowListPopup
import kotlin.math.roundToInt

@Composable
fun ComicDetailScreen(
    comicId: String,
    api: PicaApi,
    apiHost: ApiHost,
    localFavorites: LocalFavoritesStore,
    historyStore: ReadingHistoryStore,
    onBack: () -> Unit,
    onOpenChapter: ((Comic, List<Chapter>, Chapter, Int) -> Unit)? = null,
    onOpenDownload: ((Comic, List<Chapter>) -> Unit)? = null,
    onOpenSubComments: ((Comment) -> Unit)? = null,
    onOpenComic: ((String) -> Unit)? = null,
) {
    var comic by remember { mutableStateOf<Comic?>(null) }
    var detailLoading by remember { mutableStateOf(true) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var chaptersLoading by remember { mutableStateOf(true) }
    var chaptersError by remember { mutableStateOf<String?>(null) }
    var comments by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var commentsPage by remember { mutableIntStateOf(1) }
    var commentsPages by remember { mutableIntStateOf(1) }
    var commentsTotal by remember { mutableIntStateOf(0) }
    var commentsLoading by remember { mutableStateOf(true) }
    var commentsError by remember { mutableStateOf<String?>(null) }
    var loadingMoreComments by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var isFavorite by remember(comicId) { mutableStateOf(false) }
    var favoriteBusy by remember(comicId) { mutableStateOf(false) }
    var showFolders by remember { mutableStateOf(false) }
    var readRecord by remember(comicId) { mutableStateOf<ReadRecord?>(null) }
    var isLiked by remember(comicId) { mutableStateOf(false) }
    var likeBusy by remember(comicId) { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var sendingComment by remember { mutableStateOf(false) }
    var recommendations by remember(comicId) { mutableStateOf<List<Comic>>(emptyList()) }
    var recommendationsLoading by remember(comicId) { mutableStateOf(false) }
    var recommendationsError by remember(comicId) { mutableStateOf<String?>(null) }
    var recommendationsReloadKey by remember(comicId) { mutableIntStateOf(0) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }
    var showMoreMenu by remember { mutableStateOf(false) }
    var moreMenuAnchor by remember { mutableStateOf(Offset.Zero) }
    var contentOrigin by remember { mutableStateOf(Offset.Zero) }

    suspend fun loadDetail() {
        detailLoading = true
        detailError = null
        try {
            val loaded = api.fetchComicDetails(comicId)
            comic = loaded
            isFavorite = loaded.isFavourite
            isLiked = loaded.isLiked
            runCatching { historyStore.touchHistory(loaded) }
        } catch (failure: Exception) {
            detailError = failure.message ?: "加载失败"
        } finally {
            detailLoading = false
        }
    }

    suspend fun loadChapters() {
        chaptersLoading = true
        chaptersError = null
        try {
            chapters = api.fetchChapters(comicId).sortedBy { it.order }
        } catch (failure: Exception) {
            chaptersError = failure.message ?: "加载失败"
        } finally {
            chaptersLoading = false
        }
    }

    suspend fun loadCommentsFirst() {
        commentsLoading = true
        commentsError = null
        try {
            val result = api.fetchComments(comicId, 1)
            comments = result.docs
            commentsPage = 1
            commentsPages = result.pages.coerceAtLeast(1)
            commentsTotal = result.total
        } catch (failure: Exception) {
            commentsError = failure.message ?: "加载失败"
        } finally {
            commentsLoading = false
        }
    }

    fun loadMoreComments() {
        if (loadingMoreComments || commentsPage >= commentsPages) return
        scope.launch {
            loadingMoreComments = true
            try {
                val nextPage = commentsPage + 1
                val result = api.fetchComments(comicId, nextPage)
                comments = comments + result.docs
                commentsPage = nextPage
                commentsPages = result.pages.coerceAtLeast(commentsPages)
                commentsTotal = maxOf(commentsTotal, result.total)
            } catch (failure: Exception) {
                snackbarHostState.showSnackbar("加载更多评论失败：${failure.message ?: "未知错误"}")
            } finally {
                loadingMoreComments = false
            }
        }
    }

    fun startReading() {
        val loaded = comic
        if (loaded != null && onOpenChapter != null) {
            val resolved = ReadingHistoryUtils.resolveStartChapter(chapters, readRecord)
            if (resolved != null) {
                onOpenChapter(
                    loaded,
                    chapters.sortedBy { it.order },
                    resolved.first,
                    resolved.second,
                )
            } else {
                scope.launch { snackbarHostState.showSnackbar("章节正在加载，请稍候") }
            }
        } else {
            scope.launch { snackbarHostState.showSnackbar("漫画详情尚未加载完成") }
        }
    }

    fun restartReading() {
        val loaded = comic
        if (loaded == null || onOpenChapter == null) {
            scope.launch { snackbarHostState.showSnackbar("漫画详情尚未加载完成") }
            return
        }
        val sorted = chapters.sortedBy { it.order }
        if (sorted.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar("章节正在加载，请稍候") }
            return
        }
        onOpenChapter(loaded, sorted, sorted.first(), 0)
    }

    fun toggleFavorite() {
        if (favoriteBusy) return
        val next = !isFavorite
        isFavorite = next
        scope.launch {
            favoriteBusy = true
            val message = try {
                api.favoriteComic(comicId)
                if (next) "已加入收藏" else "已取消收藏"
            } catch (failure: Exception) {
                isFavorite = !next
                "收藏失败：${failure.message ?: "未知错误"}"
            } finally {
                favoriteBusy = false
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    fun toggleLike() {
        if (likeBusy) return
        val next = !isLiked
        isLiked = next
        scope.launch {
            likeBusy = true
            val message = try {
                api.likeComic(comicId)
                if (next) "已点赞" else "已取消点赞"
            } catch (failure: Exception) {
                isLiked = !next
                "点赞失败：${failure.message ?: "未知错误"}"
            } finally {
                likeBusy = false
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    fun toggleCommentLike(comment: Comment) {
        val targetUid = comment.uid
        if (targetUid.isBlank()) return
        val nextLiked = !comment.isLiked
        comments = comments.map {
            if (it.uid == targetUid) {
                it.copy(
                    isLiked = nextLiked,
                    likesCount = (it.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0),
                )
            } else {
                it
            }
        }
        scope.launch {
            try {
                api.likeComment(targetUid)
            } catch (failure: Exception) {
                comments = comments.map { if (it.uid == targetUid) comment else it }
                snackbarHostState.showSnackbar("点赞失败：${failure.message ?: "未知错误"}")
            }
        }
    }

    fun sendComment() {
        val content = commentText.trim()
        val loaded = comic
        if (content.isEmpty() || sendingComment) return
        if (loaded != null && !loaded.allowComment) {
            scope.launch { snackbarHostState.showSnackbar("该漫画暂不允许评论") }
            return
        }
        sendingComment = true
        scope.launch {
            val outcome = try {
                api.sendComment(comicId, content)
                commentText = ""
                loadCommentsFirst()
                "评论已发送"
            } catch (failure: Exception) {
                "评论失败：${failure.message ?: "未知错误"}"
            } finally {
                sendingComment = false
            }
            snackbarHostState.showSnackbar(outcome)
        }
    }

    fun openChapter(chapter: Chapter) {
        val loaded = comic
        if (loaded != null && onOpenChapter != null) {
            onOpenChapter(
                loaded,
                chapters.sortedBy { it.order },
                chapter,
                0,
            )
        } else {
            scope.launch { snackbarHostState.showSnackbar("阅读器将在下一阶段迁移") }
        }
    }

    LaunchedEffect(comicId, reloadKey) {
        coroutineScope {
            launch { loadDetail() }
            launch { loadChapters() }
            launch { loadCommentsFirst() }
            launch { readRecord = runCatching { historyStore.getReadRecord(comicId) }.getOrNull() }
        }
    }

    LaunchedEffect(comic?.id, recommendationsReloadKey) {
        if (comic == null) return@LaunchedEffect
        recommendationsLoading = true
        recommendationsError = null
        recommendations = emptyList()
        coroutineScope {
            launch {
                try {
                    val official = api.fetchComicRecommendations(comicId)
                    AppLog.i("Fetch recommendation success", "comics=${official.size}")
                    recommendations = recommendations + official
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (failure: Exception) {
                    AppLog.e("Fetch recommendation error", failure)
                    recommendationsError = failure.message ?: "加载失败"
                } finally {
                    recommendationsLoading = false
                }
            }
            launch {
                try {
                    RecommendationLoader.loadExtraComics(
                        comicId = comicId,
                        fetchIds = { id, limit -> api.fetchExtraRecommendComicIds(id, limit) },
                        fetchComic = { id -> api.fetchComicDetails(id) },
                        onComic = { extra ->
                            recommendations = recommendations + extra
                            AppLog.i("Fetch extra recommendation success", extra.title)
                        },
                    )
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (failure: Exception) {
                    AppLog.w("Fetch extra recommendation error", failure.message ?: "未知错误")
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = comic?.title?.ifBlank { "漫画详情" } ?: "漫画详情",
                largeTitle = comic?.title?.ifBlank { "漫画详情" } ?: "漫画详情",
                subtitle = comic?.author?.takeIf { it.isNotBlank() } ?: "",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    TopBarActionButton(
                        icon = MiuixIcons.More,
                        contentDescription = "更多",
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.onGloballyPositioned {
                            moreMenuAnchor = it.boundsInWindow().bottomRight
                        },
                        glassIcon = MiuixIcons.Glass.More,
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
                .then(Modifier.pageBodyInsets(innerPadding))
                .onGloballyPositioned { contentOrigin = it.positionInWindow() },
        ) {
            val loaded = comic
            when {
                loaded == null && detailError != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "漫画详情加载失败",
                        message = detailError,
                        onRetry = {
                            reloadKey++
                        },
                    )
                }

                loaded == null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在加载漫画详情")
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
                    item(key = "header") {
                        DetailHeader(
                            comic = loaded,
                            apiHost = apiHost,
                            readRecord = readRecord,
                            isFavorite = isFavorite,
                            favoriteBusy = favoriteBusy,
                            isLiked = isLiked,
                            likeBusy = likeBusy,
                            onStartReading = { startReading() },
                            onRestartReading = { restartReading() },
                            onToggleFavorite = { toggleFavorite() },
                            onToggleLike = { toggleLike() },
                            onDownload = {
                                if (onOpenDownload == null) {
                                    scope.launch { snackbarHostState.showSnackbar("下载功能暂不可用") }
                                } else if (chapters.isEmpty()) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (chaptersLoading) "章节正在加载，请稍候" else "暂无可下载章节",
                                        )
                                    }
                                } else {
                                    onOpenDownload(loaded, chapters.sortedBy { it.order })
                                }
                            },
                        )
                    }
                    if (readRecord != null) {
                        item(key = "read-status") {
                            val record = readRecord
                            if (record != null) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 16.dp,
                                    insideMargin = PaddingValues(16.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = MiuixIcons.Recent,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = MiuixTheme.colorScheme.primary,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = ReadingHistoryUtils.detailReadStatusLabel(record),
                                            style = MiuixTheme.textStyles.body2,
                                            fontWeight = FontWeight.Medium,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "description") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Text(
                                text = "简介",
                                style = MiuixTheme.textStyles.title4,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = loaded.description.ifBlank { "暂无简介" },
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            )
                        }
                    }
                    item(key = "recommendations") {
                        RelatedComicsSection(
                            recommendations = recommendations,
                            loading = recommendationsLoading,
                            error = recommendationsError,
                            apiHost = apiHost,
                            onRetry = { recommendationsReloadKey++ },
                            onOpenComic = { id ->
                                if (onOpenComic != null) {
                                    onOpenComic(id)
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("暂时无法打开该推荐")
                                    }
                                }
                            },
                        )
                    }
                    item(key = "chapters-title") {
                        SectionTitle(
                            text = if (chapters.isEmpty()) "章节" else "章节（${chapters.size}）",
                        )
                    }
                    when {
                        chaptersLoading && chapters.isEmpty() -> item(key = "chapters-loading") {
                            LoadingStateCard("正在加载章节")
                        }

                        chaptersError != null -> item(key = "chapters-error") {
                            ErrorStateCard(
                                title = "章节加载失败",
                                message = chaptersError,
                                onRetry = { scope.launch { loadChapters() } },
                            )
                        }

                        chapters.isEmpty() -> item(key = "chapters-empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = "暂无章节",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        else -> itemsIndexed(
                            chapters,
                            key = { index, chapter -> "chapter-${chapter.uid}-$index" },
                        ) { _, chapter ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                BasicComponent(
                                    title = chapter.title.ifBlank { "第${chapter.order}话" },
                                    summary = chapter.updatedAt.take(10),
                                    endActions = {
                                        Icon(
                                            imageVector = MiuixIcons.ChevronForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        )
                                    },
                                    onClick = { openChapter(chapter) },
                                )
                            }
                        }
                    }
                    item(key = "comments-title") {
                        SectionTitle(
                            text = if (commentsTotal > 0) "评论（$commentsTotal）" else "评论",
                        )
                    }
                    item(key = "comment-input") {
                        if (loaded.allowComment) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(14.dp),
                            ) {
                                Column {
                                    TextField(
                                        value = commentText,
                                        onValueChange = { commentText = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 14.dp,
                                        insideMargin = DpSize(14.dp, 10.dp),
                                        label = "写下你的评论…",
                                        useLabelAsPlaceholder = true,
                                        minLines = 2,
                                        maxLines = 5,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        Button(
                                            onClick = { sendComment() },
                                            enabled = commentText.isNotBlank() && !sendingComment,
                                            colors = ButtonDefaults.buttonColorsPrimary(),
                                        ) {
                                            if (sendingComment) {
                                                CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = if (sendingComment) "发送中…" else "发送评论",
                                                style = MiuixTheme.textStyles.button,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = "该漫画暂不允许评论",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                    when {
                        commentsLoading && comments.isEmpty() -> item(key = "comments-loading") {
                            LoadingStateCard("正在加载评论")
                        }

                        commentsError != null -> item(key = "comments-error") {
                            ErrorStateCard(
                                title = "评论加载失败",
                                message = commentsError,
                                onRetry = { scope.launch { loadCommentsFirst() } },
                            )
                        }

                        comments.isEmpty() -> item(key = "comments-empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = "暂无评论",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }

                        else -> {
                            itemsIndexed(
                                comments,
                                key = { index, comment -> "comment-${comment.uid}-$index" },
                            ) { _, comment ->
                                CommentCard(
                                    comment = comment,
                                    apiHost = apiHost,
                                    onToggleLike = { toggleCommentLike(comment) },
                                    onReply = {
                                        if (onOpenSubComments != null) {
                                            onOpenSubComments(comment)
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("子评论暂不可用")
                                            }
                                        }
                                    },
                                )
                            }
                            if (commentsPage < commentsPages) {
                                item(key = "comments-more") {
                                    Button(
                                        onClick = { loadMoreComments() },
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = !loadingMoreComments,
                                        colors = ButtonDefaults.buttonColors(),
                                    ) {
                                        Text(
                                            text = if (loadingMoreComments) {
                                                "加载中…"
                                            } else {
                                                "加载更多评论（$commentsPage / $commentsPages）"
                                            },
                                            style = MiuixTheme.textStyles.button,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (moreMenuAnchor.x - contentOrigin.x).roundToInt(),
                            (moreMenuAnchor.y - contentOrigin.y).roundToInt(),
                        )
                    }
                    .size(1.dp),
            ) {
                WindowListPopup(
                    show = showMoreMenu,
                    popupPositionProvider = ListPopupDefaults.ContextMenuPositionProvider,
                    alignment = PopupPositionProvider.Align.TopEnd,
                    onDismissRequest = { showMoreMenu = false },
                ) {
                    val dismiss = LocalDismissState.current
                    val menuOptions = buildList {
                        add(DetailMenuOption("copy", "复制标题", MiuixIcons.Copy))
                        if (comic != null) {
                            add(DetailMenuOption("favorites", "放入收藏夹", MiuixIcons.Folder))
                        }
                    }
                    ListPopupColumn {
                        menuOptions.forEachIndexed { index, option ->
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
                                optionSize = menuOptions.size,
                                isSelected = false,
                                index = index,
                                onSelectedIndexChange = {
                                    dismiss?.invoke()
                                    showMoreMenu = false
                                    when (option.action) {
                                        "copy" -> {
                                            clipboard?.setPrimaryClip(
                                                ClipData.newPlainText(
                                                    "comic_title",
                                                    comic?.title.orEmpty(),
                                                ),
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar("已复制")
                                            }
                                        }
                                        "favorites" -> if (comic != null) showFolders = true
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    LocalFoldersDialog(
        show = showFolders,
        comic = comic,
        store = localFavorites,
        onDismissRequest = { showFolders = false },
        onMessage = { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
        },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.subtitle,
        color = MiuixTheme.colorScheme.onBackgroundVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun RelatedComicsSection(
    recommendations: List<Comic>,
    loading: Boolean,
    error: String?,
    apiHost: ApiHost,
    onRetry: () -> Unit,
    onOpenComic: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle("相关推荐")
        when {
            error != null -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = onRetry) {
                    Icon(
                        imageVector = MiuixIcons.Refresh,
                        contentDescription = "刷新推荐",
                        modifier = Modifier.size(22.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }

            loading && recommendations.isEmpty() -> LoadingStateCard("正在加载推荐")

            recommendations.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = MiuixIcons.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "没有数据哦~",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            else -> LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    recommendations,
                    key = { index, item -> "recommend-${item.id}-$index" },
                ) { _, item ->
                    Card(
                        modifier = Modifier.width(108.dp),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(0.dp),
                        onClick = { onOpenComic(item.id) },
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            RemoteImage(
                                url = item.thumb?.url(apiHost).orEmpty(),
                                contentDescription = item.title,
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(136.dp),
                            )
                            Text(
                                text = item.title,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    start = 9.dp,
                                    top = 7.dp,
                                    end = 9.dp,
                                    bottom = 9.dp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailHeaderInfo(
    comic: Comic,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = comic.title,
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        val author = comic.author
        if (!author.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = author,
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        if (comic.chineseTeam.isNotBlank()) {
            Text(
                text = "汉化：${comic.chineseTeam}",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = buildString {
                append(if (comic.finished) "已完结" else "连载中")
                if (comic.epsCount > 0) append(" · ${comic.epsCount}话")
                if (comic.pagesCount > 0) append(" · ${comic.pagesCount}页")
                if (comic.totalViews > 0) {
                    append(" · ${formatCount(comic.totalViews)}浏览")
                }
            },
            style = MiuixTheme.textStyles.footnote2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        val taxonomy = (comic.categories + comic.tags).take(5).joinToString(" · ")
        if (taxonomy.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = taxonomy,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailHeader(
    comic: Comic,
    apiHost: ApiHost,
    readRecord: ReadRecord?,
    isFavorite: Boolean,
    favoriteBusy: Boolean,
    isLiked: Boolean,
    likeBusy: Boolean,
    onStartReading: () -> Unit,
    onRestartReading: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleLike: () -> Unit,
    onDownload: () -> Unit,
) {
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(if (compactLayout) 12.dp else 16.dp),
    ) {
        if (compactLayout) {
            // Narrow (205dp) windows: stack the cover above the info so the text
            // column gets the full card width instead of a few characters.
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RemoteImage(
                    url = comic.thumb?.url(apiHost).orEmpty(),
                    contentDescription = comic.title,
                    modifier = Modifier
                        .width(112.dp)
                        .height(156.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.height(10.dp))
                DetailHeaderInfo(comic = comic, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Row(verticalAlignment = Alignment.Top) {
                RemoteImage(
                    url = comic.thumb?.url(apiHost).orEmpty(),
                    contentDescription = comic.title,
                    modifier = Modifier
                        .width(108.dp)
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(14.dp))
                DetailHeaderInfo(comic = comic, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(14.dp))
        if (readRecord == null) {
            Button(
                onClick = onStartReading,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("开始阅读", style = MiuixTheme.textStyles.button)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRestartReading,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text("从头开始", style = MiuixTheme.textStyles.button)
                }
                Button(
                    onClick = onStartReading,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("继续阅读", style = MiuixTheme.textStyles.button)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onToggleLike,
                enabled = !likeBusy,
                modifier = Modifier.weight(1f),
                colors = if (isLiked) {
                    ButtonDefaults.buttonColorsPrimary()
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Icon(
                    imageVector = if (isLiked) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isLiked) "已赞" else "点赞",
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                )
            }
            Button(
                onClick = onToggleFavorite,
                enabled = !favoriteBusy,
                modifier = Modifier.weight(1f),
                colors = if (isFavorite) {
                    ButtonDefaults.buttonColorsPrimary()
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Icon(
                    imageVector = if (isFavorite) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isFavorite) "已收藏" else "收藏",
                    style = MiuixTheme.textStyles.button,
                    maxLines = 1,
                )
            }
            Button(
                onClick = onDownload,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Icon(
                    imageVector = MiuixIcons.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text("下载", style = MiuixTheme.textStyles.button, maxLines = 1)
            }
        }
    }
}

private data class DetailMenuOption(
    val action: String,
    val label: String,
    val icon: ImageVector,
)
