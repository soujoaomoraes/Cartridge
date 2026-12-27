package com.swordfish.lemuroid.app.mobile.feature.launcher

/**
 * Wallpapers dos consoles para o tema PS5, do tema Epic Noir (c64-dev & Chicuelo, adaptado por
 * Anthony Caccese; CC BY-NC-SA 2.0). Não ficam no repositório nem no APK: o app baixa do GitHub do autor
 * quando o usuário escolhe o tema PS5. Spec: docs/specs/0004-tema-b-ps5.md.
 */
object Wallpapers {
    const val BASE_URL =
        "https://raw.githubusercontent.com/anthonycaccese/epic-noir-revisited-es-de/master/_inc/systems/artwork/"
    const val DEFAULT = "_default"
    const val WORK_NAME = "WallpaperWork"

    /** Sufixo do wallpaper próprio na pasta `_arte` (ex.: `snes-fundo.jpg`). */
    const val CUSTOM_SUFFIX = "-fundo"

    /** Consoles sem wallpaper no Epic Noir: usam o [DEFAULT]. */
    private val missing = setOf("dos", "tic80")

    /** Pares (nome, URL) a baixar. Os Favoritos têm arte própria no APK ([FavoritesArt]). */
    fun downloads(): List<Pair<String, String>> =
        (ArtPack.allNames().filter { it !in missing && it != ArtPack.FAVORITES } + DEFAULT)
            .map { it to "$BASE_URL$it.jpg" }

    /**
     * Wallpaper de um console: o escolhido no app ([chosen]) › o próprio (`<nome>-fundo` em [custom]) ›
     * o que vem no APK ([bundled], a arte dos Favoritos) › o baixado › o padrão baixado. [custom] é o
     * conteúdo da pasta `_arte`, onde `<nome>` sozinho é a faixa do Art Book Next, não um wallpaper.
     */
    fun <T> pick(
        name: String?,
        downloaded: Map<String, T>,
        custom: Map<String, T>,
        chosen: Map<String, T> = emptyMap(),
        bundled: Map<String, T> = emptyMap(),
    ): T? =
        name?.let { chosen[it] ?: custom["$it$CUSTOM_SUFFIX"] ?: bundled[it] ?: downloaded[it] }
            ?: downloaded[DEFAULT]
}
