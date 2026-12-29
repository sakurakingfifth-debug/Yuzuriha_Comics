package com.yuzuriha.inori.comics.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.glass.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BackButton(onClick: () -> Unit) {
    if (LocalGlassTopBar.current) {
        GlassIconButton(onClick = onClick) {
            Icon(
                imageVector = MiuixIcons.Glass.ChevronBackward,
                contentDescription = "返回",
                modifier = Modifier.size(28.dp),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
    } else {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = MiuixIcons.Back,
                contentDescription = "返回",
                modifier = Modifier.size(24.dp),
                tint = MiuixTheme.colorScheme.onBackground,
            )
        }
    }
}
