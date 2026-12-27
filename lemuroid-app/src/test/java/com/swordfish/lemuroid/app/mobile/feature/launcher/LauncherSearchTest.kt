package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherSearchTest {
    private fun game(
        id: Int,
        title: String,
    ) = Game(
        id = id,
        fileName = "f$id",
        fileUri = "u$id",
        title = title,
        systemId = "snes",
        developer = null,
        coverFrontUrl = null,
        lastIndexedAt = 0,
    )

    private val pokemon = game(1, "Pokémon Emerald")
    private val mario = game(2, "Super Mario World")
    private val marioKart = game(3, "Mario Kart")
    private val gba = LauncherBlock.System(MetaSystemID.GBA, "Game Boy Advance", listOf(pokemon))
    private val snes = LauncherBlock.System(MetaSystemID.SNES, "Super Nintendo", listOf(marioKart, mario))
    private val blocks = listOf(LauncherBlock.Favorites(listOf(mario)), gba, snes)

    @Test
    fun blankQueryHasNoResults() {
        assertTrue(LauncherSearch.results(blocks, "  ").isEmpty())
    }

    @Test
    fun ignoresCaseAndAccents() {
        val hits = LauncherSearch.results(blocks, "POKEMON")
        assertEquals(listOf(pokemon), hits.map { it.game })
        assertEquals("Game Boy Advance", hits.single().systemTitle)
    }

    @Test
    fun startsWithComesBeforeContains() {
        val hits = LauncherSearch.results(blocks, "mario")
        assertEquals(listOf(marioKart, mario), hits.map { it.game })
    }

    @Test
    fun favoritesAreNotRepeated() {
        val hits = LauncherSearch.results(blocks, "world")
        assertEquals(1, hits.size)
        assertEquals("SNES", hits.single().blockKey)
    }

    @Test
    fun hitPointsToGamePositionInsideConsole() {
        val hit = LauncherSearch.results(blocks, "world").single()
        assertEquals(1, hit.gameIndex)
    }

    @Test
    fun resultsAreLimited() {
        val many = (1..100).map { game(it, "Jogo $it") }
        val big = listOf(LauncherBlock.System(MetaSystemID.SNES, "Super Nintendo", many))
        assertEquals(LauncherSearch.LIMIT, LauncherSearch.results(big, "jogo").size)
    }

    @Test
    fun jumpOpensConsoleAndSelectsGame() {
        val state = LauncherState(blocks = blocks, selected = 0)
        val hit = LauncherSearch.results(blocks, "world").single()
        val after = state.jumpTo(hit)
        assertEquals(2, after.selected)
        assertEquals("SNES", after.openBlockKey)
        assertEquals(1, after.selectedGame)
    }

    @Test
    fun jumpToVanishedGameKeepsState() {
        val state = LauncherState(blocks = listOf(gba, snes.copy(games = listOf(marioKart))), selected = 0)
        val hit = LauncherSearch.results(blocks, "world").single()
        assertEquals(state, state.jumpTo(hit))
    }

    @Test
    fun jumpToVanishedConsoleKeepsState() {
        val state = LauncherState(blocks = listOf(gba), selected = 0)
        val hit = LauncherSearch.results(blocks, "world").single()
        assertEquals(state, state.jumpTo(hit))
    }
}
