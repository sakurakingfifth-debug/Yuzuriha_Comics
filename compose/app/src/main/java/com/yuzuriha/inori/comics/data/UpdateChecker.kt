package com.yuzuriha.inori.comics.data

import com.yuzuriha.inori.comics.AppInfo
import com.yuzuriha.inori.comics.BuildConfig
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface UpdateCheckResult {
    data object Latest : UpdateCheckResult
    data class Available(val version: String) : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

class UpdateChecker(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(8, TimeUnit.SECONDS)
        .build(),
) {
    suspend fun check(currentVersion: String = BuildConfig.VERSION_NAME): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            for (url in AppInfo.updateManifestUrls) {
                try {
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "YuzurihaComics/$currentVersion")
                        .build()
                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use
                        val body = response.body.string()
                        val remoteVersion = VERSION_REGEX.find(body)?.groupValues?.getOrNull(1)
                            ?: return@use
                        return@withContext if (isRemoteNewer(currentVersion, remoteVersion)) {
                            UpdateCheckResult.Available(remoteVersion)
                        } else {
                            UpdateCheckResult.Latest
                        }
                    }
                } catch (_: Exception) {
                    // Try the next mirror.
                }
            }
            UpdateCheckResult.Failed
        }

    private companion object {
        val VERSION_REGEX = Regex("(?m)^version:\\s*([^\\s#]+)")
    }
}
