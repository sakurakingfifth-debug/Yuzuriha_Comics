package com.yuzuriha.inori.comics.ui.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ComicCategories
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.SelectionPill
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun VisibleCategoriesScreen(
    visibleCategories: List<String>,
    onChange: (List<String>) -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    var selected by remember {
        mutableStateOf(
            if (visibleCategories.isEmpty()) {
                ComicCategories.VISIBLE_OPTIONS.toSet()
            } else {
                visibleCategories.toSet()
            },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "显示的分类",
                largeTitle = "显示的分类",
                subtitle = "已选择 ${selected.size} / ${ComicCategories.VISIBLE_OPTIONS.size}",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding))
                .padding(top = innerPadding.calculateTopPadding())
                .padding(horizontal = if (compactLayout) 12.dp else 16.dp)
                .padding(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "点击切换首页的分类与快捷入口；全部取消时恢复显示全部。",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = if (compactLayout) 4.dp else 8.dp),
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (compactLayout) {
                    2
                } else {
                    (maxWidth.value / 180f).toInt().coerceIn(2, 6)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp + innerPadding.calculateBottomPadding()),
                    verticalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 8.dp),
                ) {
                    items(ComicCategories.VISIBLE_OPTIONS, key = { it }) { title ->
                        val checked = title in selected
                        SelectionPill(
                            text = title,
                            selected = checked,
                            modifier = Modifier.fillMaxWidth(),
                            compact = compactLayout,
                            onClick = {
                                val updated = if (checked) selected - title else selected + title
                                selected = updated
                                onChange(updated.toList())
                            },
                        )
                    }
                }
            }
        }
    }
}
