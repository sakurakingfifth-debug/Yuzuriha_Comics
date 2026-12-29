package com.yuzuriha.inori.comics.ui

import android.app.KeyguardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

fun isDeviceSecure(context: Context): Boolean = runCatching {
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    keyguard.isDeviceSecure
}.getOrDefault(false)

@Composable
fun AppLockScreen(
    verifying: Boolean,
    onVerify: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                text = "需要进行身份验证以访问应用程序",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Button(
                onClick = onVerify,
                enabled = !verifying,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(
                    text = if (verifying) "验证中…" else "验证",
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
    }
}
