package com.yuzuriha.inori.comics.ui.mine

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.R
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.Comment
import com.yuzuriha.inori.comics.data.CommentUser
import com.yuzuriha.inori.comics.data.DateFormatting
import com.yuzuriha.inori.comics.data.PersonalComment
import com.yuzuriha.inori.comics.data.PicaApi
import com.yuzuriha.inori.comics.data.UserProfile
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
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PersonalCommentsScreen(
    api: PicaApi,
    apiHost: ApiHost,
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onOpenSubComments: (Comment) -> Unit,
) {
    var comments by remember { mutableStateOf<List<PersonalComment>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var pages by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var hasLoaded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var pendingLikes by remember { mutableStateOf<Set<String>>(emptySet()) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    suspend fun loadFirst() {
        loading = true
        error = null
        comments = emptyList()
        hasLoaded = false
        try {
            val result = api.fetchPersonalComments(page = 1)
            comments = result.docs
            page = 1
            pages = result.pages.coerceAtLeast(1)
            hasLoaded = true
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
                val nextPage = page + 1
                val result = api.fetchPersonalComments(page = nextPage)
                val existing = comments.map { it.uid }.toSet()
                comments = comments + result.docs.filterNot { it.uid in existing }
                page = nextPage
                pages = result.pages.coerceAtLeast(pages)
            } catch (failure: Exception) {
                snackbarHostState.showSnackbar("加载更多失败：${failure.message ?: "未知错误"}")
            } finally {
                loadingMore = false
            }
        }
    }

    fun toggleLike(target: PersonalComment) {
        if (target.uid in pendingLikes) return
        val liked = !target.isLiked
        val updated = target.copy(
            isLiked = liked,
            likesCount = (target.likesCount + if (liked) 1 else -1).coerceAtLeast(0),
        )
        comments = comments.map { if (it.uid == target.uid) updated else it }
        scope.launch {
            pendingLikes = pendingLikes + target.uid
            try {
                api.likeComment(target.uid)
            } catch (failure: Exception) {
                comments = comments.map { if (it.uid == target.uid) target else it }
                snackbarHostState.showSnackbar("点赞失败：${failure.message ?: "未知错误"}")
            } finally {
                pendingLikes = pendingLikes - target.uid
            }
        }
    }

    LaunchedEffect(apiHost) {
        runCatching { api.fetchProfile() }.onSuccess { profile = it }
    }

    LaunchedEffect(apiHost) {
        loadFirst()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "我的评论",
                largeTitle = "我的评论",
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
                loading && !hasLoaded -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在加载我的评论")
                }

                error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "评论加载失败",
                        message = error,
                        onRetry = { scope.launch { loadFirst() } },
                    )
                }

                hasLoaded && comments.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "还没有发表过评论",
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
                    items(
                        items = comments,
                        key = { item -> item.uid.ifBlank { item.id ?: item.content } },
                    ) { item ->
                        PersonalCommentCard(
                            item = item,
                            profile = profile,
                            apiHost = apiHost,
                            onToggleLike = { toggleLike(item) },
                            onReply = {
                                onOpenSubComments(item.toComment(profile))
                            },
                            onOpenSource = {
                                val comic = item.comic
                                if (comic != null && comic.id.isNotBlank()) {
                                    onOpenDetails(comic.id)
                                } else if (item.game != null) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("暂不支持跳转游戏")
                                    }
                                }
                            },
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
                        } else {
                            Text(
                                text = "没有更多数据了",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalCommentCard(
    item: PersonalComment,
    profile: UserProfile?,
    apiHost: ApiHost,
    onToggleLike: () -> Unit,
    onReply: () -> Unit,
    onOpenSource: () -> Unit,
) {
    val avatarUrl = profile?.avatar?.url(apiHost).orEmpty()
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(14.dp),
        onClick = onOpenSource,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            if (avatarUrl.isNotBlank()) {
                RemoteImage(
                    url = avatarUrl,
                    contentDescription = profile?.name,
                    modifier = Modifier.size(44.dp).clip(CircleShape),
                )
            } else {
                Image(
                    painter = painterResource(R.drawable.foreground),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp).clip(CircleShape),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile?.name?.ifBlank { "我" } ?: "我",
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val time = DateFormatting.formatDateTime(item.createdAt)
                    if (time.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = time,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.content,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
                if (item.sourceTitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ">> ${item.sourceTitle}",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(
                        text = if (item.likesCount > 0) "赞 ${item.likesCount}" else "赞",
                        onClick = onToggleLike,
                        colors = ButtonDefaults.textButtonColors(
                            color = Color.Transparent,
                            disabledColor = Color.Transparent,
                            textColor = if (item.isLiked) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            },
                            disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                        ),
                    )
                    TextButton(
                        text = if (item.replyCount > 0) "回复 ${item.replyCount}" else "回复",
                        onClick = onReply,
                        colors = ButtonDefaults.textButtonColors(
                            color = Color.Transparent,
                            disabledColor = Color.Transparent,
                            textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                        ),
                    )
                }
            }
        }
    }
}

private fun PersonalComment.toComment(profile: UserProfile?): Comment = Comment(
    uid = uid,
    content = content,
    user = CommentUser(
        id = profile?.id.orEmpty(),
        name = profile?.name?.ifBlank { "我" } ?: "我",
        avatar = profile?.avatar,
        level = profile?.level ?: 0,
    ),
    createdAt = createdAt,
    id = id ?: uid,
    likesCount = likesCount,
    commentsCount = commentsCount,
    totalComments = totalComments,
    isLiked = isLiked,
)
