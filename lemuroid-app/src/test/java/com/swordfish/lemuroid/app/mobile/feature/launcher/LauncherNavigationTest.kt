package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherNav.DOWN
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherNav.LEFT
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherNav.RIGHT
import com.swordfish.lemuroid.app.mobile.feature.launcher.LauncherNav.UP
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherNavigationTest {
    private fun horizontal(
        nav: LauncherNav,
        inGames: Boolean,
        selectedGame: Int = 0,
    ) = LauncherNavigation.move(nav, inGames, verticalGames = false, selectedGame = selectedGame)

    private fun vertical(
        nav: LauncherNav,
        inGames: Boolean,
        selectedGame: Int = 0,
    ) = LauncherNavigation.move(nav, inGames, verticalGames = true, selectedGame = selectedGame)

    @Test
    fun horizontalThemesKeepTheOldKeys() {
        assertEquals(LauncherMove.System(-1), horizontal(LEFT, inGames = false))
        assertEquals(LauncherMove.System(1), horizontal(RIGHT, inGames = false))
        assertEquals(LauncherMove.Open, horizontal(DOWN, inGames = false))
        assertEquals(LauncherMove.None, horizontal(UP, inGames = false))
        assertEquals(LauncherMove.Game(-1), horizontal(LEFT, inGames = true))
        assertEquals(LauncherMove.Game(1), horizontal(RIGHT, inGames = true))
        assertEquals(LauncherMove.Close, horizontal(UP, inGames = true, selectedGame = 3))
        assertEquals(LauncherMove.None, horizontal(DOWN, inGames = true))
    }

    @Test
    fun verticalListOnConsolesMovesSideways() {
        assertEquals(LauncherMove.System(-1), vertical(LEFT, inGames = false))
        assertEquals(LauncherMove.System(1), vertical(RIGHT, inGames = false))
        assertEquals(LauncherMove.Open, vertical(DOWN, inGames = false))
        assertEquals(LauncherMove.None, vertical(UP, inGames = false))
    }

    @Test
    fun verticalListMovesGamesUpAndDown() {
        assertEquals(LauncherMove.Game(1), vertical(DOWN, inGames = true))
        assertEquals(LauncherMove.Game(-1), vertical(UP, inGames = true, selectedGame = 2))
    }

    @Test
    fun verticalListUpOnFirstGameGoesBackToConsoles() {
        assertEquals(LauncherMove.Close, vertical(UP, inGames = true, selectedGame = 0))
    }

    @Test
    fun verticalListSidewaysChangesConsole() {
        assertEquals(LauncherMove.CloseAndSystem(-1), vertical(LEFT, inGames = true, selectedGame = 2))
        assertEquals(LauncherMove.CloseAndSystem(1), vertical(RIGHT, inGames = true))
    }
}
