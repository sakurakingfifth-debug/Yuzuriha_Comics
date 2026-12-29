package com.yuzuriha.inori.comics.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun ChangePasswordDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onChangePassword: suspend (String) -> Unit,
    onSuccess: () -> Unit,
) {
    var password by remember(show) { mutableStateOf("") }
    var error by remember(show) { mutableStateOf<String?>(null) }
    var submitting by remember(show) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    WindowDialog(
        show = show,
        title = "修改密码",
        onDismissRequest = { if (!submitting) onDismissRequest() },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                value = password,
                onValueChange = {
                    password = it
                    if (error != null) error = null
                },
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = DpSize(16.dp, 12.dp),
                label = "新密码",
                useLabelAsPlaceholder = true,
                singleLine = true,
            )
            val message = error
            if (message != null) {
                Text(
                    text = message,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { if (!submitting) onDismissRequest() },
                    modifier = Modifier.weight(1f),
                    enabled = !submitting,
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                Button(
                    onClick = {
                        if (submitting) return@Button
                        if (password.isEmpty()) {
                            error = "请输入新密码"
                            return@Button
                        }
                        submitting = true
                        error = null
                        scope.launch {
                            try {
                                onChangePassword(password)
                                onSuccess()
                            } catch (failure: Exception) {
                                error = "修改失败"
                            } finally {
                                submitting = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !submitting,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(if (submitting) "提交中…" else "确定", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}
