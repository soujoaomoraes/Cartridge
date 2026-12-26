package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LauncherStateTest {
    private fun game(
        id: Int,
        title: String = "T$id",
    ) = Game(
        id = id,
        fileName = "f",
        fileUri = "u",
        title = title,
        systemId = "snes",
        developer = null,
        coverFrontUrl = null,
        lastIndexedAt = 0,
    )

    private val snes = LauncherBlock.System(MetaSystemID.SNES, "Super Nintendo", listOf(game(1), game(2)))
    private val gba = LauncherBlock.System(MetaSystemID.GBA, "Game Boy Advance", listOf(game(3)))

    @Test
    fun lastFavoriteRemovedClosesBlockAndSelectsNext() {
        val before =
            LauncherState(
                blocks = listOf(LauncherBlock.Favorites(listOf(game(1))), gba, snes),
                selected = 0,
                openBlockKey = "fav",
            )
        val after = before.withBlocks(listOf(gba, snes), LauncherPalette.CLARO)
        assertNull(after.openBlockKey)
        assertEquals("GBA", after.selectedBlock?.key)
    }

    @Test
    fun selectedGameClampedWhenOpenBlockShrinks() {
        val before = LauncherState(blocks = listOf(snes), openBlockKey = "SNES", selectedGame = 1)
        val after = before.withBlocks(listOf(snes.copy(games = listOf(game(1)))), LauncherPalette.CLARO)
        assertEquals(0, after.selectedGame)
        assertEquals("SNES", after.openBlockKey)
    }

    @Test
    fun selectionFollowsKeyWhenBlockInserted() {
        val before = LauncherState(blocks = listOf(gba, snes), selected = 1)
        val after =
            before.withBlocks(
                listOf(LauncherBlock.Favorites(listOf(game(1))), gba, snes),
                LauncherPalette.NOITE,
            )
        assertEquals("SNES", after.selectedBlock?.key)
        assertEquals(LauncherPalette.NOITE, after.palette)
    }

    @Test
    fun selectedGameFollowsIdWhenGameInsertedBefore() {
        val before = LauncherState(blocks = listOf(snes), openBlockKey = "SNES", selectedGame = 1)
        val grown = snes.copy(games = listOf(game(9, "A"), game(1), game(2)))
        val after = before.withBlocks(listOf(grown), LauncherPalette.CLARO)
        assertEquals(2, after.selectedGame)
    }
}
