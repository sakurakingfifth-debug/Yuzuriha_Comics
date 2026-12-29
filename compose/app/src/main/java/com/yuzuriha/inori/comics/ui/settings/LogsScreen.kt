package com.yuzuriha.inori.comics.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.AppLogEntry
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.ErrorStateCard
import com.yuzuriha.inori.comics.ui.components.LoadingStateCard
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LogsScreen(onBack: () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    var logs by remember { mutableStateOf<List<AppLogEntry>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var clearing by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = remember {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    LaunchedEffect(reloadKey) {
        error = null
        try {
            logs = withContext(Dispatchers.IO) { AppLog.read() }
        } catch (failure: Exception) {
            error = failure.message ?: "读取日志失败"
            logs = emptyList()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "日志",
                largeTitle = "日志",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    if (clearing) {
                        IconButton(onClick = {}, enabled = false) {
                            CircularProgressIndicator(size = 20.dp, strokeWidth = 2.dp)
                        }
                    } else {
                        TopBarActionButton(
                            icon = MiuixIcons.Delete,
                            contentDescription = "清空日志",
                            onClick = {
                                if (clearing) return@TopBarActionButton
                                clearing = true
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) { AppLog.clear() }
                                        reloadKey++
                                        snackbarHostState.showSnackbar("日志已清空")
                                    } finally {
                                        clearing = false
                                    }
                                }
                            },
                            glassIcon = MiuixIcons.Glass.Delete,
                        )
                    }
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
            val data = logs
            when {
                data == null && error != null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(
                        horizontal = if (compactLayout) 12.dp else 16.dp,
                        vertical = 8.dp,
                    ),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorStateCard(
                        title = "日志加载失败",
                        message = error,
                        onRetry = { reloadKey++ },
                    )
                }

                data == null -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(
                        horizontal = if (compactLayout) 12.dp else 16.dp,
                        vertical = 8.dp,
                    ),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LoadingStateCard("正在读取日志")
                }

                data.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize().padding(top = topInset).padding(if (compactLayout) 16.dp else 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = MiuixIcons.Info,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "暂无日志",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = if (compactLayout) 8.dp else 12.dp,
                        top = topInset + 8.dp,
                        end = if (compactLayout) 8.dp else 12.dp,
                        bottom = 28.dp + bottomInset,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(count = data.size, key = { position -> "log-$position" }) { position ->
                        val entry = data[data.lastIndex - position]
                        LogCard(
                            entry = entry,
                            compact = compactLayout,
                            onCopy = {
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("log", entry.toDisplayString()),
                                )
                                scope.launch { snackbarHostState.showSnackbar("已复制") }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LogCard(
    entry: AppLogEntry,
    onCopy: () -> Unit,
    compact: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val level = entry.level.lowercase()
    val (textColor, bgColor) = when (level) {
        "error", "fatal" -> colors.error to colors.errorContainer.copy(alpha = 0.4f)
        "warning", "warn" -> {
            val foreground = if (dark) Color(0xFFFFCB75) else Color(0xFF8B5200)
            val background = if (dark) Color(0xFF4A340B) else Color(0xFFFFEBC9)
            foreground to background
        }

        "info" -> {
            val foreground = if (dark) Color(0xFF8AC7FF) else Color(0xFF0A6FD0)
            val background = if (dark) Color(0xFF133B5D) else Color(0xFFDCEEFF)
            foreground to background
        }

        "debug", "trace" -> colors.primaryVariant to colors.tertiaryContainer.copy(alpha = 0.45f)
        else -> colors.primary to colors.tertiaryContainer.copy(alpha = 0.45f)
    }
    val label = if (level == "warning") "WARN" else entry.level.uppercase().ifBlank { "LOG" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(textColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(
                        start = if (compact) 10.dp else 12.dp,
                        top = 8.dp,
                        end = if (compact) 4.dp else 6.dp,
                        bottom = if (compact) 10.dp else 12.dp,
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(bgColor)
                            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(textColor),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = label,
                            style = MiuixTheme.textStyles.footnote2,
                            color = textColor,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = entry.time,
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.onSurfaceVariantSummary,
                    )
                    IconButton(
                        onClick = onCopy,
                        minWidth = 36.dp,
                        minHeight = 36.dp,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Copy,
                            contentDescription = "复制日志",
                            modifier = Modifier.size(18.dp),
                            tint = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SelectionContainer {
                    Text(
                        text = entry.message,
                        style = MiuixTheme.textStyles.body1,
                        color = colors.onSurface,
                    )
                }
                if (!entry.error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    LogDetailBlock(
                        title = "Error",
                        text = entry.error,
                        background = colors.errorContainer.copy(alpha = 0.28f),
                        titleColor = colors.error,
                        textColor = colors.onErrorContainer,
                        compact = compact,
                    )
                }
                if (!entry.stackTrace.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    LogDetailBlock(
                        title = "Stack Trace",
                        text = entry.stackTrace,
                        background = colors.surfaceContainerHighest,
                        titleColor = colors.onSurfaceVariantSummary,
                        textColor = colors.onSurface,
                        compact = compact,
                    )
                }
            }
        }
    }
}

@Composable
private fun LogDetailBlock(
    title: String,
    text: String,
    background: Color,
    titleColor: Color,
    textColor: Color,
    compact: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote2,
            color = titleColor,
            fontWeight = FontWeight.Bold,
        )
        SelectionContainer {
            Text(
                text = text,
                style = MiuixTheme.textStyles.footnote2,
                color = textColor,
            )
        }
    }
}
