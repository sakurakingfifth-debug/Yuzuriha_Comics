package com.yuzuriha.inori.comics.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.data.DownloadChapter
import com.yuzuriha.inori.comics.data.DownloadComic
import com.yuzuriha.inori.comics.data.DownloadManager
import com.yuzuriha.inori.comics.data.DownloadUtils
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DownloadSelectScreen(
    comicId: String,
    comicTitle: String,
    coverUrl: String,
    chapters: List<DownloadChapter>,
    downloads: DownloadManager,
    onBack: () -> Unit,
    onQueued: () -> Unit,
) {
    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    val existingTask = tasks.firstOrNull { it.comic.id == comicId }
    val downloadedKeys = remember(existingTask) {
        existingTask?.chapters?.map { DownloadUtils.chapterKey(it) }?.toSet().orEmpty()
    }
    var selectedKeys by remember(comicId) { mutableStateOf(setOf<String>()) }
    val orderedChapters = remember(chapters) { chapters.sortedBy { it.order } }
    val pendingChapters = orderedChapters.filterNot { DownloadUtils.chapterKey(it) in downloadedKeys }
    val allPendingSelected =
        pendingChapters.isNotEmpty() && pendingChapters.all { DownloadUtils.chapterKey(it) in selectedKeys }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()

    fun startDownload(chaptersToDownload: List<DownloadChapter>) {
        if (chaptersToDownload.isEmpty()) return
        downloads.enqueue(
            comic = DownloadComic(id = comicId, title = comicTitle, cover = coverUrl),
            chapters = chaptersToDownload,
        )
        onQueued()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "下载",
                largeTitle = "下载",
                subtitle = comicTitle,
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { startDownload(pendingChapters) },
                        modifier = Modifier.weight(1f),
                        enabled = pendingChapters.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(),
                    ) {
                        Text(
                            text = if (downloadedKeys.isEmpty()) "下载全部" else "下载未下载",
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                    Button(
                        onClick = {
                            startDownload(
                                orderedChapters.filter {
                                    DownloadUtils.chapterKey(it) in selectedKeys
                                },
                            )
                        },
                        modifier = Modifier.weight(1f),
                        enabled = selectedKeys.isNotEmpty(),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(
                            text = if (selectedKeys.isEmpty()) "下载所选" else "下载所选（${selectedKeys.size}）",
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val bottomInset = innerPadding.calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding))
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = topInset + 8.dp,
                end = 16.dp,
                bottom = bottomInset + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "select-all") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (downloadedKeys.isEmpty()) {
                            "共 ${orderedChapters.size} 话"
                        } else {
                            "共 ${orderedChapters.size} 话 · 已加入 ${downloadedKeys.size} 话"
                        },
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    if (pendingChapters.isNotEmpty()) {
                        TextButton(
                            text = if (allPendingSelected) "取消全选" else "全选",
                            onClick = {
                                selectedKeys = if (allPendingSelected) {
                                    emptySet()
                                } else {
                                    pendingChapters.map { DownloadUtils.chapterKey(it) }.toSet()
                                }
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
            items(orderedChapters, key = { "chapter-${it.order}-${it.id}" }) { chapter ->
                val key = DownloadUtils.chapterKey(chapter)
                val downloaded = key in downloadedKeys
                val checked = downloaded || key in selectedKeys
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    CheckboxPreference(
                        title = chapter.title.ifBlank { "第${chapter.order}话" },
                        summary = if (downloaded) "已加入下载" else null,
                        checked = checked,
                        enabled = !downloaded,
                        onCheckedChange = { value ->
                            if (!downloaded) {
                                selectedKeys = if (value) {
                                    selectedKeys + key
                                } else {
                                    selectedKeys - key
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
