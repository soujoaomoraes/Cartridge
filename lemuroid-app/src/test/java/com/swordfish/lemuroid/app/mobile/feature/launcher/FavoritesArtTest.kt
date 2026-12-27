package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FavoritesArtTest {
    private val favorites = LauncherBlock.Favorites(emptyList())
    private val snes = LauncherBlock.System(MetaSystemID.SNES, "x", emptyList())
    private val bundled = FavoritesArt.wallpapers("com.example")
    private val downloaded = ArtRef("file:///w/auto-favorites.jpg", 1)
    private val default = ArtRef("file:///w/_default.jpg", 1)

    @Test
    fun bundledArtPointsToTheApkResources() {
        val art = bundled.getValue(ArtPack.FAVORITES)
        assertEquals("android.resource://com.example/drawable/cartridge_favoritos_deitado", art.uri)
        assertEquals(
            "android.resource://com.example/drawable/cartridge_favoritos_em_pe",
            art.forScreen(portrait = true).uri,
        )
    }

    @Test
    fun favoritesUseTheBundledArtInsteadOfTheDownloadedOne() {
        val state = LauncherState(wallpapers = mapOf(ArtPack.FAVORITES to downloaded), bundledWallpapers = bundled)
        assertEquals(bundled.getValue(ArtPack.FAVORITES), state.wallpaperOf(favorites))
    }

    @Test
    fun bundledArtIsOnlyForFavorites() {
        val state = LauncherState(wallpapers = mapOf("_default" to default), bundledWallpapers = bundled)
        assertEquals(default, state.wallpaperOf(snes))
    }

    @Test
    fun chosenAndArtFolderStillBeatTheBundledArt() {
        val chosen = ArtRef("file:///chosen/auto-favorites.jpg", 5)
        val custom = ArtRef("content://x/auto-favorites-fundo.jpg", 2)
        assertEquals(
            chosen,
            Wallpapers.pick(ArtPack.FAVORITES, emptyMap(), emptyMap(), mapOf(ArtPack.FAVORITES to chosen), bundled),
        )
        assertEquals(
            custom,
            Wallpapers.pick(ArtPack.FAVORITES, emptyMap(), mapOf("auto-favorites-fundo" to custom), emptyMap(), bundled),
        )
    }

    @Test
    fun portraitVersionHasItsOwnCacheKey() {
        val art = bundled.getValue(ArtPack.FAVORITES)
        assertNotEquals(art.cacheKey, art.forScreen(portrait = true).cacheKey)
        assertEquals(art, art.forScreen(portrait = false))
    }

    @Test
    fun artWithoutPortraitVersionStaysTheSameStandingUp() {
        assertEquals(downloaded, downloaded.forScreen(portrait = true))
    }
}
