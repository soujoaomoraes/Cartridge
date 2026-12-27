package com.swordfish.lemuroid.app.mobile.feature.launcher

/**
 * Arte própria do bloco ★ Favoritos (spec 0011): ilustração original do Cartridge, gerada pelo João,
 * com personagens fictícios (sem direitos de terceiros), por isso vem dentro do APK
 * (`res/drawable-nodpi/cartridge_favoritos_*.webp`). Original em `docs/referencias/arte-favoritos/`.
 */
object FavoritesArt {
    /** Troca quando as imagens mudarem, para o cache não mostrar a antiga. */
    private const val VERSION = 1L

    private const val LANDSCAPE = "cartridge_favoritos_deitado"
    private const val PORTRAIT = "cartridge_favoritos_em_pe"

    /** Fundos do APK por nome do [ArtPack], para [LauncherState.bundledWallpapers]. */
    fun wallpapers(packageName: String): Map<String, ArtRef> =
        mapOf(
            ArtPack.FAVORITES to
                ArtRef(uri(packageName, LANDSCAPE), VERSION, portraitUri = uri(packageName, PORTRAIT)),
        )

    private fun uri(
        packageName: String,
        name: String,
    ) = "android.resource://$packageName/drawable/$name"
}
