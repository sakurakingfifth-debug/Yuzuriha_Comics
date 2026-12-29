package com.yuzuriha.inori.comics

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yuzuriha.inori.comics.ui.YuzurihaComposeApp
import com.yuzuriha.inori.comics.data.ReaderKeyBindings
import com.yuzuriha.inori.comics.data.ReaderKeyboardKeys
import com.yuzuriha.inori.comics.data.ReaderVolumeKeys

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val container = (application as YuzurihaApplication).container
            YuzurihaComposeApp(container)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (event.repeatCount == 0 && ReaderVolumeKeys.dispatch(true)) return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (event.repeatCount == 0 && ReaderVolumeKeys.dispatch(false)) return true
                }
                else -> {
                    if (ReaderKeyBindings.directionFor(event.keyCode) != null &&
                        ReaderKeyboardKeys.dispatch(event.keyCode)
                    ) {
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
