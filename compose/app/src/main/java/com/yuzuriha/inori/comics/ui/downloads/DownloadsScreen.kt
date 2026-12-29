package com.yuzuriha.inori.comics.ui.downloads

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.DownloadStatus
import com.yuzuriha.inori.comics.data.DownloadTask
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.RemoteImage
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun DownloadsScreen(
    downloads: DownloadManager,
    apiHost: ApiHost,
    onBack: () -> Unit,
    onOpenReader: (DownloadTask) -> Unit,
) {
    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<DownloadTask?>(null) }
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "下载管理",
                largeTitle = "下载管理",
                subtitle = if (tasks.isEmpty()) "" else "共 ${tasks.size} 个任务",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "还没有下载任务",
                            style = MiuixTheme.textStyles.title4,
                            color = MiuixTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "在漫画详情点击「下载」选择章节，即可离线阅读",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(tasks, key = { it.comic.id }) { task ->
                        DownloadTaskCard(
                            task = task,
                            apiHost = apiHost,
                            onPause = { downloads.pause(task.comic.id) },
                            onResume = { downloads.resume(task.comic.id) },
                            onRead = { onOpenReader(task) },
                            onDelete = { pendingDelete = task },
                        )
                    }
                }
            }
        }
    }

    val deleting = pendingDelete
    WindowDialog(
        show = deleting != null,
        title = "删除下载",
        summary = deleting?.let { "将删除《${it.comic.title.ifBlank { it.comic.id }}》已下载的全部图片与任务记录。" },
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
private fun DownloadTaskCard(
    task: DownloadTask,
    apiHost: ApiHost,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRead: () -> Unit,
    onDelete: () -> Unit,
) {
    val status = DownloadStatus.fromName(task.status)
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            RemoteImage(
                url = task.comic.cover,
                contentDescription = task.comic.title,
                modifier = Modifier
                    .width(72.dp)
                    .height(100.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(12.dp))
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
                    text = statusSummary(task, status),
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
                Spacer(Modifier.height(8.dp))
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    when (status) {
                        DownloadStatus.queued, DownloadStatus.downloading -> {
                            ActionTextButton("暂停", onPause, primary = false)
                        }

                        DownloadStatus.paused -> {
                            ActionTextButton("继续", onResume, primary = true)
                        }

                        DownloadStatus.error -> {
                            ActionTextButton("重试", onResume, primary = true)
                        }

                        DownloadStatus.completed -> {
                            ActionTextButton("离线阅读", onRead, primary = true)
                        }
                    }
                    ActionTextButton("删除", onDelete, primary = false)
                }
            }
        }
    }
}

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
            color = androidx.compose.ui.graphics.Color.Transparent,
            disabledColor = androidx.compose.ui.graphics.Color.Transparent,
            textColor = if (primary) {
                MiuixTheme.colorScheme.primary
            } else {
                MiuixTheme.colorScheme.onSurfaceVariantSummary
            },
            disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
        ),
    )
}

private fun statusSummary(task: DownloadTask, status: DownloadStatus): String {
    val chapterCount = task.chapters.size
    return when (status) {
        DownloadStatus.queued -> "等待中 · 共 $chapterCount 话"
        DownloadStatus.downloading -> "下载中 ${task.completed}/${task.total} 张 · 共 $chapterCount 话"
        DownloadStatus.paused -> "已暂停 ${task.completed}/${task.total} 张 · 共 $chapterCount 话"
        DownloadStatus.completed -> "已完成 · 共 $chapterCount 话"
        DownloadStatus.error -> "下载出错 ${task.completed}/${task.total} 张"
    }
}
