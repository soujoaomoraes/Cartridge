package com.swordfish.lemuroid.app.mobile.feature.launcher

/** Tema do launcher escolhido em Configurações (preferência `launcher_theme`). Spec: docs/specs/0004-tema-b-ps5.md. */
enum class LauncherThemeChoice(
    val key: String,
) {
    ARTFLIX("artflix"),
    PS5("ps5"),
    PS3("ps3"),
    ;

    /** Temas que mostram o wallpaper do console (baixado do Epic Noir ou o próprio da pasta `_arte`). */
    val usesWallpapers: Boolean get() = this == PS5 || this == PS3

    companion object {
        fun parse(key: String?): LauncherThemeChoice = entries.firstOrNull { it.key == key } ?: ARTFLIX
    }
}
