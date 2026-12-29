package com.yuzuriha.inori.comics.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.PageNavigation
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * Port of Flutter's `PageSelector`: previous / "页面: x / y" jump button / next,
 * rendered above and below paginated comic lists.
 *
 * On narrow windows (<320dp) the three parts no longer fit on one line, so the
 * page pill sits on its own centered row and the two page buttons share the row
 * below it. Regular widths keep the single-row layout unchanged.
 */
@Composable
fun PageSelector(
    currentPage: Int,
    pages: Int,
    onPageChange: (Int) -> Unit,
    onInvalidPage: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpText by remember { mutableStateOf("") }
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val buttonColors = ButtonDefaults.textButtonColors(
        color = Color.Transparent,
        disabledColor = Color.Transparent,
        textColor = MiuixTheme.colorScheme.primary,
        disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
    )
    // The IME "Done" key submits as well, so tiny windows where the soft
    // keyboard covers the dialog buttons can still jump without extra taps.
    fun submitJump() {
        val target = PageNavigation.parseJump(jumpText, pages)
        showJumpDialog = false
        if (target != null) {
            onPageChange(target)
        } else if (jumpText.isNotBlank()) {
            onInvalidPage()
        }
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = if (compactLayout) 14.dp else 16.dp,
        insideMargin = if (compactLayout) {
            PaddingValues(horizontal = 4.dp, vertical = 6.dp)
        } else {
            PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        },
    ) {
        if (compactLayout) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                PageJumpPill(
                    currentPage = currentPage,
                    pages = pages,
                    enabled = enabled,
                    padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    onClick = {
                        jumpText = ""
                        showJumpDialog = true
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PageTextButton(
                        text = "上一页",
                        onClick = { onPageChange(currentPage - 1) },
                        enabled = enabled && currentPage > 1,
                        colors = buttonColors,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                    PageTextButton(
                        text = "下一页",
                        onClick = { onPageChange(currentPage + 1) },
                        enabled = enabled && currentPage < pages,
                        colors = buttonColors,
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageTextButton(
                    text = "上一页",
                    onClick = { onPageChange(currentPage - 1) },
                    enabled = enabled && currentPage > 1,
                    colors = buttonColors,
                )
                Spacer(Modifier.weight(1f))
                PageJumpPill(
                    currentPage = currentPage,
                    pages = pages,
                    enabled = enabled,
                    padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    onClick = {
                        jumpText = ""
                        showJumpDialog = true
                    },
                )
                Spacer(Modifier.weight(1f))
                PageTextButton(
                    text = "下一页",
                    onClick = { onPageChange(currentPage + 1) },
                    enabled = enabled && currentPage < pages,
                    colors = buttonColors,
                )
            }
        }
    }

    WindowDialog(
        show = showJumpDialog,
        title = "页面跳转",
        onDismissRequest = { showJumpDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(
                value = jumpText,
                onValueChange = { raw -> jumpText = raw.filter { it.isDigit() }.take(6) },
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = if (compactLayout) 14.dp else 16.dp,
                insideMargin = if (compactLayout) DpSize(12.dp, 10.dp) else DpSize(16.dp, 12.dp),
                label = "页码",
                useLabelAsPlaceholder = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submitJump() }),
            )
            Text(
                text = "输入范围: 1-$pages",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compactLayout) 8.dp else 12.dp),
            ) {
                Button(
                    onClick = { showJumpDialog = false },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(),
                    insideMargin = if (compactLayout) {
                        PaddingValues(horizontal = 8.dp, vertical = 13.dp)
                    } else {
                        ButtonDefaults.InsideMargin
                    },
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                Button(
                    onClick = { submitJump() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    insideMargin = if (compactLayout) {
                        PaddingValues(horizontal = 8.dp, vertical = 13.dp)
                    } else {
                        ButtonDefaults.InsideMargin
                    },
                ) {
                    Text("提交", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

@Composable
private fun PageJumpPill(
    currentPage: Int,
    pages: Int,
    enabled: Boolean,
    padding: PaddingValues,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MiuixTheme.colorScheme.tertiaryContainer)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(padding),
    ) {
        Text(
            text = "页面: $currentPage / $pages",
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun PageTextButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    colors: TextButtonColors,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    TextButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        minWidth = if (compact) 0.dp else ButtonDefaults.MinWidth,
        minHeight = if (compact) 36.dp else ButtonDefaults.MinHeight,
        insideMargin = if (compact) {
            PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        } else {
            ButtonDefaults.InsideMargin
        },
    )
}
