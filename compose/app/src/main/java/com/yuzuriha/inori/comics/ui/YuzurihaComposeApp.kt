package com.yuzuriha.inori.comics.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuzuriha.inori.comics.AppContainer
import com.yuzuriha.inori.comics.ui.about.AboutScreen
import com.yuzuriha.inori.comics.ui.login.LoginScreen
import com.yuzuriha.inori.comics.ui.main.MainScaffold
import com.yuzuriha.inori.comics.ui.settings.SettingsScreen
import com.yuzuriha.inori.comics.ui.theme.YuzurihaTheme
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
fun YuzurihaComposeApp(container: AppContainer) {
    val preferences by container.preferences.preferences.collectAsStateWithLifecycle(initialValue = null)
    val current = preferences
    if (current == null) {
        MiuixTheme(colors = lightColorScheme()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface),
            )
        }
        return
    }

    YuzurihaTheme(
        themeMode = current.themeMode,
        primaryColor = current.primaryColor,
    ) {
        var route by rememberSaveable { mutableStateOf(ROUTE_MAIN) }
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        val scope = rememberCoroutineScope()

        LaunchedEffect(current.isLoggedIn) {
            if (!current.isLoggedIn) route = ROUTE_MAIN
        }

        BackHandler(enabled = route != ROUTE_MAIN) {
            route = if (route == ROUTE_ABOUT) ROUTE_SETTINGS else ROUTE_MAIN
        }

        when {
            !current.isLoggedIn -> LoginScreen(
                initialEmail = current.email,
                initialPassword = current.password,
                apiName = current.api,
                onApiChange = { name ->
                    scope.launch { container.preferences.setApi(name) }
                },
                onLogin = { email, password -> container.auth.login(email, password) },
            )

            route == ROUTE_SETTINGS -> SettingsScreen(
                preferences = current,
                onBack = { route = ROUTE_MAIN },
                onOpenAbout = { route = ROUTE_ABOUT },
                onThemeModeChange = { title ->
                    scope.launch { container.preferences.setThemeMode(title) }
                },
                onPrimaryColorChange = { title ->
                    scope.launch { container.preferences.setPrimaryColor(title) }
                },
                onApiChange = { name ->
                    scope.launch { container.preferences.setApi(name) }
                },
                onLogout = {
                    scope.launch { container.auth.logout() }
                },
            )

            route == ROUTE_ABOUT -> AboutScreen(
                onBack = { route = ROUTE_SETTINGS },
                onCheckUpdate = { container.updateChecker.check() },
            )

            else -> MainScaffold(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                email = current.email,
                onOpenSettings = { route = ROUTE_SETTINGS },
            )
        }
    }
}

private const val ROUTE_MAIN = "main"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_ABOUT = "about"
