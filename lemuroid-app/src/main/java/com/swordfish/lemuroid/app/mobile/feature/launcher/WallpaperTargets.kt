package com.swordfish.lemuroid.app.mobile.feature.launcher

/** Um console que pode receber um fundo escolhido pela pessoa (Configurações › Fundo dos consoles). */
data class WallpaperTarget(
    val name: String,
    val title: String,
    val block: LauncherBlock.System,
)

/** Spec 0011: a troca de fundo saiu do menu ☰ e foi para as Configurações, com a lista dos consoles. */
object WallpaperTargets {
    /** Consoles do carrossel, na mesma ordem, um por nome de arte (sem o bloco ★ Favoritos). */
    fun of(blocks: List<LauncherBlock>): List<WallpaperTarget> =
        blocks
            .filterIsInstance<LauncherBlock.System>()
            .mapNotNull { block -> ArtPack.name(block)?.let { WallpaperTarget(it, block.title, block) } }
            .distinctBy { it.name }
}
