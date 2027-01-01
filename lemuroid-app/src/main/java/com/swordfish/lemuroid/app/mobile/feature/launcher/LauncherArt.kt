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

    /** Spec 0018: a imagem escolhida na tela de edição ([custom]) vem antes da do libretro. */
    fun bigArt(
        url: String?,
        custom: String?,
    ): List<String> = (listOfNotNull(custom) + bigArt(url)).distinct()

    /**
     * Spec 0018, pasta `_arte/jogos`: a ordem completa da imagem grande. Escolhida no app ([custom]) ›
     * `-tela` da pasta › tela de título do libretro › a capa (a da pasta, se houver).
     */
    fun bigArt(
        url: String?,
        custom: String?,
        folder: GameFolderArt.Art?,
    ): List<String> {
        val base =
            if (url != null && url.contains("/" + JarInfo.ICONS_DIR + "/")) {
                listOfNotNull(folder?.cover) // o ícone do .jar é pequeno demais; a capa da pasta serve
            } else {
                listOfNotNull(title(url), coverUrl(url, folder?.cover))
            }
        return (listOfNotNull(custom, folder?.screen) + base).distinct()
    }

    /**
     * Spec 0018: a capa que aparece. A escolhida no app e guardada no app (pasta `custom-covers`) vence;
     * depois a da pasta `_arte/jogos`; depois a do banco (libretro, ou o ícone de um jogo Java).
     */
    fun coverUrl(
        url: String?,
        folderCover: String?,
    ): String? {
        val saved = cover(url)
        if (isAppCover(saved)) return saved
        return folderCover ?: saved
    }

    /** Spec 0018: capa escolhida na tela de edição e guardada no app (não o ícone de um jogo Java, também `file:`). */
    fun isAppCover(url: String?): Boolean = url != null && url.startsWith("file:") && url.contains("/$APP_COVERS/")

    private const val APP_COVERS = "custom-covers" // CustomCoverManager (Lemuroid)

    /** Bloco da fileira: tela de jogo; se ela não existir, a própria capa. */
    fun tileArt(url: String?): List<String> = listOfNotNull(snap(url), cover(url)).distinct()

    /** Spec 0018: o mesmo, com a capa da pasta `_arte/jogos` no lugar da do libretro. */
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
