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
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * Port of Flutter's `PageSelector`: previous / "页面: x / y" jump button / next,
 * rendered above and below paginated comic lists.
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
    val buttonColors = ButtonDefaults.textButtonColors(
        color = Color.Transparent,
        disabledColor = Color.Transparent,
        textColor = MiuixTheme.colorScheme.primary,
        disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                text = "上一页",
                onClick = { onPageChange(currentPage - 1) },
                enabled = enabled && currentPage > 1,
                colors = buttonColors,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.tertiaryContainer)
                    .clickable(enabled = enabled) {
                        jumpText = ""
                        showJumpDialog = true
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "页面: $currentPage / $pages",
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onTertiaryContainer,
                )
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                text = "下一页",
                onClick = { onPageChange(currentPage + 1) },
                enabled = enabled && currentPage < pages,
                colors = buttonColors,
            )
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
                cornerRadius = 16.dp,
                insideMargin = DpSize(16.dp, 12.dp),
                label = "页码",
                useLabelAsPlaceholder = true,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
            )
            Text(
                text = "输入范围: 1-$pages",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { showJumpDialog = false },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                Button(
                    onClick = {
                        val target = PageNavigation.parseJump(jumpText, pages)
                        showJumpDialog = false
                        if (target != null) {
                            onPageChange(target)
                        } else if (jumpText.isNotBlank()) {
                            onInvalidPage()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text("提交", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}
