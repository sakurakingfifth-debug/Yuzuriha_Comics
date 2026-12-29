package com.yuzuriha.inori.comics.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as lazyItemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.Doc
import kotlin.math.ceil
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Renders a comic list as detailed row cards (Flutter's "详细") or a cover
 * grid (Flutter's "简洁") whose tile width follows the `scale` preference.
 */
@Composable
fun ComicCollection(
    docs: List<Doc>,
    apiHost: ApiHost,
    simpleMode: Boolean,
    scale: Float,
    onOpen: (Doc) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(10.dp),
    rankProvider: ((Int) -> Int?)? = null,
    itemAction: (@Composable (Doc) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    resetScrollKey: Int = 0,
) {
    if (simpleMode) {
        val spacing = 10.dp
        val maxExtent = (130f * scale).coerceIn(60f, 260f).dp
        BoxWithConstraints(modifier = modifier) {
            val layoutDirection = LocalLayoutDirection.current
            val horizontalPadding = contentPadding.calculateStartPadding(layoutDirection) +
                contentPadding.calculateEndPadding(layoutDirection)
            val available = (maxWidth - horizontalPadding).coerceAtLeast(1.dp)
            val columnCount = ceil(((available + spacing) / (maxExtent + spacing)).toDouble())
                .toInt()
                .coerceAtLeast(1)
            val gridState = rememberLazyGridState()
            LaunchedEffect(resetScrollKey) {
                if (resetScrollKey > 0) runCatching { gridState.scrollToItem(0) }
            }
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnCount),
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding,
                verticalArrangement = verticalArrangement,
                horizontalArrangement = horizontalArrangement,
            ) {
                if (header != null) {
                    item(key = "header", span = { GridItemSpan(maxLineSpan) }) { header() }
                }
                gridItemsIndexed(
                    docs,
                    key = { index, doc -> "simple-${doc.uid.ifBlank { doc.id ?: doc.title }}-$index" },
                ) { index, doc ->
                    SimpleComicTile(
                        doc = doc,
                        apiHost = apiHost,
                        rank = rankProvider?.invoke(index),
                        action = itemAction?.let { action -> { action(doc) } },
                        onClick = { onOpen(doc) },
                    )
                }
                if (footer != null) {
                    item(key = "footer", span = { GridItemSpan(maxLineSpan) }) { footer() }
                }
            }
        }
    } else {
        val listState = rememberLazyListState()
        LaunchedEffect(resetScrollKey) {
            if (resetScrollKey > 0) runCatching { listState.scrollToItem(0) }
        }
        LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = contentPadding,
            verticalArrangement = verticalArrangement,
        ) {
            if (header != null) {
                item(key = "header") { header() }
            }
            lazyItemsIndexed(
                docs,
                key = { index, doc -> "detail-${doc.uid.ifBlank { doc.id ?: doc.title }}-$index" },
            ) { index, doc ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComicRowCard(
                        doc = doc,
                        apiHost = apiHost,
                        rank = rankProvider?.invoke(index),
                        modifier = Modifier.weight(1f),
                        onClick = { onOpen(doc) },
                    )
                    itemAction?.let { action -> action(doc) }
                }
            }
            if (footer != null) {
                item(key = "footer") { footer() }
            }
        }
    }
}

@Composable
private fun SimpleComicTile(
    doc: Doc,
    apiHost: ApiHost,
    rank: Int?,
    action: (@Composable () -> Unit)?,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 14.dp,
        insideMargin = PaddingValues(4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f / 1.4f),
            ) {
                RemoteImage(
                    url = doc.thumb?.url(apiHost).orEmpty(),
                    contentDescription = doc.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp)),
                )
                if (rank != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MiuixTheme.colorScheme.primary)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "#$rank",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                }
                if (doc.finished) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "完",
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (action != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.82f)),
                    ) {
                        action()
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = doc.title,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
            )
        }
    }
}
