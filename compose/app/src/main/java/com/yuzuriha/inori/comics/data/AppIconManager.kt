package com.yuzuriha.inori.comics.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.yuzuriha.inori.comics.MainActivity

/**
 * Switches the launcher icon by enabling one of the two activity-aliases
 * declared in the manifest (classic = default `ic_launcher`, modern =
 * `ic_launcher_modern`), mirroring Flutter's dynamic app icon setting.
 */
class AppIconManager(context: Context) {
    private val appContext = context.applicationContext
    private val activityName = MainActivity::class.java.name
    private val classic = ComponentName(appContext, "${activityName}Classic")
    private val modern = ComponentName(appContext, "${activityName}Modern")

    fun isModern(): Boolean = runCatching {
        appContext.packageManager.getComponentEnabledSetting(modern) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }.getOrDefault(false)

    fun setModern(useModern: Boolean) {
        val enable = if (useModern) modern else classic
        val disable = if (useModern) classic else modern
        val manager = appContext.packageManager
        runCatching {
            manager.setComponentEnabledSetting(
                enable,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            manager.setComponentEnabledSetting(
                disable,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
            AppLog.i("App icon changed", if (useModern) "modern" else "classic")
        }.onFailure { failure ->
            AppLog.e("App icon switch failed", failure.toString())
        }
    }
}
