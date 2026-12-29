package com.yuzuriha.inori.comics.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.BuildConfig
import com.yuzuriha.inori.comics.data.ApiHost
import com.yuzuriha.inori.comics.data.AppPreferences
import com.yuzuriha.inori.comics.data.ReadMode
import com.yuzuriha.inori.comics.data.ThemeColorOption
import com.yuzuriha.inori.comics.data.ThemeModeOption
import com.yuzuriha.inori.comics.ui.components.BackButton
import com.yuzuriha.inori.comics.ui.theme.rememberMiuixBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Backup
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenWebDav: () -> Unit,
    onThemeModeChange: (String) -> Unit,
    onPrimaryColorChange: (String) -> Unit,
    onApiChange: (String) -> Unit,
    onReadModeChange: (String) -> Unit,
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
    val backdrop = rememberMiuixBackdrop()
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
                        title = "退出登录",
                        summary = "保留账号与本地设置，仅清除登录令牌",
                        onClick = onLogout,
                    )
                }
            }
        }
    }
}
