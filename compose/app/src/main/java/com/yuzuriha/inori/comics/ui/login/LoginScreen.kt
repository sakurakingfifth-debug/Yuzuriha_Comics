@file:Suppress("DEPRECATION")

package com.yuzuriha.inori.comics.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.R
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.friendlyLoginError
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.components.TopBarActionButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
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
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.icon.glass.More
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun LoginScreen(
    initialEmail: String,
    initialPassword: String,
    apiName: String,
    onApiChange: (String) -> Unit,
    onOpenRegister: () -> Unit,
    onLogin: suspend (email: String, password: String) -> Unit,
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by rememberSaveable { mutableStateOf(initialPassword) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showApiDialog by rememberSaveable { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val passwordFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val textFieldInsideMargin = if (compactLayout) {
        DpSize(16.dp, 12.dp)
    } else {
        DpSize(20.dp, 16.dp)
    }
    val fieldCornerRadius = if (compactLayout) 18.dp else 22.dp
    val enabled = email.isNotEmpty() && password.isNotEmpty() && !loading

    fun submit() {
        if (!enabled) return
        focusManager.clearFocus()
        scope.launch {
            loading = true
            val failure = try {
                onLogin(email, password)
                null
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                error.message ?: "登录失败"
            } finally {
                loading = false
            }
            if (failure != null) {
                snackbarHostState.showSnackbar(friendlyLoginError(failure))
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            MiuixTopBar(
                title = AppInfo.APP_NAME,
                largeTitle = AppInfo.APP_NAME,
                subtitle = "登录以同步收藏与阅读进度",
                scrollBehavior = scrollBehavior,
                backdrop = topBarBackdrop,
                actions = {
                    TopBarActionButton(
                        icon = MiuixIcons.More,
                        contentDescription = "线路切换",
                        onClick = { showApiDialog = true },
                        glassIcon = MiuixIcons.Glass.More,
                    )
                },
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
                .padding(bottom = 24.dp + innerPadding.calculateBottomPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(innerPadding.calculateTopPadding() + if (compactLayout) 8.dp else 12.dp))
            Image(
                painter = painterResource(R.drawable.foreground),
                contentDescription = "应用图标",
                modifier = Modifier
                    .size(if (compactLayout) 72.dp else 92.dp)
                    .clip(RoundedCornerShape(if (compactLayout) 20.dp else 24.dp)),
            )
            Spacer(Modifier.height(if (compactLayout) 16.dp else 28.dp))
            Column(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                TextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = fieldCornerRadius,
                    insideMargin = textFieldInsideMargin,
                    label = "账号",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { passwordFocus.requestFocus() },
                    ),
                )
                Spacer(Modifier.height(if (compactLayout) 10.dp else 14.dp))
                TextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(passwordFocus),
                    cornerRadius = fieldCornerRadius,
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
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    trailingIcon = if (password.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                            ) {
                                Icon(
                                    imageVector = if (showPassword) MiuixIcons.Hide else MiuixIcons.Show,
                                    contentDescription = if (showPassword) "隐藏密码" else "显示密码",
                                    modifier = Modifier.size(20.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
                Spacer(Modifier.height(if (compactLayout) 18.dp else 24.dp))
                Button(
                    onClick = { submit() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                    minHeight = 52.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(
                        text = if (loading) "登录中…" else "登录",
                        style = MiuixTheme.textStyles.button,
                    )
                }
                Spacer(Modifier.height(if (compactLayout) 6.dp else 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Text(
                        text = "没有账号？",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.width(2.dp))
                    TextButton(
                        text = "注册",
                        onClick = onOpenRegister,
                        colors = ButtonDefaults.textButtonColors(
                            color = Color.Transparent,
                            disabledColor = Color.Transparent,
                            textColor = MiuixTheme.colorScheme.primary,
                            disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    val selectedHost = ApiHost.fromName(apiName)
    WindowDialog(
        show = showApiDialog,
        title = "线路切换",
        summary = "选择可用的 API 线路",
        onDismissRequest = { showApiDialog = false },
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            ApiHost.entries.forEach { host ->
                BasicComponent(
                    title = host.title,
                    summary = host.host,
                    endActions = {
                        if (host == selectedHost) {
                            Icon(
                                imageVector = MiuixIcons.Ok,
                                contentDescription = "已选择",
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = {
                        onApiChange(host.name)
                        showApiDialog = false
                    },
                    insideMargin = if (compactLayout) {
                        PaddingValues(horizontal = 8.dp, vertical = 12.dp)
                    } else {
                        PaddingValues(16.dp)
                    },
                )
            }
        }
    }
}
