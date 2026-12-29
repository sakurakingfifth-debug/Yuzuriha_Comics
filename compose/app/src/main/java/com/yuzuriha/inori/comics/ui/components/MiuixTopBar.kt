package com.yuzuriha.inori.comics.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * True while a glass (blurred) top bar is being composed; [BackButton] and
 * [TopBarActionButton] then render as Miuix glass pill buttons with glass icons,
 * matching the official sample's glass top bar style.
 */
val LocalGlassTopBar = staticCompositionLocalOf { false }

/**
 * Applies the horizontal parts of a Miuix `Scaffold`'s inner padding
 * (start/end window insets) to a page body.
 *
 * The top and bottom parts are intentionally left out so page content draws
 * edge-to-edge: pages draw and scroll behind the (possibly blurred) [MiuixTopBar]
 * using `innerPadding.calculateTopPadding()` as top content padding, and add
 * `innerPadding.calculateBottomPadding()` to the bottom padding of their
 * scrollable content so scrolling content extends behind the transparent
 * navigation bar while the last item still clears it.
 */
@Composable
fun Modifier.pageBodyInsets(innerPadding: PaddingValues): Modifier {
    val layoutDirection = LocalLayoutDirection.current
    return padding(
        start = innerPadding.calculateStartPadding(layoutDirection),
        end = innerPadding.calculateEndPadding(layoutDirection),
    )
}

/**
 * Shared Miuix top bar used by every screen. Mirrors the official sample's
 * `AdaptiveTopAppBar`: when a backdrop is available it renders `GlassTopAppBar`
 * (progressive blur of the content scrolling behind the bar + floating glass
 * button pills once the content is scrolled) and otherwise falls back to the
 * classic opaque `TopAppBar` on devices without runtime shader support.
 *
 * The page content must be drawn behind the bar and recorded with
 * `Modifier.layerBackdrop(backdrop)` for the blur to pick up scrolled content.
 */
@Composable
fun MiuixTopBar(
    title: String,
    scrollBehavior: ScrollBehavior,
    backdrop: Backdrop?,
    largeTitle: String = title,
    subtitle: String = "",
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    // On narrow screens (205dp / 285dp windows) the expandable large title would wrap
    // long titles over many lines and push the page away, so keep the compact title
    // and clamp the subtitle to roughly one line of the available bar width.
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val expandable = screenWidthDp >= 360
    val barSubtitle = if (expandable) {
        subtitle
    } else {
        clipSubtitleToLine(subtitle, ((screenWidthDp - 130).coerceAtLeast(40) / 7))
    }
    if (backdrop == null) {
        TopAppBar(
            title = title,
            largeTitle = largeTitle,
            subtitle = barSubtitle,
            expandable = expandable,
            scrollBehavior = scrollBehavior,
            navigationIcon = navigationIcon,
            actions = actions,
        )
        return
    }
    val surfaceColor = MiuixTheme.colorScheme.surface
    val bandBrush = remember(surfaceColor) { GlassTopAppBarDefaults.bandBrush(surfaceColor) }
    val contentScrolled by remember(scrollBehavior) {
        computedStateOf { scrollBehavior.state.contentOffset < -1f }
    }
    CompositionLocalProvider(LocalGlassTopBar provides true) {
        GlassTopAppBar(
            title = title,
            isContentScrolled = contentScrolled,
            expandable = expandable,
            largeTitle = largeTitle,
            subtitle = barSubtitle,
            backdrop = backdrop,
            progressiveBlur = true,
            scrollBehavior = scrollBehavior,
            bandBrush = bandBrush,
            bandOverhang = GlassTopAppBarDefaults.BandOverhang,
            navigationIcon = navigationIcon,
            actions = actions,
        )
    }
}

/**
 * Clamps [text] to roughly [maxUnits] half-width glyph units (CJK counts as 2,
 * ASCII as 1), appending an ellipsis when cut. Used to keep the compact top bar's
 * subtitle on one line on narrow windows.
 */
private fun clipSubtitleToLine(text: String, maxUnits: Int): String {
    if (text.isEmpty()) return text
    var units = 0
    val builder = StringBuilder()
    for (ch in text) {
        val width = if (ch.code < 128) 1 else 2
        if (units + width > maxUnits) return builder.trimEnd().toString() + "…"
        builder.append(ch)
        units += width
    }
    return text
}

/**
 * Top bar action icon: a plain `IconButton` with the regular icon, or a
 * `GlassIconButton` with the glass variant when inside a glass top bar.
 */
@Composable
fun TopBarActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glassIcon: ImageVector = icon,
    enabled: Boolean = true,
) {
    if (LocalGlassTopBar.current) {
        GlassIconButton(
            onClick = { if (enabled) onClick() },
            modifier = modifier,
        ) {
            Icon(
                imageVector = glassIcon,
                contentDescription = contentDescription,
                modifier = Modifier.size(28.dp),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
                tint = MiuixTheme.colorScheme.onBackground,
            )
        }
    }
}
