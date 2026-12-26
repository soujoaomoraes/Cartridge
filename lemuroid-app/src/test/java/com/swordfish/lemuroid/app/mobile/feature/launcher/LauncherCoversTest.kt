package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherCoversTest {
    private fun system(id: MetaSystemID) = LauncherBlock.System(id, "x", emptyList())

    @Test
    fun snesIsWide() = assertEquals(LauncherCovers.WIDE, LauncherCovers.aspect(system(MetaSystemID.SNES)))

    @Test
    fun gbaIsSquare() = assertEquals(LauncherCovers.SQUARE, LauncherCovers.aspect(system(MetaSystemID.GBA)))

    @Test
    fun genesisIsPortrait() = assertEquals(LauncherCovers.PORTRAIT, LauncherCovers.aspect(system(MetaSystemID.GENESIS)))

    @Test
    fun favoritesAreSquare() =
        assertEquals(LauncherCovers.SQUARE, LauncherCovers.aspect(LauncherBlock.Favorites(emptyList())))

    @Test
    fun portraitUsesFullHeight() {
        val (w, h) = LauncherCovers.size(LauncherCovers.PORTRAIT)
        assertEquals(LauncherCovers.MAX_HEIGHT, h, 0.01f)
        assertEquals(LauncherCovers.MAX_HEIGHT * LauncherCovers.PORTRAIT, w, 0.01f)
    }

    @Test
    fun wideUsesFullWidth() {
        val (w, h) = LauncherCovers.size(LauncherCovers.WIDE)
        assertEquals(LauncherCovers.MAX_WIDTH, w, 0.01f)
        assertEquals(LauncherCovers.MAX_WIDTH / LauncherCovers.WIDE, h, 0.01f)
    }
}
