package com.yuzuriha.inori.comics.ui.localfavorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.Comic
import com.yuzuriha.inori.comics.data.LocalFolder
import com.yuzuriha.inori.comics.data.LocalFavoritesStore
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * Dialog opened from the comic details page. Lists every local folder with a
 * checkbox reflecting whether the current comic is saved in it and allows
 * creating a new folder inline.
 */
@Composable
fun LocalFoldersDialog(
    show: Boolean,
    comic: Comic?,
    store: LocalFavoritesStore,
    onDismissRequest: () -> Unit,
    onMessage: (String) -> Unit,
) {
    var folders by remember { mutableStateOf<List<LocalFolder>>(emptyList()) }
    var newName by remember { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(show, comic?.id, reloadKey) {
        if (show && comic != null) {
            folders = runCatching { store.getFoldersByComic(comic.id) }.getOrDefault(emptyList())
        }
    }
    LaunchedEffect(show) {
        if (show) newName = ""
    }

    WindowDialog(
        show = show,
        title = "本地收藏夹",
        summary = comic?.title?.takeIf { it.isNotBlank() },
        onDismissRequest = onDismissRequest,
    ) {
        val loadedComic = comic
        Column(
            modifier = Modifier
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (folders.isEmpty()) {
                Text(
                    text = "还没有收藏夹，可在下方新建。",
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            folders.forEach { folder ->
                CheckboxPreference(
                    title = folder.name,
                    summary = "漫画：${folder.comicCount}",
                    checked = folder.favorited,
                    onCheckedChange = {
                        if (loadedComic != null) {
                            scope.launch {
                                val message = try {
                                    val added = store.toggleComicInFolder(loadedComic, folder.id)
                                    if (added) "已添加到「${folder.name}」" else "已从「${folder.name}」移除"
                                } catch (failure: Exception) {
                                    "操作失败：${failure.message ?: "未知错误"}"
                                }
                                reloadKey++
                                onMessage(message)
                            }
                        }
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    insideMargin = DpSize(14.dp, 10.dp),
                    label = "新建收藏夹",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                )
                Button(
                    onClick = {
                        val name = newName.trim()
                        if (name.isNotEmpty()) {
                            scope.launch {
                                val created = runCatching { store.createFolder(name) }.getOrElse { false }
                                if (created) newName = ""
                                reloadKey++
                                onMessage(if (created) "已新建「$name」" else "「$name」已存在或创建失败")
                            }
                        }
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("新建", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}
