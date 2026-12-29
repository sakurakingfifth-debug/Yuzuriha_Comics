package com.yuzuriha.inori.comics.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.AppPreferences
import com.yuzuriha.inori.comics.data.ProxySettings
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ProxySettingsScreen(
    preferences: AppPreferences,
    onSave: (ProxySettings) -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val topBarBackdrop = rememberMiuixBackdrop()
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val preferenceInsideMargin = if (compactLayout) {
        PaddingValues(horizontal = 8.dp, vertical = 12.dp)
    } else {
        PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    }
    val textFieldInsideMargin = if (compactLayout) {
        DpSize(12.dp, 10.dp)
    } else {
        DpSize(16.dp, 12.dp)
    }
    val initial = remember { ProxySettings.fromPreferences(preferences) }
    var host by rememberSaveable { mutableStateOf(initial.host) }
    var port by rememberSaveable { mutableStateOf(if (initial.port > 0) initial.port.toString() else "") }
    var username by rememberSaveable { mutableStateOf(initial.username) }
    var password by rememberSaveable { mutableStateOf(initial.password) }
    var enabled by rememberSaveable { mutableStateOf(initial.enabled) }
    var showPassword by remember { mutableStateOf(false) }

    fun canEnable(hostValue: String, portValue: String): Boolean {
        val parsed = portValue.toIntOrNull()
        return hostValue.trim().isNotEmpty() && parsed != null && parsed in 1..65535
    }

    val canEnableNow = canEnable(host, port)

    LaunchedEffect(host, port, username, password, enabled) {
        delay(350)
        onSave(
            ProxySettings(
                enabled = enabled && canEnable(host, port),
                host = host.trim(),
                port = port.toIntOrNull() ?: 0,
                username = username.trim(),
                password = password,
            ),
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "代理设置",
                largeTitle = "代理设置",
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
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (compactLayout) 12.dp else 16.dp)
                .padding(top = innerPadding.calculateTopPadding() + 8.dp, bottom = 28.dp + innerPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(if (compactLayout) 12.dp else 16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "网络代理",
                        style = MiuixTheme.textStyles.title4,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextField(
                        value = host,
                        onValueChange = { host = it },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = textFieldInsideMargin,
                        label = "主机",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        enabled = !enabled,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    TextField(
                        value = port,
                        onValueChange = { raw ->
                            port = raw.filter { it.isDigit() }.take(5)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = textFieldInsideMargin,
                        label = "端口",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        enabled = !enabled,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    TextField(
                        value = username,
                        onValueChange = { username = it },
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = textFieldInsideMargin,
                        label = "用户名",
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        enabled = !enabled,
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
                        enabled = !enabled,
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

            Text(
                text = "SOCKS5 会让代理服务器解析目标域名",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = if (compactLayout) 8.dp else 16.dp),
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
            ) {
                SwitchPreference(
                    checked = enabled,
                    onCheckedChange = { wanted ->
                        if (wanted && !canEnableNow) return@SwitchPreference
                        enabled = wanted
                    },
                    title = "启用 SOCKS5 代理",
                    summary = if (canEnableNow) "关闭后所有请求直连" else "填写主机和端口后可启用",
                    enabled = canEnableNow,
                    insideMargin = preferenceInsideMargin,
                )
            }
        }
    }
}
