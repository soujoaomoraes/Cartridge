package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperTargetsTest {
    private fun game(id: Int) =
        Game(
            id = id,
            fileName = "f",
            fileUri = "u",
            title = "T$id",
            systemId = "snes",
            developer = null,
            coverFrontUrl = null,
            lastIndexedAt = 0,
        )

    private val snes = LauncherBlock.System(MetaSystemID.SNES, "Super Nintendo", listOf(game(1)))
    private val gba = LauncherBlock.System(MetaSystemID.GBA, "Game Boy Advance", listOf(game(2)))

    @Test
    fun onlyConsolesInCarouselOrder() {
        val targets = WallpaperTargets.of(listOf(LauncherBlock.Favorites(listOf(game(1))), gba, snes))
        assertEquals(listOf("Game Boy Advance", "Super Nintendo"), targets.map { it.title })
        assertEquals(listOf(ArtPack.name(gba), ArtPack.name(snes)), targets.map { it.name })
    }

    @Test
    fun repeatedArtNameAppearsOnce() {
        val targets = WallpaperTargets.of(listOf(snes, snes.copy(title = "Outro")))
        assertEquals(1, targets.size)
    }

    @Test
    fun emptyLibraryHasNoTargets() {
        assertEquals(emptyList<WallpaperTarget>(), WallpaperTargets.of(emptyList()))
    }
}
