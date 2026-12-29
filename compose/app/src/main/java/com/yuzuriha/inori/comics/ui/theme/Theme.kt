package com.yuzuriha.inori.comics.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.yuzuriha.inori.comics.data.ThemeColorOption
import com.yuzuriha.inori.comics.data.ThemeModeOption
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
fun YuzurihaTheme(
    themeMode: String,
    primaryColor: String,
    content: @Composable () -> Unit,
) {
    val mode = ThemeModeOption.fromTitle(themeMode)
    val colorOption = ThemeColorOption.fromTitle(primaryColor)
    val dark = when (mode) {
        ThemeModeOption.System -> isSystemInDarkTheme()
        ThemeModeOption.Light -> false
        ThemeModeOption.Dark -> true
    }
    val colors = remember(dark, colorOption) { yuzurihaColors(dark = dark, option = colorOption) }
    val view = LocalView.current
    val activity = LocalContext.current.findActivity()
    SideEffect {
        if (activity != null) {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MiuixTheme(colors = colors, content = content)
}

/** Accent colors sampled from the official Miuix showcase's key-color palette. */
fun accentColor(option: ThemeColorOption, dark: Boolean): Color = when (option) {
    ThemeColorOption.System, ThemeColorOption.Blue ->
        if (dark) Color(0xFF277AF7) else Color(0xFF3482FF)
    ThemeColorOption.Red -> if (dark) Color(0xFFFF584F) else Color(0xFFFF3B30)
    ThemeColorOption.Pink -> if (dark) Color(0xFFFF5C93) else Color(0xFFE91E63)
    ThemeColorOption.Green -> if (dark) Color(0xFF42D774) else Color(0xFF36D167)
    ThemeColorOption.Yellow -> if (dark) Color(0xFFFFC247) else Color(0xFFFFB21D)
    ThemeColorOption.Orange -> if (dark) Color(0xFFFF7A45) else Color(0xFFFF5722)
    ThemeColorOption.Purple -> if (dark) Color(0xFF9A75FF) else Color(0xFF7C4DFF)
}

/**
 * Neutral hierarchy follows upstream lightColorScheme()/darkColorScheme();
 * named accents replace only the accent family so surfaces stay Miuix grey.
 */
fun yuzurihaColors(dark: Boolean, option: ThemeColorOption): Colors {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    if (option == ThemeColorOption.System || option == ThemeColorOption.Blue) {
        return base
    }
    val accent = accentColor(option, dark)
    val surface = base.surface
    val container = base.surfaceContainer
    val tint = blend(accent, container, if (dark) 0.24f else 0.12f)
    val onAccent = if (option == ThemeColorOption.Yellow) Color(0xFF231800) else Color.White
    val disabledAccent = blend(accent, surface, 0.38f)
    val disabledAccentForeground = blend(onAccent, disabledAccent, 0.62f)
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryVariant = accent,
        onPrimaryVariant = blend(accent, surface, if (dark) 0.58f else 0.36f),
        disabledPrimary = disabledAccent,
        disabledOnPrimary = disabledAccentForeground,
        disabledPrimaryButton = disabledAccent,
        disabledOnPrimaryButton = disabledAccentForeground,
        disabledPrimarySlider = disabledAccent,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        onTertiaryContainer = if (dark) blend(Color.White, accent, 0.22f) else accent,
        tertiaryContainer = tint,
        tertiaryContainerVariant = tint,
        sliderBackground = blend(accent, surface, if (dark) 0.24f else 0.15f),
        sliderKeyPointForeground = blend(Color.White, accent, 0.18f),
    )
}

private fun blend(foreground: Color, background: Color, alpha: Float): Color =
    lerp(background, foreground, alpha)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
