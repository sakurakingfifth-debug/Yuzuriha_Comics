package com.yuzuriha.inori.comics.ui.webdav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.AppPreferences
import com.yuzuriha.inori.comics.data.BackupManager
import com.yuzuriha.inori.comics.data.WebDavClient
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import java.io.File
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun WebDavScreen(
    preferences: AppPreferences,
    backups: BackupManager,
    onSaveConfig: (url: String, user: String, password: String) -> Unit,
    onBack: () -> Unit,
) {
    var url by rememberSaveable { mutableStateOf(preferences.webdavUrl) }
    var user by rememberSaveable { mutableStateOf(preferences.webdavUser) }
    var password by rememberSaveable { mutableStateOf(preferences.webdavPassword) }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val textFieldInsideMargin = if (compactLayout) {
        DpSize(12.dp, 10.dp)
    } else {
        DpSize(16.dp, 12.dp)
    }

    fun validate(): Boolean {
        if (url.isBlank() || user.isBlank() || password.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar("请填写完整信息") }
            return false
        }
        return true
    }

    fun upload() {
        if (busy || !validate()) return
        val trimmedUrl = url.trim()
        val trimmedUser = user.trim()
        val pass = password
        onSaveConfig(trimmedUrl, trimmedUser, pass)
        statusMessage = null
        errorMessage = null
        busy = true
        scope.launch {
            val work = File(context.cacheDir, "webdav-upload-${System.currentTimeMillis()}.zip")
            try {
                val count = backups.createBackupZip(work)
                WebDavClient(trimmedUrl, trimmedUser, pass)
                    .upload(listOf("HaKa Comic", "backup.zip"), work)
                statusMessage = "备份已上传到 /HaKa Comic/backup.zip（$count 个数据库）"
            } catch (failure: Exception) {
                errorMessage = failure.message ?: "上传失败"
            } finally {
                busy = false
                work.delete()
            }
        }
    }

    fun restore() {
        if (busy || !validate()) return
        val trimmedUrl = url.trim()
        val trimmedUser = user.trim()
        val pass = password
        onSaveConfig(trimmedUrl, trimmedUser, pass)
        statusMessage = null
        errorMessage = null
        busy = true
        scope.launch {
            val work = File(context.cacheDir, "webdav-download-${System.currentTimeMillis()}.zip")
            try {
                WebDavClient(trimmedUrl, trimmedUser, pass)
                    .download(listOf("HaKa Comic", "backup.zip"), work)
                val restored = backups.restoreFromZip(work)
                statusMessage = "恢复成功，已覆盖本机数据（${restored.size} 个数据库）"
            } catch (failure: Exception) {
                errorMessage = failure.message ?: "恢复失败"
            } finally {
                busy = false
                work.delete()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "WebDAV 备份",
                largeTitle = "WebDAV 备份",
                subtitle = "备份与恢复本地数据",
                navigationIcon = { BackButton(onClick = onBack) },
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (topBarBackdrop != null) Modifier.layerBackdrop(topBarBackdrop) else Modifier)
                .then(Modifier.pageBodyInsets(innerPadding))
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (compactLayout) 12.dp else 16.dp)
                .padding(top = innerPadding.calculateTopPadding() + 8.dp, bottom = 28.dp + innerPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(if (compactLayout) 10.dp else 12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(if (compactLayout) 12.dp else 16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "服务器配置",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = textFieldInsideMargin,
                        label = "URL",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    Text(
                        text = "例如：https://example.com/webdav",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    TextField(
                        value = user,
                        onValueChange = { user = it },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = textFieldInsideMargin,
                        label = "用户名",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    )
                    TextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = textFieldInsideMargin,
                        label = "密码",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        trailingIcon = if (password.isNotEmpty()) {
                            {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) MiuixIcons.Hide else MiuixIcons.Show,
                                        contentDescription = if (showPassword) "隐藏密码" else "显示密码",
                                        modifier = Modifier.size(22.dp),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        } else {
                            null
                        },
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(if (compactLayout) 12.dp else 16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "备份内容",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "history.db、read_record.db、local_favorites.db、images.db",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                    Text(
                        text = "远程路径：/HaKa Comic/backup.zip（与 Flutter 版通用，恢复会覆盖本机对应数据库）",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            Button(
                onClick = { upload() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                if (busy) {
                    CircularProgressIndicator(size = 18.dp, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text("上传备份", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    if (!busy && validate()) showRestoreConfirm = true
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("从备份恢复", style = MiuixTheme.textStyles.button)
            }
            TextButton(
                text = "保存配置",
                onClick = {
                    if (!busy) {
                        onSaveConfig(url.trim(), user.trim(), password)
                        scope.launch { snackbarHostState.showSnackbar("配置已保存") }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColors(
                    color = Color.Transparent,
                    disabledColor = Color.Transparent,
                    textColor = MiuixTheme.colorScheme.primary,
                    disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                ),
            )

            statusMessage?.let { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(if (compactLayout) 12.dp else 16.dp),
                ) {
                    Text(
                        text = message,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }
            errorMessage?.let { message ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    insideMargin = PaddingValues(if (compactLayout) 12.dp else 16.dp),
                ) {
                    Text(
                        text = message,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
    }

    WindowDialog(
        show = showRestoreConfirm,
        title = "从 WebDAV 恢复",
        summary = "将从远程 /HaKa Comic/backup.zip 覆盖本机的阅读历史、阅读进度、本地收藏夹与图片记录，确定继续吗？",
        onDismissRequest = { showRestoreConfirm = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { showRestoreConfirm = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    showRestoreConfirm = false
                    restore()
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("恢复", style = MiuixTheme.textStyles.button)
            }
        }
    }
}
