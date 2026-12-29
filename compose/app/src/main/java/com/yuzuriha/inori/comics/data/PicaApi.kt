package com.yuzuriha.inori.comics.data

import android.util.Log
import java.io.IOException
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class ApiException(message: String) : Exception(message)
class UnauthorizedException(message: String) : Exception(message)

@Serializable
private data class LoginRequest(val email: String, val password: String)

@Serializable
private data class ApiEnvelope<T>(
    val code: Int? = null,
    val message: String? = null,
    val data: T? = null,
)

@Serializable
private data class LoginData(val token: String = "")

data class RegisterPayload(
    val name: String,
    val email: String,
    val password: String,
    val gender: String,
    val birthday: String,
)

@Serializable
private data class RegisterRequest(
    val birthday: String,
    val email: String,
    val gender: String,
    val name: String,
    val password: String,
    val question1: String = "1",
    val question2: String = "2",
    val question3: String = "3",
    val answer1: String = "4",
    val answer2: String = "5",
    val answer3: String = "6",
)

@Serializable
private data class SearchRequest(
    val keyword: String,
    val sort: String,
    val categories: List<String>? = null,
)

@Serializable
private data class SendCommentRequest(val content: String)

@Serializable
private data class UpdateAvatarRequest(val avatar: String)

@Serializable
private data class UpdateProfileRequest(val slogan: String)

/**
 * Port of the Flutter client's PICACG request signing and login endpoint.
 * Only the calls needed by the current migration stage are implemented here.
 */
class PicaApi(
    private val preferences: PreferencesRepository,
    proxySettings: () -> ProxySettings = { ProxySettings() },
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }
    val unauthorizedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val client = OkHttpClient.Builder()
        .proxySelector(DynamicProxySelector(proxySettings))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    // PICACG answers 429 "too many requests" for POST/PUT/DELETE requests whose
    // charset token is lowercase ("charset=utf-8"); OkHttp replaces the request's
    // Content-Type header with the body's media type, so keep the working uppercase
    // spelling here (verified against the live API, 2026-12-29).
    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()

    suspend fun login(email: String, password: String): String {
        val body = json.encodeToString(LoginRequest(email = email, password = password))
        val raw = request("POST", "auth/sign-in", body = body)
        val envelope = json.decodeFromString<ApiEnvelope<LoginData>>(raw)
        return envelope.data?.token?.takeIf { it.isNotBlank() }
            ?: throw ApiException("登录失败：响应缺少 token")
    }

    suspend fun register(payload: RegisterPayload) {
        val body = json.encodeToString(
            RegisterRequest(
                birthday = payload.birthday,
                email = payload.email,
                gender = payload.gender,
                name = payload.name,
                password = payload.password,
            ),
        )
        request("POST", "auth/register", body = body)
    }

    suspend fun fetchCategories(): List<Category> {
        val raw = request("GET", "categories")
        val envelope = json.decodeFromString<ApiEnvelope<CategoriesData>>(raw)
        return envelope.data?.categories.orEmpty().filter { it.isWeb != true }
    }

    suspend fun fetchComics(payload: ComicsPayload): ComicsData {
        val raw = request("GET", "comics", query = payload.toQuery())
        val envelope = json.decodeFromString<ApiEnvelope<ComicsEnvelopeData>>(raw)
        return envelope.data?.comics ?: throw ApiException("漫画列表响应为空")
    }

    suspend fun fetchComicRank(type: ComicRankType): List<Doc> {
        val raw = request(
            "GET",
            "comics/leaderboard",
            query = linkedMapOf("tt" to type.value, "ct" to "VC"),
        )
        val envelope = json.decodeFromString<ApiEnvelope<RankEnvelopeData>>(raw)
        return envelope.data?.comics.orEmpty()
    }

    suspend fun fetchHotSearchWords(): List<String> {
        val raw = request("GET", "keywords")
        val envelope = json.decodeFromString<ApiEnvelope<HotSearchWordsData>>(raw)
        return envelope.data?.keywords.orEmpty()
    }

    suspend fun searchComics(
        keyword: String,
        page: Int,
        sort: ComicSortType,
        categories: Set<String> = emptySet(),
    ): SearchComicsData {
        val body = json.encodeToString(
            SearchRequest(
                keyword = keyword,
                sort = sort.value,
                categories = categories.takeIf { it.isNotEmpty() }?.toList(),
            ),
        )
        val raw = request(
            "POST",
            "comics/advanced-search",
            body = body,
            query = mapOf("page" to page.toString()),
        )
        val envelope = json.decodeFromString<ApiEnvelope<SearchEnvelopeData>>(raw)
        return envelope.data?.comics ?: throw ApiException("搜索结果响应为空")
    }

    suspend fun fetchComicDetails(id: String): Comic {
        val raw = request("GET", "comics/$id")
        val envelope = json.decodeFromString<ApiEnvelope<ComicDetailEnvelopeData>>(raw)
        return envelope.data?.comic ?: throw ApiException("漫画详情响应为空")
    }

    suspend fun fetchComicRecommendations(id: String): List<Comic> {
        val raw = request("GET", "comics/$id/recommendation")
        val envelope = json.decodeFromString<ApiEnvelope<RecommendComicsData>>(raw)
        return envelope.data?.comics ?: throw ApiException("推荐响应为空")
    }

    /**
     * Extra recommendations live on a separate unauthenticated host with a
     * non-PICACG envelope, so they are fetched without signing (matching
     * Flutter's plain Dio call). Retries three times with 0s/2s delays as
     * Flutter does; callers ignore failures.
     */
    suspend fun fetchExtraRecommendComicIds(
        comicId: String,
        limit: Int = RecommendationUtils.EXTRA_RECOMMEND_LIMIT,
    ): List<String> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (attempt in 0 until RecommendationUtils.EXTRA_RECOMMEND_MAX_RETRIES) {
            try {
                val url = RecommendationUtils.extraRecommendUrl(comicId, limit).toHttpUrl()
                val httpRequest = Request.Builder()
                    .url(url)
                    .header("accept", "application/json")
                    .get()
                    .build()
                client.newCall(httpRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    return@withContext RecommendationUtils.parseExtraRecommendIds(
                        response.body.string(),
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                lastError = failure
                if (attempt < RecommendationUtils.EXTRA_RECOMMEND_MAX_RETRIES - 1) {
                    delay(2_000L * attempt)
                }
            }
        }
        throw IOException(
            "Failed to fetch extra recommend comics: ${lastError?.message}",
            lastError,
        )
    }

    suspend fun fetchChapters(id: String): List<Chapter> {
        val path = "comics/$id/eps"
        val firstRaw = request("GET", path, query = mapOf("page" to "1"))
        val first = json.decodeFromString<ApiEnvelope<ChaptersEnvelopeData>>(firstRaw)
            .data?.eps ?: throw ApiException("章节响应为空")
        val all = first.docs.toMutableList()
        val pages = first.pages.coerceAtLeast(1)
        for (page in 2..pages) {
            val raw = request("GET", path, query = mapOf("page" to page.toString()))
            val data = json.decodeFromString<ApiEnvelope<ChaptersEnvelopeData>>(raw).data?.eps
            if (data != null) all.addAll(data.docs)
        }
        return all
    }

    suspend fun fetchComments(id: String, page: Int): CommentsData {
        val raw = request(
            "GET",
            "comics/$id/comments",
            query = mapOf("page" to page.toString()),
        )
        val envelope = json.decodeFromString<ApiEnvelope<CommentsEnvelopeData>>(raw)
        return envelope.data?.comments ?: throw ApiException("评论响应为空")
    }

    suspend fun fetchChapterImages(comicId: String, order: Int): List<ChapterImage> {
        val path = "comics/$comicId/order/$order/pages"
        val firstRaw = request("GET", path, query = mapOf("page" to "1"))
        val first = json.decodeFromString<ApiEnvelope<ChapterImagesEnvelopeData>>(firstRaw)
            .data?.pages ?: throw ApiException("章节图片响应为空")
        val all = first.docs.toMutableList()
        val pages = first.pages.coerceAtLeast(1)
        for (page in 2..pages) {
            val raw = request("GET", path, query = mapOf("page" to page.toString()))
            val data = json.decodeFromString<ApiEnvelope<ChapterImagesEnvelopeData>>(raw)
                .data?.pages
            if (data != null) all.addAll(data.docs)
        }
        return all
    }

    suspend fun fetchProfile(): UserProfile {
        val raw = request("GET", "users/profile")
        val envelope = json.decodeFromString<ApiEnvelope<UserProfileEnvelopeData>>(raw)
        return envelope.data?.user ?: throw ApiException("个人资料响应为空")
    }

    suspend fun favoriteComic(id: String): String {
        val raw = request("POST", "comics/$id/favourite", body = "{}")
        val envelope = json.decodeFromString<ApiEnvelope<ActionData>>(raw)
        return envelope.data?.action.orEmpty()
    }

    suspend fun fetchFavoriteComics(page: Int, sort: ComicSortType): ComicsData {
        val raw = request(
            "GET",
            "users/favourite",
            query = mapOf("page" to page.toString(), "s" to sort.value),
        )
        val envelope = json.decodeFromString<ApiEnvelope<ComicsEnvelopeData>>(raw)
        return envelope.data?.comics ?: throw ApiException("收藏列表响应为空")
    }

    suspend fun likeComic(id: String): String {
        val raw = request("POST", "comics/$id/like", body = "{}")
        val envelope = json.decodeFromString<ApiEnvelope<ActionData>>(raw)
        return envelope.data?.action.orEmpty()
    }

    suspend fun likeComment(id: String): String {
        val raw = request("POST", "comments/$id/like", body = "{}")
        val envelope = json.decodeFromString<ApiEnvelope<ActionData>>(raw)
        return envelope.data?.action.orEmpty()
    }

    suspend fun sendComment(comicId: String, content: String) {
        val body = json.encodeToString(SendCommentRequest(content = content))
        request("POST", "comics/$comicId/comments", body = body)
    }

    suspend fun sendReply(commentId: String, content: String) {
        val body = json.encodeToString(SendCommentRequest(content = content))
        request("POST", "comments/$commentId", body = body)
    }

    suspend fun fetchSubComments(commentId: String, page: Int): CommentsData {
        val raw = request(
            "GET",
            "comments/$commentId/childrens",
            query = mapOf("page" to page.toString()),
        )
        val envelope = json.decodeFromString<ApiEnvelope<CommentsEnvelopeData>>(raw)
        return envelope.data?.comments ?: throw ApiException("子评论响应为空")
    }

    suspend fun fetchRandomComics(): List<Doc> {
        val raw = request("GET", "comics/random")
        val envelope = json.decodeFromString<ApiEnvelope<RandomEnvelopeData>>(raw)
        return envelope.data?.comics.orEmpty()
    }

    suspend fun fetchNotifications(page: Int): NotificationsData {
        val raw = request(
            "GET",
            "users/notifications",
            query = mapOf("page" to page.toString()),
        )
        val envelope = json.decodeFromString<ApiEnvelope<NotificationsEnvelopeData>>(raw)
        return envelope.data?.notifications ?: throw ApiException("通知响应为空")
    }

    suspend fun fetchPersonalComments(page: Int): PersonalCommentsData {
        val raw = request(
            "GET",
            "users/my-comments",
            query = mapOf("page" to page.toString()),
        )
        val envelope = json.decodeFromString<ApiEnvelope<PersonalCommentsEnvelopeData>>(raw)
        return envelope.data?.comments ?: throw ApiException("我的评论响应为空")
    }

    suspend fun updatePassword(oldPassword: String, newPassword: String) {
        val body = json.encodeToString(
            UpdatePasswordPayload(oldPassword = oldPassword, newPassword = newPassword),
        )
        request("PUT", "users/password", body = body)
    }

    suspend fun punchIn() {
        request("POST", "users/punch-in")
    }

    suspend fun updateAvatar(base64: String) {
        val body = json.encodeToString(
            UpdateAvatarRequest(avatar = ProfileEditUtils.avatarDataUrl(base64)),
        )
        request("PUT", "users/avatar", body = body)
    }

    suspend fun updateProfile(slogan: String) {
        val body = json.encodeToString(UpdateProfileRequest(slogan = slogan))
        request("PUT", "users/profile", body = body)
    }

    private suspend fun request(
        method: String,
        path: String,
        body: String? = null,
        query: Map<String, String>? = null,
    ): String = withContext(Dispatchers.IO) {
        var lastIoError: IOException? = null
        for (attempt in 1..3) {
            try {
                val (code, raw) = executeOnce(method, path, body, query)
                Log.d(TAG, "HTTP $code ($method $path) attempt=$attempt")
                if (code == 200) {
                    AppLog.i("HTTP $code ($method $path)", "attempt=$attempt")
                } else {
                    AppLog.w(
                        "HTTP $code ($method $path)",
                        parseMessage(raw) ?: "attempt=$attempt",
                    )
                }
                when {
                    code == 200 -> return@withContext raw.ifBlank { throw ApiException("Empty data") }
                    code == 400 -> throw ApiException(parseMessage(raw) ?: "请求失败")
                    code == 401 -> {
                        if (path.substringBefore('?') !in AUTH_PATHS) {
                            unauthorizedEvents.tryEmit(Unit)
                        }
                        throw UnauthorizedException(parseMessage(raw) ?: "登录失效")
                    }
                    code in 500..599 && attempt < 3 -> {
                        delay(1_000)
                        continue
                    }
                    else -> throw ApiException(parseMessage(raw) ?: "Invalid Status Code $code")
                }
            } catch (error: IOException) {
                lastIoError = error
                Log.d(TAG, "IO error ($method $path) attempt=$attempt: ${error.message}")
                if (attempt == 3) {
                    AppLog.e("Request failed ($method $path)", error.toString())
                    throw ApiException(error.message ?: "未知错误")
                }
                AppLog.w("IO error ($method $path) attempt=$attempt", error.toString())
                delay(1_000)
            }
        }
        throw ApiException(lastIoError?.message ?: "未知错误")
    }

    private suspend fun executeOnce(
        method: String,
        path: String,
        body: String?,
        query: Map<String, String>?,
    ): Pair<Int, String> {
        val prefs = preferences.preferences.first()
        val base = prefs.apiHost.host.toHttpUrl()
        val rawPath = path.substringBefore('?')
        val inlineQuery = path.substringAfter('?', missingDelimiterValue = "")
        val urlBuilder = base.newBuilder().encodedPath("/" + rawPath.trimStart('/'))
        if (inlineQuery.isNotEmpty()) {
            urlBuilder.encodedQuery(inlineQuery)
        }
        query?.forEach { (key, value) -> urlBuilder.addQueryParameter(key, value) }
        val url = urlBuilder.build()
        val signPath = url.encodedPath.removePrefix("/") +
            (url.encodedQuery?.let { "?$it" } ?: "")
        val time = (System.currentTimeMillis() / 1000).toString()
        val signature = sign(method, signPath, time, NONCE)
        val requestBuilder = Request.Builder()
            .url(url)
            .header("accept", "application/vnd.picacomic.com.v1+json")
            .header("User-Agent", "okhttp/3.8.1")
            .header("Content-Type", "application/json; charset=UTF-8")
            .header("api-key", API_KEY)
            .header("app-build-version", "45")
            .header("app-platform", "android")
            .header("app-uuid", "defaultUuid")
            .header("app-version", "2.2.1.3.3.4")
            .header("nonce", NONCE)
            .header("app-channel", "1")
            .header("time", time)
            .header("signature", signature)
            .header("authorization", prefs.token)
            .header("image-quality", prefs.imageQualityOption.name)
        when (method) {
            "GET" -> requestBuilder.get()
            "POST", "PUT", "DELETE" -> requestBuilder.method(
                method,
                (body ?: "").toRequestBody(jsonMediaType),
            )
            else -> requestBuilder.method(method, body?.toRequestBody(jsonMediaType))
        }
        client.newCall(requestBuilder.build()).execute().use { response ->
            return response.code to response.body.string()
        }
    }

    private fun parseMessage(raw: String): String? = runCatching {
        json.parseToJsonElement(raw).jsonObject["message"]?.jsonPrimitive?.contentOrNull
    }.getOrNull()?.takeIf { it.isNotBlank() }

    companion object {
        private const val TAG = "PicaApi"
        private val AUTH_PATHS = setOf("auth/sign-in", "auth/register")
        const val API_KEY = "C69BAF41DA5ABD1FFEDC6D2FEA56B"
        const val NONCE = "4ce7a7aa759b40f794d189a88b84aba8"
        const val SECRET_KEY =
            "~d}\$Q7\$eIni=V)9\\RK/P.RM4;9[7|@/CA}b~OW!3?EV`:<>M7pddUBL5n|0/*Cn"

        fun sign(method: String, url: String, time: String, nonce: String): String {
            val keyString = (url + time + nonce + method.uppercase() + API_KEY).lowercase()
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(SECRET_KEY.toByteArray(Charsets.UTF_8), "HmacSHA256"))
            return mac.doFinal(keyString.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
    }
}
