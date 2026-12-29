package com.yuzuriha.inori.comics.data

import java.io.File
import java.io.IOException
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response

class WebDavException(message: String) : Exception(message)

object WebDavUtils {
    fun buildRemoteUrl(
        baseUrl: String,
        path: List<String>,
        directory: Boolean = false,
    ): HttpUrl {
        val base = baseUrl.trim().toHttpUrlOrNull()
            ?: throw WebDavException("WebDAV 地址无效")
        if (base.scheme != "http" && base.scheme != "https") {
            throw WebDavException("WebDAV 地址需以 http:// 或 https:// 开头")
        }
        val builder = base.newBuilder().query(null).fragment(null)
        path.forEach { segment -> builder.addPathSegment(segment) }
        if (directory) builder.addPathSegment("")
        return builder.build()
    }
}

/**
 * Minimal WebDAV client (Basic auth) that talks to the same remote location as
 * the Flutter build: `<base>/HaKa Comic/backup.zip`.
 */
class WebDavClient(
    private val baseUrl: String,
    username: String,
    password: String,
) {
    private val authHeader = "Basic " + Base64.getEncoder()
        .encodeToString("$username:$password".toByteArray(Charsets.UTF_8))
    private val mediaType = "application/octet-stream".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun upload(path: List<String>, file: File): Unit = withContext(Dispatchers.IO) {
        try {
            ensureDirectory(path.dropLast(1))
            val request = Request.Builder()
                .url(WebDavUtils.buildRemoteUrl(baseUrl, path))
                .header("Authorization", authHeader)
                .put(file.asRequestBody(mediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw httpError("上传", response)
            }
        } catch (failure: WebDavException) {
            throw failure
        } catch (failure: IOException) {
            throw WebDavException("无法连接 WebDAV：${failure.message ?: "网络错误"}")
        } catch (failure: IllegalArgumentException) {
            throw WebDavException(failure.message ?: "WebDAV 参数错误")
        }
    }

    suspend fun download(path: List<String>, destination: File): Long = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(WebDavUtils.buildRemoteUrl(baseUrl, path))
                .header("Authorization", authHeader)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) throw httpError("下载", response)
                destination.parentFile?.mkdirs()
                response.body.byteStream().use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                }
                destination.length()
            }
        } catch (failure: WebDavException) {
            throw failure
        } catch (failure: IOException) {
            throw WebDavException("无法连接 WebDAV：${failure.message ?: "网络错误"}")
        } catch (failure: IllegalArgumentException) {
            throw WebDavException(failure.message ?: "WebDAV 参数错误")
        }
    }

    private fun ensureDirectory(segments: List<String>) {
        if (segments.isEmpty()) return
        val request = Request.Builder()
            .url(WebDavUtils.buildRemoteUrl(baseUrl, segments, directory = true))
            .header("Authorization", authHeader)
            .method("MKCOL", null)
            .build()
        client.newCall(request).execute().use { response ->
            when (response.code) {
                200, 201, 204, 405 -> Unit
                401 -> throw WebDavException("WebDAV 认证失败（401），请检查用户名和密码")
                403 -> throw WebDavException("WebDAV 无权限创建目录（403）")
                409 -> throw WebDavException("WebDAV 上级目录不存在（409）")
                else -> throw WebDavException("创建远程目录失败（HTTP ${response.code}）")
            }
        }
    }

    private fun httpError(action: String, response: Response): WebDavException {
        val detail = when (response.code) {
            401 -> "WebDAV 认证失败（401），请检查用户名和密码"
            403 -> "WebDAV 无权限访问（403）"
            404 -> "远程备份不存在（404）"
            409 -> "WebDAV 目录不存在（409）"
            507 -> "WebDAV 存储空间不足（507）"
            else -> "HTTP ${response.code}"
        }
        return WebDavException("${action}失败：$detail")
    }
}
