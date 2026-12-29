package com.yuzuriha.inori.comics.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuzuriha.inori.comics.data.ReaderSettings
import com.yuzuriha.inori.comics.data.normalizeCenterFraction
import com.yuzuriha.inori.comics.data.normalizePreloadCount
import com.yuzuriha.inori.comics.data.normalizeReaderWidth
import com.yuzuriha.inori.comics.data.normalizeSlipFactor
import java.util.Locale
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ReaderSettingsPanel(
    settings: ReaderSettings,
    onChange: (ReaderSettings) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val compactLayout = LocalConfiguration.current.screenWidthDp < 320
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val preferenceInsideMargin = if (compactLayout) {
        PaddingValues(horizontal = 8.dp, vertical = 12.dp)
    } else {
        PaddingValues(16.dp)
    }
    var widthDraft by remember {
        mutableFloatStateOf(normalizeReaderWidth(settings.verticalListWidthRatio))
    }
    var preloadDraft by remember {
        mutableIntStateOf(normalizePreloadCount(settings.preloadImageCount))
    }
    var slipDraft by remember {
        mutableFloatStateOf(normalizeSlipFactor(settings.slipFactor))
    }
    var verticalCenterDraft by remember {
        mutableFloatStateOf(normalizeCenterFraction(settings.verticalCenterFraction))
    }
    var horizontalCenterDraft by remember {
        mutableFloatStateOf(normalizeCenterFraction(settings.horizontalCenterFraction))
    }
    LaunchedEffect(settings.verticalListWidthRatio) {
        widthDraft = normalizeReaderWidth(settings.verticalListWidthRatio)
    }
    LaunchedEffect(settings.preloadImageCount) {
        preloadDraft = normalizePreloadCount(settings.preloadImageCount)
    }
    LaunchedEffect(settings.slipFactor) {
        slipDraft = normalizeSlipFactor(settings.slipFactor)
    }
    LaunchedEffect(settings.verticalCenterFraction) {
        verticalCenterDraft = normalizeCenterFraction(settings.verticalCenterFraction)
    }
    LaunchedEffect(settings.horizontalCenterFraction) {
        horizontalCenterDraft = normalizeCenterFraction(settings.horizontalCenterFraction)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = MiuixIcons.Back,
                    contentDescription = "返回",
                    modifier = Modifier.size(24.dp),
                    tint = MiuixTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "阅读设置",
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(40.dp))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (compactLayout) 8.dp else 12.dp)
                .padding(top = 8.dp, bottom = 24.dp + navigationBarBottom),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "显示",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    SwitchPreference(
                        checked = settings.showPageNumbers,
                        onCheckedChange = { onChange(settings.copy(showPageNumbers = it)) },
                        title = "显示页码",
                        insideMargin = preferenceInsideMargin,
                    )
                    SwitchPreference(
                        checked = settings.dimPagesInDarkMode,
                        onCheckedChange = { onChange(settings.copy(dimPagesInDarkMode = it)) },
                        title = "深色模式下调暗漫画",
                        insideMargin = preferenceInsideMargin,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "翻页",
                    style = MiuixTheme.textStyles.subtitle,
                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    SliderPreference(
                        value = slipDraft * 10f,
                        onValueChange = { raw -> slipDraft = normalizeSlipFactor(raw / 10f) },
                        title = "滑动距离",
                        summary = "用于调整阅读时翻页的滑动距离。仅在“连续从上到下”阅读模式下生效。",
                        valueText = String.format(Locale.US, "%.1f * 屏高", slipDraft),
                        valueRange = 3f..10f,
                        steps = 6,
                        onValueChangeFinished = {
                            onChange(settings.copy(slipFactor = slipDraft))
                        },
                        insideMargin = preferenceInsideMargin,
                    )
                    SliderPreference(
                        value = widthDraft * 10f,
                        onValueChange = { raw -> widthDraft = normalizeReaderWidth(raw / 10f) },
                        title = "漫画宽度",
                        summary = "用于调整阅读时漫画的宽度，对于大屏阅读韩漫等类似漫画时可能有帮助。仅在“连续从上到下”阅读模式下生效。",
                        valueText = String.format(Locale.US, "%.1f * 屏宽", widthDraft),
                        valueRange = 2f..10f,
                        steps = 7,
                        onValueChangeFinished = {
                            onChange(settings.copy(verticalListWidthRatio = widthDraft))
                        },
                        insideMargin = preferenceInsideMargin,
                    )
                    SwitchPreference(
                        checked = settings.enableGesture,
                        onCheckedChange = { onChange(settings.copy(enableGesture = it)) },
                        title = "点击翻页",
                        summary = "启用时，点击屏幕特定区域可以翻页。",
                        insideMargin = preferenceInsideMargin,
                    )
                    SliderPreference(
                        value = verticalCenterDraft * 10f,
                        onValueChange = { raw ->
                            verticalCenterDraft = normalizeCenterFraction(raw / 10f)
                        },
                        title = "条漫菜单呼出占比",
                        summary = "设置条漫模式下，屏幕中心有多少比例的区域可以呼出菜单，剩余区域用于翻页。当“点击翻页”启用时生效。",
                        valueText = String.format(Locale.US, "%.1f * 屏高", verticalCenterDraft),
                        valueRange = 1f..8f,
                        steps = 6,
                        onValueChangeFinished = {
                            onChange(settings.copy(verticalCenterFraction = verticalCenterDraft))
                        },
                        insideMargin = preferenceInsideMargin,
                    )
                    SliderPreference(
                        value = horizontalCenterDraft * 10f,
                        onValueChange = { raw ->
                            horizontalCenterDraft = normalizeCenterFraction(raw / 10f)
                        },
                        title = "页漫菜单呼出占比",
                        summary = "效果与“条漫菜单呼出占比”相同，但用于横向阅读模式。",
                        valueText = String.format(Locale.US, "%.1f * 屏宽", horizontalCenterDraft),
                        valueRange = 1f..8f,
                        steps = 6,
                        onValueChangeFinished = {
                            onChange(settings.copy(horizontalCenterFraction = horizontalCenterDraft))
                        },
                        insideMargin = preferenceInsideMargin,
                    )
                    SwitchPreference(
                        checked = settings.enablePageAnimation,
                        onCheckedChange = { onChange(settings.copy(enablePageAnimation = it)) },
                        title = "翻页动画",
                        summary = "关闭后，点击翻页时不会有过渡动画。有助于改善墨水屏设备的阅读体验。",
                        insideMargin = preferenceInsideMargin,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    SwitchPreference(
                        checked = settings.enableVolume,
                        onCheckedChange = { onChange(settings.copy(enableVolume = it)) },
                        title = "音量键翻页",
                        summary = "启用时，可以使用音量键翻页。",
                        insideMargin = preferenceInsideMargin,
                    )
                    SliderPreference(
                        value = preloadDraft.toFloat(),
                        onValueChange = { raw ->
                            preloadDraft = normalizePreloadCount(raw.roundToInt())
                        },
                        title = "预加载图片数量",
                        summary = "网络较差时可以适当调大，但可能有一定性能负担。",
                        valueText = "${preloadDraft}张",
                        valueRange = 2f..8f,
                        steps = 5,
                        onValueChangeFinished = {
                            onChange(settings.copy(preloadImageCount = preloadDraft))
                        },
                        insideMargin = preferenceInsideMargin,
                    )
                }
            }
        }
    }
}
