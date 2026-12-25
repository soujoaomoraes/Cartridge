package com.swordfish.lemuroid.app.mobile.feature.launcher

/**
 * Deriva a tela de título e a tela de jogo a partir da URL da capa do libretro-thumbnails.
 * Capas escolhidas pela pessoa (file:, content:) ficam como estão.
 */
object LauncherArt {
    private const val HOST = "://thumbnails.libretro.com/"
    private const val BOXARTS = "/Named_Boxarts/"

    fun cover(url: String?): String? = url?.takeIf { it.isNotBlank() }

    fun title(url: String?): String? = swap(url, "/Named_Titles/")

    fun snap(url: String?): String? = swap(url, "/Named_Snaps/")

    private fun swap(
        url: String?,
        folder: String,
    ): String? {
        val clean = cover(url) ?: return null
        if (!clean.contains(HOST) || !clean.contains(BOXARTS)) return clean
        return clean.replace(BOXARTS, folder)
    }
}
