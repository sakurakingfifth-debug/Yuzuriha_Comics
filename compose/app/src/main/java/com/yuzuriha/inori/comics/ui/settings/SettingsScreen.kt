package com.yuzuriha.inori.comics.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.BuildConfig
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppIconManager
import com.yuzuriha.inori.comics.data.AppPreferences
import com.yuzuriha.inori.comics.data.CacheUtils
import com.yuzuriha.inori.comics.data.ComicBlockMode
import com.yuzuriha.inori.comics.data.ImageQuality
import com.yuzuriha.inori.comics.data.ReadMode
import com.yuzuriha.inori.comics.data.ThemeColorOption
import com.yuzuriha.inori.comics.data.ThemeModeOption
import com.yuzuriha.inori.comics.data.normalizeComicBlockScale
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Backup
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenWebDav: () -> Unit,
    onThemeModeChange: (String) -> Unit,
    onPrimaryColorChange: (String) -> Unit,
    onNeedAuthChange: (Boolean) -> Unit,
    onApiChange: (String) -> Unit,
    onReadModeChange: (String) -> Unit,
    onImageQualityChange: (String) -> Unit,
    onComicBlockModeChange: (String) -> Unit,
    onScaleChange: (Float) -> Unit,
    onPaginationChange: (Boolean) -> Unit,
    onOpenVisibleCategories: () -> Unit,
    onOpenBlockSettings: () -> Unit,
    onChangePassword: suspend (String) -> Unit,
    onOpenProxySettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onLogout: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val themeModes = ThemeModeOption.entries.map { it.title }
    val themeColors = ThemeColorOption.entries.map { it.title }
    val modeIndex = themeModes.indexOf(preferences.themeMode).coerceAtLeast(0)
    val colorIndex = themeColors.indexOf(preferences.primaryColor).coerceAtLeast(0)
    val apiHosts = ApiHost.entries
    val apiTitles = apiHosts.map { it.title }
    val apiIndex = apiHosts.indexOf(preferences.apiHost).coerceAtLeast(0)
    val readModes = ReadMode.entries
    val readModeTitles = readModes.map { it.title }
    val readModeIndex = readModes.indexOf(ReadMode.fromName(preferences.readMode)).coerceAtLeast(0)
    val imageQualities = ImageQuality.entries
    val imageQualityTitles = imageQualities.map { it.title }
    val imageQualityIndex = imageQualities
        .indexOf(ImageQuality.fromName(preferences.imageQuality))
        .coerceAtLeast(0)
    val blockModes = ComicBlockMode.entries
    val blockModeTitles = blockModes.map { it.title }
    val blockModeIndex = blockModes.indexOf(preferences.comicBlockModeOption).coerceAtLeast(0)
    var scaleDraft by remember { mutableFloatStateOf(preferences.scale) }
    LaunchedEffect(preferences.scale) {
        scaleDraft = preferences.scale
    }
    val backdrop = rememberMiuixBackdrop()
    val context = LocalContext.current
    val iconManager = remember { AppIconManager(context) }
    var modernIcon by remember { mutableStateOf(iconManager.isModern()) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val cacheDir = remember { context.cacheDir }
    var cacheSize by remember { mutableStateOf<Long?>(null) }
    var clearingCache by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }

    LaunchedEffect(cacheDir) {
        cacheSize = withContext(Dispatchers.IO) { CacheUtils.calculateSize(cacheDir) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = "设置",
                largeTitle = "设置",
                subtitle = "v${BuildConfig.VERSION_NAME}",
                scrollBehavior = scrollBehavior,
                navigationIcon = { BackButton(onClick = onBack) },
            )
        },
        snackbarHost = { SnackbarHost(state = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) {
                        Modifier.layerBackdrop(backdrop)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "账号与外观",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    GlassDropdownPreference(
                        items = themeModes,
                        selectedIndex = modeIndex,
                        title = "主题模式",
                        backdrop = backdrop,
                        summary = "跟随系统、浅色或深色",
                        onSelectedIndexChange = { index ->
                            onThemeModeChange(themeModes[index])
                        },
                    )
                    GlassDropdownPreference(
                        items = themeColors,
                        selectedIndex = colorIndex,
                        title = "主题颜色",
                        backdrop = backdrop,
                        summary = "System、Red、Pink、Green、Blue、Yellow、Orange、Purple",
                        onSelectedIndexChange = { index ->
                            onPrimaryColorChange(themeColors[index])
                        },
                    )
                    GlassDropdownPreference(
                        items = listOf("经典", "现代"),
                        selectedIndex = if (modernIcon) 1 else 0,
                        title = "应用图标",
                        backdrop = backdrop,
                        summary = "选择启动器图标样式（经典 / 现代）",
                        onSelectedIndexChange = { index ->
                            val target = index == 1
                            if (target != modernIcon) {
                                iconManager.setModern(target)
                                modernIcon = iconManager.isModern()
                            }
                        },
                    )
                    SwitchPreference(
                        checked = preferences.needAuth,
                        onCheckedChange = onNeedAuthChange,
                        title = "身份验证",
                        summary = "开启后需要验证才能访问应用",
                    )
                }

                Text(
                    text = "哔咔",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    BasicComponent(
                        title = "修改密码",
                        summary = "修改当前账号的登录密码",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        onClick = { showChangePasswordDialog = true },
                    )
                    GlassDropdownPreference(
                        items = apiTitles,
                        selectedIndex = apiIndex,
                        title = "线路切换",
                        backdrop = backdrop,
                        summary = "选择 API 线路",
                        onSelectedIndexChange = { index ->
                            onApiChange(apiHosts[index].name)
                        },
                    )
                }

                Text(
                    text = "阅读",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    GlassDropdownPreference(
                        items = readModeTitles,
                        selectedIndex = readModeIndex,
                        title = "翻页模式",
                        backdrop = backdrop,
                        summary = "连续滚动或单页/双页翻页",
                        onSelectedIndexChange = { index ->
                            onReadModeChange(readModes[index].name)
                        },
                    )
                    GlassDropdownPreference(
                        items = imageQualityTitles,
                        selectedIndex = imageQualityIndex,
                        title = "图片质量",
                        backdrop = backdrop,
                        summary = "低 / 中 / 高 / 原画（请求头 image-quality）",
                        onSelectedIndexChange = { index ->
                            onImageQualityChange(imageQualities[index].name)
                        },
                    )
                }

                Text(
                    text = "浏览",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    GlassDropdownPreference(
                        items = blockModeTitles,
                        selectedIndex = blockModeIndex,
                        title = "漫画块",
                        backdrop = backdrop,
                        summary = "选择列表中漫画块的显示模式（详细 / 简洁）",
                        onSelectedIndexChange = { index ->
                            onComicBlockModeChange(blockModes[index].title)
                        },
                    )
                    GlassDropdownPreference(
                        items = listOf("分页", "连续"),
                        selectedIndex = if (preferences.pagination) 0 else 1,
                        title = "分页模式",
                        backdrop = backdrop,
                        summary = "设置列表是无限滚动还是分页加载",
                        onSelectedIndexChange = { index ->
                            onPaginationChange(index == 0)
                        },
                    )
                    SliderPreference(
                        value = (scaleDraft * 10f).coerceIn(5f, 20f),
                        onValueChange = { raw ->
                            scaleDraft = normalizeComicBlockScale(raw / 10f)
                        },
                        title = "简洁漫画块大小",
                        summary = "仅在简洁漫画块模式下生效（0.5 – 2.0）",
                        valueText = String.format(Locale.US, "%.1f", scaleDraft),
                        valueRange = 5f..20f,
                        steps = 14,
                        onValueChangeFinished = { onScaleChange(scaleDraft) },
                    )
                }

                Text(
                    text = "内容",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    BasicComponent(
                        title = "显示的分类",
                        summary = "选择首页显示的分类与快捷入口",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Filter,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        endActions = {
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenVisibleCategories,
                    )
                    BasicComponent(
                        title = "屏蔽",
                        summary = "分类 / 标签 / 标题关键词",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Hide,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        endActions = {
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenBlockSettings,
                    )
                }

                Text(
                    text = "其他",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    BasicComponent(
                        title = "清理缓存",
                        summary = if (clearingCache) {
                            "正在清理…"
                        } else {
                            cacheSize?.let { "图片与临时缓存，共 ${CacheUtils.formatSize(it)}" }
                                ?: "正在计算缓存大小…"
                        },
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        onClick = { if (!clearingCache) showClearCacheDialog = true },
                    )
                    BasicComponent(
                        title = "WebDAV 备份",
                        summary = "备份与恢复阅读历史、进度与本地收藏夹",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Backup,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        endActions = {
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenWebDav,
                    )
                    BasicComponent(
                        title = "关于",
                        summary = "${AppInfo.APP_NAME} · 版本 ${BuildConfig.VERSION_NAME}",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Info,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        endActions = {
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenAbout,
                    )
                    BasicComponent(
                        title = "日志",
                        summary = "查看运行日志与错误记录",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Notes,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        endActions = {
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenLogs,
                    )
                    BasicComponent(
                        title = "SOCKS5代理",
                        summary = "配置 SOCKS5 代理服务器",
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Link,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                        endActions = {
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        },
                        onClick = onOpenProxySettings,
                    )
                    BasicComponent(
                        title = "退出登录",
                        summary = "保留账号与本地设置，仅清除登录令牌",
                        onClick = onLogout,
                    )
                }
            }
        }
    }

    WindowDialog(
        show = showClearCacheDialog,
        title = "清理缓存",
        summary = "将清除图片缓存与临时文件，本地收藏夹、阅读历史与设置不受影响。确定继续吗？",
        onDismissRequest = { showClearCacheDialog = false },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { showClearCacheDialog = false },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    showClearCacheDialog = false
                    if (!clearingCache) {
                        clearingCache = true
                        scope.launch {
                            val outcome = try {
                                withContext(Dispatchers.IO) { CacheUtils.clear(cacheDir) }
                                cacheSize = withContext(Dispatchers.IO) {
                                    CacheUtils.calculateSize(cacheDir)
                                }
                                "缓存已清理"
                            } catch (failure: Exception) {
                                "清理缓存失败：${failure.message ?: "未知错误"}"
                            } finally {
                                clearingCache = false
                            }
                            snackbarHostState.showSnackbar(outcome)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("清理", style = MiuixTheme.textStyles.button)
            }
        }
    }

    ChangePasswordDialog(
        show = showChangePasswordDialog,
        onDismissRequest = { showChangePasswordDialog = false },
        onChangePassword = onChangePassword,
        onSuccess = {
            showChangePasswordDialog = false
            scope.launch { snackbarHostState.showSnackbar("修改成功") }
        },
    )
}
