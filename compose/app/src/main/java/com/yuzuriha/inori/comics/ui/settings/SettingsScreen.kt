package com.yuzuriha.inori.comics.ui.settings

import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.BuildConfig
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppLog
import com.yuzuriha.inori.comics.data.AppIconManager
import com.yuzuriha.inori.comics.data.AppPreferences
import com.yuzuriha.inori.comics.data.CacheUtils
import com.yuzuriha.inori.comics.data.ComicBlockMode
import com.yuzuriha.inori.comics.data.ImageQuality
import com.yuzuriha.inori.comics.data.NavTransitionStyle
import com.yuzuriha.inori.comics.data.ReadMode
import com.yuzuriha.inori.comics.data.SafDownloadStorage
import com.yuzuriha.inori.comics.data.StorageMigrationProgress
import com.yuzuriha.inori.comics.data.ThemeColorOption
import com.yuzuriha.inori.comics.data.ThemeModeOption
import com.yuzuriha.inori.comics.data.normalizeComicBlockScale
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.components.MiuixTopBar
import com.yuzuriha.inori.comics.ui.components.pageBodyInsets
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Backup
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Folder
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
    downloadTreeName: String,
    onChangeDownloadStorage: suspend (String, String, (StorageMigrationProgress) -> Unit) -> String,
    onResetDownloadStorage: suspend ((StorageMigrationProgress) -> Unit) -> String,
    onCheckDownloadStorage: suspend () -> String?,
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
    onNavTransitionStyleChange: (String) -> Unit,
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
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val preferenceInsideMargin = if (compactLayout) {
        PaddingValues(horizontal = 8.dp, vertical = 12.dp)
    } else {
        PaddingValues(16.dp)
    }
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
    val navStyles = NavTransitionStyle.entries
    val navStyleTitles = navStyles.map { it.title }
    val navStyleIndex = navStyles.indexOf(preferences.navTransitionStyleOption).coerceAtLeast(0)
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
    var showDownloadPathDialog by remember { mutableStateOf(false) }
    var showStorageConfirm by remember { mutableStateOf(false) }
    var pendingTree by remember { mutableStateOf<Pair<android.net.Uri, String>?>(null) }
    var pendingReset by remember { mutableStateOf(false) }
    var migratingStorage by remember { mutableStateOf(false) }
    var storageProgress by remember { mutableStateOf<StorageMigrationProgress?>(null) }
    var downloadStorageError by remember { mutableStateOf<String?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    LaunchedEffect(downloadTreeName, migratingStorage) {
        if (!migratingStorage) {
            downloadStorageError = runCatching { onCheckDownloadStorage() }.getOrNull()
        }
    }

    fun runStorageChange(block: suspend ((StorageMigrationProgress) -> Unit) -> String) {
        if (migratingStorage) return
        migratingStorage = true
        storageProgress = null
        scope.launch {
            val message = try {
                withContext(Dispatchers.IO) {
                    block { progress ->
                        mainHandler.post { storageProgress = progress }
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                AppLog.e("Download storage change failed", failure)
                "切换失败：${failure.message ?: "未知错误"}"
            }
            migratingStorage = false
            storageProgress = null
            snackbarHostState.showSnackbar(message)
        }
    }

    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val sameAsCurrent = uri.toString() == preferences.androidDownloadTreeUri
            val granted = runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }.isSuccess
            if (!granted) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (sameAsCurrent) {
                            "无法恢复下载位置访问权限"
                        } else {
                            "无法获取所选文件夹的访问权限，请重试"
                        },
                    )
                }
            } else if (sameAsCurrent) {
                val name = SafDownloadStorage.displayName(context, uri)
                runStorageChange { onProgress ->
                    onChangeDownloadStorage(uri.toString(), name, onProgress)
                }
            } else {
                pendingTree = uri to SafDownloadStorage.displayName(context, uri)
                pendingReset = false
                showStorageConfirm = true
            }
        }
    }

    LaunchedEffect(cacheDir) {
        cacheSize = withContext(Dispatchers.IO) { CacheUtils.calculateSize(cacheDir) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MiuixTopBar(
                title = "设置",
                largeTitle = "设置",
                subtitle = "v${BuildConfig.VERSION_NAME}",
                scrollBehavior = scrollBehavior,
                backdrop = backdrop,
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
                )
                .then(Modifier.pageBodyInsets(innerPadding)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compactLayout) 12.dp else 16.dp)
                    .padding(top = innerPadding.calculateTopPadding() + 8.dp, bottom = 28.dp + innerPadding.calculateBottomPadding()),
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
                        items = listOf("分页", "连续"),
                        selectedIndex = if (preferences.pagination) 0 else 1,
                        title = "分页模式",
                        backdrop = backdrop,
                        summary = "设置列表是无限滚动还是分页加载",
                        onSelectedIndexChange = { index ->
                            onPaginationChange(index == 0)
                        },
                    )
                    GlassDropdownPreference(
                        insideMargin = preferenceInsideMargin,
                        items = navStyleTitles,
                        selectedIndex = navStyleIndex,
                        title = "页面转场",
                        backdrop = backdrop,
                        summary = "滑动（Miuix）或卡片（AOSP CrossActivity）",
                        onSelectedIndexChange = { index ->
                            onNavTransitionStyleChange(navStyles[index].key)
                        },
                    )
                    SliderPreference(
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
                        title = "下载路径",
                        summary = if (downloadStorageError != null) {
                            "当前：${downloadTreeName.ifBlank { "默认位置" }} · 访问权限已失效，点击重新选择或恢复默认"
                        } else {
                            "当前：${downloadTreeName.ifBlank { "默认位置" }} · 更改会迁移已有下载"
                        },
                        startAction = {
                            Icon(
                                imageVector = MiuixIcons.Folder,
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
                        onClick = { if (!migratingStorage) showDownloadPathDialog = true },
                    )
                    BasicComponent(
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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
                        insideMargin = preferenceInsideMargin,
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

    WindowDialog(
        show = showDownloadPathDialog,
        title = "下载路径",
        summary = downloadStorageError?.let { error ->
            "当前下载位置访问权限已失效（$error）。请重新选择同一文件夹恢复授权，或恢复默认位置。"
        } ?: "漫画会保存到所选文件夹；更改位置时会迁移现有下载内容。",
        onDismissRequest = { showDownloadPathDialog = false },
    ) {
        Column {
            BasicComponent(
                insideMargin = preferenceInsideMargin,
                title = "选择文件夹",
                summary = "通过系统文件夹选择器选择新的下载位置",
                onClick = {
                    showDownloadPathDialog = false
                    treeLauncher.launch(null)
                },
            )
            if (downloadTreeName.isNotBlank()) {
                BasicComponent(
                    insideMargin = preferenceInsideMargin,
                    title = "恢复默认位置",
                    summary = "默认位置为应用专属的外部下载目录",
                    onClick = {
                        showDownloadPathDialog = false
                        pendingTree = null
                        pendingReset = true
                        showStorageConfirm = true
                    },
                )
            }
        }
    }

    WindowDialog(
        show = showStorageConfirm,
        title = if (pendingReset) "恢复默认下载位置" else "更改下载位置",
        summary = "现有下载内容会迁移到新位置。迁移完成前请保持应用运行。",
        onDismissRequest = {
            if (!migratingStorage) {
                showStorageConfirm = false
                pendingTree = null
                pendingReset = false
            }
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    if (!migratingStorage) {
                        showStorageConfirm = false
                        pendingTree = null
                        pendingReset = false
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !migratingStorage,
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            Button(
                onClick = {
                    val tree = pendingTree
                    val reset = pendingReset
                    showStorageConfirm = false
                    if (reset) {
                        runStorageChange { onProgress -> onResetDownloadStorage(onProgress) }
                    } else if (tree != null) {
                        runStorageChange { onProgress ->
                            onChangeDownloadStorage(tree.first.toString(), tree.second, onProgress)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = !migratingStorage,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text("开始迁移", style = MiuixTheme.textStyles.button)
            }
        }
    }

    if (migratingStorage) {
        WindowDialog(
            show = true,
            title = "正在迁移下载内容",
            summary = "请保持应用运行，不要退出应用。",
            onDismissRequest = { },
        ) {
            val progress = storageProgress
            if (progress == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(size = 22.dp, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "正在准备迁移…",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            } else {
                val fileFraction = if (progress.totalFiles > 0) {
                    progress.copiedFiles.toFloat() / progress.totalFiles
                } else {
                    1f
                }
                val byteFraction = if (progress.totalBytes > 0) {
                    progress.copiedBytes.toFloat() / progress.totalBytes
                } else {
                    null
                }
                val fraction = if (progress.verifying) {
                    1f
                } else {
                    (byteFraction ?: fileFraction).coerceIn(0f, 1f)
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        height = 6.dp,
                    )
                    Text(
                        text = if (progress.verifying) {
                            "正在校验已复制文件…"
                        } else {
                            "已迁移 ${progress.copiedFiles} / ${progress.totalFiles} 个文件"
                        },
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    if (progress.totalBytes > 0) {
                        Text(
                            text = "${CacheUtils.formatSize(progress.copiedBytes)} / " +
                                CacheUtils.formatSize(progress.totalBytes),
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}
