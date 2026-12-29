package com.yuzuriha.inori.comics.data

/** Pure helpers for the paginated list mode (`pagination` preference). */
object PageNavigation {
    /**
     * Validates the page number typed into the "页面跳转" dialog. Returns the
     * page when it is an integer in `1..pages`, otherwise null.
     */
    fun parseJump(raw: String, pages: Int): Int? {
        if (pages < 1) return null
        val page = raw.trim().toIntOrNull() ?: return null
        return if (page in 1..pages) page else null
    }
}
