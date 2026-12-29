package com.yuzuriha.inori.comics.data

internal fun friendlyLoginError(message: String?): String {
    val raw = message?.trim().orEmpty()
    if (raw.isEmpty()) return "登录失败"
    return when {
        raw.contains("too many requests", ignoreCase = true) ->
            "请求过于频繁，请稍后再试"
        raw.contains("email is already exist", ignoreCase = true) ->
            "用户名已存在"
        else -> raw
    }
}
