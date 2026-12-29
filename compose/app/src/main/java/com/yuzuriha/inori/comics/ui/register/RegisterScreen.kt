@file:Suppress("DEPRECATION")

package com.yuzuriha.inori.comics.ui.register

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.R
import com.yuzuriha.inori.comics.data.RegisterPayload
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import java.security.SecureRandom
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onRegister: suspend (RegisterPayload) -> Unit,
    onRegistered: (email: String, password: String) -> Unit,
) {
    var nickname by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("m") }
    var manualLoading by remember { mutableStateOf(false) }
    var quickLoading by remember { mutableStateOf(false) }
    var retrySeconds by remember { mutableStateOf<Int?>(null) }
    var quickCredentials by remember { mutableStateOf<RegisterPayload?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val random = remember { SecureRandom() }
    val birthday = remember { "${LocalDate.now().year - 18}-01-01" }
    val loading = manualLoading || quickLoading
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val textFieldInsideMargin = if (compactLayout) {
        DpSize(16.dp, 12.dp)
    } else {
        DpSize(20.dp, 16.dp)
    }
    val fieldCornerRadius = if (compactLayout) 18.dp else 22.dp

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun submit() {
        if (loading) return
        if (nickname.isEmpty() || username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() || gender.isEmpty()) {
            showMessage("请填写完整信息")
            return
        }
        if (nickname.length < 2) {
            showMessage("昵称长度至少2个字符")
            return
        }
        if (nickname.length > 50) {
            showMessage("昵称长度不能超过50个字符")
            return
        }
        if (!Regex("^[a-zA-Z0-9]+$").matches(username)) {
            showMessage("用户名只能包含字母和数字")
            return
        }
        if (password.length < 8) {
            showMessage("密码长度至少8个字符")
            return
        }
        if (password != confirmPassword) {
            showMessage("两次密码不一致")
            return
        }
        scope.launch {
            manualLoading = true
            try {
                onRegister(
                    RegisterPayload(
                        name = nickname,
                        email = username,
                        password = password,
                        gender = gender,
                        birthday = birthday,
                    ),
                )
                Toast.makeText(context, "注册成功", Toast.LENGTH_SHORT).show()
                onRegistered(username, password)
            } catch (error: Exception) {
                showMessage(
                    error.message?.replace("email is already exist", "用户名已存在")
                        ?: "注册失败",
                )
            } finally {
                manualLoading = false
            }
        }
    }

    fun randomBase36(length: Int): String {
        val alphabet = "0123456789abcdefghijklmnopqrstuvwxyz"
        return buildString(length) {
            repeat(length) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    fun quickRegister() {
        if (loading) return
        val date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        scope.launch {
            quickLoading = true
            var delaySeconds = 1
            var lastError: String? = null
            try {
                for (attempt in 1..MAX_QUICK_ATTEMPTS) {
                    if (!isActive) return@launch
                    val payload = RegisterPayload(
                        name = randomBase36(14),
                        email = "${randomBase36(7)}${date}u",
                        password = "${randomBase36(7)}${date}p",
                        gender = "bot",
                        birthday = birthday,
                    )
                    try {
                        onRegister(payload)
                        quickCredentials = payload
                        return@launch
                    } catch (error: Exception) {
                        lastError = error.message
                        if (attempt == MAX_QUICK_ATTEMPTS) break
                        retrySeconds = delaySeconds
                        delay(delaySeconds * 1_000L)
                        retrySeconds = null
                        delaySeconds = (delaySeconds * 2).coerceAtMost(30)
                    }
                }
                showMessage(
                    lastError?.replace("email is already exist", "用户名已存在")
                        ?: "注册失败，请稍后重试",
                )
            } finally {
                quickLoading = false
                retrySeconds = null
            }
        }
    }

    val quick = quickCredentials
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    WindowDialog(
        show = quick != null,
        title = "注册成功",
        summary = "请截图保存用户名和密码，以免忘记。",
        onDismissRequest = { quickCredentials = null },
    ) {
        if (quick != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("用户名：${quick.email}", style = MiuixTheme.textStyles.body2)
                Text("密码：${quick.password}", style = MiuixTheme.textStyles.body2)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText(
                                    "Yuzuriha Comics",
                                    "用户名：${quick.email}\n密码：${quick.password}",
                                ),
                            )
                            Toast.makeText(context, "已复制用户名和密码", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(),
                    ) {
                        Text("复制", style = MiuixTheme.textStyles.button)
                    }
                    Button(
                        onClick = {
                            quickCredentials = null
                            onRegistered(quick.email, quick.password)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("去登录", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            MiuixTopBar(
                title = "注册",
                largeTitle = "注册",
                subtitle = "创建账号，同步收藏与阅读进度",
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
                .padding(bottom = 28.dp + innerPadding.calculateBottomPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(innerPadding.calculateTopPadding() + if (compactLayout) 6.dp else 8.dp))
            Image(
                painter = painterResource(R.drawable.foreground),
                contentDescription = "应用图标",
                modifier = Modifier
                    .size(if (compactLayout) 72.dp else 88.dp)
                    .clip(RoundedCornerShape(if (compactLayout) 20.dp else 24.dp)),
            )
            Spacer(Modifier.height(if (compactLayout) 16.dp else 24.dp))
            Column(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                RegisterField(
                    nickname,
                    { nickname = it },
                    "昵称",
                    insideMargin = textFieldInsideMargin,
                    cornerRadius = fieldCornerRadius,
                )
                Spacer(Modifier.height(if (compactLayout) 10.dp else 14.dp))
                RegisterField(
                    username,
                    { username = it },
                    "用户名",
                    insideMargin = textFieldInsideMargin,
                    cornerRadius = fieldCornerRadius,
                )
                Spacer(Modifier.height(if (compactLayout) 10.dp else 14.dp))
                RegisterField(
                    password,
                    { password = it },
                    "密码",
                    isPassword = true,
                    insideMargin = textFieldInsideMargin,
                    cornerRadius = fieldCornerRadius,
                )
                Spacer(Modifier.height(if (compactLayout) 10.dp else 14.dp))
                RegisterField(
                    confirmPassword,
                    { confirmPassword = it },
                    "确认密码",
                    isPassword = true,
                    imeAction = ImeAction.Done,
                    insideMargin = textFieldInsideMargin,
                    cornerRadius = fieldCornerRadius,
                )
                Spacer(Modifier.height(if (compactLayout) 16.dp else 20.dp))
                Text(
                    text = "性别：",
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(if (compactLayout) 6.dp else 8.dp))
                if (compactLayout) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        GenderOption("m", "男", gender) { gender = it }
                        GenderOption("f", "女", gender) { gender = it }
                        GenderOption("bot", "机器人", gender) { gender = it }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        GenderOption("m", "男", gender) { gender = it }
                        GenderOption("f", "女", gender) { gender = it }
                        GenderOption("bot", "机器人", gender) { gender = it }
                    }
                }
                Spacer(Modifier.height(if (compactLayout) 18.dp else 24.dp))
                Button(
                    onClick = { submit() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !loading,
                    minHeight = 52.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(
                        text = if (manualLoading) "注册中…" else "注册",
                        style = MiuixTheme.textStyles.button,
                    )
                }
                Spacer(Modifier.height(if (compactLayout) 8.dp else 12.dp))
                val seconds = retrySeconds
                if (seconds != null) {
                    Text(
                        text = "注册失败，$seconds 秒后自动重试",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "懒得填写或注册总失败？",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(2.dp))
                        TextButton(
                            text = if (quickLoading) "一键注册中…" else "一键注册",
                            onClick = { quickRegister() },
                            enabled = !loading,
                            colors = ButtonDefaults.textButtonColors(
                                color = Color.Transparent,
                                disabledColor = Color.Transparent,
                                textColor = MiuixTheme.colorScheme.primary,
                                disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface,
                            ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(if (compactLayout) 16.dp else 24.dp))
        }
    }
}

@Composable
private fun RegisterField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    insideMargin: DpSize,
    cornerRadius: androidx.compose.ui.unit.Dp,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = cornerRadius,
        insideMargin = insideMargin,
        label = label,
        useLabelAsPlaceholder = true,
        singleLine = true,
        visualTransformation = if (isPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
            imeAction = imeAction,
        ),
    )
}

@Composable
private fun GenderOption(
    value: String,
    label: String,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(
            selected = selected == value,
            onClick = { onSelect(value) },
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MiuixTheme.textStyles.headline1)
    }
}

private const val MAX_QUICK_ATTEMPTS = 6
