package com.yuzuriha.inori.comics.ui.comments

import androidx.compose.foundation.layout.Arrangement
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
import com.yuzuriha.inori.comics.data.Comment
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Standalone comment list for a comic id. Used by the home "留言板" shortcut
 * (board comic id) and reusable for any comment-only view.
 */
@Composable
fun ComicCommentsScreen(
    comicId: String,
    api: PicaApi,
    apiHost: ApiHost,
    onBack: () -> Unit,
    onOpenSubComments: (Comment) -> Unit,
) {
    var comments by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var pages by remember { mutableIntStateOf(1) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var commentText by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    suspend fun loadFirst() {
        loading = true
        error = null
        try {
            val result = api.fetchComments(comicId, 1)
            comments = result.docs
            page = 1
            pages = result.pages.coerceAtLeast(1)
            total = result.total
        } catch (failure: Exception) {
            error = failure.message ?: "加载失败"
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loading || loadingMore || page >= pages) return
        scope.launch {
            loadingMore = true
            try {
                val next = page + 1
                val result = api.fetchComments(comicId, next)
                comments = comments + result.docs
                page = next
                pages = result.pages.coerceAtLeast(pages)
                total = maxOf(total, result.total)
            } catch (failure: Exception) {
                snackbarHostState.showSnackbar("加载更多失败：${failure.message ?: "未知错误"}")
            } finally {
                loadingMore = false
            }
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
        if (content.isEmpty() || sending) return
        sending = true
        scope.launch {
            val outcome = try {
                api.sendComment(comicId, content)
                commentText = ""
                loadFirst()
                "评论已发送"
            } catch (failure: Exception) {
                "评论失败：${failure.message ?: "未知错误"}"
            } finally {
                sending = false
            }
            snackbarHostState.showSnackbar(outcome)
        }
    }

    LaunchedEffect(reloadKey) {
        loadFirst()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "留言板",
                largeTitle = "留言板",
                subtitle = if (total > 0) "共 $total 条评论" else "站点公告与大家的讨论",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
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
                loading && comments.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在加载评论")
                }

                error != null && comments.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "评论加载失败",
                        message = error,
                        onRetry = { reloadKey++ },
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
                    item(key = "comment-input") {
                        CommentInputCard(
                            value = commentText,
                            onValueChange = { commentText = it },
                            sending = sending,
                            onSend = { sendComment() },
                        )
                    }
                    item(key = "comments-title") {
                        Text(
                            text = if (total > 0) "全部评论（$total）" else "全部评论",
                            style = MiuixTheme.textStyles.subtitle,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (comments.isEmpty()) {
                        item(key = "empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                insideMargin = PaddingValues(16.dp),
                            ) {
                                Text(
                                    text = "还没有留言，来说两句吧",
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            comments,
                            key = { index, comment -> "comment-${comment.uid.ifBlank { comment.id }}-$index" },
                        ) { _, comment ->
                            CommentCard(
                                comment = comment,
                                apiHost = apiHost,
                                onToggleLike = { toggleCommentLike(comment) },
                                onReply = { onOpenSubComments(comment) },
                            )
                        }
                        item(key = "footer") {
                            if (page < pages) {
                                Button(
                                    onClick = { loadMore() },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !loadingMore,
                                    colors = ButtonDefaults.buttonColors(),
                                ) {
                                    Text(
                                        text = if (loadingMore) "加载中…" else "加载更多（$page / $pages）",
                                        style = MiuixTheme.textStyles.button,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
