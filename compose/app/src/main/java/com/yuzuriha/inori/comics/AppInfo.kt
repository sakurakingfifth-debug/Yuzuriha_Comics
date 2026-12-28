package com.yuzuriha.inori.comics

object AppInfo {
    const val APP_NAME = "Yuzuriha  Comics"
    const val REPOSITORY_OWNER = "sakurakingfifth-debug"
    const val REPOSITORY_NAME = "Yuzuriha_Comics"
    const val REPOSITORY_URL = "https://github.com/$REPOSITORY_OWNER/$REPOSITORY_NAME"
    const val RELEASES_URL = "$REPOSITORY_URL/releases"

    val updateManifestUrls = listOf(
        "https://cdn.jsdelivr.net/gh/$REPOSITORY_OWNER/$REPOSITORY_NAME@main/pubspec.yaml",
        "https://raw.githubusercontent.com/$REPOSITORY_OWNER/$REPOSITORY_NAME/main/pubspec.yaml",
    )
}
