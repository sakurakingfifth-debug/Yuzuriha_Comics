package com.yuzuriha.inori.comics.ui.comments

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.DpSize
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
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SubCommentsScreen(
    parent: Comment,
    api: PicaApi,
    apiHost: ApiHost,
    onBack: () -> Unit,
) {
    var replies by remember { mutableStateOf<List<Comment>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var pages by remember { mutableIntStateOf(1) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var replyText by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    suspend fun loadFirst() {
        loading = true
        error = null
        try {
            val result = api.fetchSubComments(parent.uid, 1)
            replies = result.docs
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
                val result = api.fetchSubComments(parent.uid, next)
                replies = replies + result.docs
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

    fun toggleReplyLike(reply: Comment) {
        val targetUid = reply.uid
        if (targetUid.isBlank()) return
        val nextLiked = !reply.isLiked
        replies = replies.map {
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
                replies = replies.map { if (it.uid == targetUid) reply else it }
                snackbarHostState.showSnackbar("点赞失败：${failure.message ?: "未知错误"}")
            }
        }
    }

    fun sendReply() {
        val content = replyText.trim()
        if (content.isEmpty() || sending) return
        sending = true
        scope.launch {
            val outcome = try {
                api.sendReply(parent.uid, content)
                replyText = ""
                val result = api.fetchSubComments(parent.uid, 1)
                replies = result.docs
                page = 1
                pages = result.pages.coerceAtLeast(1)
                total = result.total
                "回复已发送"
            } catch (failure: Exception) {
                "回复失败：${failure.message ?: "未知错误"}"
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
                title = "子评论",
                largeTitle = "子评论",
                subtitle = parent.user.name.ifBlank { "匿名用户" },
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
                item(key = "parent") {
                    ParentCommentCard(parent = parent, apiHost = apiHost)
                }
                item(key = "reply-input") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(14.dp),
                    ) {
                        Column {
                            TextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                insideMargin = DpSize(14.dp, 10.dp),
                                label = "回复 ${parent.user.name.ifBlank { "匿名用户" }}…",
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
                                    onClick = { sendReply() },
                                    enabled = replyText.isNotBlank() && !sending,
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                ) {
                                    if (sending) {
                                        CircularProgressIndicator(size = 16.dp, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (sending) "发送中…" else "发送回复",
                                        style = MiuixTheme.textStyles.button,
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "replies-title") {
                    Text(
                        text = if (total > 0) "回复（$total）" else "回复",
                        style = MiuixTheme.textStyles.subtitle,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                when {
                    error != null && replies.isEmpty() -> item(key = "error") {
                        ErrorStateCard(
                            title = "子评论加载失败",
                            message = error,
                            onRetry = { reloadKey++ },
                        )
                    }

                    loading && replies.isEmpty() -> item(key = "loading") {
                        LoadingStateCard("正在加载子评论")
                    }

                    replies.isEmpty() -> item(key = "empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Text(
                                text = "还没有回复，来抢沙发吧",
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }

                    else -> {
                        itemsIndexed(
                            replies,
                            key = { index, reply -> "reply-${reply.uid.ifBlank { reply.id }}-$index" },
                        ) { _, reply ->
                            CommentCard(
                                comment = reply,
                                apiHost = apiHost,
                                onToggleLike = { toggleReplyLike(reply) },
                                onReply = null,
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

@Composable
private fun ParentCommentCard(
    parent: Comment,
    apiHost: ApiHost,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            RemoteImage(
                url = parent.user.avatar?.url(apiHost).orEmpty(),
                contentDescription = parent.user.name,
                modifier = Modifier.size(40.dp).clip(CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = parent.user.name.ifBlank { "匿名用户" },
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                )
                if (parent.createdAt.isNotBlank()) {
                    Text(
                        text = parent.createdAt.take(10),
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = parent.content,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
        }
    }
}
