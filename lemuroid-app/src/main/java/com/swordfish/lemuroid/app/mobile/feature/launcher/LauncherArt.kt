package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.storage.local.JarInfo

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

    /**
     * Arte grande: tela de título; se ela não existir (404), a própria capa. Nada para o ícone de um jogo
     * Java (32 px, ficava quadriculado ampliado): o tema mostra o fundo do bloco (o wallpaper do console;
     * no ★ Favoritos, a arte dos Favoritos).
     */
    fun bigArt(url: String?): List<String> {
        if (url != null && url.contains("/" + JarInfo.ICONS_DIR + "/")) return emptyList()
        return listOfNotNull(title(url), cover(url)).distinct()
    }

    /** Bloco da fileira: tela de jogo; se ela não existir, a própria capa. */
    fun tileArt(url: String?): List<String> = listOfNotNull(snap(url), cover(url)).distinct()

    /**
     * Spec 0018: a imagem grande com a arte que fica junto do jogo ([folder]): a `tela` › a tela de título do
     * libretro › a capa (a `capa` junto do jogo, se houver). Um jogo Java não mostra o ícone ampliado.
     */
    fun bigArt(
        url: String?,
        folder: GameFolderArt.Art?,
    ): List<String> {
        val isJavaIcon = url != null && url.contains("/" + JarInfo.ICONS_DIR + "/")
        val base = if (isJavaIcon) listOfNotNull(folder?.cover) else listOfNotNull(title(url), coverUrl(url, folder?.cover))
        return (listOfNotNull(folder?.screen) + base).distinct()
    }

    /** Spec 0018: a capa junto do jogo vence a do banco (libretro, ou o ícone de um jogo Java). */
    fun coverUrl(
        url: String?,
        folderCover: String?,
    ): String? = folderCover ?: cover(url)

    /** Spec 0018: o bloco da fileira com a capa junto do jogo no lugar da do banco. */
    fun tileArt(
        url: String?,
        folderCover: String?,
    ): List<String> = listOfNotNull(snap(url), coverUrl(url, folderCover)).distinct()

    private fun swap(
        url: String?,
        folder: String,
    ): String? {
        val clean = cover(url) ?: return null
        if (!clean.contains(HOST) || !clean.contains(BOXARTS)) return clean
        return clean.replace(BOXARTS, folder)
    }
}
